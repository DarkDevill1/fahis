package com.darkdevill.fahis.obd;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Trouble code decoding and the built-in explanations.
 *
 * The table is deliberately short: one plain sentence per code in each language,
 * with a severity. The long form - likely causes, what to check first, whether it
 * is safe to drive, an Egyptian cost range - is built on top of this in
 * {@link com.darkdevill.fahis.obd.CodeDetail}.
 */
public final class Dtc {

    private static final class Entry {
        final String code;
        final TroubleCode.Severity severity;
        final String en;
        final String ar;

        Entry(String code, TroubleCode.Severity severity, String en, String ar) {
            this.code = code;
            this.severity = severity;
            this.en = en;
            this.ar = ar;
        }
    }

    private static final Entry[] TABLE = {
        new Entry("P0100", TroubleCode.Severity.FIX_SOON, "Mass air flow circuit malfunction", "عطل في دائرة حساس تدفق الهواء"),
        new Entry("P0101", TroubleCode.Severity.FIX_SOON, "Mass air flow range or performance problem", "قراءة حساس تدفق الهواء خارج المدى المتوقع"),
        new Entry("P0113", TroubleCode.Severity.MONITOR, "Intake air temperature sensor circuit high", "إشارة حساس حرارة هواء السحب عالية"),
        new Entry("P0117", TroubleCode.Severity.FIX_SOON, "Engine coolant temperature circuit low", "إشارة حساس حرارة سائل التبريد منخفضة"),
        new Entry("P0128", TroubleCode.Severity.MONITOR, "Coolant temperature below thermostat regulating temperature", "حرارة المحرك لا تصل إلى حرارة عمل الثرموستات"),
        new Entry("P0171", TroubleCode.Severity.FIX_SOON, "Fuel system too lean, bank 1", "خليط الوقود فقير جدا في البنك الأول"),
        new Entry("P0172", TroubleCode.Severity.FIX_SOON, "Fuel system too rich, bank 1", "خليط الوقود غني جدا في البنك الأول"),
        new Entry("P0174", TroubleCode.Severity.FIX_SOON, "Fuel system too lean, bank 2", "خليط الوقود فقير جدا في البنك الثاني"),
        new Entry("P0300", TroubleCode.Severity.STOP, "Random or multiple cylinder misfire detected", "احتراق غير منتظم في أكثر من أسطوانة"),
        new Entry("P0301", TroubleCode.Severity.STOP, "Cylinder 1 misfire detected", "احتراق غير منتظم في الأسطوانة 1"),
        new Entry("P0302", TroubleCode.Severity.STOP, "Cylinder 2 misfire detected", "احتراق غير منتظم في الأسطوانة 2"),
        new Entry("P0303", TroubleCode.Severity.STOP, "Cylinder 3 misfire detected", "احتراق غير منتظم في الأسطوانة 3"),
        new Entry("P0304", TroubleCode.Severity.STOP, "Cylinder 4 misfire detected", "احتراق غير منتظم في الأسطوانة 4"),
        new Entry("P0325", TroubleCode.Severity.MONITOR, "Knock sensor circuit malfunction, bank 1", "عطل في دائرة حساس الطرق"),
        new Entry("P0335", TroubleCode.Severity.STOP, "Crankshaft position sensor A circuit malfunction", "عطل في دائرة حساس موضع عمود الكرنك"),
        new Entry("P0340", TroubleCode.Severity.FIX_SOON, "Camshaft position sensor A circuit malfunction", "عطل في دائرة حساس موضع عمود الكامات"),
        new Entry("P0401", TroubleCode.Severity.MONITOR, "Exhaust gas recirculation flow insufficient", "تدفق غاز العادم المرتجع غير كاف"),
        new Entry("P0420", TroubleCode.Severity.MONITOR, "Catalyst efficiency below threshold, bank 1", "كفاءة المحول الحفاز أقل من الحد المطلوب"),
        new Entry("P0442", TroubleCode.Severity.MONITOR, "Evaporative emission system small leak detected", "تسريب صغير في منظومة أبخرة الوقود"),
        new Entry("P0455", TroubleCode.Severity.MONITOR, "Evaporative emission system large leak detected", "تسريب كبير في منظومة أبخرة الوقود"),
        new Entry("P0500", TroubleCode.Severity.FIX_SOON, "Vehicle speed sensor malfunction", "عطل في حساس سرعة السيارة"),
        new Entry("P0505", TroubleCode.Severity.MONITOR, "Idle control system malfunction", "عطل في منظومة التحكم في سرعة التباطؤ"),
        new Entry("P0562", TroubleCode.Severity.MONITOR, "System voltage low", "جهد كهرباء السيارة منخفض"),
        new Entry("P0600", TroubleCode.Severity.FIX_SOON, "Serial communication link malfunction", "عطل في خط الاتصال التسلسلي بين الوحدات"),
        new Entry("P0700", TroubleCode.Severity.FIX_SOON, "Transmission control system malfunction, code stored in the gearbox module", "عطل في منظومة التحكم في ناقل الحركة، الكود مسجل في وحدة الفتيس"),
        new Entry("P0740", TroubleCode.Severity.FIX_SOON, "Torque converter clutch circuit malfunction", "عطل في دائرة قابض محول العزم"),
        new Entry("C0035", TroubleCode.Severity.FIX_SOON, "Left front wheel speed sensor circuit malfunction", "عطل في حساس سرعة العجلة الأمامية اليسرى"),
        new Entry("U0100", TroubleCode.Severity.FIX_SOON, "Lost communication with the engine control module", "انقطاع الاتصال مع وحدة التحكم في المحرك"),
        new Entry("U0121", TroubleCode.Severity.FIX_SOON, "Lost communication with the ABS control module", "انقطاع الاتصال مع وحدة التحكم في الفرامل المانعة للانغلاق"),
    };

    private Dtc() {
    }

    /** Two reply bytes to a code string such as {@code P0301}. */
    public static String decode(int first, int second) {
        if (first == 0 && second == 0) {
            return null;
        }
        char letter;
        switch ((first >> 6) & 0x03) {
            case 0: letter = 'P'; break;
            case 1: letter = 'C'; break;
            case 2: letter = 'B'; break;
            default: letter = 'U'; break;
        }
        int firstDigit = (first >> 4) & 0x03;
        int secondDigit = first & 0x0F;
        return String.format(Locale.ROOT, "%c%d%X%02X", letter, firstDigit, secondDigit, second);
    }

    public static List<String> decodeAll(byte[] bytes) {
        List<String> codes = new ArrayList<>();
        for (int index = 0; index + 1 < bytes.length; index += 2) {
            String code = decode(bytes[index] & 0xFF, bytes[index + 1] & 0xFF);
            if (code != null) {
                codes.add(code);
            }
        }
        return codes;
    }

    public static TroubleCode describe(String rawCode) {
        String code = rawCode.trim().toUpperCase(Locale.ROOT);
        TroubleCode.System system;
        char letter = code.isEmpty() ? 'P' : code.charAt(0);
        switch (letter) {
            case 'C': system = TroubleCode.System.CHASSIS; break;
            case 'B': system = TroubleCode.System.BODY; break;
            case 'U': system = TroubleCode.System.NETWORK; break;
            default: system = TroubleCode.System.POWERTRAIN; break;
        }
        for (Entry entry : TABLE) {
            if (entry.code.equals(code)) {
                return new TroubleCode(code, system, entry.severity, entry.en, entry.ar, true);
            }
        }
        int group = code.length() > 1 ? Character.digit(code.charAt(1), 10) : 0;
        String enGroup;
        String arGroup;
        if (system == TroubleCode.System.CHASSIS) {
            enGroup = "brakes, steering or suspension";
            arGroup = "الفرامل أو التوجيه أو التعليق";
        } else if (system == TroubleCode.System.BODY) {
            enGroup = "body electronics, airbags or climate";
            arGroup = "إلكترونيات الجسم أو الوسائد الهوائية أو التكييف";
        } else if (system == TroubleCode.System.NETWORK) {
            enGroup = "communication between control modules";
            arGroup = "الاتصال بين وحدات التحكم";
        } else {
            switch (group) {
                case 1: enGroup = "fuel and air metering"; arGroup = "منظومة الوقود والهواء"; break;
                case 2: enGroup = "fuel and air metering, injector circuit"; arGroup = "منظومة الوقود والهواء ودائرة البخاخات"; break;
                case 3: enGroup = "ignition system or misfire"; arGroup = "منظومة الإشعال أو احتراق غير منتظم"; break;
                case 4: enGroup = "auxiliary emission controls"; arGroup = "ملحقات التحكم في العادم"; break;
                case 5: enGroup = "vehicle speed, idle control and auxiliary inputs"; arGroup = "سرعة السيارة والتحكم في التباطؤ والمداخل المساعدة"; break;
                case 6: enGroup = "computer output circuit"; arGroup = "دائرة خرج وحدة التحكم"; break;
                case 7:
                case 8: enGroup = "transmission"; arGroup = "ناقل الحركة"; break;
                default: enGroup = "fuel and air metering, or an auxiliary emission control"; arGroup = "منظومة الوقود والهواء أو أحد ملحقات التحكم في العادم"; break;
            }
        }
        TroubleCode.Severity severity = group == 0 ? TroubleCode.Severity.MONITOR : TroubleCode.Severity.FIX_SOON;
        return new TroubleCode(code, system, severity,
                "Manufacturer-specific or unlisted code in " + enGroup,
                "كود خاص بالشركة المصنعة أو غير مدرج في " + arGroup,
                false);
    }
}
