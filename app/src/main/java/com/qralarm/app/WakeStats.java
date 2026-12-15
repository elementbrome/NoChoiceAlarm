package com.qralarm.app;

import android.app.Activity;
import android.content.Context;
import android.content.ClipboardManager;
import android.content.ClipData;
import android.content.SharedPreferences;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.time.LocalDate;
import java.util.Locale;

final class WakeStats {
    private static final int[][] COLORS = {
            {Ui.ACCENT_START, Ui.ACCENT_END},
            {0xFF5156CD, 0xFF9360DD},
            {0xFFB3375B, 0xFFE3713B},
            {0xFF1161AD, 0xFF0095AE}
    };

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("wake_stats", Context.MODE_PRIVATE);
    }

    static int palette(Context c) {
        SharedPreferences p = prefs(c);
        int id = p.getInt("palette", 0);
        if (preview(c)) id = p.getInt("preview_palette", id);
        return WakeRules.available(id, p.getInt("days", 0), preview(c)) ? id : 0;
    }

    static int color(Context c, int index) {
        return COLORS[palette(c)][index];
    }

    static void record(Activity c, AlarmModel alarm, boolean test, boolean reminder, boolean scheduled, boolean abandoned) {
        if (test || AlarmService.getActiveAlarmId(c) != alarm.id) return;
        SharedPreferences p = prefs(c);
        SharedPreferences.Editor edit = p.edit();
        if (!reminder) edit.putInt("total", p.getInt("total", 0) + 1);
        if (scheduled) edit.putInt("scheduled", p.getInt("scheduled", 0) + 1);
        long day = LocalDate.now().toEpochDay();
        long last = p.getLong("last", -1);
        if (!abandoned && !scheduled && WakeRules.earnsPoint(test, reminder, alarm.snoozeMinutes, day, last)) {
            int days = p.getInt("days", 0) + 1;
            int streak = last == day - 1 ? p.getInt("streak", 0) + 1 : 1;
            edit.putInt("days", days).putLong("last", day).putInt("streak", streak)
                    .putInt("best", Math.max(streak, p.getInt("best", 0)));
            int mask = WakeRules.weekMask(p.getInt("week", 0), day - last);
            edit.putInt("week", (mask | 1) & 127);
            int level = WakeRules.level(days);
            String message = level > WakeRules.level(days - 1)
                    ? c.getString(R.string.palette_unlocked, level, c.getResources().getStringArray(R.array.palette_names)[level])
                    : c.getString(R.string.point_earned, days);
            Toast.makeText(c, message, Toast.LENGTH_LONG).show();
        }
        edit.apply();
    }

    private static Boolean previewEnabled;

    static boolean preview(Context c) {
        if (BuildConfig.PREVIEW_HASH.isEmpty() || BuildConfig.VERSION_CODE != 14) return false;
        if (previewEnabled == null) {
            String code = prefs(c).getString("preview_code", "");
            try {
                byte[] digest = java.security.MessageDigest.getInstance("SHA-256")
                        .digest(code.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                StringBuilder hex = new StringBuilder();
                for (byte b : digest) hex.append(String.format(Locale.ROOT, "%02x", b));
                previewEnabled = BuildConfig.PREVIEW_HASH.equals(hex.toString());
            } catch (java.security.NoSuchAlgorithmException e) {
                previewEnabled = false;
            }
        }
        return previewEnabled;
    }

    static android.graphics.drawable.GradientDrawable swatch(Context c, int id) {
        android.graphics.drawable.GradientDrawable chip = Ui.gradient(COLORS[id][0], COLORS[id][1], 10, c);
        chip.setSize(Ui.dp(c, 48), Ui.dp(c, 24));
        return chip;
    }

    static void paletteOptions(Activity c, LinearLayout root) {
        int days = prefs(c).getInt("days", 0);
        boolean testing = preview(c);
        if (testing) root.addView(Ui.text(c, c.getString(R.string.preview_active), 14, Ui.muted(c), true));
        String[] names = c.getResources().getStringArray(R.array.palette_names);
        for (int i = 0; i < COLORS.length; i++) {
            int id = i;
            boolean enabled = WakeRules.available(i, days, testing);
            boolean selected = palette(c) == i;
            String label = names[i];
            if (selected) label += "   ✓";
            if (!enabled) label += "  ·  " + c.getString(R.string.palette_locked, id);
            TextView choice = Ui.text(c, label, 15, enabled ? Ui.text(c) : Ui.muted(c), selected);
            choice.setGravity(Gravity.CENTER_VERTICAL);
            choice.setMinHeight(Ui.dp(c, 52));
            choice.setCompoundDrawablesWithIntrinsicBounds(swatch(c, i), null, null, null);
            choice.setCompoundDrawablePadding(Ui.dp(c, 12));
            choice.setSelected(selected);
            choice.setEnabled(enabled);
            if (enabled) choice.setOnClickListener(v -> {
                if (palette(c) == id) return;
                prefs(c).edit().putInt(testing ? "preview_palette" : "palette", id).apply();
                c.recreate();
            });
            root.addView(choice);
        }
    }

    static void copyPreviewCode(Activity c) {
        String code = prefs(c).getString("preview_code", null);
        if (code == null) {
            code = java.util.UUID.randomUUID().toString().replace("-", "");
            prefs(c).edit().putString("preview_code", code).apply();
        }
        c.getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("NoChoice", code));
        Toast.makeText(c, R.string.preview_copied, Toast.LENGTH_SHORT).show();
    }
}
