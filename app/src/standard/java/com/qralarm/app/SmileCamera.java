package com.qralarm.app;

import android.app.Activity;
import android.widget.*;

// Alarms saved by the preview still offer a way out on a standard build.
final class SmileCamera {
    static final boolean AVAILABLE=false;
    private final Runnable alternative;
    SmileCamera(Activity a,LinearLayout area,TextView prompt,ProgressBar bar,int rank,Runnable done,Runnable alternative) {
        this.alternative=alternative;
    }
    void start() { alternative.run(); }
    void stop() {}
}
