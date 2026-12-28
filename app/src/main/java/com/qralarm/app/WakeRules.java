package com.qralarm.app;

import java.util.Random;

final class WakeRules {
    static boolean shouldWarn(long now,long due,int hours,int threshold,int percent,boolean discharging,long warned) {
        return discharging && percent>=0 && percent<=threshold && due>now
                && due-now<=hours*3600000L && warned!=due;
    }

    static final int MAX_CHALLENGES = 3;

    static boolean validModes(int mask) {
        return Integer.bitCount(mask) <= MAX_CHALLENGES;
    }

    static boolean canToggle(int mask, int bit) {
        return (mask & bit) != 0 || validModes(mask | bit);
    }

    // Stable IDs keep earned palettes and clock styles across upgrades.
    static final int[] GOALS={0,5,10,20,30,45,60,75,100,125,150,175,200,250,300,365,450,500,600,750,1000,1250};
    static final int[] PALETTE_LEVEL={0,1,2,4,7,8,11,13,15,18,20,10,17};
    static final int[] CLOCK_LEVEL={0,3,6,9,12,0,0,0,0,0};
    static final int[] BONUS_LEVEL={5,14,16,19,11,2,8,4,12,21};
    // Retain original title IDs so existing users keep their selections.
    static final int[] ACTIVE_TITLES={0,1,2,3,4,5,6,7,8,9,16};
    static boolean activeTitle(int id){return java.util.Arrays.binarySearch(ACTIVE_TITLES,id)>=0;}
    static final int[] TARGETS={1,7,30,100,100,50,1,1,1,20,1,7,1,100,10,365,1};
    static final int MAX_LEVEL=GOALS.length-1;
    static final int LUX = 100;
    static final long HOLD_MS = 2000;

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

    static final int CHECK_SECONDS=30;
    static int reminderSeconds(int minutes){return minutes>0?CHECK_SECONDS:0;}

    static int maxCheck(int minutes) {
        return Math.max(0, Math.min(120, minutes * 60 - 10));
    }

    static int checkDuration(int minutes, int requested) {
        if (requested <= 0) return 0;
        return Math.min(maxCheck(minutes), Math.max(5, Math.round(requested / 5f) * 5));
    }

    static long reminderDue(long dismissedAt, int minutes) {
        return dismissedAt + minutes * 60_000L;
    }

    static long checkStart(long deadline, int seconds) {
        return deadline - seconds * 1000L;
    }

    static boolean checkOpen(long now, long deadline, int seconds) {
        return seconds > 0 && now >= checkStart(deadline, seconds) && now < deadline;
    }

    static int step(String value, int delta) {
        return Math.max(1, Math.min(60, minutes(value) + delta));
    }

    static int level(int days) {
        int level=0;
        while (level<MAX_LEVEL && days>=GOALS[level+1]) level++;
        return level;
    }

    static boolean canGiveUp(int errors) { return errors >= 5; }

    static boolean available(int id, int days) {
        return id >= 0 && id < PALETTE_LEVEL.length && PALETTE_LEVEL[id] <= level(days);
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
