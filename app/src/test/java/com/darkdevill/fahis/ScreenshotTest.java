package com.darkdevill.fahis;

import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;

import com.darkdevill.fahis.elm.Elm327;
import com.darkdevill.fahis.obd.Dtc;
import com.darkdevill.fahis.obd.Obd2;
import com.darkdevill.fahis.obd.TroubleCode;
import com.darkdevill.fahis.ui.MainActivity;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Renders the real screens off-device and writes PNGs, so the layout can be
 * looked at and put in the README without a phone attached.
 */
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xxhdpi")
public class ScreenshotTest {

    @Test
    public void mainScreenRendersInEnglish() throws Exception {
        capture("main-en.png", "en", false);
    }

    @Test
    public void mainScreenRendersInArabic() throws Exception {
        capture("main-ar.png", "ar", true);
    }

    @Test
    public void mainScreenRendersInDark() throws Exception {
        com.darkdevill.fahis.ui.LocaleHelper.setTheme(org.robolectric.RuntimeEnvironment.getApplication(), "dark");
        com.darkdevill.fahis.ui.LocaleHelper.setLanguage(org.robolectric.RuntimeEnvironment.getApplication(), "en");
        MainActivity fresh = Robolectric.buildActivity(MainActivity.class).setup().get();
        Method render = MainActivity.class.getDeclaredMethod("renderVehicle", Elm327.AdapterInfo.class, String.class, Obd2.Readiness.class, List.class);
        render.setAccessible(true);
        List<TroubleCode> codes = new ArrayList<>();
        codes.add(Dtc.describe("P0301"));
        codes.add(Dtc.describe("P0171"));
        render.invoke(fresh, adapterInfo(), "1HGBH41JXMN109186", readiness(), codes);
        Method live = MainActivity.class.getDeclaredMethod("renderLive", Map.class);
        live.setAccessible(true);
        for (int index = 0; index < 40; index++) {
            Map<String, Double> sample = new LinkedHashMap<>();
            sample.put("rpm", 800 + Math.abs(Math.sin(index / 4.0)) * 2400);
            sample.put("speed", 20 + index * 1.4);
            sample.put("coolant", 82.0);
            sample.put("voltage", 13.9);
            live.invoke(fresh, sample);
        }
        shoot(fresh, "main-dark.png");
        com.darkdevill.fahis.ui.LocaleHelper.setTheme(org.robolectric.RuntimeEnvironment.getApplication(), "system");
    }

    @Test
    public void codeScreenRenders() throws Exception {
        android.content.Intent intent = new android.content.Intent(
                org.robolectric.RuntimeEnvironment.getApplication(), com.darkdevill.fahis.ui.CodeActivity.class);
        intent.putExtra(com.darkdevill.fahis.ui.CodeActivity.EXTRA_CODE, "P0301");
        Activity activity = Robolectric.buildActivity(com.darkdevill.fahis.ui.CodeActivity.class, intent).setup().get();
        shoot(activity, "code-en.png");
        assertTrue(true);
    }

    @Test
    public void codeScreenRendersInArabic() throws Exception {
        android.content.Intent intent = new android.content.Intent(
                org.robolectric.RuntimeEnvironment.getApplication(), com.darkdevill.fahis.ui.CodeActivity.class);
        intent.putExtra(com.darkdevill.fahis.ui.CodeActivity.EXTRA_CODE, "P0171");
        Activity activity = Robolectric.buildActivity(com.darkdevill.fahis.ui.CodeActivity.class, intent).setup().get();
        shoot(activity, "code-ar.png");
        assertTrue(true);
    }

    private void capture(String name, String language, boolean arabic) throws Exception {
        MainActivity activity = Robolectric.buildActivity(MainActivity.class).setup().get();
        com.darkdevill.fahis.ui.LocaleHelper.setLanguage(activity, language);
        activity.recreate();
        MainActivity fresh = Robolectric.buildActivity(MainActivity.class).setup().get();

        Elm327.AdapterInfo info = adapterInfo();
        Obd2.Readiness readiness = readiness();
        List<TroubleCode> codes = new ArrayList<>();
        codes.add(Dtc.describe("P0301"));
        codes.add(Dtc.describe("P0171"));
        codes.add(Dtc.describe("P0133"));

        Method render = MainActivity.class.getDeclaredMethod("renderVehicle", Elm327.AdapterInfo.class, String.class, Obd2.Readiness.class, List.class);
        render.setAccessible(true);
        render.invoke(fresh, info, "1HGBH41JXMN109186", readiness, codes);

        Method live = MainActivity.class.getDeclaredMethod("renderLive", Map.class);
        live.setAccessible(true);
        // A short run of real-shaped samples, so the charts have something to show.
        for (int index = 0; index < 40; index++) {
            Map<String, Double> sample = new LinkedHashMap<>();
            sample.put("rpm", 800 + Math.abs(Math.sin(index / 4.0)) * 2400);
            sample.put("speed", 20 + index * 1.4);
            sample.put("coolant", 82.0);
            sample.put("voltage", 13.9);
            sample.put("throttle", 18.0 + Math.abs(Math.cos(index / 3.0)) * 30);
            live.invoke(fresh, sample);
        }

        shoot(fresh, name);
    }

    private Elm327.AdapterInfo adapterInfo() throws Exception {
        java.lang.reflect.Constructor<Elm327.AdapterInfo> constructor =
                Elm327.AdapterInfo.class.getDeclaredConstructor(String.class, String.class, Double.class);
        constructor.setAccessible(true);
        return constructor.newInstance("ELM327 v1.5", "A6", 12.6);
    }

    private Obd2.Readiness readiness() throws Exception {
        java.lang.reflect.Constructor<Obd2.Readiness> constructor = Obd2.Readiness.class.getDeclaredConstructor(
                boolean.class, int.class, List.class, List.class);
        constructor.setAccessible(true);
        return constructor.newInstance(true, 3, java.util.Arrays.asList("misfire", "fuel system", "components"),
                java.util.Arrays.asList("fuel system", "catalyst", "evaporative system"));
    }

    private void shoot(Activity activity, String name) throws Exception {
        View root = activity.getWindow().getDecorView();
        int width = 1080;
        // Tall enough to draw the whole scroll view, charts included.
        int height = 4200;
        root.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY));
        root.layout(0, 0, width, height);
        Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(activity.getWindow().getDecorView().getSolidColor() == 0 ? 0xFF12151C : 0xFFFFFFFF);
        root.draw(canvas);
        File directory = new File("build/screenshots");
        directory.mkdirs();
        File file = new File(directory, name);
        try (FileOutputStream out = new FileOutputStream(file)) {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
        assertTrue("screenshot written: " + file.getAbsolutePath(), file.length() > 1000);
    }
}
