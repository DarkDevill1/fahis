package com.darkdevill.fahis;

import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;

import com.darkdevill.fahis.ui.SelfTestActivity;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

import java.io.File;
import java.io.FileOutputStream;

@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w411dp-h891dp-xxhdpi")
public class SelfTestScreenshotTest {

    @Test
    public void theAdapterCheckRenders() throws Exception {
        com.darkdevill.fahis.ui.LocaleHelper.setLanguage(RuntimeEnvironment.getApplication(), "en");
        String report = "ok   Reset the adapter  (ATZ)\n"
                + "     answered\n"
                + "     ELM327 v1.5\n"
                + "ok   Ask what it is  (ATI)\n"
                + "     answered\n"
                + "     ELM327 v1.5\n"
                + "ok   Turn the echo off  (ATE0)\n"
                + "     answered\n"
                + "     OK\n"
                + "ok   Let the car pick the protocol  (ATSP0)\n"
                + "     answered\n"
                + "     OK\n"
                + "FAIL Ask which PIDs the car supports  (0100)\n"
                + "     UNABLE TO CONNECT\n"
                + "\n"
                + "4 of 5 steps passed\n";
        Intent intent = new Intent(RuntimeEnvironment.getApplication(), SelfTestActivity.class);
        intent.putExtra(SelfTestActivity.EXTRA_SUMMARY, "Stopped at: Ask which PIDs the car supports");
        intent.putExtra(SelfTestActivity.EXTRA_REPORT, report);
        Activity activity = Robolectric.buildActivity(SelfTestActivity.class, intent).setup().get();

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
        File file = new File(directory, "selftest-en.png");
        try (FileOutputStream out = new FileOutputStream(file)) {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
        }
        assertTrue(file.length() > 1000);
    }
}
