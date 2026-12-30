package com.darkdevill.fahis.report;

import com.darkdevill.fahis.obd.CodeDetail;
import com.darkdevill.fahis.obd.TroubleCode;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Map;

/**
 * The plain text report: what a mechanic needs, in both languages, pasted into
 * WhatsApp or a message without any app to open it.
 */
public final class TextReport {

    private TextReport() {
    }

    public static String render(Session session) {
        StringBuilder out = new StringBuilder();
        String when = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT).format(new Date(session.readAt));

        out.append("FAHIS - CAR DIAGNOSTIC REPORT\n");
        out.append("============================\n");
        out.append("read      ").append(when).append('\n');
        out.append("adapter   ").append(session.adapter).append('\n');
        out.append("protocol  ").append(session.protocol).append('\n');
        out.append("VIN       ").append(session.vin).append('\n');
        out.append("MIL       ").append(session.milOn ? "ON" : "off").append('\n');
        out.append("codes     ").append(session.codes.size()).append('\n');
        if (!session.monitorsIncomplete.isEmpty()) {
            out.append("monitors  not ready: ").append(String.join(", ", session.monitorsIncomplete)).append('\n');
        }

        if (!session.live.isEmpty()) {
            out.append("\nLIVE VALUES\n-----------\n");
            for (Map.Entry<String, Double> entry : session.live.entrySet()) {
                out.append(String.format(Locale.ROOT, "%-14s %.1f%n", entry.getKey(), entry.getValue()));
            }
        }

        if (session.codes.isEmpty()) {
            out.append("\nNo trouble codes stored.\n");
        }

        for (TroubleCode code : session.codes) {
            CodeDetail.Detail detail = CodeDetail.forCode(code.code);
            out.append("\n----------------------------------------\n");
            out.append(code.code).append("  ").append(code.severityEn()).append("  (").append(code.systemEn()).append(")\n");
            out.append(code.meaningEn).append('\n');
            out.append(code.meaningAr).append('\n');
            out.append("\nLikely causes, most likely first:\n");
            for (int index = 0; index < detail.causesEn.size(); index++) {
                out.append("  ").append(index + 1).append(". ").append(detail.causesEn.get(index)).append('\n');
                out.append("     ").append(detail.causesAr.get(index)).append('\n');
            }
            out.append("\nCheck first:\n");
            for (int index = 0; index < detail.checkEn.size(); index++) {
                out.append("  ").append(index + 1).append(". ").append(detail.checkEn.get(index)).append('\n');
                out.append("     ").append(detail.checkAr.get(index)).append('\n');
            }
            out.append("\nSafe to drive: ").append(detail.safeToDrive ? "yes" : "no").append('\n');
            out.append(detail.driveEn).append('\n');
            out.append(detail.driveAr).append('\n');
            out.append("\nCost: ").append(detail.costRange()).append('\n');
            out.append("Cost is an estimate for Egyptian workshop prices, not a quote.\n");
        }

        out.append("\nRead by Fahis. Nothing in this report was uploaded anywhere.\n");
        return out.toString();
    }
}
