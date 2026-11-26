package com.jhon1.calfree.ui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;

/**
 * Anillo de progreso simple (0 a 1) que se dibuja sobre la miniatura
 * mientras la app analiza la foto.
 */
public class ProgressRingView extends View {

    private final Paint track = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arc = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float progress;
    private final float stroke;

    public ProgressRingView(Context context) {
        this(context, null);
    }

    public ProgressRingView(Context context, AttributeSet attrs) {
        super(context, attrs);
        stroke = 3.5f * getResources().getDisplayMetrics().density;
        track.setStyle(Paint.Style.STROKE);
        track.setStrokeWidth(stroke);
        track.setColor(0x4DFFFFFF);
        arc.setStyle(Paint.Style.STROKE);
        arc.setStrokeWidth(stroke);
        arc.setStrokeCap(Paint.Cap.ROUND);
        arc.setColor(0xFFFFFFFF);
    }

    /** Progreso de 0 a 1. */
    public void setProgress(float value) {
        progress = Math.max(0f, Math.min(1f, value));
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float radius = Math.min(getWidth(), getHeight()) / 2f - stroke;
        canvas.drawCircle(cx, cy, radius, track);
        if (progress > 0f) {
            canvas.drawArc(cx - radius, cy - radius, cx + radius, cy + radius,
                    -90f, 360f * progress, false, arc);
        }
    }
}
