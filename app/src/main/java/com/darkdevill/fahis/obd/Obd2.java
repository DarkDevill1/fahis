package com.darkdevill.fahis.obd;

import com.darkdevill.fahis.elm.Elm327;
import com.darkdevill.fahis.elm.ElmException;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The OBD-II services the app uses, on top of the adapter protocol. */
public final class Obd2 {

    public enum CodeKind {
        STORED("03"), PENDING("07"), PERMANENT("0A");

        public final String command;

        CodeKind(String command) {
            this.command = command;
        }

        public String label() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /** What the readiness bytes say about the emissions monitors. */
    public static final class Readiness {
        public final boolean milOn;
        public final int storedCodeCount;
        public final List<String> supported;
        public final List<String> incomplete;

        Readiness(boolean milOn, int storedCodeCount, List<String> supported, List<String> incomplete) {
            this.milOn = milOn;
            this.storedCodeCount = storedCodeCount;
            this.supported = supported;
            this.incomplete = incomplete;
        }
    }

    public static final class Reading {
        public final String key;
        public final String unit;
        public final double value;

        Reading(String key, String unit, double value) {
            this.key = key;
            this.unit = unit;
            this.value = value;
        }
    }

    private final Elm327 adapter;

    public Obd2(Elm327 adapter) {
        this.adapter = adapter;
    }

    public Elm327 adapter() {
        return adapter;
    }

    /**
     * The VIN. Multi-frame replies carry a sequence number on every line and
     * sometimes a length byte, so the printable characters are taken and the
     * rest dropped, which is what a VIN is.
     */
    public String vin() throws ElmException, IOException {
        List<String> lines = adapter.request("0902");
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        for (String line : lines) {
            byte[] raw = Elm327.hexBytes(line);
            int start = -1;
            for (int index = 0; index < raw.length; index++) {
                if ((raw[index] & 0xFF) == 0x49) {
                    start = index;
                    break;
                }
            }
            if (start < 0) {
                bytes.write(raw, 0, raw.length);
                continue;
            }
            int position = start + 1;
            if (position < raw.length && (raw[position] & 0xFF) == 0x02) {
                position += 1;
            }
            bytes.write(raw, position, raw.length - position);
        }
        StringBuilder text = new StringBuilder();
        for (byte value : bytes.toByteArray()) {
            int unsigned = value & 0xFF;
            if (unsigned > 0x20 && unsigned < 0x7F) {
                char character = (char) unsigned;
                if (Character.isLetterOrDigit(character)) {
                    text.append(character);
                }
            }
        }
        if (text.length() < 11) {
            throw new ElmException("the adapter returned \"" + text + "\", which is too short to be a VIN");
        }
        return text.toString();
    }

    public List<TroubleCode> troubleCodes(CodeKind kind) throws ElmException, IOException {
        List<String> lines;
        try {
            lines = adapter.request(kind.command);
        } catch (ElmException error) {
            // "NO DATA" from a code request means that category is empty.
            if (error.getMessage() != null && error.getMessage().contains("NO DATA")) {
                return new ArrayList<>();
            }
            throw error;
        }
        int service = Integer.parseInt(kind.command, 16);
        ByteArrayOutputStream payload = new ByteArrayOutputStream();
        for (String line : lines) {
            byte[] bytes = Elm327.hexBytes(line);
            for (int index = 0; index < bytes.length; index++) {
                if ((bytes[index] & 0xFF) == ((service + 0x40) & 0xFF)) {
                    payload.write(bytes, index + 1, bytes.length - index - 1);
                    break;
                }
            }
        }
        List<TroubleCode> codes = new ArrayList<>();
        for (String code : Dtc.decodeAll(payload.toByteArray())) {
            codes.add(Dtc.describe(code));
        }
        return codes;
    }

    public Readiness readiness() throws ElmException, IOException {
        List<String> lines = adapter.request("0101");
        byte[] payload = Elm327.payload(lines, 0x01, 0x01);
        if (payload.length < 4) {
            throw new ElmException("the readiness reply was too short");
        }
        int a = payload[0] & 0xFF;
        int b = payload[1] & 0xFF;
        int d = payload[3] & 0xFF;
        String[] names = {"misfire", "fuel system", "components", "catalyst", "heated catalyst",
                "evaporative system", "secondary air", "oxygen sensor"};
        List<String> supported = new ArrayList<>();
        List<String> incomplete = new ArrayList<>();
        for (int index = 0; index < names.length; index++) {
            int bit = 1 << index;
            if ((b & bit) == 0) {
                supported.add(names[index]);
                if ((d & bit) == 0) {
                    incomplete.add(names[index]);
                }
            }
        }
        return new Readiness((a & 0x80) != 0, a & 0x7F, supported, incomplete);
    }

    /** A live value, or null when the car does not support that PID. */
    public Reading readPid(Pid pid) throws ElmException, IOException {
        String command = String.format(java.util.Locale.ROOT, "01%02X", pid.pid);
        List<String> lines;
        try {
            lines = adapter.request(command);
        } catch (ElmException error) {
            if (error.getMessage() != null && error.getMessage().contains("NO DATA")) {
                return null;
            }
            throw error;
        }
        byte[] payload = Elm327.payload(lines, 0x01, pid.pid);
        if (payload.length < pid.bytes) {
            return null;
        }
        return new Reading(pid.key, pid.unit, pid.decode(payload));
    }

    public Map<String, Double> readPids(List<Pid> pids) throws ElmException, IOException {
        Map<String, Double> values = new LinkedHashMap<>();
        for (Pid pid : pids) {
            Reading reading = readPid(pid);
            if (reading != null) {
                values.put(reading.key, reading.value);
            }
        }
        return values;
    }

    /** Clear stored codes and the MIL. The caller warns the user first. */
    public void clearCodes() throws ElmException, IOException {
        List<String> lines = adapter.request("04");
        for (String line : lines) {
            if (line.trim().startsWith("44")) {
                return;
            }
        }
        throw new ElmException("the module did not confirm the clear");
    }
}
