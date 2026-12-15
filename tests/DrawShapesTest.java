package com.qralarm.app;

import java.util.HashSet;
import java.util.Set;

public final class DrawShapesTest {
    public static void main(String[] args) {
        for (int i = 0; i < DrawShapes.SHAPES.length; i++) {
            DrawShapes.Shape shape = DrawShapes.SHAPES[i];
            Set<Integer> pairs = new HashSet<>();
            for (int e = 0; e < shape.edges.length; e += 2) {
                int a = shape.edges[e], b = shape.edges[e + 1];
                if (a == b || !pairs.add(Math.min(a, b) * shape.nodeCount() + Math.max(a, b))) {
                    throw new AssertionError("Invalid edge in shape " + (i + 1));
                }
            }
            int starts = 0;
            for (int n = 0; n < shape.nodeCount(); n++) {
                boolean possible = solve(shape, n, new boolean[shape.edgeCount()], 0);
                if (possible != shape.starts[n]) throw new AssertionError("Wrong start in shape " + (i + 1));
                if (possible) starts++;
            }
            if (starts == 0) throw new AssertionError("Impossible shape " + (i + 1));
        }
        System.out.println(DrawShapes.SHAPES.length + " shapes verified from every starting point");
    }

    private static boolean solve(DrawShapes.Shape shape, int node, boolean[] used, int count) {
        if (count == used.length) return true;
        for (int i = 0; i < used.length; i++) {
            if (used[i]) continue;
            int a = shape.edges[2 * i], b = shape.edges[2 * i + 1];
            if (a != node && b != node) continue;
            used[i] = true;
            if (solve(shape, a == node ? b : a, used, count + 1)) return true;
            used[i] = false;
        }
        return false;
    }
}
