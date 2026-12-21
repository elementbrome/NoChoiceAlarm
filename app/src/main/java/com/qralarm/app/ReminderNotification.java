package com.qralarm.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.text.format.DateFormat;
import java.util.Date;

final class ReminderNotification {
    private static final String CHANNEL = "pending_reminders";
    private static final int ID = 9200;

    static void hide(Context c, long id) {
        c.getSystemService(NotificationManager.class).cancel(String.valueOf(id), ID);
        c.getSystemService(NotificationManager.class).cancel("check"+id, ID);
    }

    static void check(Context c,AlarmModel a,long deadline){
        NotificationManager nm=c.getSystemService(NotificationManager.class);
        Journal.event(c,"reminder check",a.id);
        String channel="wake_check_"+(a.vibrationEnabled?a.vibrationPattern:"quiet");
        NotificationChannel ch=new NotificationChannel(channel,c.getString(R.string.check_wake),NotificationManager.IMPORTANCE_HIGH);
        ch.setSound(null,null);
        if(a.vibrationEnabled)ch.setVibrationPattern(AlarmService.pattern(a));
        ch.enableVibration(a.vibrationEnabled);
        nm.createNotificationChannel(ch);

        Uri token=Uri.parse("nochoice://awake/"+a.id+"/"+deadline);
        Intent open=new Intent(c,WakeCheckActivity.class).setData(token)
                .putExtra(AlarmScheduler.EXTRA_ALARM_ID,a.id).putExtra(AlarmScheduler.DUE,deadline)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_NEW_DOCUMENT);
        boolean idle=AlarmService.getActiveAlarmId(c)<0;
        // A full-screen notification alone can become a silent tray entry on an unlocked phone.
        if(idle && c.getSystemService(android.os.PowerManager.class).isInteractive()
                && !c.getSystemService(android.app.KeyguardManager.class).isKeyguardLocked()){
            try { c.startActivity(open); }
            catch(SecurityException ignored){ /* Notification below remains actionable. */ }
        }
        if(!nm.areNotificationsEnabled())return;
        Intent cancel=new Intent(c,AlarmReceiver.class).setData(token).setAction(AlarmScheduler.CANCEL)
                .putExtra(AlarmScheduler.EXTRA_ALARM_ID,a.id).putExtra(AlarmScheduler.DUE,deadline);
        PendingIntent confirm=PendingIntent.getBroadcast(c,0,cancel,PendingIntent.FLAG_IMMUTABLE);
        PendingIntent screen=PendingIntent.getActivity(c,0,open,PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder builder=new Notification.Builder(c,channel)
                .setContentTitle(c.getString(R.string.still_awake))
                .setContentText(c.getString(R.string.reminder_at,ClockFormat.at(c,deadline)))
                .setSmallIcon(R.drawable.ic_alarm).setCategory(Notification.CATEGORY_ALARM)
                .setContentIntent(screen).setWhen(deadline).setUsesChronometer(true).setChronometerCountDown(true)
                .setTimeoutAfter(Math.max(1,deadline-System.currentTimeMillis()))
                .setVisibility(Notification.VISIBILITY_PUBLIC).setOngoing(true).setOnlyAlertOnce(true)
                .addAction(new Notification.Action.Builder(android.R.drawable.ic_menu_close_clear_cancel,
                        c.getString(R.string.awake),confirm).build());
        if(idle)builder.setFullScreenIntent(screen,true);
        builder.setShowWhen(true).setPriority(Notification.PRIORITY_MAX);
        try{
            if(nm.getNotificationChannel(channel).getImportance()==NotificationManager.IMPORTANCE_NONE)return;
            nm.notify("check"+a.id,ID,builder.build());
            nm.cancel(String.valueOf(a.id),ID);
        }catch(SecurityException ignored){ /* The alarm is already scheduled. */ }
    }

    static void show(Context c, AlarmModel a, long deadline) {
        long when=WakeRules.checkStart(deadline,a.checkSeconds);
        NotificationManager manager = c.getSystemService(NotificationManager.class);
        NotificationChannel channel = new NotificationChannel(CHANNEL,
                c.getString(R.string.snooze), NotificationManager.IMPORTANCE_LOW);
        channel.setSound(null, null);
        channel.enableVibration(false);
        manager.createNotificationChannel(channel);
        if (!manager.areNotificationsEnabled() ||
                manager.getNotificationChannel(CHANNEL).getImportance() == NotificationManager.IMPORTANCE_NONE) return;

        Intent cancel = new Intent(c, AlarmReceiver.class).setAction(AlarmScheduler.CANCEL)
                .setData(Uri.parse("nochoice://reminder/" + a.id + "/" + deadline))
                .putExtra(AlarmScheduler.EXTRA_ALARM_ID, a.id)
                .putExtra(AlarmScheduler.DUE, deadline);
        PendingIntent action = PendingIntent.getBroadcast(c, 0, cancel, PendingIntent.FLAG_IMMUTABLE);
        String time = ClockFormat.at(c,when);
        String label = a.label == null || a.label.trim().isEmpty() ? a.timeText(c) : a.label.trim();
        Notification n = new Notification.Builder(c, CHANNEL)
                .setSmallIcon(R.drawable.ic_alarm)
                .setContentTitle(c.getString(a.checkSeconds>0?R.string.check_at:R.string.reminder_at, time))
                .setContentText(label)
                .setWhen(when).setShowWhen(true).setUsesChronometer(true).setChronometerCountDown(true)
                .setOngoing(true).setOnlyAlertOnce(true)
                .addAction(new Notification.Action.Builder(android.R.drawable.ic_menu_close_clear_cancel,
                        c.getString(R.string.cancel_reminder), action).build())
                .build();
        try {
            manager.notify(String.valueOf(a.id), ID, n);
        } catch (SecurityException ignored) {
            // The reminder remains scheduled if notification permission was revoked.
        }
    }
}
