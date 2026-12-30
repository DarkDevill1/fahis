package com.darkdevill.fahis.obd;

/** One decoded trouble code with what it means in both languages. */
public final class TroubleCode {
    public enum System { POWERTRAIN, CHASSIS, BODY, NETWORK }

    public enum Severity { INFO, MONITOR, FIX_SOON, STOP }

    public final String code;
    public final System system;
    public final Severity severity;
    public final String meaningEn;
    public final String meaningAr;
    public final boolean known;

    TroubleCode(String code, System system, Severity severity, String meaningEn, String meaningAr, boolean known) {
        this.code = code;
        this.system = system;
        this.severity = severity;
        this.meaningEn = meaningEn;
        this.meaningAr = meaningAr;
        this.known = known;
    }

    public String systemEn() {
        switch (system) {
            case CHASSIS: return "chassis";
            case BODY: return "body";
            case NETWORK: return "network";
            default: return "powertrain";
        }
    }

    public String systemAr() {
        switch (system) {
            case CHASSIS: return "الشاسيه";
            case BODY: return "جسم السيارة";
            case NETWORK: return "شبكة الاتصال";
            default: return "مجموعة نقل الحركة";
        }
    }

    public String severityEn() {
        switch (severity) {
            case INFO: return "info";
            case MONITOR: return "monitor";
            case FIX_SOON: return "fix soon";
            default: return "stop driving";
        }
    }

    public String severityAr() {
        switch (severity) {
            case INFO: return "معلومة";
            case MONITOR: return "تحت المراقبة";
            case FIX_SOON: return "يجب الإصلاح قريبا";
            default: return "أوقف القيادة";
        }
    }
}
