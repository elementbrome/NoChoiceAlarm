package com.qralarm.app;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.time.LocalDate;
import java.time.format.TextStyle;

public final class ProgressActivity extends Activity {
    static final String REWARDS = "rewards";
    private SharedPreferences stats;
    private LinearLayout root;
    private int days;
    private int palette;
    private boolean dark;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        stats = WakeStats.prefs(this);
        days = stats.getInt("days", 0);
        palette = WakeStats.palette(this);
        dark = Ui.isDark(this);
        boolean rewards = getIntent().getBooleanExtra(REWARDS, false);
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Ui.bg(this));
        root = column();
        root.setPadding(dp(18), dp(22), dp(18), dp(32));
        scroll.addView(root, new ScrollView.LayoutParams(-1, -2));
        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        ImageButton back = new ImageButton(this);
        back.setImageResource(R.drawable.ic_back);
        back.setContentDescription(getString(R.string.back_content_description));
        back.setBackground(Ui.rounded(Ui.surface2(this), 14, this));
        back.setColorFilter(Ui.text(this));
        back.setOnClickListener(v -> finish());
        top.addView(back, dp(48), dp(48));
        TextView title = Ui.displayText(this, getString(rewards ? R.string.rewards_title : R.string.stats_title),
                26, Ui.text(this));
        title.setPadding(dp(12), 0, 0, 0);
        top.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        root.addView(top);
        if (rewards) rewards(); else statistics();
        setContentView(scroll);
        Ui.applySystemBarInsets(scroll, 0, 0, 0, 0);
        Ui.showStatusBar(this);
    }

    @Override protected void onResume() {
        super.onResume();
        if (palette != WakeStats.palette(this) || dark != Ui.isDark(this) || days != stats.getInt("days", 0))
            recreate();
    }

    private int dp(int value) { return Ui.dp(this, value); }

    private LinearLayout column() {
        LinearLayout result = new LinearLayout(this);
        result.setOrientation(LinearLayout.VERTICAL);
        return result;
    }

    private LinearLayout card(boolean featured) {
        LinearLayout card = column();
        card.setPadding(dp(16), dp(16), dp(16), dp(16));
        card.setBackground(featured ? Ui.outlined(Ui.surfaceActive(this), Ui.accent(this), 22, this)
                : Ui.rounded(Ui.surface(this), 22, this));
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-1, -2);
        size.topMargin = dp(16);
        root.addView(card, size);
        return card;
    }

    private TextView line(LinearLayout parent, String text, int size, boolean bold) {
        TextView view = Ui.text(this, text, size, bold ? Ui.text(this) : Ui.muted(this), bold);
        view.setPadding(0, dp(3), 0, dp(3));
        parent.addView(view);
        return view;
    }

    private void statistics() {
        LocalDate today = LocalDate.now();
        long gap = today.toEpochDay() - stats.getLong("last", -1);
        int week = WakeRules.weekMask(stats.getInt("week", 0), gap);
        LinearLayout summary = card(true);
        line(summary, getString(R.string.stats_days), 15, true);
        line(summary, String.valueOf(days), 42, true);
        line(summary, getString((week & 1) != 0 ? R.string.today_won : R.string.today_empty), 14, false);
        LinearLayout history = card(false);
        line(history, getString(R.string.last_week), 18, true);
        LinearLayout strip = new LinearLayout(this);
        strip.setPadding(0, dp(12), 0, dp(10));
        strip.setBaselineAligned(false);
        for (int i = 6; i >= 0; i--) {
            LocalDate date = today.minusDays(i);
            boolean won = (week & (1 << i)) != 0;
            LinearLayout tile = column();
            tile.setGravity(Gravity.CENTER);
            tile.setPadding(0, dp(7), 0, dp(7));
            tile.setBackground(Ui.outlined(won ? Ui.surfaceActive(this) : Ui.surface2(this),
                    i == 0 ? Ui.accent(this) : Color.TRANSPARENT, 12, this));
            tile.setContentDescription(date + " " + getString(won ? R.string.day_won : R.string.day_empty));
            TextView day = line(tile, date.getDayOfWeek().getDisplayName(TextStyle.NARROW, AppLocale.uiLocale(this)), 12, false);
            day.setGravity(Gravity.CENTER);
            TextView number = line(tile, String.valueOf(date.getDayOfMonth()), 14, true);
            number.setGravity(Gravity.CENTER);
            View dot = new View(this);
            dot.setBackground(Ui.rounded(won ? Ui.accent(this) : Ui.stroke(this), 4, this));
            LinearLayout.LayoutParams dotSize = new LinearLayout.LayoutParams(dp(7), dp(7));
            dotSize.topMargin = dp(4);
            dotSize.gravity = Gravity.CENTER_HORIZONTAL;
            tile.addView(dot, dotSize);
            LinearLayout.LayoutParams width = new LinearLayout.LayoutParams(0, -2, 1);
            if (i < 6) width.leftMargin = dp(3);
            strip.addView(tile, width);
        }
        history.addView(strip);
        line(history, getString(R.string.week_score, Integer.bitCount(week)), 14, false);
        LinearLayout totals = card(false);
        metric(totals, R.string.stats_streak, gap >= 0 && gap <= 1 ? stats.getInt("streak", 0) : 0);
        metric(totals, R.string.stats_best, stats.getInt("best", 0));
        metric(totals, R.string.stats_total, stats.getInt("total", 0));
        metric(totals, R.string.stats_scheduled, stats.getInt("scheduled", 0));
    }

    private void metric(LinearLayout parent, int key, int value) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(46));
        row.addView(Ui.text(this, getString(key), 15, Ui.muted(this), false),
                new LinearLayout.LayoutParams(0, -2, 1));
        row.addView(Ui.text(this, String.valueOf(value), 19, Ui.text(this), true));
        parent.addView(row);
    }

    private void rewards() {
        int level = WakeRules.level(days);
        int next = Math.min(WakeRules.MAX_LEVEL, level + 1);
        int goal = next * WakeRules.GOAL;
        String[] names = getResources().getStringArray(R.array.palette_names);
        LinearLayout hero = card(true);
        TextView badge = line(hero, getString(R.string.stats_level, level), 15, true);
        android.graphics.drawable.Drawable trophy = getDrawable(R.drawable.ic_trophy).mutate();
        trophy.setTint(dark ? 0xFFFFC45E : 0xFF995600);
        badge.setCompoundDrawablesWithIntrinsicBounds(trophy, null, null, null);
        badge.setCompoundDrawablePadding(dp(8));
        line(hero, Math.min(days, goal) + " / " + goal, 32, true);
        android.widget.FrameLayout track = new android.widget.FrameLayout(this);
        track.setBackground(Ui.rounded(Ui.stroke(this), 8, this));
        View fill = new View(this);
        fill.setBackground(Ui.gradient(8, this));
        track.addView(fill, -1, -1);
        fill.setPivotX(0);
        fill.setScaleX(0);
        LinearLayout.LayoutParams bar = new LinearLayout.LayoutParams(-1, dp(14));
        bar.setMargins(0, dp(8), 0, dp(10));
        hero.addView(track, bar);
        float fraction = Math.min(1f, days / (float) goal);
        fill.animate().scaleX(fraction).setDuration(550).start();
        line(hero, level == WakeRules.MAX_LEVEL ? getString(R.string.all_won)
                : getString(R.string.next_reward, names[next], goal - days), 15, true);
        LinearLayout list = card(false);
        line(list, getString(R.string.palette_title), 18, true);
        for (int id = 1; id <= WakeRules.MAX_LEVEL; id++) {
            TextView item = line(list, getString(R.string.reward_item, names[id], id, id * WakeRules.GOAL)
                    + (id <= level ? "  ✓" : ""), 15, id <= level);
            item.setGravity(Gravity.CENTER_VERTICAL);
            item.setMinHeight(dp(62));
            item.setCompoundDrawablesWithIntrinsicBounds(WakeStats.swatch(this, id), null, null, null);
            item.setCompoundDrawablePadding(dp(12));
        }
        TextView open = line(list, getString(R.string.choose_palette), 15, true);
        open.setGravity(Gravity.CENTER);
        open.setMinHeight(dp(50));
        open.setBackground(Ui.outlined(Ui.surface2(this), Ui.accent(this), 14, this));
        open.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
        LinearLayout rules = card(false);
        line(rules, getString(R.string.reward_rules), 17, true);
        line(rules, getString(R.string.stats_rule), 14, false);
        if (WakeStats.preview(this)) line(rules, getString(R.string.preview_active), 14, true);
    }
}
