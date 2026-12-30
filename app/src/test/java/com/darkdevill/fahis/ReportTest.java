package com.darkdevill.fahis;

import static org.junit.Assert.assertTrue;

import com.darkdevill.fahis.obd.Dtc;
import com.darkdevill.fahis.obd.TroubleCode;
import com.darkdevill.fahis.report.PdfReport;
import com.darkdevill.fahis.report.Session;
import com.darkdevill.fahis.report.TextReport;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34)
public class ReportTest {

    private Session session() {
        List<TroubleCode> codes = new ArrayList<>();
        codes.add(Dtc.describe("P0301"));
        codes.add(Dtc.describe("P0171"));
        Map<String, Double> live = new LinkedHashMap<>();
        live.put("rpm", 1726.0);
        live.put("speed", 50.0);
        live.put("coolant", 50.0);
        live.put("voltage", 12.3);
        return new Session(System.currentTimeMillis(), "ELM327 v1.5", "ISO 15765-4 CAN, 11 bit, 500 kbaud",
                "1HGBH41JXMN109186", true, Arrays.asList("fuel system", "catalyst"), codes, live);
    }

    @Test
    public void theTextReportCarriesBothLanguagesAndTheEstimateNote() {
        String report = TextReport.render(session());
        assertTrue(report.contains("P0301"));
        assertTrue(report.contains("P0171"));
        assertTrue(report.contains("Cylinder 1 misfire detected"));
        assertTrue(report.chars().anyMatch(c -> c >= 0x0600 && c <= 0x06FF));
        assertTrue(report.contains("1HGBH41JXMN109186"));
        assertTrue(report.contains("estimate"));
        assertTrue(report.contains("Safe to drive: no"));
        assertTrue(report.length() > 1200);
    }

    /**
     * The report layout drawn as images, page by page.
     *
     * PdfDocument itself does not run off-device (its native side is not present
     * in this test runtime), so the PDF bytes cannot be produced here. The layout
     * is the part worth looking at, and it is the same code the PDF path uses.
     */
    @Test
    public void theReportLayoutRendersAsPages() throws Exception {
        final java.util.List<android.graphics.Bitmap> pages = new java.util.ArrayList<>();
        PdfReport.layOut(session(), new PdfReport.PageSink() {
            private android.graphics.Bitmap current;

            @Override
            public android.graphics.Canvas startPage(int index) {
                current = android.graphics.Bitmap.createBitmap(PdfReport.WIDTH, PdfReport.HEIGHT,
                        android.graphics.Bitmap.Config.ARGB_8888);
                android.graphics.Canvas canvas = new android.graphics.Canvas(current);
                canvas.drawColor(android.graphics.Color.WHITE);
                pages.add(current);
                return canvas;
            }

            @Override
            public void finishPage() {
                current = null;
            }
        });
        assertTrue("no pages laid out", pages.size() >= 1);
        File directory = new File("build/screenshots");
        directory.mkdirs();
        for (int index = 0; index < pages.size(); index++) {
            try (FileOutputStream out = new FileOutputStream(new File(directory, "report-page-" + (index + 1) + ".png"))) {
                pages.get(index).compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out);
            }
        }
        assertTrue("report is suspiciously short", pages.size() >= 1);
    }
}
