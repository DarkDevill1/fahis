package com.darkdevill.fahis.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

/**
 * One live value as a dial.
 *
 * The number is the point; the arc around it is there so a glance tells you
 * whether the value sits where it should. The arc runs from 150 degrees round to
 * 390, which leaves the bottom open for the label.
 */
public class Gauge extends View {

    private static final float START_ANGLE = 150f;
    private static final float SWEEP = 240f;

    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint valuePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint unitPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF box = new RectF();

    private String label = "";
    private String unit = "";
    private double value;
    private double minimum;
    private double maximum = 1;
    private int colour = 0xFF2F6BFF;
    private boolean wholeNumbers = true;

    public Gauge(Context context, AttributeSet attributes) {
        super(context, attributes);
        track.setStyle(Paint.Style.STROKE);
        track.setStrokeCap(Paint.Cap.ROUND);
        fill.setStyle(Paint.Style.STROKE);
        fill.setStrokeCap(Paint.Cap.ROUND);
        track.setColor(0x22000000);
        valuePaint.setColor(themeColour(android.R.attr.textColorPrimary, 0xFF12151C));
        valuePaint.setTextAlign(Paint.Align.CENTER);
        valuePaint.setFakeBoldText(true);
        unitPaint.setColor(0xFF5A6272);
        unitPaint.setTextAlign(Paint.Align.CENTER);
        labelPaint.setColor(0xFF5A6272);
        labelPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void configure(String label, String unit, double minimum, double maximum, int colour, boolean wholeNumbers) {
        this.label = label;
        this.unit = unit;
        this.minimum = minimum;
        this.maximum = maximum;
        this.colour = colour;
        this.wholeNumbers = wholeNumbers;
        fill.setColor(colour);
        invalidate();
    }

    public void setValue(double value) {
        this.value = value;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float width = getWidth();
        float height = getHeight();
        float stroke = dp(9f);
        track.setStrokeWidth(stroke);
        fill.setStrokeWidth(stroke);
        valuePaint.setTextSize(dp(18f));
        unitPaint.setTextSize(dp(11f));
        labelPaint.setTextSize(dp(10f));

        float size = Math.min(width, height - dp(22f)) - stroke * 2 - dp(6f);
        float left = (width - size) / 2f;
        float top = dp(6f) + stroke / 2f;
        box.set(left, top, left + size, top + size);

        canvas.drawArc(box, START_ANGLE, SWEEP, false, track);

        double span = maximum - minimum;
        double ratio = span <= 0 ? 0 : (value - minimum) / span;
        ratio = Math.max(0, Math.min(1, ratio));
        canvas.drawArc(box, START_ANGLE, (float) (SWEEP * ratio), false, fill);

        String text = wholeNumbers ? String.valueOf(Math.round(value)) : String.format(java.util.Locale.ROOT, "%.1f", value);
        float centreY = box.centerY() + dp(6f);
        canvas.drawText(text, width / 2f, centreY, valuePaint);
        canvas.drawText(unit, width / 2f, centreY + dp(14f), unitPaint);
        canvas.drawText(label, width / 2f, box.bottom + dp(13f), labelPaint);
    }

    /** Follow the theme, so the dials are readable in the dark as well as the light. */
    private int themeColour(int attribute, int fallback) {
        android.util.TypedValue value = new android.util.TypedValue();
        if (getContext().getTheme().resolveAttribute(attribute, value, true)) {
            if (value.resourceId != 0) {
                return getContext().getColor(value.resourceId);
            }
            if (value.data != 0) {
                return value.data;
            }
        }
        return fallback;
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }
}
