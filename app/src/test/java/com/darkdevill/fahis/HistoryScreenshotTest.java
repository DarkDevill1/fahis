package com.darkdevill.fahis;

import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;

import com.darkdevill.fahis.obd.Dtc;
import com.darkdevill.fahis.obd.TroubleCode;
import com.darkdevill.fahis.report.Session;
import com.darkdevill.fahis.store.HistoryStore;
import com.darkdevill.fahis.ui.HistoryActivity;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;

@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xxhdpi")
public class HistoryScreenshotTest {

    @Test
    public void historyRenders() throws Exception {
        HistoryStore store = new HistoryStore(org.robolectric.RuntimeEnvironment.getApplication());
        store.clear();
        // Real timestamps, so the render shows what a person will actually see.
        long now = System.currentTimeMillis();
        store.save(session("1HGBH41JXMN109186", now - 3600_000L, "P0301", "P0171"));
        store.save(session("1HGBH41JXMN109186", now - 90_000L, "P0301"));
        store.save(session("WBA3A5C51DF123456", now - 26 * 3600_000L, "P0420"));

        Activity activity = Robolectric.buildActivity(HistoryActivity.class).setup().get();
        View root = activity.getWindow().getDecorView();
        int width = 1080;
        int height = 1500;
        root.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, width, height);
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(0xFFFFFFFF);
        root.draw(canvas);
        File directory = new File("build/screenshots");
        directory.mkdirs();
        File file = new File(directory, "history-en.png");
        try (FileOutputStream out = new FileOutputStream(file)) {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
        assertTrue(file.length() > 1000);
    }

    @Test
    public void historyRendersInArabic() throws Exception {
        com.darkdevill.fahis.ui.LocaleHelper.setLanguage(org.robolectric.RuntimeEnvironment.getApplication(), "ar");
        HistoryStore store = new HistoryStore(org.robolectric.RuntimeEnvironment.getApplication());
        store.clear();
        long now = System.currentTimeMillis();
        store.save(session("1HGBH41JXMN109186", now - 60_000L, "P0301", "P0171"));
        store.save(session("WBA3A5C51DF123456", now - 48 * 3600_000L, "P0420"));

        Activity activity = Robolectric.buildActivity(HistoryActivity.class).setup().get();
        shoot(activity, "history-ar.png");
    }

    private void shoot(Activity activity, String name) throws Exception {
        View root = activity.getWindow().getDecorView();
        int width = 1080;
        int height = 1500;
        root.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, width, height);
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(0xFFFFFFFF);
        root.draw(canvas);
        File directory = new File("build/screenshots");
        directory.mkdirs();
        File file = new File(directory, name);
        try (FileOutputStream out = new FileOutputStream(file)) {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
        assertTrue(file.length() > 1000);
    }

    private Session session(String vin, long at, String... codes) {
        List<TroubleCode> list = new ArrayList<>();
        for (String code : codes) {
            list.add(Dtc.describe(code));
        }
        return new Session(at, "ELM327 v1.5", "ISO 15765-4 CAN", vin, true,
                Arrays.asList("catalyst"), list, new LinkedHashMap<>());
    }
}
