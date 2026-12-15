package com.qralarm.app;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.Locale;

final class WakeStats {
    private static final int[][] COLORS = {
            {Ui.ACCENT_START, Ui.ACCENT_END},
            {0xFF5156CD, 0xFF9360DD},
            {0xFFB3375B, 0xFFE3713B},
            {0xFF1161AD, 0xFF0095AE}
    };

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("wake_stats", Context.MODE_PRIVATE);
    }

    static int palette(Context c) {
        SharedPreferences p = prefs(c);
        int id = p.getInt("palette", 0);
        return p.getInt("days", 0) >= WakeRules.GOAL && id >= 0 && id < COLORS.length ? id : 0;
    }

    static int color(Context c, int index) {
        return COLORS[palette(c)][index];
    }

    static void record(Activity c, AlarmModel alarm, boolean test, boolean reminder, boolean scheduled) {
        if (test || AlarmService.getActiveAlarmId(c) != alarm.id) return;
        SharedPreferences p = prefs(c);
        SharedPreferences.Editor edit = p.edit();
        if (!reminder) edit.putInt("total", p.getInt("total", 0) + 1);
        if (scheduled) edit.putInt("scheduled", p.getInt("scheduled", 0) + 1);
        long day = LocalDate.now().toEpochDay();
        long last = p.getLong("last", -1);
        if (!scheduled && WakeRules.earnsPoint(test, reminder, alarm.snoozeMinutes, day, last)) {
            int days = p.getInt("days", 0) + 1;
            int streak = last == day - 1 ? p.getInt("streak", 0) + 1 : 1;
            edit.putInt("days", days).putLong("last", day).putInt("streak", streak)
                    .putInt("best", Math.max(streak, p.getInt("best", 0)));
            int mask = WakeRules.weekMask(p.getInt("week", 0), day - last);
            edit.putInt("week", (mask | 1) & 127);
            String message = days == WakeRules.GOAL ? c.getString(R.string.palette_unlocked)
                    : c.getString(R.string.point_earned, days);
            Toast.makeText(c, message, Toast.LENGTH_LONG).show();
        }
        edit.apply();
    }

    static void show(Activity c) {
        SharedPreferences p = prefs(c);
        int days = p.getInt("days", 0);
        boolean unlocked = WakeRules.level(days) > 0;
        ScrollView scroll = new ScrollView(c);
        LinearLayout root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(c, 20);
        root.setPadding(pad, pad, pad, pad);
        root.setBackgroundColor(Ui.bg(c));
        scroll.addView(root);
        root.addView(Ui.displayText(c, c.getString(R.string.stats_title), 24, Ui.text(c)));
        TextView level = Ui.text(c, c.getString(R.string.stats_level, unlocked ? 1 : 0), 13, Ui.text(c), true);
        level.setLetterSpacing(.1f);
        level.setPadding(0, pad, 0, 0);
        root.addView(level);
        root.addView(Ui.displayText(c, Math.min(days, WakeRules.GOAL) + " / " + WakeRules.GOAL, 32, Ui.text(c)));
        LinearLayout bar = new LinearLayout(c);
        for (int i = 0; i < 10; i++) {
            android.widget.FrameLayout segment = new android.widget.FrameLayout(c);
            segment.setBackground(Ui.rounded(Ui.stroke(c), 4, c));
            View fill = new View(c);
            fill.setBackground(Ui.gradient(4, c));
            fill.setPivotX(0);
            fill.setScaleX(0);
            segment.addView(fill);
            LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(0, Ui.dp(c, 12), 1);
            if (i > 0) size.leftMargin = Ui.dp(c, 3);
            bar.addView(segment, size);
            float fraction = Math.min(1f, Math.max(0f, days / 10f - i));
            fill.animate().scaleX(fraction).setStartDelay(i * 45L).setDuration(180).start();
        }
        root.addView(bar);
        TextView reward = Ui.text(c, c.getString(unlocked ? R.string.palette_unlocked : R.string.palette_locked), 15, Ui.text(c), true);
        reward.setPadding(0, pad / 2, 0, pad / 2);
        root.addView(reward);
        root.addView(Ui.text(c, c.getString(R.string.stats_rule), 13, Ui.muted(c), false));

        LocalDate today = LocalDate.now();
        long gap = today.toEpochDay() - p.getLong("last", -1);
        int week = WakeRules.weekMask(p.getInt("week", 0), gap);
        LinearLayout strip = new LinearLayout(c);
        strip.setPadding(0, pad, 0, pad / 2);
        for (int i = 6; i >= 0; i--) {
            LocalDate date = today.minusDays(i);
            boolean won = (week & (1 << i)) != 0;
            Locale locale = AppLocale.uiLocale(c);
            String day = date.getDayOfWeek().getDisplayName(TextStyle.NARROW, locale);
            TextView cell = Ui.text(c, day + "\n" + (won ? "✓" : date.getDayOfMonth()), 12, Ui.text(c), true);
            cell.setGravity(Gravity.CENTER);
            cell.setContentDescription(date + " " + c.getString(won ? R.string.day_won : R.string.day_empty));
            cell.setBackground(Ui.outlined(won ? Ui.surfaceActive(c) : Ui.surface2(c),
                    i == 0 ? Ui.accent(c) : Color.TRANSPARENT, 10, c));
            LinearLayout.LayoutParams tile = new LinearLayout.LayoutParams(0, Ui.dp(c, 52), 1);
            if (i < 6) tile.leftMargin = Ui.dp(c, 3);
            strip.addView(cell, tile);
        }
        root.addView(strip);
        metric(c, root, R.string.stats_days, days);
        metric(c, root, R.string.stats_streak, gap >= 0 && gap <= 1 ? p.getInt("streak", 0) : 0);
        metric(c, root, R.string.stats_best, p.getInt("best", 0));
        metric(c, root, R.string.stats_total, p.getInt("total", 0));
        metric(c, root, R.string.stats_scheduled, p.getInt("scheduled", 0));
        android.app.AlertDialog.Builder dialog = Ui.dialogBuilder(c).setView(scroll)
                .setPositiveButton(android.R.string.ok, null);
        if (unlocked) dialog.setNeutralButton(R.string.palette_title,
                (d, w) -> c.startActivity(new Intent(c, SettingsActivity.class)));
        dialog.show();
    }

    private static void metric(Activity c, LinearLayout root, int label, int value) {
        LinearLayout row = new LinearLayout(c);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(Ui.dp(c, 38));
        row.addView(Ui.text(c, c.getString(label), 14, Ui.muted(c), false), new LinearLayout.LayoutParams(0, -2, 1));
        row.addView(Ui.text(c, String.valueOf(value), 17, Ui.text(c), true));
        root.addView(row);
    }

    static void paletteOptions(Activity c, LinearLayout root) {
        int days = prefs(c).getInt("days", 0);
        boolean locked = WakeRules.level(days) == 0;
        if (locked) {
            root.addView(Ui.text(c, c.getString(R.string.palette_locked), 15, Ui.text(c), true));
            root.addView(Ui.text(c, c.getString(R.string.palette_progress, days, WakeRules.GOAL), 13, Ui.muted(c), false));
        }
        String[] names = c.getResources().getStringArray(R.array.palette_names);
        for (int i = 0; i < COLORS.length; i++) {
            int id = i;
            TextView choice = Ui.text(c, names[i] + (palette(c) == i ? "   ✓" : ""), 15, Ui.text(c), true);
            choice.setGravity(Gravity.CENTER_VERTICAL);
            choice.setMinHeight(Ui.dp(c, 48));
            android.graphics.drawable.GradientDrawable swatch = Ui.gradient(COLORS[i][0], COLORS[i][1], 10, c);
            swatch.setSize(Ui.dp(c, 52), Ui.dp(c, 24));
            choice.setCompoundDrawablesWithIntrinsicBounds(swatch, null, null, null);
            choice.setCompoundDrawablePadding(Ui.dp(c, 14));
            choice.setSelected(palette(c) == id);
            if (locked && i > 0) {
                choice.setEnabled(false);
                choice.setAlpha(.65f);
            } else {
                choice.setOnClickListener(v -> {
                    if (palette(c) == id) return;
                    prefs(c).edit().putInt("palette", id).apply();
                    c.recreate();
                });
            }
            root.addView(choice);
        }
    }
}
