package com.qralarm.app;

final class DrawShapes {
    static final class Shape {
        final float[] xy; // interleaved x0, y0, x1, y1, ... in [0..1]
        final boolean[] starts;
        final int[] edges; // interleaved u0, v0, u1, v1, ...

        Shape(float[] xy, int[] edges) {
            this.xy = xy;
            this.edges = edges;
            starts = new boolean[nodeCount()];
            for (int node : edges) starts[node] = !starts[node];
            // An open Euler trail starts at either odd vertex. A circuit starts anywhere.
            for (boolean odd : starts) if (odd) return;
            java.util.Arrays.fill(starts, true);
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

    static final Shape[] SHAPES = {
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

}
