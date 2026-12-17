package com.qralarm.app;

import android.content.Context;
import android.media.AudioManager;
import android.os.Handler;

final class VolumeGuard implements Runnable {
    private static final int STREAM=AudioManager.STREAM_ALARM;
    private final Handler handler;
    private AudioManager audio;
    private int initial;

    VolumeGuard(Handler handler) { this.handler=handler; }

    void start(Context c) {
        stop();
        if(!BatteryGuard.prefs(c).getBoolean("volume",false)) return;
        AudioManager manager=c.getSystemService(AudioManager.class);
        if(manager==null || manager.isVolumeFixed()) return;
        initial=manager.getStreamVolume(STREAM);
        audio=manager;
        run();
    }

    @Override public void run() {
        if(audio==null) return;
        try {
            if(audio.getStreamVolume(STREAM)<initial) audio.setStreamVolume(STREAM,initial,0);
            handler.postDelayed(this,300);
        } catch(SecurityException restricted) { stop(); }
    }

    void stop() {
        handler.removeCallbacks(this);
        if(audio==null) return;
        try {
            if(audio.getStreamVolume(STREAM)!=initial) audio.setStreamVolume(STREAM,initial,0);
        } catch(SecurityException ignored) {
            // Device policy can restrict stream changes.
        }
        audio=null;
    }
}
