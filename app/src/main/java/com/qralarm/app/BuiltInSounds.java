package com.qralarm.app;

import android.content.Context;
import android.net.Uri;

/** Catalog of built-in open-source alarm ringtones bundled in res/raw. */
public final class BuiltInSounds {
    public static final class Entry {
        public final String rawName;
        public final int nameResId;

        Entry(String rawName, int nameResId) {
            this.rawName = rawName;
            this.nameResId = nameResId;
        }

        public String uriString(Context context) {
            return "android.resource://" + context.getPackageName() + "/raw/" + rawName;
        }
    }

    public static final Entry[] ALL = {
            new Entry("alarm_gentle_chime", R.string.sound_gentle_chime),
            new Entry("alarm_digital_pulse", R.string.sound_digital_pulse),
            new Entry("alarm_radar_sonar", R.string.sound_radar_sonar),
            new Entry("alarm_morning_arpeggio", R.string.sound_morning_arpeggio),
            new Entry("alarm_zen_bells", R.string.sound_zen_bells),
            new Entry("alarm_classic_ring", R.string.sound_classic_ring),
            new Entry("alarm_breakers", R.string.breakers),
            new Entry("alarm_ratchet", R.string.ratchet),
    };

    static int availableCount(Context c) {
        int level=WakeRules.level(WakeStats.visibleDays(c));
        return ALL.length-2+(level>=WakeRules.BONUS_LEVEL[0]?1:0)+(level>=WakeRules.BONUS_LEVEL[3]?1:0);
    }

    private BuiltInSounds() {}

    public static int indexOfUri(Context context, String uri) {
        if (uri == null || uri.isEmpty()) return -1;
        for (int i = 0; i < ALL.length; i++) {
            if (ALL[i].uriString(context).equals(uri)) return i;
            if (uri.endsWith("/raw/" + ALL[i].rawName)) return i;
        }
        return -1;
    }

    public static String displayName(Context context, String uri) {
        int idx = indexOfUri(context, uri);
        if (idx >= 0) return context.getString(ALL[idx].nameResId);
        return null;
    }

    public static Uri resolveUri(Context context, String uriString) {
        int idx = indexOfUri(context, uriString);
        if (idx >= 0) {
            return Uri.parse(ALL[idx].uriString(context));
        }
        return Uri.parse(uriString);
    }
}
