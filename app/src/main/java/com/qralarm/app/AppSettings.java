package com.qralarm.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;

/** Stores global user preferences such as theme, first day of week, and QR A4 print size. */
public final class AppSettings {
    public static final String THEME_DARK = "dark";
    public static final String THEME_LIGHT = "light";
    public static final String THEME_SYSTEM = "system";

    public static final int QR_SIZE_SMALL_MM = 30;
    public static final int QR_SIZE_MEDIUM_MM = 60;
    public static final int QR_SIZE_LARGE_MM = 90;

    public static final String FEEDBACK_EMAIL = "elementbrome@gmail.com";

    private static final String PREFS = "app_settings";
    private static final String KEY_THEME = "theme_mode";
    private static final String KEY_FIRST_DAY_BIT = "first_day_bit";
    private static final String KEY_QR_PRINT_MM = "qr_print_mm";

    private AppSettings() {}

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static String getThemeMode(Context context) {
        String mode = prefs(context).getString(KEY_THEME, THEME_SYSTEM);
        if (THEME_LIGHT.equals(mode) || THEME_SYSTEM.equals(mode)) return mode;
        return THEME_DARK;
    }

    public static void setThemeMode(Context context, String mode) {
        String normalized = THEME_LIGHT.equals(mode) || THEME_SYSTEM.equals(mode) ? mode : THEME_DARK;
        prefs(context).edit().putString(KEY_THEME, normalized).apply();
    }

    public static boolean isDarkTheme(Context context) {
        String mode = getThemeMode(context);
        if (THEME_DARK.equals(mode)) return true;
        if (THEME_LIGHT.equals(mode)) return false;
        int nightMode = context.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return nightMode != Configuration.UI_MODE_NIGHT_NO;
    }

    /** Bit index in AlarmModel.repeatMask (0=Monday .. 6=Sunday). Default is 0 (Monday). */
    public static int getFirstDayBit(Context context) {
        int bit = prefs(context).getInt(KEY_FIRST_DAY_BIT, 0);
        return bit >= 0 && bit < 7 ? bit : 0;
    }

    public static void setFirstDayBit(Context context, int bit) {
        int normalized = bit >= 0 && bit < 7 ? bit : 0;
        prefs(context).edit().putInt(KEY_FIRST_DAY_BIT, normalized).apply();
    }

    public static int getQrPrintSizeMm(Context context) {
        int mm = prefs(context).getInt(KEY_QR_PRINT_MM, QR_SIZE_MEDIUM_MM);
        if (mm == QR_SIZE_SMALL_MM || mm == QR_SIZE_LARGE_MM) return mm;
        return QR_SIZE_MEDIUM_MM;
    }

    public static void setQrPrintSizeMm(Context context, int sizeMm) {
        int normalized = sizeMm == QR_SIZE_SMALL_MM || sizeMm == QR_SIZE_LARGE_MM ? sizeMm : QR_SIZE_MEDIUM_MM;
        prefs(context).edit().putInt(KEY_QR_PRINT_MM, normalized).apply();
    }
}
