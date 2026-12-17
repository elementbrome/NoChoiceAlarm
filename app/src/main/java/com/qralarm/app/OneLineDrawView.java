package com.qralarm.app;

import com.qralarm.app.DrawShapes.Shape;
import static com.qralarm.app.DrawShapes.SHAPES;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

import java.security.SecureRandom;

/**
 * Interactive "One Line Draw" puzzle canvas with 32 verified Eulerian shapes.
 * The user must trace every edge in a single continuous stroke without lifting their finger.
 * Lifting the finger prematurely immediately loads a new random shape.
 */
public class OneLineDrawView extends View {
    private final int startColor, endColor;
    public interface Listener {
        void onShapeCompleted();
        void onProgress(int done, int total);
        void onFingerLiftedReset();
    }

    private static final SecureRandom RNG = new SecureRandom();

    private final Paint cardPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint cardBorderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint edgeBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint edgeDonePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint activeLinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint nodePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint nodeStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint activeHaloPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint activeNodePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF cardRect = new RectF();

    private int shapeIndex = -1;
    private Shape shape;
    private boolean[] tracedEdges;
    private int tracedCount;
    private int currentNode = -1;
    private boolean strokeActive;
    private boolean shapeCompleted;
    private float fingerX;
    private float fingerY;
    private int flashColor;
    private long flashUntilMs;
    private Listener listener;

    public OneLineDrawView(Context context) {
        super(context);
        startColor = Ui.accent(context);
        endColor = Ui.accentEnd(context);

        cardPaint.setColor(Ui.surface(context));
        cardBorderPaint.setStyle(Paint.Style.STROKE);
        cardBorderPaint.setStrokeWidth(Ui.dpF(context, 1.5f));
        cardBorderPaint.setColor(Ui.stroke(context));

        edgeBgPaint.setColor(Ui.muted(context));
        edgeBgPaint.setAlpha(145);
        edgeBgPaint.setStrokeWidth(Ui.dpF(context, 7f));
        edgeBgPaint.setStrokeCap(Paint.Cap.ROUND);

        edgeDonePaint.setColor(startColor);
        edgeDonePaint.setStrokeWidth(Ui.dpF(context, 9f));
        edgeDonePaint.setStrokeCap(Paint.Cap.ROUND);

        activeLinePaint.setColor(endColor);
        activeLinePaint.setStrokeWidth(Ui.dpF(context, 6f));
        activeLinePaint.setStrokeCap(Paint.Cap.ROUND);

        nodePaint.setColor(Ui.surface2(context));
        nodeStrokePaint.setStyle(Paint.Style.STROKE);
        nodeStrokePaint.setStrokeWidth(Ui.dpF(context, 2.5f));
        nodeStrokePaint.setColor(Ui.muted(context));

        activeHaloPaint.setColor((Ui.accent(getContext()) & 0x00ffffff) | 0x44000000);
        activeNodePaint.setColor(endColor);

        loadRandomShape();
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public void loadRandomShape() {
        int next = RNG.nextInt(SHAPES.length);
        if (SHAPES.length > 1 && next == shapeIndex) {
            next = (next + 1 + RNG.nextInt(SHAPES.length - 1)) % SHAPES.length;
        }
        setShapeIndex(next);
    }

    public int getShapeIndex() {
        return shapeIndex;
    }

    public void setShapeIndex(int index) {
        if (index < 0 || index >= SHAPES.length) {
            loadRandomShape();
            return;
        }
        shapeIndex = index;
        shape = SHAPES[shapeIndex];
        tracedEdges = new boolean[shape.edgeCount()];
        tracedCount = 0;
        currentNode = -1;
        strokeActive = false;
        shapeCompleted = false;
        invalidate();
    }

    private void triggerFlash(int color) {
        flashColor = color;
        flashUntilMs = System.currentTimeMillis() + 260L;
        invalidate();
        postDelayed(this::invalidate, 280L);
    }

    @Override protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int w = resolveSize(Ui.dp(getContext(), 310), widthMeasureSpec);
        int h = resolveSize(Ui.dp(getContext(), 310), heightMeasureSpec);
        int size = Math.min(w, h);
        setMeasuredDimension(w, Math.max(Ui.dp(getContext(), 220), size));
    }

    private float canvasLeft() {
        float size = Math.min(getWidth(), getHeight());
        return (getWidth() - size) / 2f;
    }

    private float canvasTop() {
        float size = Math.min(getWidth(), getHeight());
        return (getHeight() - size) / 2f;
    }

    private float canvasSize() {
        return Math.min(getWidth(), getHeight());
    }

    private float nodeX(int idx) {
        float pad = Ui.dpF(getContext(), 12f);
        float s = Math.max(1f, canvasSize() - 2f * pad);
        return canvasLeft() + pad + shape.xy[idx * 2] * s;
    }

    private float nodeY(int idx) {
        float pad = Ui.dpF(getContext(), 12f);
        float s = Math.max(1f, canvasSize() - 2f * pad);
        return canvasTop() + pad + shape.xy[idx * 2 + 1] * s;
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float w = getWidth();
        float h = getHeight();
        if (w <= 0 || h <= 0 || shape == null) return;

        float corner = Ui.dpF(getContext(), 20f);
        cardRect.set(1f, 1f, w - 1f, h - 1f);
        canvas.drawRoundRect(cardRect, corner, corner, cardPaint);

        boolean flashing = System.currentTimeMillis() < flashUntilMs;
        cardBorderPaint.setColor(flashing ? flashColor : Ui.stroke(getContext()));
        cardBorderPaint.setStrokeWidth(Ui.dpF(getContext(), flashing ? 3f : 1.5f));
        canvas.drawRoundRect(cardRect, corner, corner, cardBorderPaint);

        int eCount = shape.edgeCount();
        for (int e = 0; e < eCount; e++) {
            int u = shape.edges[e * 2];
            int v = shape.edges[e * 2 + 1];
            canvas.drawLine(nodeX(u), nodeY(u), nodeX(v), nodeY(v),
                    tracedEdges[e] ? edgeDonePaint : edgeBgPaint);
        }

        if (strokeActive && currentNode >= 0 && !shapeCompleted) {
            canvas.drawLine(nodeX(currentNode), nodeY(currentNode), fingerX, fingerY, activeLinePaint);
        }

        int nCount = shape.nodeCount();
        float nodeR = Ui.dpF(getContext(), 10.5f);
        float activeR = Ui.dpF(getContext(), 13.5f);
        for (int i = 0; i < nCount; i++) {
            float nx = nodeX(i);
            float ny = nodeY(i);
            if (i == currentNode) {
                canvas.drawCircle(nx, ny, activeR + Ui.dpF(getContext(), 6f), activeHaloPaint);
                canvas.drawCircle(nx, ny, activeR, activeNodePaint);
                nodeStrokePaint.setColor(Color.WHITE);
                canvas.drawCircle(nx, ny, activeR, nodeStrokePaint);
            } else {
                boolean touched = strokeActive ? hasAnyTracedEdge(i) : shapeCompleted || shape.starts[i];
                nodePaint.setColor(touched ? startColor : Ui.surface2(getContext()));
                canvas.drawCircle(nx, ny, nodeR, nodePaint);
                nodeStrokePaint.setColor(touched ? Color.WHITE : Ui.muted(getContext()));
                canvas.drawCircle(nx, ny, nodeR, nodeStrokePaint);
            }
        }
    }

    private boolean hasAnyTracedEdge(int node) {
        int eCount = shape.edgeCount();
        for (int e = 0; e < eCount; e++) {
            if (!tracedEdges[e]) continue;
            if (shape.edges[e * 2] == node || shape.edges[e * 2 + 1] == node) return true;
        }
        return false;
    }

    private int findNodeAt(float x, float y, float radiusPx) {
        int best = -1;
        float bestDist = radiusPx;
        int nCount = shape.nodeCount();
        for (int i = 0; i < nCount; i++) {
            float d = (float) Math.hypot(x - nodeX(i), y - nodeY(i));
            if (d <= bestDist) {
                bestDist = d;
                best = i;
            }
        }
        return best;
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        if (shape == null) return false;
        int action = event.getActionMasked();
        if (shapeCompleted) return true;
        switch (action) {
            case MotionEvent.ACTION_DOWN:
                fingerX = event.getX();
                fingerY = event.getY();
                int hit = findNodeAt(fingerX, fingerY, Ui.dpF(getContext(), 30f));
                if (hit < 0 || !shape.starts[hit]) {
                    if (hit >= 0) triggerFlash(Ui.DANGER);
                    return false; // Allow scrolling from the empty part of the card.
                }
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                currentNode = hit;
                strokeActive = true;
                flashUntilMs = 0;
                if (listener != null) listener.onProgress(0, shape.edgeCount());
                invalidate();
                return true;
            case MotionEvent.ACTION_MOVE:
            case MotionEvent.ACTION_UP:
                if (!strokeActive) return true;
                for (int i = 0; i < event.getHistorySize() && strokeActive; i++) {
                    advanceThroughEdges(event.getHistoricalX(i), event.getHistoricalY(i));
                }
                fingerX = event.getX();
                fingerY = event.getY();
                if (strokeActive) advanceThroughEdges(fingerX, fingerY);
                if (action == MotionEvent.ACTION_UP && strokeActive) resetStroke();
                invalidate();
                return true;
            case MotionEvent.ACTION_POINTER_DOWN:
            case MotionEvent.ACTION_CANCEL:
                if (strokeActive) resetStroke();
                return true;
            default:
                return true;
        }
    }

    private void resetStroke() {
        if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(false);
        triggerFlash(Ui.DANGER);
        loadRandomShape();
        if (listener != null) listener.onFingerLiftedReset();
    }

    private void advanceThroughEdges(float x, float y) {
        int next = findNodeAt(x, y, Ui.dpF(getContext(), 24f));
        if (next < 0 || next == currentNode) return;
        int eCount = shape.edgeCount();
        for (int e = 0; e < eCount; e++) {
            if (tracedEdges[e]) continue;
            int u = shape.edges[e * 2];
            int v = shape.edges[e * 2 + 1];
            int other = -1;
            if (u == currentNode) other = v;
            else if (v == currentNode) other = u;
            if (other == next) {
                tracedEdges[e] = true;
                tracedCount++;
                if (listener != null) listener.onProgress(tracedCount, eCount);
                currentNode = other;
                if (tracedCount >= eCount) {
                    shapeCompleted = true;
                    strokeActive = false;
                    currentNode = -1;
                    triggerFlash(Ui.SUCCESS);
                    if (listener != null) listener.onShapeCompleted();
                }
                return;
            }
        }
    }
}
