package com.qralarm.app;

import android.content.Context;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.Locale;

public class AlarmModel {
    public static final int MODE_QR = 1;
    public static final int MODE_MATH = 2;
    public static final int MODE_DRAW = 4;
    public static final int MODE_MEMORY = 8;
    public static final int MODE_LIGHT = 16;
    static final int ROTATION = 32, STROOP = 64, MIRROR = 128, SMILE = 256;
    static final int EXTRA = ROTATION | STROOP | MIRROR | SMILE;
    static final int[] TITLES = {R.string.rotation, R.string.stroop, R.string.mirror, R.string.smile};
    static final int[] HELP = {R.string.rotation_help, R.string.stroop_help, R.string.mirror_help, R.string.smile_help};
    final int[] levels = new int[4];
    private static final int ALL_MODES = MODE_QR | MODE_MATH | MODE_DRAW | MODE_MEMORY | MODE_LIGHT | EXTRA;
    public int memoryLevel;
    int checkSeconds;
    boolean shuffle;
    String order="";
    MathOptions math=new MathOptions();

    java.util.List<Integer> sequence() {
        java.util.List<Integer> result=new java.util.ArrayList<>();
        for (char digit:order.toCharArray()) {
            if (digit<'0'||digit>'8') continue;
            int bit=1<<(digit-'0');
            if ((wakeModeMask&bit)!=0 && !result.contains(bit)) result.add(bit);
        }
        for(int bit=1;bit<=SMILE;bit<<=1)
            if ((wakeModeMask&bit)!=0 && !result.contains(bit)) result.add(bit);
        return result;
    }

    void setSequence(java.util.List<Integer> bits) {
        StringBuilder out=new StringBuilder();
        for(int bit:bits) out.append(Integer.numberOfTrailingZeros(bit));
        order=out.toString();
    }

    static int titleFor(int bit) {
        return switch(bit) {
            case MODE_QR -> R.string.mode_qr;
            case MODE_DRAW -> R.string.mode_draw;
            case MODE_MEMORY -> R.string.mode_memory;
            case MODE_LIGHT -> R.string.mode_light;
            case MODE_MATH -> R.string.mode_math;
            default -> TITLES[Integer.numberOfTrailingZeros(bit)-5];
        };
    }

    public static final String MATH_EASY = "easy";
    public static final String MATH_HARD = "hard";
    public static final String MATH_BRUTAL = "brutal";

    public long id;
    public int hour;
    public int minute;
    public String label = "";
    public int repeatMask = 0;
    public String soundUri = "";
    public String soundName = "System alarm";
    public int snoozeMinutes = 0;
    public boolean snoozeSameMode = true;
    public int vibrationPattern;

    public void applyReminderMode() {
        if (!snoozeSameMode) wakeModeMask = 0;
    }
    public boolean enabled = true;
    long skipDay = -1; // local epoch day: follows the alarm across time zones
    boolean pausedByGroup;

    public int wakeModeMask = 0;
    public String mathDifficulty = MATH_EASY;
    public int drawTargetCount = 1;
    public boolean useGlobalQr = true;
    public String customQrToken = "";
    public int volumePercent = 50;
    public int volumeRampSeconds = 0;
    public boolean vibrationEnabled = false;

    public JSONObject toJson() throws JSONException {
        JSONObject o = new JSONObject();
        o.put("id", id);
        o.put("mathOptions",math.json());
        o.put("sequence",order);
        o.put("shuffle",shuffle);
        o.put("checkSeconds",checkSeconds);
        o.put("hour", hour);
        o.put("minute", minute);
        o.put("label", label == null ? "" : label);
        o.put("repeatMask", repeatMask);
        o.put("soundUri", soundUri == null ? "" : soundUri);
        o.put("soundName", soundName == null || soundName.trim().isEmpty() ? "System alarm" : soundName);
        o.put("snoozeMinutes", snoozeMinutes);
        o.put("snoozeSameMode", snoozeSameMode);
        o.put("vibrationPattern", vibrationPattern);
        o.put("enabled", enabled);
        o.put("skipDay",skipDay);
        o.put("pausedByGroup",pausedByGroup);
        o.put("wakeModeMask", wakeModeMask);
        o.put("mathDifficulty", mathDifficulty == null ? MATH_EASY : mathDifficulty);
        for (int i=0;i<levels.length;i++) o.put("level_" + (ROTATION << i), levels[i]);
        o.put("memoryLevel", memoryLevel);
        o.put("drawTargetCount", normalizeDrawCount(drawTargetCount));
        o.put("useGlobalQr", useGlobalQr);
        o.put("customQrToken", customQrToken == null ? "" : customQrToken);
        o.put("volumePercent", volumePercent);
        o.put("volumeRampSeconds", volumeRampSeconds);
        o.put("vibrationEnabled", vibrationEnabled);
        return o;
    }

    public static AlarmModel fromJson(JSONObject o) {
        AlarmModel a = new AlarmModel();
        a.id = o.optLong("id", System.currentTimeMillis());
        a.hour = clamp(o.optInt("hour", 7),0,23);
        a.minute = clamp(o.optInt("minute", 0),0,59);
        a.label = o.optString("label", "");
        a.repeatMask = o.optInt("repeatMask", 0) & 127;
        a.soundUri = o.optString("soundUri", "");
        a.soundUri=a.soundUri.replace("/raw/alarm_breakers","/raw/bells_before_sunrise_lofi")
                .replace("/raw/alarm_ratchet","/raw/bells_before_sunrise_lofi");
        a.soundName = o.optString("soundName", a.soundUri.isEmpty() ? "System alarm" : "Custom sound");
        a.snoozeMinutes = clamp(o.optInt("snoozeMinutes", 0), 0, 60);
        a.snoozeSameMode = o.optBoolean("snoozeSameMode", true);
        a.vibrationPattern = clamp(o.optInt("vibrationPattern", 0), 0, 3);
        a.enabled = o.optBoolean("enabled", true);
        a.skipDay=o.optLong("skipDay",-1);
        a.pausedByGroup=o.optBoolean("pausedByGroup",false);
        a.wakeModeMask = o.optInt("wakeModeMask", MODE_QR) & ALL_MODES;
        a.mathDifficulty = o.optString("mathDifficulty", MATH_EASY);
        for (int i=0;i<a.levels.length;i++) a.levels[i] = clamp(o.optInt("level_" + (ROTATION << i), 0), 0, 2);
        if(!o.has("mathOptions") && MATH_EASY.equals(a.mathDifficulty)) a.mathDifficulty="normal";
        a.math=new MathOptions(o.optJSONObject("mathOptions"));
        a.order=o.optString("sequence","");
        a.shuffle=o.optBoolean("shuffle");
        a.checkSeconds=WakeRules.checkDuration(a.snoozeMinutes>0?a.snoozeMinutes:5,
                clamp(o.optInt("checkSeconds"),0,120));
        a.memoryLevel = clamp(o.optInt("memoryLevel", 0), 0, 2);
        a.drawTargetCount = normalizeDrawCount(o.optInt("drawTargetCount", 1));
        a.useGlobalQr = o.optBoolean("useGlobalQr", true);
        a.customQrToken = o.optString("customQrToken", o.optString("qrToken", ""));
        a.volumePercent = clamp(o.optInt("volumePercent", 50), 0, 100);
        a.volumeRampSeconds = normalizeRamp(o.optInt("volumeRampSeconds", 0));
        a.vibrationEnabled = o.optBoolean("vibrationEnabled", false);
        return a;
    }

    public static AlarmModel fromJsonString(String raw) {
        try { return fromJson(new JSONObject(raw)); }
        catch (Exception e) { return null; }
    }

    public String toJsonString() {
        try { return toJson().toString(); }
        catch (Exception e) { return ""; }
    }

    public String timeText(Context c) { return ClockFormat.time(c,hour,minute); }

    public String timeText() {
        return String.format(Locale.ROOT, "%02d:%02d", hour, minute);
    }

    public String repeatText(Context context) {
        if (repeatMask == 0) return context.getString(R.string.repeat_once);
        if (repeatMask == 0b1111111) return context.getString(R.string.repeat_every_day);
        String[] names = context.getResources().getStringArray(R.array.repeat_day_short);
        int startBit = AppSettings.getFirstDayBit(context);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 7; i++) {
            int bit = (startBit + i) % 7;
            if ((repeatMask & (1 << bit)) != 0) {
                if (sb.length() > 0) sb.append(" · ");
                sb.append(names[bit]);
            }
        }
        return sb.toString();
    }

    public boolean usesQr() { return (wakeModeMask & MODE_QR) != 0; }
    public boolean usesMath() { return (wakeModeMask & MODE_MATH) != 0; }
    public boolean usesDraw() { return (wakeModeMask & MODE_DRAW) != 0; }
    public boolean usesMemory() { return (wakeModeMask & MODE_MEMORY) != 0; }
    public boolean usesLight() { return (wakeModeMask & MODE_LIGHT) != 0; }
    public boolean hasAnyChallenge() { return (wakeModeMask & ALL_MODES) != 0; }

    public String modeChipText(Context context) {
        if (!hasAnyChallenge()) return context.getString(R.string.mode_swipe);
        StringBuilder sb = new StringBuilder();
        for(int bit:sequence()) {
            if(sb.length()>0) sb.append(" + ");
            sb.append(context.getString(titleFor(bit)));
        }
        return sb.toString();
    }

    public String snoozeChipText(Context context) {
        return snoozeMinutes <= 0
                ? context.getString(R.string.snooze_off_chip)
                : context.getString(R.string.snooze_minutes_chip, snoozeMinutes);
    }

    public String soundChipText(Context context) {
        if (soundUri == null || soundUri.isEmpty()) return context.getString(R.string.system_alarm);
        String builtIn = BuiltInSounds.displayName(context, soundUri);
        if (builtIn != null) return builtIn;
        if (soundName == null || soundName.trim().isEmpty() || "Custom sound".equals(soundName)) {
            return context.getString(R.string.custom_sound);
        }
        return soundName.trim();
    }

    public String mathDifficultyLabel(Context context) {
        if ("normal".equals(mathDifficulty)) return context.getString(R.string.normal_level);
        if ("custom".equals(mathDifficulty)) return context.getString(R.string.custom_level);
        if (MATH_HARD.equals(mathDifficulty)) return context.getString(R.string.difficulty_hard);
        if (MATH_BRUTAL.equals(mathDifficulty)) return context.getString(R.string.difficulty_brutal);
        return context.getString(R.string.difficulty_easy);
    }

    private static int clamp(int v, int min, int max) { return Math.max(min, Math.min(max, v)); }
    private static int normalizeRamp(int seconds) {
        return seconds == 30 || seconds == 60 || seconds == 90 || seconds == 120 ? seconds : 0;
    }
    public static int normalizeDrawCount(int count) {
        return count == 3 || count == 5 ? count : 1;
    }
}
