package com.darkdevill.fahis.elm;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The ELM327 text protocol.
 *
 * Every command is a line ending in a carriage return; every reply ends with the
 * {@code >} prompt. Adapters disagree about echo, line feeds, spaces and whether
 * they put the CAN header in front of the data, so the cleaning and parsing here
 * assume the worst.
 */
public final class Elm327 {

    public static final class AdapterInfo {
        public final String identity;
        public final String protocol;
        public final Double voltage;

        AdapterInfo(String identity, String protocol, Double voltage) {
            this.identity = identity;
            this.protocol = protocol;
            this.voltage = voltage;
        }

        public String protocolName() {
            String text = protocol == null ? "" : protocol.trim();
            boolean automatic = text.startsWith("A");
            String number = automatic ? text.substring(1) : text;
            String name;
            switch (number) {
                case "0": name = "no protocol"; break;
                case "1": name = "SAE J1850 PWM"; break;
                case "2": name = "SAE J1850 VPW"; break;
                case "3": name = "ISO 9141-2"; break;
                case "4": name = "ISO 14230-4 KWP (5 baud)"; break;
                case "5": name = "ISO 14230-4 KWP (fast)"; break;
                case "6": name = "ISO 15765-4 CAN, 11 bit, 500 kbaud"; break;
                case "7": name = "ISO 15765-4 CAN, 29 bit, 500 kbaud"; break;
                case "8": name = "ISO 15765-4 CAN, 11 bit, 250 kbaud"; break;
                case "9": name = "ISO 15765-4 CAN, 29 bit, 250 kbaud"; break;
                case "A": name = "SAE J1939 CAN"; break;
                default: name = text.isEmpty() ? "unknown" : text; break;
            }
            return automatic ? name + " (auto)" : name;
        }
    }

    private final Transport transport;
    private final long timeoutMillis;
    private boolean echo = false;

    public Elm327(Transport transport, long timeoutMillis) {
        this.transport = transport;
        this.timeoutMillis = timeoutMillis;
    }

    public AdapterInfo initialise() throws ElmException {
        try {
            String identity = "";
            // Clones vary: some answer ATZ immediately, some reboot and answer
            // nothing the first time, a few need to be woken with a bare return.
            for (int attempt = 0; attempt < 2 && identity.isEmpty(); attempt++) {
                transport.write("ATZ");
                for (int read = 0; read < 3 && identity.isEmpty(); read++) {
                    String reply = cleanReply(transport.read(), null);
                    if (!reply.trim().isEmpty()) {
                        identity = reply.split("\n")[0].trim();
                    }
                }
            }
            for (String command : new String[] {"ATE0", "ATL0", "ATS0", "ATH0", "ATSP0"}) {
                raw(command);
            }
            // The protocol is only chosen once the first OBD request is made.
            raw("0100");
            String protocol;
            try {
                protocol = raw("ATDPN");
            } catch (ElmException error) {
                protocol = "unknown";
            }
            Double voltage = null;
            try {
                voltage = batteryVoltage();
            } catch (ElmException ignored) {
                // A clone that cannot report its voltage is not a reason to stop.
            }
            if (identity.isEmpty()) {
                try {
                    identity = raw("ATI");
                } catch (ElmException error) {
                    identity = "unknown adapter";
                }
            }
            return new AdapterInfo(identity, protocol, voltage);
        } catch (IOException error) {
            throw new ElmException("the adapter stopped answering: " + error.getMessage(), error);
        }
    }

    public Double batteryVoltage() throws ElmException, IOException {
        String reply = raw("ATRV");
        StringBuilder digits = new StringBuilder();
        for (char character : reply.toCharArray()) {
            if (Character.isDigit(character) || character == '.') {
                digits.append(character);
            }
        }
        try {
            return Double.parseDouble(digits.toString());
        } catch (NumberFormatException error) {
            throw new ElmException("unreadable voltage reading: " + reply);
        }
    }

    /** Send one command and return the reply with the noise removed. */
    public String raw(String command) throws ElmException, IOException {
        transport.write(command);
        String reply = cleanReply(transport.read(), echo ? command : null);
        String upper = reply.toUpperCase(Locale.ROOT);
        for (String line : upper.split("\n")) {
            String trimmed = line.trim();
            if (trimmed.equals("NO DATA")) {
                throw new ElmException("NO DATA");
            }
            if (trimmed.equals("?") || trimmed.startsWith("UNABLE TO CONNECT") || trimmed.startsWith("BUS INIT")
                    || trimmed.equals("CAN ERROR") || trimmed.equals("STOPPED") || trimmed.equals("BUFFER FULL")) {
                throw new ElmException(trimmed);
            }
        }
        return reply;
    }

    /** Ask an OBD request and return the reply lines that carry data. */
    public List<String> request(String command) throws ElmException, IOException {
        List<String> lines = new ArrayList<>();
        for (String line : raw(command).split("\n")) {
            String trimmed = line.trim();
            if (!trimmed.isEmpty()) {
                lines.add(trimmed);
            }
        }
        return lines;
    }

    /** Strip the echo, the search banner, index markers and blank lines. */
    public static String cleanReply(String reply, String echo) {
        String echoNormalised = echo == null ? null : echo.replace(" ", "").toUpperCase(Locale.ROOT);
        StringBuilder out = new StringBuilder();
        for (String piece : reply.split("[\r\n]")) {
            String line = piece.trim();
            if (line.isEmpty() || line.equals(">")) {
                continue;
            }
            if (line.equalsIgnoreCase("SEARCHING...") || line.equalsIgnoreCase("SEARCHING")) {
                continue;
            }
            if (echoNormalised != null && line.replace(" ", "").toUpperCase(Locale.ROOT).equals(echoNormalised)) {
                continue;
            }
            if (line.endsWith(">")) {
                line = line.substring(0, line.length() - 1).trim();
                if (line.isEmpty()) {
                    continue;
                }
            }
            if (out.length() > 0) {
                out.append('\n');
            }
            out.append(line);
        }
        return out.toString();
    }

    /** Every two-character hex token, with index markers and CAN headers dropped. */
    public static byte[] hexBytes(String line) {
        List<Byte> bytes = new ArrayList<>();
        for (String token : line.split("[\\s:]+")) {
            if (token.length() == 2 && isHex(token)) {
                bytes.add((byte) Integer.parseInt(token, 16));
            }
        }
        byte[] out = new byte[bytes.size()];
        for (int index = 0; index < bytes.size(); index++) {
            out[index] = bytes.get(index);
        }
        return out;
    }

    private static boolean isHex(String token) {
        for (char character : token.toCharArray()) {
            if (Character.digit(character, 16) < 0) {
                return false;
            }
        }
        return true;
    }

    /**
     * The payload of a positive reply with the service byte and PID removed.
     * A CAN reply may carry a length byte before the service byte, which is why
     * the service byte is searched for rather than assumed to be first.
     */
    public static byte[] payload(List<String> lines, int service, Integer pid) {
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        int positive = (service + 0x40) & 0xFF;
        for (String line : lines) {
            byte[] bytes = hexBytes(line);
            int start = -1;
            for (int index = 0; index < bytes.length; index++) {
                if ((bytes[index] & 0xFF) == positive) {
                    start = index;
                    break;
                }
            }
            if (start < 0) {
                continue;
            }
            int position = start + 1;
            if (pid != null) {
                if (position < bytes.length && (bytes[position] & 0xFF) == pid) {
                    position += 1;
                } else if (position + 1 < bytes.length && (bytes[position + 1] & 0xFF) == pid) {
                    position += 2;
                } else {
                    continue;
                }
            }
            out.write(bytes, position, bytes.length - position);
        }
        return out.toByteArray();
    }
}
