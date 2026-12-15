package com.qralarm.app;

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
    public interface Listener {
        void onShapeCompleted();
        void onFingerLiftedReset();
    }

    private static final class Shape {
        final float[] xy; // interleaved x0, y0, x1, y1, ... in [0..1]
        final int[] edges; // interleaved u0, v0, u1, v1, ...

        Shape(float[] xy, int[] edges) {
            this.xy = xy;
            this.edges = edges;
        }

        int nodeCount() { return xy.length / 2; }
        int edgeCount() { return edges.length / 2; }
    }

    private static float[] poly(int n, float r) {
        float[] xy = new float[n * 2];
        double rot = -Math.PI / 2.0;
        for (int i = 0; i < n; i++) {
            double a = rot + 2.0 * Math.PI * i / n;
            xy[i * 2] = (float) (0.5 + r * Math.cos(a));
            xy[i * 2 + 1] = (float) (0.5 + r * Math.sin(a));
        }
        return xy;
    }

    private static float[] polyWithPoint(int n, float r, float px, float py) {
        float[] base = poly(n, r);
        float[] out = new float[base.length + 2];
        System.arraycopy(base, 0, out, 0, base.length);
        out[base.length] = px;
        out[base.length + 1] = py;
        return out;
    }

    private static final Shape[] SHAPES = {
            // 1. House
            new Shape(
                    new float[]{0.50f, 0.14f, 0.22f, 0.42f, 0.78f, 0.42f, 0.22f, 0.84f, 0.78f, 0.84f, 0.50f, 0.63f},
                    new int[]{0, 1, 0, 2, 1, 2, 1, 3, 2, 4, 3, 4, 1, 5, 5, 4, 2, 5, 5, 3}),
            // 2. Pentagram Star
            new Shape(
                    poly(5, 0.37f),
                    new int[]{0, 2, 2, 4, 4, 1, 1, 3, 3, 0}),
            // 3. Hourglass
            new Shape(
                    new float[]{0.22f, 0.18f, 0.78f, 0.18f, 0.50f, 0.50f, 0.22f, 0.82f, 0.78f, 0.82f},
                    new int[]{0, 1, 1, 2, 2, 0, 2, 3, 3, 4, 4, 2}),
            // 4. Double Diamond
            new Shape(
                    new float[]{0.50f, 0.12f, 0.25f, 0.31f, 0.75f, 0.31f, 0.50f, 0.50f, 0.25f, 0.69f, 0.75f, 0.69f, 0.50f, 0.88f},
                    new int[]{0, 1, 1, 3, 3, 2, 2, 0, 3, 4, 4, 6, 6, 5, 5, 3}),
            // 5. Triforce
            new Shape(
                    new float[]{0.50f, 0.14f, 0.31f, 0.48f, 0.69f, 0.48f, 0.14f, 0.82f, 0.50f, 0.82f, 0.86f, 0.82f},
                    new int[]{0, 1, 1, 3, 3, 4, 4, 5, 5, 2, 2, 0, 1, 2, 2, 4, 4, 1}),
            // 6. Hex Gem
            new Shape(
                    poly(6, 0.36f),
                    new int[]{0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 0, 0, 2, 2, 4, 4, 0}),
            // 7. Envelope
            new Shape(
                    new float[]{0.18f, 0.34f, 0.50f, 0.14f, 0.82f, 0.34f, 0.50f, 0.56f, 0.18f, 0.82f, 0.82f, 0.82f},
                    new int[]{0, 1, 1, 2, 0, 2, 0, 3, 3, 2, 0, 4, 4, 5, 5, 2}),
            // 8. Fish
            new Shape(
                    new float[]{0.16f, 0.50f, 0.42f, 0.24f, 0.42f, 0.76f, 0.66f, 0.50f, 0.86f, 0.28f, 0.86f, 0.72f},
                    new int[]{0, 1, 1, 3, 3, 2, 2, 0, 3, 4, 4, 5, 5, 3}),
            // 9. Crown
            new Shape(
                    new float[]{0.16f, 0.30f, 0.35f, 0.56f, 0.50f, 0.24f, 0.65f, 0.56f, 0.84f, 0.30f, 0.80f, 0.78f, 0.20f, 0.78f},
                    new int[]{0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 6, 6, 0}),
            // 10. Butterfly
            new Shape(
                    new float[]{0.18f, 0.22f, 0.18f, 0.78f, 0.50f, 0.50f, 0.82f, 0.22f, 0.82f, 0.78f, 0.38f, 0.24f, 0.62f, 0.24f},
                    new int[]{0, 1, 1, 2, 2, 0, 2, 3, 3, 4, 4, 2, 5, 2, 2, 6}),
            // 11. Kite
            new Shape(
                    new float[]{0.50f, 0.12f, 0.24f, 0.36f, 0.76f, 0.36f, 0.50f, 0.64f, 0.38f, 0.80f, 0.62f, 0.88f},
                    new int[]{0, 1, 1, 3, 3, 2, 2, 0, 0, 3, 3, 4, 4, 5}),
            // 12. Bowtie Frame
            new Shape(
                    new float[]{0.20f, 0.26f, 0.80f, 0.26f, 0.50f, 0.52f, 0.20f, 0.80f, 0.80f, 0.80f, 0.50f, 0.12f},
                    new int[]{0, 1, 1, 4, 4, 3, 3, 0, 0, 2, 2, 4, 1, 2, 2, 3, 0, 5, 5, 1}),
            // 13. Rocket
            new Shape(
                    new float[]{0.50f, 0.12f, 0.34f, 0.36f, 0.66f, 0.36f, 0.34f, 0.70f, 0.66f, 0.70f, 0.20f, 0.86f, 0.80f, 0.86f},
                    new int[]{0, 1, 1, 2, 2, 0, 1, 3, 3, 4, 4, 2, 3, 5, 5, 4, 3, 6, 6, 4}),
            // 14. Candy
            new Shape(
                    new float[]{0.14f, 0.32f, 0.14f, 0.68f, 0.34f, 0.50f, 0.50f, 0.26f, 0.50f, 0.74f, 0.66f, 0.50f, 0.86f, 0.32f, 0.86f, 0.68f},
                    new int[]{0, 1, 1, 2, 2, 0, 2, 3, 3, 5, 5, 4, 4, 2, 5, 6, 6, 7, 7, 5}),
            // 15. Pentagon Crest
            new Shape(
                    polyWithPoint(5, 0.36f, 0.50f, 0.54f),
                    new int[]{0, 1, 1, 2, 2, 3, 3, 4, 4, 0, 1, 5, 5, 4}),
            // 16. Diamond in Square
            new Shape(
                    new float[]{0.20f, 0.20f, 0.50f, 0.20f, 0.80f, 0.20f, 0.80f, 0.50f, 0.80f, 0.80f, 0.50f, 0.80f, 0.20f, 0.80f, 0.20f, 0.50f},
                    new int[]{0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 6, 6, 7, 7, 0, 1, 3, 3, 5, 5, 7, 7, 1}),
            // 17. Lightning
            new Shape(
                    new float[]{0.62f, 0.12f, 0.28f, 0.44f, 0.46f, 0.54f, 0.24f, 0.88f, 0.74f, 0.50f, 0.56f, 0.36f},
                    new int[]{0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 0}),
            // 18. Mountains
            new Shape(
                    new float[]{0.14f, 0.76f, 0.32f, 0.26f, 0.50f, 0.58f, 0.68f, 0.22f, 0.86f, 0.76f, 0.50f, 0.76f},
                    new int[]{0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 0, 2, 5}),
            // 19. Twin Peaks
            new Shape(
                    new float[]{0.16f, 0.76f, 0.33f, 0.26f, 0.50f, 0.76f, 0.67f, 0.26f, 0.84f, 0.76f},
                    new int[]{0, 1, 1, 2, 2, 0, 2, 3, 3, 4, 4, 2}),
            // 20. Shield
            new Shape(
                    new float[]{0.20f, 0.28f, 0.50f, 0.12f, 0.80f, 0.28f, 0.74f, 0.62f, 0.50f, 0.88f, 0.26f, 0.62f},
                    new int[]{0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 0, 0, 2, 2, 4, 4, 0}),
            // 21. Hex Bow
            new Shape(
                    poly(6, 0.36f),
                    new int[]{0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 0, 1, 5, 2, 4, 1, 4}),
            // 22. Ice Cream
            new Shape(
                    new float[]{0.50f, 0.14f, 0.28f, 0.38f, 0.72f, 0.38f, 0.50f, 0.88f},
                    new int[]{0, 1, 1, 2, 2, 0, 1, 3, 3, 2}),
            // 23. Sailboat
            new Shape(
                    new float[]{0.50f, 0.14f, 0.24f, 0.56f, 0.50f, 0.56f, 0.76f, 0.56f, 0.22f, 0.76f, 0.78f, 0.76f},
                    new int[]{0, 1, 1, 2, 3, 2, 0, 3, 1, 4, 4, 5, 5, 3}),
            // 24. Crystal
            new Shape(
                    new float[]{0.50f, 0.12f, 0.24f, 0.36f, 0.76f, 0.36f, 0.24f, 0.64f, 0.76f, 0.64f, 0.50f, 0.88f, 0.50f, 0.50f},
                    new int[]{0, 1, 1, 3, 3, 5, 5, 4, 4, 2, 2, 0, 1, 6, 6, 4, 2, 6, 6, 3, 1, 2, 3, 4}),
            // 25. Spiral
            new Shape(
                    new float[]{0.50f, 0.50f, 0.50f, 0.32f, 0.68f, 0.32f, 0.68f, 0.68f, 0.30f, 0.68f, 0.30f, 0.16f, 0.84f, 0.16f, 0.84f, 0.84f, 0.16f, 0.84f},
                    new int[]{0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 6, 6, 7, 7, 8}),
            // 26. Zigzag
            new Shape(
                    new float[]{0.20f, 0.20f, 0.80f, 0.20f, 0.20f, 0.50f, 0.80f, 0.50f, 0.20f, 0.80f, 0.80f, 0.80f},
                    new int[]{0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 0, 2, 3, 5}),
            // 27. Lantern
            new Shape(
                    new float[]{0.34f, 0.16f, 0.66f, 0.16f, 0.82f, 0.44f, 0.66f, 0.82f, 0.34f, 0.82f, 0.18f, 0.44f, 0.50f, 0.50f},
                    new int[]{0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 0, 0, 6, 6, 2, 5, 6, 6, 3, 0, 2, 3, 5}),
            // 28. Arrow
            new Shape(
                    new float[]{0.50f, 0.12f, 0.18f, 0.44f, 0.38f, 0.44f, 0.38f, 0.86f, 0.62f, 0.86f, 0.62f, 0.44f, 0.82f, 0.44f},
                    new int[]{0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 6, 6, 0}),
            // 29. Octagon
            new Shape(
                    poly(8, 0.36f),
                    new int[]{0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 6, 6, 7, 7, 0}),
            // 30. Wedge
            new Shape(
                    new float[]{0.22f, 0.20f, 0.78f, 0.20f, 0.50f, 0.44f, 0.22f, 0.80f, 0.78f, 0.80f},
                    new int[]{1, 2, 2, 0, 0, 3, 3, 4, 4, 1, 2, 3, 2, 4}),
            // 31. Bridge
            new Shape(
                    new float[]{0.16f, 0.78f, 0.16f, 0.38f, 0.36f, 0.20f, 0.50f, 0.46f, 0.64f, 0.20f, 0.84f, 0.38f, 0.84f, 0.78f},
                    new int[]{0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 6, 6, 0, 1, 3, 3, 5}),
            // 32. Ribbon
            new Shape(
                    new float[]{0.20f, 0.24f, 0.50f, 0.40f, 0.80f, 0.24f, 0.80f, 0.76f, 0.50f, 0.60f, 0.20f, 0.76f},
                    new int[]{0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 0, 1, 4}),
    };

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

        cardPaint.setColor(Ui.surface(context));
        cardBorderPaint.setStyle(Paint.Style.STROKE);
        cardBorderPaint.setStrokeWidth(Ui.dpF(context, 1.5f));
        cardBorderPaint.setColor(Ui.stroke(context));

        edgeBgPaint.setColor(Ui.stroke(context));
        edgeBgPaint.setStrokeWidth(Ui.dpF(context, 7f));
        edgeBgPaint.setStrokeCap(Paint.Cap.ROUND);

        edgeDonePaint.setColor(Ui.ACCENT_START);
        edgeDonePaint.setStrokeWidth(Ui.dpF(context, 9f));
        edgeDonePaint.setStrokeCap(Paint.Cap.ROUND);

        activeLinePaint.setColor(Ui.ACCENT_END);
        activeLinePaint.setStrokeWidth(Ui.dpF(context, 6f));
        activeLinePaint.setStrokeCap(Paint.Cap.ROUND);

        nodePaint.setColor(Ui.surface2(context));
        nodeStrokePaint.setStyle(Paint.Style.STROKE);
        nodeStrokePaint.setStrokeWidth(Ui.dpF(context, 2.5f));
        nodeStrokePaint.setColor(Ui.muted(context));

        activeHaloPaint.setColor(0x4400B09B);
        activeNodePaint.setColor(Ui.ACCENT_END);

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
        shapeIndex = next;
        shape = SHAPES[shapeIndex];
        tracedEdges = new boolean[shape.edgeCount()];
        tracedCount = 0;
        currentNode = -1;
        strokeActive = false;
        shapeCompleted = false;
        invalidate();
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
                boolean touched = hasAnyTracedEdge(i);
                nodePaint.setColor(touched ? Ui.ACCENT_START : Ui.surface2(getContext()));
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
        float x = event.getX();
        float y = event.getY();

        switch (action) {
            case MotionEvent.ACTION_DOWN:
                if (shapeCompleted) return true;
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                fingerX = x;
                fingerY = y;
                int hit = findNodeAt(x, y, Ui.dpF(getContext(), 30f));
                if (hit >= 0) {
                    currentNode = hit;
                    strokeActive = true;
                } else {
                    currentNode = -1;
                    strokeActive = false;
                }
                invalidate();
                return true;

            case MotionEvent.ACTION_MOVE:
                if (shapeCompleted) return true;
                fingerX = x;
                fingerY = y;
                if (!strokeActive) {
                    int startHit = findNodeAt(x, y, Ui.dpF(getContext(), 28f));
                    if (startHit >= 0) {
                        currentNode = startHit;
                        strokeActive = true;
                    }
                    invalidate();
                    return true;
                }
                if (currentNode >= 0) {
                    advanceThroughEdges(x, y);
                }
                invalidate();
                return true;

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                if (strokeActive && !shapeCompleted) {
                    strokeActive = false;
                    currentNode = -1;
                    triggerFlash(Ui.DANGER);
                    loadRandomShape();
                    if (listener != null) listener.onFingerLiftedReset();
                } else {
                    strokeActive = false;
                    currentNode = -1;
                    invalidate();
                }
                return true;

            default:
                return super.onTouchEvent(event);
        }
    }

    private void advanceThroughEdges(float x, float y) {
        float hitR = Ui.dpF(getContext(), 26f);
        int eCount = shape.edgeCount();
        for (int e = 0; e < eCount; e++) {
            if (tracedEdges[e]) continue;
            int u = shape.edges[e * 2];
            int v = shape.edges[e * 2 + 1];
            int other = -1;
            if (u == currentNode) other = v;
            else if (v == currentNode) other = u;
            if (other < 0) continue;

            float d = (float) Math.hypot(x - nodeX(other), y - nodeY(other));
            if (d <= hitR) {
                tracedEdges[e] = true;
                tracedCount++;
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
