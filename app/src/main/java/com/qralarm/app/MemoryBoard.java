package com.qralarm.app;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

final class MemoryBoard extends LinearLayout {
    private final Handler timer = new Handler(Looper.getMainLooper());
    private final Button[] cells = new Button[9];
    private final TextView status;
    private final int[] sequence;
    private final Runnable success;
    private final int interval;
    private int index;
    private boolean accepting;
    private final Button giveUp;
    private final Runnable onFailure;
    private int failures;

    MemoryBoard(Context c, int level, int failures, Runnable onFailure, Runnable success, Runnable abandon) {
        super(c);
        this.success = success;
        this.failures = failures;
        this.onFailure = onFailure;
        interval = 850 - 125 * level;
        sequence = WakeRules.sequence(new java.security.SecureRandom(), level);
        setOrientation(VERTICAL);
        status = Ui.text(c, "", 16, Ui.text(c), true);
        status.setAccessibilityLiveRegion(ACCESSIBILITY_LIVE_REGION_POLITE);
        status.setGravity(Gravity.CENTER);
        status.setMinHeight(Ui.dp(c, 48));
        addView(status);
        for (int row = 0; row < 3; row++) {
            LinearLayout line = new LinearLayout(c);
            addView(line, new LayoutParams(-1, -2));
            for (int col = 0; col < 3; col++) {
                int pos = row * 3 + col;
                Button tile = cells[pos] = new Button(c);
                tile.setText(String.valueOf(pos + 1));
                tile.setTextSize(19);
                tile.setOnClickListener(v -> tap(pos));
                LayoutParams p = new LayoutParams(0, Ui.dp(c, 66), 1);
                int gap = Ui.dp(c, 4);
                p.setMargins(gap, gap, gap, gap);
                line.addView(tile, p);
            }
        }
        Button replay = new Button(c);
        replay.setAllCaps(false);
        replay.setText(R.string.memory_replay);
        replay.setTextColor(Ui.text(c));
        replay.setBackground(Ui.outlined(Ui.surface(c), Ui.stroke(c), 14, c));
        replay.setOnClickListener(v -> play());
        LayoutParams p = new LayoutParams(-1, Ui.dp(c, 48));
        p.topMargin = Ui.dp(c, 10);
        addView(replay, p);
        giveUp = new Button(c);
        giveUp.setText(R.string.memory_give_up);
        giveUp.setAllCaps(false);
        giveUp.setBackground(Ui.outlined(Ui.surface(c), Ui.DANGER, 14, c));
        giveUp.setTextColor(Ui.text(c));
        giveUp.setVisibility(WakeRules.canGiveUp(failures) ? VISIBLE : GONE);
        giveUp.setOnClickListener(v -> {
            pause();
            abandon.run();
        });
        LayoutParams abandonParams = new LayoutParams(-1, Ui.dp(c, 48));
        abandonParams.topMargin = Ui.dp(c, 8);
        addView(giveUp, abandonParams);
        pause();
    }

    void pause() {
        timer.removeCallbacksAndMessages(null);
        accepting = false;
        for (Button cell : cells) {
            cell.animate().cancel();
            cell.setScaleX(1);
            cell.setScaleY(1);
            cell.setEnabled(false);
            cell.setBackground(Ui.rounded(Ui.surface2(getContext()), 15, getContext()));
            cell.setTextColor(Ui.text(getContext()));
        }
    }

    void play() {
        pause();
        index = 0;
        status.setText(R.string.memory_watch);
        timer.postDelayed(() -> requestRectangleOnScreen(
                new android.graphics.Rect(0, 0, getWidth(), getHeight()), true), 200);
        for (int i = 0; i < sequence.length; i++) {
            int step = i;
            timer.postDelayed(() -> {
                status.setText(getContext().getString(R.string.memory_observe, step + 1, sequence.length));
                flash(cells[sequence[step]], false, interval - 170);
            }, 700L + i * interval);
        }
        timer.postDelayed(() -> {
            accepting = true;
            for (Button cell : cells) cell.setEnabled(true);
            progress();
        }, 700L + sequence.length * interval);
    }

    private void progress() {
        status.setText(getContext().getString(R.string.memory_repeat, index, sequence.length));
    }

    private void tap(int pos) {
        if (!accepting) return;
        boolean wrong = sequence[index] != pos;
        flash(cells[pos], wrong, 210);
        if (wrong) {
            accepting = false;
            status.setText(R.string.memory_retry);
            failures++;
            onFailure.run();
            if (WakeRules.canGiveUp(failures)) {
                status.setText(R.string.memory_choice);
                giveUp.setVisibility(VISIBLE);
                giveUp.post(() -> giveUp.requestRectangleOnScreen(
                        new android.graphics.Rect(0, 0, giveUp.getWidth(), giveUp.getHeight()), true));
            } else timer.postDelayed(this::play, 850);
        } else if (++index == sequence.length) {
            accepting = false;
            success.run();
        } else progress();
    }

    private void flash(Button cell, boolean wrong, int duration) {
        Context c = getContext();
        cell.setBackground(wrong ? Ui.rounded(Ui.DANGER, 15, c) : Ui.gradient(15, c));
        cell.setTextColor(0xFFFFFFFF);
        cell.animate().scaleX(.91f).scaleY(.91f).setDuration(90).start();
        timer.postDelayed(() -> {
            cell.animate().scaleX(1).scaleY(1).setDuration(110).start();
            cell.setBackground(Ui.rounded(Ui.surface2(c), 15, c));
            cell.setTextColor(Ui.text(c));
        }, duration);
    }
}
