package com.qralarm.app;

import android.content.Context;
import android.net.Uri;

/** Catalog of built-in alarm ringtones bundled in res/raw. */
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
            new Entry("bells_before_sunrise_lofi", R.string.lofi0),
            new Entry("paper_lantern_rain_lofi", R.string.lofi1),
            new Entry("moon_through_bamboo_lofi", R.string.lofi2),
            new Entry("embers_after_midnight_lofi", R.string.lofi3),
            new Entry("misty_mountain_sunrise_lofi", R.string.misty184),
            new Entry("warm_constellations_lofi", R.string.warm184),
            new Entry("blinds_and_headlights_lofi", R.string.blinds184),
    };

    static int gate(int index){
        int slot=index-6;
        return slot>=0 && slot<Unlocks.LEVELS[3].length ? Unlocks.LEVELS[3][slot] : 0;
    }
    static boolean available(Context c,int index){
        return gate(index)<=WakeRules.level(WakeStats.visibleDays(c));
    }

    static int availableCount(Context c) {
        int level=WakeRules.level(WakeStats.visibleDays(c));
        int count=ALL.length-Unlocks.LEVELS[3].length;
        for(int gate:Unlocks.LEVELS[3]) if(level>=gate) count++;
        return count;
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
