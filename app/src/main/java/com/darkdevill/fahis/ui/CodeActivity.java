package com.darkdevill.fahis.ui;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.darkdevill.fahis.R;
import com.darkdevill.fahis.obd.CodeDetail;
import com.darkdevill.fahis.obd.TroubleCode;

import java.util.List;

/**
 * One code, in both languages at once: what it is, the ranked causes, what to
 * check first, whether it is safe to drive, what it usually costs in Egypt, and
 * video searches for that exact fault.
 */
public class CodeActivity extends Activity {

    public static final String EXTRA_CODE = "code";

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(LocaleHelper.wrap(base));
    }

    @Override
    protected void onCreate(Bundle state) {
        setTheme(LocaleHelper.themeResource(this));
        super.onCreate(state);
        setContentView(R.layout.activity_code);

        String code = getIntent().getStringExtra(EXTRA_CODE);
        if (code == null) {
            finish();
            return;
        }
        CodeDetail.Detail detail = CodeDetail.forCode(code);
        TroubleCode info = detail.code_info;

        ((TextView) findViewById(R.id.code)).setText(detail.code);
        TextView severity = findViewById(R.id.severity);
        boolean arabic = LocaleHelper.language(this).equals("ar");
        severity.setText(arabic ? info.severityAr() : info.severityEn());
        severity.setTextColor(colourFor(info.severity));
        ((TextView) findViewById(R.id.meaning_en)).setText(info.meaningEn);
        ((TextView) findViewById(R.id.meaning_ar)).setText(info.meaningAr);

        findViewById(R.id.not_in_table).setVisibility(detail.detailed ? View.GONE : View.VISIBLE);

        LinearLayout causes = findViewById(R.id.causes);
        numbered(causes, detail.causesEn, false);
        numbered(causes, detail.causesAr, true);

        LinearLayout checks = findViewById(R.id.checks);
        numbered(checks, detail.checkEn, false);
        numbered(checks, detail.checkAr, true);

        ((TextView) findViewById(R.id.drive_en)).setText(detail.driveEn);
        TextView driveAr = findViewById(R.id.drive_ar);
        driveAr.setText(detail.driveAr);

        ((TextView) findViewById(R.id.cost)).setText(detail.costRange());

        LinearLayout videos = findViewById(R.id.videos);
        for (final String url : detail.videos) {
            TextView link = new TextView(this);
            link.setText(url);
            link.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            link.setTextColor(0xFF2F6BFF);
            link.setPadding(0, dp(8), 0, dp(8));
            link.setOnClickListener(view -> startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url))));
            videos.addView(link);
        }
    }

    private void numbered(LinearLayout container, List<String> items, boolean arabic) {
        int index = 1;
        for (String item : items) {
            TextView line = new TextView(this);
            line.setText(arabic ? item : index + ". " + item);
            line.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
            line.setLineSpacing(dp(4), 1f);
            line.setPadding(0, dp(6), 0, dp(6));
            if (arabic) {
                line.setGravity(Gravity.END);
                line.setTextDirection(View.TEXT_DIRECTION_RTL);
            }
            container.addView(line);
            index++;
        }
    }

    private int colourFor(TroubleCode.Severity severity) {
        switch (severity) {
            case STOP: return 0xFFC62828;
            case FIX_SOON: return 0xFFB26A00;
            case MONITOR: return 0xFF2F6BFF;
            default: return 0xFF5A6272;
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
