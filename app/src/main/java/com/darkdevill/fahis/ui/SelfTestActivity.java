package com.darkdevill.fahis.ui;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import com.darkdevill.fahis.R;

/**
 * The result of walking the adapter handshake: one row per step, with the reply,
 * and a copy button so the whole thing can be sent to someone who can read it.
 */
public class SelfTestActivity extends Activity {

    public static final String EXTRA_REPORT = "report";
    public static final String EXTRA_SUMMARY = "summary";

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(LocaleHelper.wrap(base));
    }

    @Override
    protected void onCreate(Bundle state) {
        setTheme(LocaleHelper.themeResource(this));
        super.onCreate(state);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int padding = Math.round(16 * getResources().getDisplayMetrics().density);
        root.setPadding(padding, padding, padding, padding);

        String summary = getIntent().getStringExtra(EXTRA_SUMMARY);
        String report = getIntent().getStringExtra(EXTRA_REPORT);

        TextView title = new TextView(this);
        title.setText(getString(R.string.self_test_title));
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24);
        title.setTypeface(title.getTypeface(), Typeface.BOLD);
        root.addView(title);

        TextView headline = new TextView(this);
        headline.setText(summary);
        headline.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        headline.setPadding(0, padding / 2, 0, padding / 2);
        root.addView(headline);

        TextView body = new TextView(this);
        body.setText(report);
        body.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        body.setTypeface(Typeface.MONOSPACE);
        root.addView(body);

        Button copy = new Button(this);
        copy.setText(R.string.self_test_copy);
        copy.setAllCaps(false);
        copy.setOnClickListener(view -> {
            ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            if (clipboard != null) {
                clipboard.setPrimaryClip(ClipData.newPlainText("carbench", summary + "\n\n" + report));
                Toast.makeText(this, R.string.self_test_copied, Toast.LENGTH_SHORT).show();
            }
        });
        root.addView(copy);

        android.widget.ScrollView scroll = new android.widget.ScrollView(this);
        scroll.addView(root);
        setContentView(scroll);
    }
}
