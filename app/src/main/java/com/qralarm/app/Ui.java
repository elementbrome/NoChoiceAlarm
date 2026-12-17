package com.qralarm.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.TextView;

public final class Ui {
    public static final int BG = Color.rgb(10, 12, 17);
    public static final int SURFACE = Color.rgb(22, 25, 33);
    public static final int SURFACE_2 = Color.rgb(31, 35, 45);
    public static final int TEXT = Color.rgb(244, 246, 251);
    public static final int MUTED = Color.rgb(158, 164, 178);
    public static final int ACCENT_START = Color.rgb(0, 176, 155); // #00B09B
    public static final int ACCENT_END = Color.rgb(150, 201, 61);  // #96C93D
    public static final int PRIMARY = ACCENT_START;
    public static final int PRIMARY_DARK = Color.rgb(0, 132, 116);
    public static final int SUCCESS = Color.rgb(63, 196, 126);
    public static final int DANGER = Color.rgb(241, 91, 105);
    public static final int STROKE = Color.rgb(52, 57, 70);
    public static final int WARNING_BG = Color.rgb(61, 47, 20);
    public static final int WARNING_TEXT = Color.rgb(255, 205, 105);

    private static final int BG_LIGHT = Color.rgb(244, 246, 250);
    private static final int SURFACE_LIGHT = Color.rgb(255, 255, 255);
    private static final int SURFACE_2_LIGHT = Color.rgb(232, 236, 244);
    private static final int TEXT_LIGHT = Color.rgb(18, 22, 34);
    private static final int MUTED_LIGHT = Color.rgb(93, 101, 117);
    private static final int STROKE_LIGHT = Color.rgb(208, 215, 227);
    private static final int WARNING_BG_LIGHT = Color.rgb(255, 243, 214);
    private static final int WARNING_TEXT_LIGHT = Color.rgb(138, 83, 0);

    private Ui() {}

    static void pop(android.view.View view) {
        view.animate().cancel();
        view.setScaleX(.89f);
        view.setScaleY(.89f);
        view.animate().scaleX(1).scaleY(1).setDuration(260)
                .setInterpolator(new android.view.animation.OvershootInterpolator(1.35f)).start();
    }

    public static int accent(Context c) { return WakeStats.color(c, 0); }
    public static int accentEnd(Context c) { return WakeStats.color(c, 1); }

    public static boolean isDark(Context c) {
        return AppSettings.isDarkTheme(c);
    }

    public static int bg(Context c) { return isDark(c) ? BG : BG_LIGHT; }
    public static int surface(Context c) { return isDark(c) ? SURFACE : SURFACE_LIGHT; }
    public static int surface2(Context c) { return isDark(c) ? SURFACE_2 : SURFACE_2_LIGHT; }
    private static int mix(int base,int tint,float amount) {
        float keep=1f-amount;
        return Color.rgb(Math.round(Color.red(base)*keep+Color.red(tint)*amount),
                Math.round(Color.green(base)*keep+Color.green(tint)*amount),
                Math.round(Color.blue(base)*keep+Color.blue(tint)*amount));
    }

    public static int surfaceActive(Context c) {
        return mix(surface(c),accent(c),isDark(c)?.20f:.11f);
    }

    static void tintSwitch(android.widget.Switch sw) {
        Context c=sw.getContext();
        int[][] states={{android.R.attr.state_checked},{}};
        sw.setThumbTintList(new android.content.res.ColorStateList(states,
                new int[]{activeRepeatText(c),muted(c)}));
        sw.setTrackTintList(new android.content.res.ColorStateList(states,
                new int[]{mix(surface(c),accent(c),.48f),stroke(c)}));
    }
    public static int text(Context c) { return isDark(c) ? TEXT : TEXT_LIGHT; }
    public static int muted(Context c) { return isDark(c) ? MUTED : MUTED_LIGHT; }
    public static int disabledText(Context c) { return isDark(c) ? 0xFF777C89 : 0xFF9AA1B0; }
    public static int activeRepeatText(Context c) { return mix(accent(c),text(c),isDark(c)?.58f:.38f); }
    public static int stroke(Context c) { return isDark(c) ? STROKE : STROKE_LIGHT; }
    public static int warningBg(Context c) { return isDark(c) ? WARNING_BG : WARNING_BG_LIGHT; }
    public static int warningText(Context c) { return isDark(c) ? WARNING_TEXT : WARNING_TEXT_LIGHT; }

    public static int dp(Context c, int dp) {
        return Math.round(dp * c.getResources().getDisplayMetrics().density);
    }

    public static float dpF(Context c, float dp) {
        return dp * c.getResources().getDisplayMetrics().density;
    }

    public static GradientDrawable rounded(int color, float radiusDp, Context c) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(c, (int) radiusDp));
        return d;
    }

    public static GradientDrawable gradient(float radiusDp, Context c) {
        return gradient(accent(c), accentEnd(c), radiusDp, c);
    }

    public static GradientDrawable gradient(int start, int end, float radiusDp, Context c) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, new int[]{start, end});
        d.setCornerRadius(dp(c, (int) radiusDp));
        return d;
    }

    public static GradientDrawable softGradient(float radiusDp, Context c) {
        return gradient(0x33FFFFFF & accent(c), 0x33FFFFFF & accentEnd(c), radiusDp, c);
    }

    public static GradientDrawable outlined(int fill, int stroke, Context c) {
        return outlined(fill, stroke, 14, c);
    }

    public static GradientDrawable outlined(int fill, int stroke, float radiusDp, Context c) {
        GradientDrawable d = rounded(fill, radiusDp, c);
        d.setStroke(dp(c, 1), stroke);
        return d;
    }

    public static TextView text(Context c, String value, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(value);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setTypeface(Typeface.create("sans", bold ? Typeface.BOLD : Typeface.NORMAL));
        return t;
    }

    /** Geometric display style inspired by Zen Dots, using only Android system fonts. */
    public static TextView displayText(Context c, String value, float sp, int color) {
        TextView t = new TextView(c);
        t.setText(value);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.BOLD));
        if (Build.VERSION.SDK_INT >= 21) t.setLetterSpacing(0.055f);
        return t;
    }

    public static AlertDialog.Builder dialogBuilder(Context c) {
        int themeRes = isDark(c)
                ? android.R.style.Theme_Material_Dialog_Alert
                : android.R.style.Theme_Material_Light_Dialog_Alert;
        return new AlertDialog.Builder(c, themeRes) {
            @Override public AlertDialog show() {
                AlertDialog dialog=super.show();
                android.view.Window window=dialog.getWindow();
                if(window!=null) {
                    window.setBackgroundDrawable(rounded(surface(c),24,c));
                    window.setDimAmount(.58f);
                    window.setLayout(Math.min(dp(c,420),c.getResources().getDisplayMetrics().widthPixels-dp(c,32)),-2);
                }
                for(int which:new int[]{-1,-2,-3}) {
                    android.widget.Button b=dialog.getButton(which);
                    if(b==null) continue;
                    b.setAllCaps(false);
                    b.setMinHeight(dp(c,48));
                    b.setTextSize(14);
                    b.setPadding(dp(c,12),0,dp(c,12),0);
                    b.setTextColor(which==-1?android.graphics.Color.WHITE:which==-3?DANGER:text(c));
                    b.setBackground(which==-1?gradient(14,c):rounded(surface(c),14,c));
                }
                if(dialog.getListView()!=null) {
                    dialog.getListView().setDivider(null);
                    dialog.getListView().setPadding(dp(c,6),dp(c,6),dp(c,6),dp(c,6));
                }
                return dialog;
            }
        };
    }

    public static void applyWindowBars(Activity activity) {
        try {
            boolean dark = isDark(activity);
            int bgColor = bg(activity);
            activity.getWindow().setStatusBarColor(bgColor);
            activity.getWindow().setNavigationBarColor(bgColor);
            if (Build.VERSION.SDK_INT >= 30) {
                WindowInsetsController controller = activity.getWindow().getInsetsController();
                if (controller != null) {
                    int mask = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                            | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                    controller.setSystemBarsAppearance(dark ? 0 : mask, mask);
                }
            } else {
                int vis = activity.getWindow().getDecorView().getSystemUiVisibility();
                if (!dark) {
                    vis |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                    if (Build.VERSION.SDK_INT >= 26) vis |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                } else {
                    vis &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
                    if (Build.VERSION.SDK_INT >= 26) vis &= ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                }
                activity.getWindow().getDecorView().setSystemUiVisibility(vis);
            }
        } catch (Throwable e) {
            Log.w("NoChoiceAlarm", "Unable to apply window bars", e);
        }
    }

    /** Makes the editor respect the status bar/camera cutout instead of drawing behind it. */
    public static void showStatusBar(Activity activity) {
        try {
            applyWindowBars(activity);
            if (Build.VERSION.SDK_INT >= 30) {
                WindowInsetsController controller = activity.getWindow().getInsetsController();
                if (controller != null) controller.show(WindowInsets.Type.statusBars());
            } else {
                int vis = activity.getWindow().getDecorView().getSystemUiVisibility();
                vis &= ~View.SYSTEM_UI_FLAG_FULLSCREEN;
                vis |= View.SYSTEM_UI_FLAG_LAYOUT_STABLE;
                activity.getWindow().getDecorView().setSystemUiVisibility(vis);
            }
        } catch (Throwable e) {
            Log.w("NoChoiceAlarm", "Unable to show status bar", e);
        }
    }

    public static TextView chip(Context c, String value) {
        TextView t = text(c, value, 12, text(c), true);
        t.setGravity(android.view.Gravity.CENTER);
        t.setSingleLine(true);
        t.setEllipsize(TextUtils.TruncateAt.END);
        t.setPadding(dp(c, 10), dp(c, 7), dp(c, 10), dp(c, 7));
        t.setBackground(rounded(surface2(c), 14, c));
        return t;
    }

    /** Applies system-bar insets defensively so a vendor-specific WindowInsets issue cannot crash the app. */
    public static void applySystemBarInsets(View root, int baseLeftDp, int baseTopDp, int baseRightDp, int baseBottomDp) {
        final Context c = root.getContext();
        final int baseLeft = dp(c, baseLeftDp);
        final int baseTop = dp(c, baseTopDp);
        final int baseRight = dp(c, baseRightDp);
        final int baseBottom = dp(c, baseBottomDp);
        try {
            root.setOnApplyWindowInsetsListener((v, insets) -> {
                try {
                    int l, t, r, b;
                    if (Build.VERSION.SDK_INT >= 30) {
                        android.graphics.Insets bars = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                        l = bars.left; t = bars.top; r = bars.right; b = bars.bottom;
                    } else {
                        l = insets.getSystemWindowInsetLeft();
                        t = insets.getSystemWindowInsetTop();
                        r = insets.getSystemWindowInsetRight();
                        b = insets.getSystemWindowInsetBottom();
                    }
                    v.setPadding(baseLeft + l, baseTop + t, baseRight + r, baseBottom + b);
                } catch (Throwable e) {
                    Log.w("NoChoiceAlarm", "Unable to apply system bar insets", e);
                    v.setPadding(baseLeft, baseTop, baseRight, baseBottom);
                }
                return insets;
            });
            root.requestApplyInsets();
        } catch (Throwable e) {
            Log.w("NoChoiceAlarm", "Unable to register system bar insets", e);
            root.setPadding(baseLeft, baseTop, baseRight, baseBottom);
        }
    }

    /** Hides only the top status bar. Failure is non-fatal on customized Android builds. */
    public static void hideStatusBar(Activity activity) {
        try {
            applyWindowBars(activity);
            if (Build.VERSION.SDK_INT >= 30) {
                WindowInsetsController controller = activity.getWindow().getInsetsController();
                if (controller != null) {
                    controller.hide(WindowInsets.Type.statusBars());
                    controller.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                }
            } else {
                int lightFlags = isDark(activity) ? 0 : (View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
                        | (Build.VERSION.SDK_INT >= 26 ? View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR : 0));
                activity.getWindow().getDecorView().setSystemUiVisibility(
                        View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_STABLE | lightFlags);
            }
        } catch (Throwable e) {
            Log.w("NoChoiceAlarm", "Unable to hide status bar", e);
        }
    }

    /** Ringing/scanner screens are intentionally immersive; system bars remain reachable by swipe. */
    public static void enableImmersive(Activity activity) {
        try {
            if (Build.VERSION.SDK_INT >= 30) {
                WindowInsetsController controller = activity.getWindow().getInsetsController();
                if (controller != null) {
                    controller.hide(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
                    controller.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                }
            } else {
                activity.getWindow().getDecorView().setSystemUiVisibility(
                        View.SYSTEM_UI_FLAG_FULLSCREEN
                                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
            }
        } catch (Throwable e) {
            Log.w("NoChoiceAlarm", "Unable to enter immersive mode", e);
        }
    }

    public static void margin(View v, int l, int t, int r, int b) {
        ViewGroup.MarginLayoutParams p = (ViewGroup.MarginLayoutParams) v.getLayoutParams();
        p.setMargins(l, t, r, b);
        v.setLayoutParams(p);
    }
}
