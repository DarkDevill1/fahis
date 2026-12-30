package com.darkdevill.fahis.ui;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.darkdevill.fahis.R;
import com.darkdevill.fahis.obd.Dtc;
import com.darkdevill.fahis.obd.TroubleCode;
import com.darkdevill.fahis.store.HistoryStore;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Every car this phone has read, newest first, with the codes from the last read. */
public class HistoryActivity extends Activity {

    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(LocaleHelper.wrap(base));
    }

    @Override
    protected void onCreate(Bundle state) {
        setTheme(LocaleHelper.themeResource(this));
        super.onCreate(state);
        setContentView(R.layout.activity_history);

        LinearLayout container = findViewById(R.id.history_container);
        TextView empty = findViewById(R.id.history_empty);
        HistoryStore store = new HistoryStore(this);
        List<HistoryStore.Vehicle> vehicles = store.vehicles();

        if (vehicles.isEmpty()) {
            empty.setVisibility(View.VISIBLE);
            return;
        }

        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT);
        boolean arabic = LocaleHelper.language(this).equals("ar");
        for (HistoryStore.Vehicle vehicle : vehicles) {
            container.addView(vehicleHeader(vehicle, format, arabic));
            for (String code : vehicle.lastCodes) {
                container.addView(codeRow(Dtc.describe(code), arabic));
            }
        }
    }

    private View vehicleHeader(HistoryStore.Vehicle vehicle, SimpleDateFormat format, boolean arabic) {
        LinearLayout block = new LinearLayout(this);
        block.setOrientation(LinearLayout.VERTICAL);
        block.setPadding(0, dp(18), 0, dp(6));

        TextView vin = new TextView(this);
        vin.setText(vehicle.vin);
        vin.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        vin.setTypeface(vin.getTypeface(), Typeface.BOLD);
        block.addView(vin);

        TextView meta = new TextView(this);
        String reads = getResources().getQuantityString(R.plurals.history_reads, vehicle.reads, vehicle.reads);
        meta.setText(format.format(new Date(vehicle.lastSeen)) + "   " + reads);
        meta.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        meta.setTextColor(0xFF5A6272);
        block.addView(meta);
        return block;
    }

    private View codeRow(TroubleCode code, boolean arabic) {
        TextView row = new TextView(this);
        row.setText(code.code + "   " + (arabic ? code.meaningAr : code.meaningEn));
        row.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        row.setPadding(0, dp(8), 0, dp(8));
        if (arabic) {
            row.setGravity(Gravity.END);
            row.setTextDirection(View.TEXT_DIRECTION_RTL);
        }
        row.setOnClickListener(view -> {
            Intent intent = new Intent(this, CodeActivity.class);
            intent.putExtra(CodeActivity.EXTRA_CODE, code.code);
            startActivity(intent);
        });
        row.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT));
        return row;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
