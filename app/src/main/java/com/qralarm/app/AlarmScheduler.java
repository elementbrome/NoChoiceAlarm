package com.qralarm.app;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import java.util.Calendar;
import java.util.List;

public final class AlarmScheduler {
    public static final String EXTRA_ALARM_ID = "alarm_id";
    public static final String EXTRA_SNOOZE = "is_snooze";

    private AlarmScheduler() {}

    public static void schedule(Context c, AlarmModel a) {
        cancelRegular(c, a.id);
        if (!a.enabled) return;
        long trigger = nextTrigger(a, System.currentTimeMillis());
        regularAt(c,a.id,trigger);
    }
    static void regularAt(Context c,long id,long trigger){
        scheduleAt(c,id,trigger,false);
        Checks.plan(c,id,trigger);
    }

    static final String DUE = "reminder_due";
    static final String CANCEL = "com.qralarm.app.CANCEL_REMINDER";
    static final String RECOVER = "com.qralarm.app.RECOVER";

    static long due(Context c, long id) {
        return c.getSharedPreferences(DUE, Context.MODE_PRIVATE).getLong(String.valueOf(id), 0);
    }

    public static void scheduleSnooze(Context c, AlarmModel alarm) {
        if (alarm.snoozeMinutes <= 0) return;
        long when = WakeRules.reminderDue(System.currentTimeMillis(), alarm.snoozeMinutes);
        alarm.checkSeconds=Checks.seconds(c,alarm.snoozeMinutes);
        Journal.event(c,"reminder scheduled "+when,alarm.id);
        if(due(c,alarm.id)!=0) cancelSnooze(c,alarm.id);
        c.getSharedPreferences(DUE, Context.MODE_PRIVATE).edit().putLong(String.valueOf(alarm.id), when).apply();
        rearm(c,alarm,when);
    }

    static void restoreReminders(Context c) {
        for (AlarmModel a : AlarmStore.all(c)) {
            long when = due(c, a.id);
            if (when == 0) continue;
            if (a.snoozeMinutes <= 0 || when < System.currentTimeMillis() - 60_000L) {
                cancelSnooze(c, a.id);
            } else {
                rearm(c,a,when);
            }
        }
    }

    static final String CHECK="com.qralarm.app.CHECK";
    private static Intent checkIntent(Context c,long id){
        return new Intent(c,AlarmReceiver.class).setAction(CHECK).setData(reminderUri(id))
                .putExtra(EXTRA_ALARM_ID,id);
    }

    // Re-arm an early delivery (for example after a wall-clock correction).
    static void rearm(Context c, AlarmModel a, long deadline) {
        scheduleAt(c,a.id,deadline,true);
        prepareCheck(c,a,deadline);
    }

    private static void prepareCheck(Context c,AlarmModel a,long deadline){
        long start=WakeRules.checkStart(deadline,a.checkSeconds);
        if(a.checkSeconds>0){
            if(start<=System.currentTimeMillis()){
                if(deadline>System.currentTimeMillis()) ReminderNotification.check(c,a,deadline);
                return;
            }
            setAlarm(c,checkIntent(c,a.id).putExtra(DUE,deadline),requestCode(a.id,true),start);
        }
        ReminderNotification.show(c,a,deadline);
    }

    public static void scheduleRecovery(Context c, long alarmId) {
        Intent recovery = new Intent(c, AlarmReceiver.class).setAction(RECOVER)
                .putExtra(EXTRA_ALARM_ID, alarmId);
        setAlarm(c, recovery, requestCode(alarmId, false), System.currentTimeMillis() + 2_000L);
    }

    private static void scheduleAt(Context c, long id, long when, boolean snooze) {
        Intent i = new Intent(c, AlarmReceiver.class).putExtra(EXTRA_ALARM_ID,id).putExtra(EXTRA_SNOOZE,snooze);
        i.putExtra(DUE,when);
        if (snooze) i.setData(reminderUri(id)).putExtra(DUE, when);
        setAlarm(c, i, requestCode(id, snooze), when);
    }

    private static void setAlarm(Context c, Intent i, int req, long when) {
        AlarmManager am = (AlarmManager)c.getSystemService(Context.ALARM_SERVICE);
        PendingIntent fire = PendingIntent.getBroadcast(c, req, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Intent show = new Intent(c, MainActivity.class);
        PendingIntent showPi = PendingIntent.getActivity(c, req ^ 0x11111111, show, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        try {
            am.setAlarmClock(new AlarmManager.AlarmClockInfo(when, showPi), fire);
        } catch (SecurityException e) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, when, fire);
        }
    }

    public static void cancelRegular(Context c, long id) {
        cancel(c,id,false);
        Checks.clear(c,id);
        Checks.prefs(c).edit().remove("due"+id).apply();
        Journal.event(c,"regular cleared",id);
    }
    public static void cancelSnooze(Context c, long id) {
        c.getSharedPreferences(DUE, Context.MODE_PRIVATE).edit().remove(String.valueOf(id)).apply();
        cancel(c,id,true);
        clearCheck(c,id);
        Checks.prefs(c).edit().remove("credit"+id).apply();
        Journal.event(c,"reminder cleared",id);
    }
    static void clearCheck(Context c,long id){
        PendingIntent check=PendingIntent.getBroadcast(c,requestCode(id,true),checkIntent(c,id),
                PendingIntent.FLAG_NO_CREATE|PendingIntent.FLAG_IMMUTABLE);
        if(check!=null){c.getSystemService(AlarmManager.class).cancel(check);check.cancel();}
        ReminderNotification.hide(c, id);
    }

    private static android.net.Uri reminderUri(long id) {
        return android.net.Uri.parse("nochoice://fire/" + id);
    }

    private static void cancel(Context c, long id, boolean snooze) {
        AlarmManager am = (AlarmManager)c.getSystemService(Context.ALARM_SERVICE);
        Intent i = new Intent(c, AlarmReceiver.class);
        if (snooze) i.setData(reminderUri(id));
        PendingIntent pi = PendingIntent.getBroadcast(c, requestCode(id,snooze), i, PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
        if (pi != null) { am.cancel(pi); pi.cancel(); }
    }

    public static void onRegularFired(Context c, AlarmModel a) {
        if (a.repeatMask == 0) {
            a.enabled = false;
            AlarmStore.save(c,a);
        } else {
            long trigger = nextTrigger(a, System.currentTimeMillis() + 60_000L);
            regularAt(c,a.id,trigger);
        }
    }

    public static void rescheduleAll(Context c) {
        List<AlarmModel> list = AlarmStore.all(c);
        for (AlarmModel a : list) if (a.enabled) schedule(c,a);
    }

    /** Text such as "Next alarm in 4 hours and 52 minutes", like the Android Clock app. */
    public static String timeUntilText(Context c, AlarmModel a) {
        long now = System.currentTimeMillis();
        return until(c,nextTrigger(a,now),now);
    }

    static String until(Context c,long when,long now){
        long diff = Math.max(0L, when - now);
        long totalMinutes = (diff + 59_999L) / 60_000L; // round up to the next minute
        if (totalMinutes < 1) return c.getString(R.string.next_alarm_in_less_than_minute);
        int days = (int)(totalMinutes / (24 * 60));
        int hours = (int)((totalMinutes / 60) % 24);
        int minutes = (int)(totalMinutes % 60);
        android.content.res.Resources r = c.getResources();
        java.util.List<String> parts = new java.util.ArrayList<>();
        if (days > 0) parts.add(r.getQuantityString(R.plurals.duration_days, days, days));
        if (hours > 0) parts.add(r.getQuantityString(R.plurals.duration_hours, hours, hours));
        if (minutes > 0) parts.add(r.getQuantityString(R.plurals.duration_minutes, minutes, minutes));
        String joined;
        if (parts.size() == 1) {
            joined = parts.get(0);
        } else {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < parts.size() - 1; i++) {
                if (i > 0) sb.append(", ");
                sb.append(parts.get(i));
            }
            joined = c.getString(R.string.duration_and, sb.toString(), parts.get(parts.size() - 1));
        }
        return c.getString(R.string.next_alarm_in, joined);
    }

    static String stamp(Context c,long time){
        return new java.text.SimpleDateFormat("EEE d MMM",AppLocale.uiLocale(c))
                .format(new java.util.Date(time))+" · "+ClockFormat.at(c,time);
    }

    static long day(long millis){
        return java.time.Instant.ofEpochMilli(millis).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toEpochDay();
    }

    static long skippedAt(AlarmModel a,long now){
        if(!a.enabled || a.repeatMask==0 || a.skipDay<0)return 0;
        long first=nextTrigger(a,now,false);
        return day(first)==a.skipDay?first:0;
    }

    public static long nextTrigger(AlarmModel a,long after){
        return nextTrigger(a,after,true);
    }

    private static long nextTrigger(AlarmModel a,long after,boolean respectSkip){
        java.time.ZoneId zone=java.time.ZoneId.systemDefault();
        java.time.LocalDate today=java.time.Instant.ofEpochMilli(after).atZone(zone).toLocalDate();
        // A weekly alarm can be 14 days away after skipping next week.
        for(int add=0;add<=14;add++){
            java.time.LocalDate date=today.plusDays(add);
            if(a.repeatMask!=0){
                int bit=date.getDayOfWeek().getValue()-1;
                if((a.repeatMask & (1<<bit))==0 || (respectSkip && a.skipDay==date.toEpochDay()))continue;
            }
            long time=date.atTime(a.hour,a.minute).atZone(zone).toInstant().toEpochMilli();
            if(time>after)return time;
        }
        throw new IllegalArgumentException("Invalid repeat mask");
    }

    private static int requestCode(long id, boolean snooze) {
        int x = (int)(id ^ (id >>> 32));
        x &= 0x3fffffff;
        if (snooze) x |= 0x40000000;
        return x;
    }
}
