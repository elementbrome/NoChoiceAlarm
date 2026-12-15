package com.qralarm.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

/**
 * Custom volume slider with 5 clickable preset dots (0%, 25%, 50%, 75%, 100%)
 * on the track line and a slightly enlarged thumb for easier dragging.
 */
public class VolumeSliderView extends View {
    private final int startColor, endColor;
    public interface Listener {
        void onProgressChanged(int progress, boolean fromUser);
        void onStartTrackingTouch();
        void onStopTrackingTouch();
    }

    private static final int[] PRESETS = {0, 25, 50, 75, 100};

    private final Paint trackBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint trackActivePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotInactivePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotActivePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dotStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thumbShadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thumbFillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thumbBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelActivePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    private final float touchSlop;
    private int progress = 50;
    private Listener listener;
    private boolean dragging;
    private float downX;
    private int downPreset = -1;

    public VolumeSliderView(Context context) {
        super(context);
        startColor = Ui.accent(context);
        endColor = Ui.accentEnd(context);
        touchSlop = ViewConfiguration.get(context).getScaledTouchSlop();
        setClickable(true);
        setFocusable(true);

        trackBgPaint.setColor(Ui.stroke(context));
        trackBgPaint.setStrokeCap(Paint.Cap.ROUND);
        trackBgPaint.setStrokeWidth(Ui.dpF(context, 5f));

        trackActivePaint.setColor(startColor);
        trackActivePaint.setStrokeCap(Paint.Cap.ROUND);
        trackActivePaint.setStrokeWidth(Ui.dpF(context, 5f));

        dotInactivePaint.setColor(Ui.surface2(context));
        dotActivePaint.setColor(startColor);

        dotStrokePaint.setStyle(Paint.Style.STROKE);
        dotStrokePaint.setStrokeWidth(Ui.dpF(context, 1.8f));
        dotStrokePaint.setColor(Ui.muted(context));

        thumbShadowPaint.setColor(0x33000000);
        thumbFillPaint.setColor(startColor);
        thumbBorderPaint.setStyle(Paint.Style.STROKE);
        thumbBorderPaint.setStrokeWidth(Ui.dpF(context, 2.8f));
        thumbBorderPaint.setColor(Color.WHITE);

        labelPaint.setColor(Ui.muted(context));
        labelPaint.setTextAlign(Paint.Align.CENTER);
        labelPaint.setTextSize(11f * getResources().getDisplayMetrics().scaledDensity);
        labelPaint.setTypeface(Typeface.create("sans", Typeface.NORMAL));

        labelActivePaint.setColor(startColor);
        labelActivePaint.setTextAlign(Paint.Align.CENTER);
        labelActivePaint.setTextSize(11f * getResources().getDisplayMetrics().scaledDensity);
        labelActivePaint.setTypeface(Typeface.create("sans", Typeface.BOLD));
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public int getProgress() {
        return progress;
    }

    public void setProgress(int value) {
        int clamped = Math.max(0, Math.min(100, value));
        if (clamped == progress) return;
        progress = clamped;
        invalidate();
        if (listener != null) listener.onProgressChanged(progress, false);
    }

    @Override protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = resolveSize(Ui.dp(getContext(), 280), widthMeasureSpec);
        int height = resolveSize(Ui.dp(getContext(), 58), heightMeasureSpec);
        setMeasuredDimension(width, height);
    }

    @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        float pad = trackPadding();
        float right = Math.max(pad + 1f, w - pad);
        trackActivePaint.setShader(new LinearGradient(
                pad, 0f, right, 0f,
                startColor, endColor,
                Shader.TileMode.CLAMP
        ));
    }

    private float trackPadding() {
        return Ui.dpF(getContext(), 18f);
    }

    private float trackY() {
        return Ui.dpF(getContext(), 20f);
    }

    private float xForPercent(int p) {
        float pad = trackPadding();
        float span = Math.max(1f, getWidth() - 2f * pad);
        return pad + (p / 100f) * span;
    }

    private int percentForX(float x) {
        float pad = trackPadding();
        float span = Math.max(1f, getWidth() - 2f * pad);
        float frac = (x - pad) / span;
        return Math.max(0, Math.min(100, Math.round(frac * 100f)));
    }

    private int nearestPresetHit(float x) {
        float hitRadius = Ui.dpF(getContext(), 18f);
        int best = -1;
        float bestDist = hitRadius;
        for (int p : PRESETS) {
            float d = Math.abs(x - xForPercent(p));
            if (d <= bestDist) {
                bestDist = d;
                best = p;
            }
        }
        return best;
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float pad = trackPadding();
        float right = Math.max(pad, getWidth() - pad);
        float cy = trackY();
        float thumbX = xForPercent(progress);

        canvas.drawLine(pad, cy, right, cy, trackBgPaint);
        if (thumbX > pad) {
            canvas.drawLine(pad, cy, thumbX, cy, trackActivePaint);
        }

        float dotRadius = Ui.dpF(getContext(), 5.8f);
        float labelY = cy + Ui.dpF(getContext(), 27f);
        for (int p : PRESETS) {
            float dx = xForPercent(p);
            boolean reached = progress >= p;
            if (reached) {
                dotActivePaint.setColor(p <= 50 ? startColor : endColor);
                canvas.drawCircle(dx, cy, dotRadius, dotActivePaint);
                dotStrokePaint.setColor(Color.WHITE);
                canvas.drawCircle(dx, cy, dotRadius, dotStrokePaint);
            } else {
                canvas.drawCircle(dx, cy, dotRadius, dotInactivePaint);
                dotStrokePaint.setColor(Ui.muted(getContext()));
                canvas.drawCircle(dx, cy, dotRadius, dotStrokePaint);
            }
            Paint lp = progress == p ? labelActivePaint : labelPaint;
            canvas.drawText(p + "%", dx, labelY, lp);
        }

        float thumbRadius = Ui.dpF(getContext(), 13.5f);
        canvas.drawCircle(thumbX, cy + Ui.dpF(getContext(), 1.5f), thumbRadius + Ui.dpF(getContext(), 1f), thumbShadowPaint);
        thumbFillPaint.setColor(progress >= 75 ? endColor : startColor);
        canvas.drawCircle(thumbX, cy, thumbRadius, thumbFillPaint);
        canvas.drawCircle(thumbX, cy, thumbRadius, thumbBorderPaint);
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        float x = event.getX();
        switch (action) {
            case MotionEvent.ACTION_DOWN:
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                downX = x;
                dragging = false;
                downPreset = nearestPresetHit(x);
                if (listener != null) listener.onStartTrackingTouch();
                if (downPreset >= 0) {
                    updateFromUser(downPreset);
                } else {
                    updateFromUser(percentForX(x));
                }
                return true;

            case MotionEvent.ACTION_MOVE:
                if (!dragging && Math.abs(x - downX) > touchSlop) {
                    dragging = true;
                }
                if (dragging) {
                    updateFromUser(percentForX(x));
                }
                return true;

            case MotionEvent.ACTION_UP:
                if (!dragging && downPreset >= 0) {
                    updateFromUser(downPreset);
                }
                dragging = false;
                downPreset = -1;
                if (listener != null) listener.onStopTrackingTouch();
                performClick();
                return true;

            case MotionEvent.ACTION_CANCEL:
                dragging = false;
                downPreset = -1;
                if (listener != null) listener.onStopTrackingTouch();
                return true;

            default:
                return super.onTouchEvent(event);
        }
    }

    @Override public boolean performClick() {
        return super.performClick();
    }

    private void updateFromUser(int value) {
        int clamped = Math.max(0, Math.min(100, value));
        if (clamped != progress) {
            progress = clamped;
            invalidate();
        }
        if (listener != null) listener.onProgressChanged(progress, true);
    }
}
