package com.darkdevill.fahis.obd;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** The live values the app knows how to name and scale. */
public final class Pid {

    public interface Decoder {
        double decode(byte[] data);
    }

    public final int pid;
    public final String key;
    public final String labelEn;
    public final String labelAr;
    public final String unit;
    public final int bytes;
    private final Decoder decoder;

    private Pid(int pid, String key, String labelEn, String labelAr, String unit, int bytes, Decoder decoder) {
        this.pid = pid;
        this.key = key;
        this.labelEn = labelEn;
        this.labelAr = labelAr;
        this.unit = unit;
        this.bytes = bytes;
        this.decoder = decoder;
    }

    public double decode(byte[] data) {
        return decoder.decode(data);
    }

    private static int unsigned(byte value) {
        return value & 0xFF;
    }

    private static int word(byte[] data, int offset) {
        return unsigned(data[offset]) * 256 + unsigned(data[offset + 1]);
    }

    public static final List<Pid> ALL = new ArrayList<>();

    private static Pid add(int pid, String key, String en, String ar, String unit, int bytes, Decoder decoder) {
        Pid definition = new Pid(pid, key, en, ar, unit, bytes, decoder);
        ALL.add(definition);
        return definition;
    }

    public static final Pid LOAD = add(0x04, "load", "Calculated engine load", "حمل المحرك", "%", 1,
            data -> unsigned(data[0]) * 100.0 / 255.0);
    public static final Pid COOLANT = add(0x05, "coolant", "Coolant temperature", "حرارة سائل التبريد", "C", 1,
            data -> unsigned(data[0]) - 40.0);
    public static final Pid STFT1 = add(0x06, "stft1", "Short term fuel trim bank 1", "تصحيح الوقود قصير المدى", "%", 1,
            data -> unsigned(data[0]) * 100.0 / 128.0 - 100.0);
    public static final Pid LTFT1 = add(0x07, "ltft1", "Long term fuel trim bank 1", "تصحيح الوقود طويل المدى", "%", 1,
            data -> unsigned(data[0]) * 100.0 / 128.0 - 100.0);
    public static final Pid MAP = add(0x0B, "map", "Intake manifold pressure", "ضغط مجمع السحب", "kPa", 1,
            data -> unsigned(data[0]));
    public static final Pid RPM = add(0x0C, "rpm", "Engine speed", "سرعة المحرك", "rpm", 2,
            data -> word(data, 0) / 4.0);
    public static final Pid SPEED = add(0x0D, "speed", "Vehicle speed", "سرعة السيارة", "km/h", 1,
            data -> unsigned(data[0]));
    public static final Pid TIMING = add(0x0E, "timing", "Timing advance", "تقديم الإشعال", "deg", 1,
            data -> unsigned(data[0]) / 2.0 - 64.0);
    public static final Pid IAT = add(0x0F, "iat", "Intake air temperature", "حرارة هواء السحب", "C", 1,
            data -> unsigned(data[0]) - 40.0);
    public static final Pid MAF = add(0x10, "maf", "Mass air flow", "تدفق الهواء", "g/s", 2,
            data -> word(data, 0) / 100.0);
    public static final Pid THROTTLE = add(0x11, "throttle", "Throttle position", "وضع الخانق", "%", 1,
            data -> unsigned(data[0]) * 100.0 / 255.0);
    public static final Pid RUNTIME = add(0x1F, "runtime", "Time since engine start", "زمن التشغيل", "s", 2,
            data -> word(data, 0));
    public static final Pid MIL_DISTANCE = add(0x21, "mil_distance", "Distance with the MIL on", "المسافة وضوء العطل مضاء", "km", 2,
            data -> word(data, 0));
    public static final Pid FUEL = add(0x2F, "fuel", "Fuel tank level", "مستوى الوقود", "%", 1,
            data -> unsigned(data[0]) * 100.0 / 255.0);
    public static final Pid BARO = add(0x33, "baro", "Barometric pressure", "الضغط الجوي", "kPa", 1,
            data -> unsigned(data[0]));
    public static final Pid VOLTAGE = add(0x42, "voltage", "Control module voltage", "جهد وحدة التحكم", "V", 2,
            data -> word(data, 0) / 1000.0);
    public static final Pid AMBIENT = add(0x46, "ambient", "Ambient air temperature", "حرارة الجو", "C", 1,
            data -> unsigned(data[0]) - 40.0);

    public static Pid byKey(String key) {
        String needle = key.trim().toLowerCase(Locale.ROOT);
        for (Pid definition : ALL) {
            if (definition.key.equals(needle)) {
                return definition;
            }
        }
        try {
            int number = Integer.parseInt(needle.replace("0x", ""), 16);
            for (Pid definition : ALL) {
                if (definition.pid == number) {
                    return definition;
                }
            }
        } catch (NumberFormatException ignored) {
            // Not a hex PID, so the key lookup above was the whole search.
        }
        return null;
    }
}
