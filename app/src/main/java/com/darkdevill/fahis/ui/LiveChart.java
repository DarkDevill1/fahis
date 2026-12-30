package com.darkdevill.fahis.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

/**
 * A small line chart for one live value.
 *
 * It draws the last few hundred samples with its own scale, a baseline and the
 * current value, because a number on a screen tells you nothing about whether it
 * is climbing.
 */
public class LiveChart extends View {

    private static final int MAX_SAMPLES = 300;

    private final float[] samples = new float[MAX_SAMPLES];
    private int count;
    private int writeAt;
    private String label = "";
    private String unit = "";
    private int colour = 0xFF2F6BFF;
    private float minimum = Float.MAX_VALUE;
    private float maximum = -Float.MAX_VALUE;

    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint grid = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();

    public LiveChart(Context context, AttributeSet attributes) {
        super(context, attributes);
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeWidth(dp(2.5f));
        line.setStrokeCap(Paint.Cap.ROUND);
        grid.setStyle(Paint.Style.STROKE);
        grid.setStrokeWidth(dp(1f));
        grid.setColor(0x22000000);
        text.setColor(0xFF5A6272);
        text.setTextSize(dp(11f));
    }

    public void configure(String label, String unit, int colour) {
        this.label = label;
        this.unit = unit;
        this.colour = colour;
        line.setColor(colour);
        invalidate();
    }

    public void push(float value) {
        samples[writeAt] = value;
        writeAt = (writeAt + 1) % MAX_SAMPLES;
        if (count < MAX_SAMPLES) {
            count += 1;
        }
        invalidate();
    }

    public void reset() {
        count = 0;
        writeAt = 0;
        minimum = Float.MAX_VALUE;
        maximum = -Float.MAX_VALUE;
        invalidate();
    }

    public float[] snapshot() {
        float[] ordered = new float[count];
        for (int index = 0; index < count; index++) {
            int position = (writeAt - count + index + MAX_SAMPLES) % MAX_SAMPLES;
            ordered[index] = samples[position];
        }
        return ordered;
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float width = getWidth();
        float height = getHeight();
        float padding = dp(6f);
        float top = padding + dp(20f);
        float bottom = height - padding - dp(4f);

        canvas.drawLine(padding, bottom, width - padding, bottom, grid);
        canvas.drawLine(padding, top, width - padding, top, grid);

        float[] ordered = snapshot();
        if (ordered.length == 0) {
            canvas.drawText(label, padding, padding + dp(10f), text);
            return;
        }

        float low = Float.MAX_VALUE;
        float high = -Float.MAX_VALUE;
        for (float value : ordered) {
            low = Math.min(low, value);
            high = Math.max(high, value);
        }
        // Keep a floor on the range so a steady idle does not look like a seizure.
        float span = Math.max(high - low, Math.max(Math.abs(high) * 0.1f, 1f));
        float floor = low - span * 0.1f;
        float ceiling = low + span * 1.1f;

        canvas.drawText(label + "  " + Math.round(ordered[ordered.length - 1]) + " " + unit,
                padding, padding + dp(11f), text);
        // The scale is shown once, small, on the right: the shape is what matters,
        // the exact ceiling is there for anyone who wants it.
        String range = Math.round(low) + " to " + Math.round(high);
        canvas.drawText(range, width - padding - text.measureText(range), padding + dp(11f), text);

        path.reset();
        for (int index = 0; index < ordered.length; index++) {
            float x = padding + (width - padding * 2f) * (ordered.length == 1 ? 1f : index / (float) (ordered.length - 1));
            float ratio = (ordered[index] - floor) / (ceiling - floor);
            float y = bottom - ratio * (bottom - top);
            if (index == 0) {
                path.moveTo(x, y);
            } else {
                path.lineTo(x, y);
            }
        }
        canvas.drawPath(path, line);
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }
}
