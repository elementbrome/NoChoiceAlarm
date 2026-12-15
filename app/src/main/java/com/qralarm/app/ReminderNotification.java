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
    }

    static void show(Context c, AlarmModel a, long when) {
        NotificationManager manager = c.getSystemService(NotificationManager.class);
        NotificationChannel channel = new NotificationChannel(CHANNEL,
                c.getString(R.string.snooze), NotificationManager.IMPORTANCE_LOW);
        channel.setSound(null, null);
        channel.enableVibration(false);
        manager.createNotificationChannel(channel);
        if (!manager.areNotificationsEnabled() ||
                manager.getNotificationChannel(CHANNEL).getImportance() == NotificationManager.IMPORTANCE_NONE) return;

        Intent cancel = new Intent(c, AlarmReceiver.class).setAction(AlarmScheduler.CANCEL)
                .setData(Uri.parse("nochoice://reminder/" + a.id + "/" + when))
                .putExtra(AlarmScheduler.EXTRA_ALARM_ID, a.id)
                .putExtra(AlarmScheduler.DUE, when);
        PendingIntent action = PendingIntent.getBroadcast(c, 0, cancel, PendingIntent.FLAG_IMMUTABLE);
        String time = DateFormat.getTimeFormat(c).format(new Date(when));
        String label = a.label == null || a.label.trim().isEmpty() ? a.timeText() : a.label.trim();
        Notification n = new Notification.Builder(c, CHANNEL)
                .setSmallIcon(R.drawable.ic_alarm)
                .setContentTitle(c.getString(R.string.reminder_at, time))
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
