package com.example.iksnavigationapp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;

public class CompassDialView extends View {
    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint tickPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint needlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path needlePath = new Path();
    private float heading;
    private boolean hasHeading;

    public CompassDialView(Context context) {
        super(context);
        init();
    }

    public CompassDialView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public CompassDialView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setStrokeWidth(dp(1.5f));
        ringPaint.setColor(getResources().getColor(R.color.accent_gold, getContext().getTheme()));

        tickPaint.setStyle(Paint.Style.STROKE);
        tickPaint.setStrokeWidth(dp(1f));
        tickPaint.setColor(getResources().getColor(R.color.text_secondary, getContext().getTheme()));

        labelPaint.setTextAlign(Paint.Align.CENTER);
        labelPaint.setTextSize(dp(12));
        labelPaint.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD));
        labelPaint.setColor(getResources().getColor(R.color.text_primary, getContext().getTheme()));

        needlePaint.setStyle(Paint.Style.FILL);
        needlePaint.setColor(getResources().getColor(R.color.accent_gold, getContext().getTheme()));
        setContentDescription(getContext().getString(R.string.compass_title));
    }

    public void setHeading(float heading, boolean available) {
        this.heading = heading;
        this.hasHeading = available;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float radius = Math.min(cx, cy) - dp(14);

        canvas.save();
        if (hasHeading) canvas.rotate(-heading, cx, cy);
        canvas.drawCircle(cx, cy, radius, ringPaint);

        for (int degree = 0; degree < 360; degree += 5) {
            float angle = (float) Math.toRadians(degree - 90);
            float outer = radius - dp(7);
            float inner = radius - (degree % 30 == 0 ? dp(20) : dp(12));
            canvas.drawLine(
                    cx + (float) Math.cos(angle) * inner,
                    cy + (float) Math.sin(angle) * inner,
                    cx + (float) Math.cos(angle) * outer,
                    cy + (float) Math.sin(angle) * outer,
                    tickPaint);
        }

        float labelRadius = radius - dp(31);
        drawCardinal(canvas, "N", cx, cy - labelRadius, true);
        drawCardinal(canvas, "E", cx + labelRadius, cy, false);
        drawCardinal(canvas, "S", cx, cy + labelRadius, false);
        drawCardinal(canvas, "W", cx - labelRadius, cy, false);

        needlePath.reset();
        needlePath.moveTo(cx, cy - radius * 0.56f);
        needlePath.lineTo(cx - dp(8), cy + dp(5));
        needlePath.lineTo(cx, cy);
        needlePath.lineTo(cx + dp(8), cy + dp(5));
        needlePath.close();
        canvas.drawPath(needlePath, needlePaint);

        needlePaint.setColor(getResources().getColor(R.color.text_secondary, getContext().getTheme()));
        canvas.drawCircle(cx, cy, dp(4), needlePaint);
        needlePaint.setColor(getResources().getColor(R.color.accent_gold, getContext().getTheme()));
        canvas.restore();
    }

    private void drawCardinal(Canvas canvas, String label, float x, float y, boolean north) {
        labelPaint.setColor(getResources().getColor(
                north ? R.color.accent_gold_bright : R.color.text_primary, getContext().getTheme()));
        canvas.drawText(label, x, y + labelPaint.getTextSize() / 3f, labelPaint);
    }

    private float dp(float value) {
        return value * getResources().getDisplayMetrics().density;
    }
}
