package com.qralarm.app;

import java.util.Random;

final class WakeRules {
    static final int MAX_CHALLENGES = 3;

    static boolean validModes(int mask) {
        return Integer.bitCount(mask) <= MAX_CHALLENGES;
    }

    static boolean canToggle(int mask, int bit) {
        return (mask & bit) != 0 || validModes(mask | bit);
    }

    static final int GOAL = 100;
    static final int LUX = 100;
    static final long HOLD_MS = 2000;

    static final class PaletteTaps {
        private int count;
        private long last;
        int remaining(long now) {
            if (now - last > 2000) count = 0;
            last = now;
            count = (count + 1) % 7;
            return count == 0 ? 0 : 7 - count;
        }
    }

    static final class LightHold {
        private long since = -1;

        void sample(float lux, long now) {
            if (!(lux >= LUX)) since = -1;
            else if (since < 0) since = now;
        }

        long elapsed(long now) { return since < 0 ? 0 : Math.max(0, now - since); }
        boolean active() { return since >= 0; }
        void reset() { since = -1; }
    }

    static int minutes(String text) {
        try { return Math.max(1, Math.min(60, Integer.parseInt(text))); }
        catch (NumberFormatException e) { return 5; }
    }

    static int step(String value, int delta) {
        return Math.max(1, Math.min(60, minutes(value) + delta));
    }

    static final int MAX_LEVEL = 3;

    static int level(int days) { return Math.min(MAX_LEVEL, Math.max(0, days / GOAL)); }

    static boolean canGiveUp(int errors) { return errors >= 5; }

    static boolean available(int id, int days, boolean preview) {
        return id >= 0 && id <= MAX_LEVEL && (preview || id <= level(days));
    }

    static int weekMask(int previous, long gap) {
        return gap < 0 || gap >= 7 ? 0 : (previous << (int) gap) & 127;
    }

    static int length(int level) { return 4 + 2 * level; }

    static int[] sequence(Random random, int level) {
        int[] steps = new int[length(level)];
        for (int i = 0; i < steps.length; i++) {
            int value = random.nextInt(i == 0 ? 9 : 8);
            if (i > 0 && value >= steps[i - 1]) value++;
            steps[i] = value;
        }
        return steps;
    }

    static boolean earnsPoint(boolean test, boolean reminder, int minutes, long day, long lastDay) {
        return !test && !reminder && minutes == 0 && day > lastDay;
    }
}
