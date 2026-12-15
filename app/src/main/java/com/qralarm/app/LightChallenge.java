package com.qralarm.app;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

final class LightChallenge extends LinearLayout implements SensorEventListener {
    private final SensorManager manager;
    private final Handler timer = new Handler(Looper.getMainLooper());
    private final TextView reading;
    private final ProgressBar progress;
    private final Button alternative;
    private final Runnable success;
    private boolean listening;
    private final WakeRules.LightHold hold = new WakeRules.LightHold();

    LightChallenge(Context c, Runnable success, Runnable fallback) {
        super(c);
        this.success = success;
        manager = c.getSystemService(SensorManager.class);
        setOrientation(VERTICAL);
        setGravity(Gravity.CENTER);
        int pad = Ui.dp(c, 20);
        setPadding(pad, pad, pad, pad);
        setBackground(Ui.rounded(Ui.surface(c), 20, c));
        reading = Ui.text(c, "— lx", 24, Ui.text(c), true);
        reading.setGravity(Gravity.CENTER);
        addView(reading);
        progress = new ProgressBar(c, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax((int) WakeRules.HOLD_MS);
        progress.setProgressTintList(android.content.res.ColorStateList.valueOf(Ui.accent(c)));
        addView(progress, new LayoutParams(-1, Ui.dp(c, 36)));
        alternative = new Button(c);
        alternative.setText(R.string.light_fallback);
        alternative.setAllCaps(false);
        alternative.setBackground(Ui.gradient(14, c));
        alternative.setTextColor(0xFFFFFFFF);
        alternative.setOnClickListener(v -> fallback.run());
        alternative.setVisibility(GONE);
        addView(alternative, new LayoutParams(-1, -2));
    }

    void start() {
        Sensor light = manager == null ? null : manager.getDefaultSensor(Sensor.TYPE_LIGHT);
        listening = light != null && manager.registerListener(this, light, SensorManager.SENSOR_DELAY_NORMAL);
        if (!listening) {
            reading.setText(R.string.light_unavailable);
            alternative.setVisibility(VISIBLE);
        } else {
            timer.postDelayed(() -> alternative.setVisibility(VISIBLE), 20000);
        }
    }

    void stop() {
        if (manager != null) manager.unregisterListener(this);
        listening = false;
        timer.removeCallbacksAndMessages(null);
        hold.reset();
        progress.setProgress(0);
    }

    @Override public void onSensorChanged(SensorEvent event) {
        if (!listening) return;
        float lux = event.values[0];
        reading.setText(getContext().getString(R.string.light_reading, Math.round(lux), WakeRules.LUX));
        hold.sample(lux, SystemClock.elapsedRealtime());
        if (!hold.active()) progress.setProgress(0);
        else tick();
    }

    // Ambient light sensors may only emit a new value when illumination changes.
    private final Runnable update = this::tick;
    private void tick() {
        timer.removeCallbacks(update);
        if (!listening || !hold.active()) return;
        long elapsed = hold.elapsed(SystemClock.elapsedRealtime());
        progress.setProgress((int) elapsed);
        if (elapsed >= WakeRules.HOLD_MS) success.run();
        else timer.postDelayed(update, 50);
    }

    @Override public void onAccuracyChanged(Sensor sensor, int accuracy) {}
}
