package com.darkdevill.fahis.report;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;

import com.darkdevill.fahis.obd.CodeDetail;
import com.darkdevill.fahis.obd.TroubleCode;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Map;

/**
 * The report a person hands to a mechanic: the same content as the text report,
 * laid out for a page. A4 at 72 points per inch is 595 by 842.
 *
 * The layout is written against a {@link PageSink}, so the app can write it into
 * a PDF and the tests can draw it into a bitmap and look at it.
 */
public final class PdfReport {

    public static final int WIDTH = 595;
    public static final int HEIGHT = 842;
    private static final int MARGIN = 40;

    /** Where pages go. */
    public interface PageSink {
        Canvas startPage(int index);

        void finishPage();
    }

    private PdfReport() {
    }

    /** The PDF itself, through the platform's document writer. */
    public static byte[] render(Session session) throws IOException {
        final PdfDocument document = new PdfDocument();
        final PdfDocument.Page[] open = new PdfDocument.Page[1];
        layOut(session, new PageSink() {
            @Override
            public Canvas startPage(int index) {
                open[0] = document.startPage(new PdfDocument.PageInfo.Builder(WIDTH, HEIGHT, index).create());
                return open[0].getCanvas();
            }

            @Override
            public void finishPage() {
                if (open[0] != null) {
                    document.finishPage(open[0]);
                    open[0] = null;
                }
            }
        });
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        document.writeTo(out);
        document.close();
        return out.toByteArray();
    }

    /** Lay the report out onto whatever the sink accepts. */
    public static void layOut(Session session, PageSink sink) {
        Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
        ink.setColor(Color.rgb(18, 21, 28));
        ink.setTextSize(10f);

        Paint bold = new Paint(Paint.ANTI_ALIAS_FLAG);
        bold.setColor(Color.rgb(18, 21, 28));
        bold.setTextSize(10f);
        bold.setFakeBoldText(true);

        Paint heading = new Paint(Paint.ANTI_ALIAS_FLAG);
        heading.setColor(Color.rgb(18, 21, 28));
        heading.setTextSize(20f);
        heading.setFakeBoldText(true);

        Paint muted = new Paint(Paint.ANTI_ALIAS_FLAG);
        muted.setColor(Color.rgb(90, 98, 114));
        muted.setTextSize(8f);

        Cursor cursor = new Cursor(sink, WIDTH, HEIGHT, MARGIN);

        String when = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT).format(new Date(session.readAt));
        cursor.text("Fahis - car diagnostic report", heading, 24f);
        cursor.text("Read " + when, muted, 14f);
        cursor.gap(6f);

        cursor.text("Adapter   " + session.adapter, ink, 14f);
        cursor.text("Protocol  " + session.protocol, ink, 14f);
        cursor.text("VIN       " + session.vin, ink, 14f);
        cursor.text("Warning light   " + (session.milOn ? "ON" : "off"), ink, 14f);
        cursor.text("Stored codes    " + session.codes.size(), ink, 14f);
        if (!session.monitorsIncomplete.isEmpty()) {
            cursor.text("Monitors not ready   " + String.join(", ", session.monitorsIncomplete), ink, 14f);
        }

        if (!session.live.isEmpty()) {
            cursor.gap(8f);
            cursor.text("Live values", bold, 18f);
            for (Map.Entry<String, Double> entry : session.live.entrySet()) {
                cursor.text(String.format(Locale.ROOT, "%s   %.1f", entry.getKey(), entry.getValue()), ink, 13f);
            }
        }

        if (session.codes.isEmpty()) {
            cursor.gap(10f);
            cursor.text("No trouble codes stored.", bold, 16f);
        }

        for (TroubleCode code : session.codes) {
            CodeDetail.Detail detail = CodeDetail.forCode(code.code);
            cursor.gap(12f);
            cursor.text(code.code + "   " + code.severityEn() + "   (" + code.systemEn() + ")", bold, 17f);
            cursor.text(code.meaningEn, ink, 13f);
            cursor.text(code.meaningAr, ink, 13f);

            cursor.gap(4f);
            cursor.text("Likely causes, most likely first", bold, 15f);
            for (int index = 0; index < detail.causesEn.size(); index++) {
                cursor.text((index + 1) + ". " + detail.causesEn.get(index), ink, 13f);
                cursor.text("   " + detail.causesAr.get(index), ink, 13f);
            }
            cursor.gap(4f);
            cursor.text("Check first", bold, 15f);
            for (int index = 0; index < detail.checkEn.size(); index++) {
                cursor.text((index + 1) + ". " + detail.checkEn.get(index), ink, 13f);
                cursor.text("   " + detail.checkAr.get(index), ink, 13f);
            }
            cursor.gap(4f);
            cursor.text("Safe to drive: " + (detail.safeToDrive ? "yes" : "no"), bold, 14f);
            cursor.text(detail.driveEn, ink, 13f);
            cursor.text(detail.driveAr, ink, 13f);
            cursor.text("Cost: " + detail.costRange(), bold, 14f);
            cursor.text("An estimate for Egyptian workshop prices, not a quote.", muted, 12f);
        }

        cursor.gap(10f);
        cursor.text("Read by Fahis on the phone. Nothing in this report was uploaded anywhere.", muted, 12f);
        cursor.finish();
    }

    /** Lays out lines down the page and starts a new one when it runs out of room. */
    private static final class Cursor {
        private final PageSink sink;
        private final int width;
        private final int height;
        private final int margin;
        private Canvas canvas;
        private float y;
        private int pages;

        Cursor(PageSink sink, int width, int height, int margin) {
            this.sink = sink;
            this.width = width;
            this.height = height;
            this.margin = margin;
            newPage();
        }

        private void newPage() {
            if (pages > 0) {
                sink.finishPage();
            }
            pages += 1;
            canvas = sink.startPage(pages);
            y = margin;
        }

        void gap(float amount) {
            y += amount;
        }

        void text(String text, Paint paint, float lineHeight) {
            float usable = width - margin * 2f;
            for (String paragraph : text.split("\n")) {
                String remaining = paragraph;
                while (!remaining.isEmpty()) {
                    int take = paint.breakText(remaining, true, usable, null);
                    if (take <= 0) {
                        break;
                    }
                    String line = remaining.substring(0, take);
                    if (take < remaining.length()) {
                        int space = line.lastIndexOf(' ');
                        if (space > 0) {
                            line = line.substring(0, space);
                            take = space + 1;
                        }
                    }
                    if (y + lineHeight > height - margin) {
                        newPage();
                    }
                    canvas.drawText(line, margin, y + lineHeight, paint);
                    y += lineHeight;
                    remaining = remaining.substring(Math.min(take, remaining.length())).trim();
                }
            }
        }

        void finish() {
            if (pages > 0) {
                sink.finishPage();
                pages = 0;
            }
        }
    }
}
