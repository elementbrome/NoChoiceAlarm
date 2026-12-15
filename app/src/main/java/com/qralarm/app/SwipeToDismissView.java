package com.qralarm.app;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.DecelerateInterpolator;

/**
 * Horizontal swipe-to-dismiss control for standard alarms without wake-up challenges.
 */
public class SwipeToDismissView extends View {
    private final int startColor, endColor;
    public interface Listener {
        void onDismissed();
    }

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint progressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint thumbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint arrowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF trackRect = new RectF();
    private final RectF progressRect = new RectF();
    private final Path arrowPath = new Path();

    private final String labelText;
    private Listener listener;
    private float thumbOffsetPx;
    private float downX;
    private boolean dragging;
    private boolean completed;
    private ValueAnimator resetAnimator;

    public SwipeToDismissView(Context context) {
        this(context,R.string.swipe_to_stop);
    }

    SwipeToDismissView(Context context,int label) {
        super(context);
        startColor = Ui.accent(context);
        endColor = Ui.accentEnd(context);
        labelText = context.getString(label);

        trackPaint.setColor(Ui.surface2(context));
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(Ui.dpF(context, 1.5f));
        borderPaint.setColor(Ui.stroke(context));

        progressPaint.setColor(0x3300B09B);
        thumbPaint.setColor(startColor);

        arrowPaint.setColor(Color.WHITE);
        arrowPaint.setStyle(Paint.Style.STROKE);
        arrowPaint.setStrokeWidth(Ui.dpF(context, 2.6f));
        arrowPaint.setStrokeCap(Paint.Cap.ROUND);
        arrowPaint.setStrokeJoin(Paint.Join.ROUND);

        labelPaint.setColor(Ui.muted(context));
        labelPaint.setTextAlign(Paint.Align.CENTER);
        labelPaint.setTextSize(15f * getResources().getDisplayMetrics().scaledDensity);
        labelPaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    @Override protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = resolveSize(Ui.dp(getContext(), 300), widthMeasureSpec);
        int height = resolveSize(Ui.dp(getContext(), 64), heightMeasureSpec);
        setMeasuredDimension(width, height);
    }

    @Override protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        thumbPaint.setShader(new LinearGradient(
                0f, 0f, h, 0f, startColor, endColor, Shader.TileMode.CLAMP));
    }

    private float maxTravel() {
        float h = getHeight();
        float margin = Ui.dpF(getContext(), 4f);
        float thumbDiameter = Math.max(1f, h - 2f * margin);
        return Math.max(1f, getWidth() - 2f * margin - thumbDiameter);
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0) return;

        float radius = h / 2f;
        trackRect.set(0f, 0f, w, h);
        canvas.drawRoundRect(trackRect, radius, radius, trackPaint);
        canvas.drawRoundRect(trackRect, radius, radius, borderPaint);

        float margin = Ui.dpF(getContext(), 4f);
        float thumbSize = h - 2f * margin;
        float thumbRadius = thumbSize / 2f;
        float maxT = maxTravel();
        float fraction = Math.max(0f, Math.min(1f, thumbOffsetPx / maxT));

        if (thumbOffsetPx > 0f) {
            progressRect.set(0f, 0f, margin + thumbSize + thumbOffsetPx + margin, h);
            canvas.drawRoundRect(progressRect, radius, radius, progressPaint);
        }

        int baseAlpha = (int) (255 * Math.max(0.15f, 1f - fraction * 1.15f));
        labelPaint.setAlpha(baseAlpha);
        float textY = h / 2f - (labelPaint.ascent() + labelPaint.descent()) / 2f;
        canvas.drawText(labelText, w / 2f + thumbRadius * 0.35f, textY, labelPaint);

        float cx = margin + thumbRadius + thumbOffsetPx;
        float cy = h / 2f;
        thumbPaint.setShader(new LinearGradient(
                cx - thumbRadius, 0f, cx + thumbRadius, 0f,
                startColor, endColor, Shader.TileMode.CLAMP));
        canvas.drawCircle(cx, cy, thumbRadius, thumbPaint);

        float s = Ui.dpF(getContext(), 7f);
        arrowPath.reset();
        arrowPath.moveTo(cx - s * 0.55f, cy - s * 0.7f);
        arrowPath.lineTo(cx + s * 0.25f, cy);
        arrowPath.lineTo(cx - s * 0.55f, cy + s * 0.7f);
        arrowPath.moveTo(cx + s * 0.05f, cy - s * 0.7f);
        arrowPath.lineTo(cx + s * 0.85f, cy);
        arrowPath.lineTo(cx + s * 0.05f, cy + s * 0.7f);
        canvas.drawPath(arrowPath, arrowPaint);
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        if (completed) return true;
        float h = getHeight();
        float margin = Ui.dpF(getContext(), 4f);
        float thumbSize = h - 2f * margin;
        float maxT = maxTravel();

        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                if (resetAnimator != null) resetAnimator.cancel();
                if (event.getX() <= margin + thumbSize + thumbOffsetPx + Ui.dpF(getContext(), 20f)) {
                    if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                    dragging = true;
                    downX = event.getX() - thumbOffsetPx;
                    return true;
                }
                return false;

            case MotionEvent.ACTION_MOVE:
                if (!dragging) return false;
                thumbOffsetPx = Math.max(0f, Math.min(maxT, event.getX() - downX));
                invalidate();
                if (thumbOffsetPx >= maxT * 0.86f) {
                    completed = true;
                    dragging = false;
                    thumbOffsetPx = maxT;
                    invalidate();
                    if (listener != null) listener.onDismissed();
                }
                return true;

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (!dragging) return false;
                dragging = false;
                if (thumbOffsetPx >= maxT * 0.86f) {
                    completed = true;
                    thumbOffsetPx = maxT;
                    invalidate();
                    if (listener != null) listener.onDismissed();
                } else {
                    animateBack();
                }
                return true;

            default:
                return super.onTouchEvent(event);
        }
    }

    private void animateBack() {
        if (resetAnimator != null) resetAnimator.cancel();
        resetAnimator = ValueAnimator.ofFloat(thumbOffsetPx, 0f);
        resetAnimator.setDuration(220);
        resetAnimator.setInterpolator(new DecelerateInterpolator());
        resetAnimator.addUpdateListener(anim -> {
            thumbOffsetPx = (float) anim.getAnimatedValue();
            invalidate();
        });
        resetAnimator.start();
    }
}
