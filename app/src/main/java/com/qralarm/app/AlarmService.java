package com.qralarm.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.os.VibratorManager;
import android.util.Log;

public class AlarmService extends Service {
    public static final String ACTION_START = "com.qralarm.app.START_ALARM";
    public static final String ACTION_STOP = "com.qralarm.app.STOP_ALARM";
    public static final String EXTRA_TEST = "alarm_test_mode";
    public static final String EXTRA_ALARM_JSON = "alarm_json";

    private static final String CHANNEL = "ringing_alarm";
    private static final int NOTIFICATION_ID = 9001;
    static final String ACTIVE_PREF = "active_alarm";

    private MediaPlayer player;
    private static AlarmService running;
    private AlarmModel waiting;
    private final Runnable fallback=this::normalRing;

    private void normalRing() {
        volumeHandler.removeCallbacks(fallback);
        if(waiting==null) return;
        AlarmModel alarm=waiting;
        waiting=null;
        startSound(alarm);
        startVibration(alarm);
    }

    static boolean videoReady(long id,boolean test,boolean ready) {
        AlarmService s=running;
        if(s==null || s.activeId!=id || s.activeTest!=test || s.waiting==null) return false;
        if(ready) {
            s.volumeHandler.removeCallbacks(s.fallback);
        } else s.normalRing();
        return true;
    }
    private Vibrator vibrator;
    private PowerManager.WakeLock serviceWakeLock;
    private long activeId = -1;
    private boolean activeTest;
    static final String RING_TIME = "ring_time";
    private final Handler volumeHandler = new Handler(Looper.getMainLooper());
    private Runnable volumeRamp;

    public static long getActiveAlarmId(Context c) {
        return c.getSharedPreferences(ACTIVE_PREF,Context.MODE_PRIVATE).getLong("id",-1);
    }

    public static boolean isReminder(Context c, long id) {
        return id >= 0 && getActiveAlarmId(c) == id &&
                c.getSharedPreferences(ACTIVE_PREF, MODE_PRIVATE).getBoolean("reminder", false);
    }

    @Override public void onCreate() {
        super.onCreate();
        running=this;
        createChannel();
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            stopRinging();
            stopSelf();
            return START_NOT_STICKY;
        }

        boolean test = intent != null && intent.getBooleanExtra(EXTRA_TEST,false);
        String json = intent == null ? "" : intent.getStringExtra(EXTRA_ALARM_JSON);
        long id = intent == null
                ? getSharedPreferences(ACTIVE_PREF,MODE_PRIVATE).getLong("id",-1)
                : intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID,-1);

        AlarmModel alarm = null;
        if (test && json != null && !json.isEmpty()) alarm = AlarmModel.fromJsonString(json);
        if (alarm == null && id >= 0) alarm = AlarmStore.get(this,id);
        if (alarm == null) {
            AlarmReceiver.releaseWakeLock();
            stopSelf();
            return START_NOT_STICKY;
        }

        // Si un nouveau réveil remplace un test ou une sonnerie précédente, libérer proprement les ressources.
        stopPlayer();
        stopRamp();
        if (vibrator != null) vibrator.cancel();

        acquireServiceWakeLock();

        boolean reminder = !test && (intent == null ? isReminder(this, id)
                : intent.getBooleanExtra(AlarmScheduler.EXTRA_SNOOZE, false));
        if (reminder) alarm.applyReminderMode();
        android.content.SharedPreferences state = getSharedPreferences(ACTIVE_PREF, MODE_PRIVATE);
        long ringTime = reminder && isReminder(this, id)
                ? state.getLong(RING_TIME, System.currentTimeMillis()) : System.currentTimeMillis();
        volumeHandler.removeCallbacks(fallback);
        waiting=null;
        activeId = alarm.id;
        activeTest = test;
        if (!test) {
            state.edit().putLong("id", alarm.id).putBoolean("reminder", reminder)
                    .putLong(RING_TIME, ringTime).apply();
        }

        Intent open = buildRingIntent(alarm, test, json)
                .putExtra(AlarmScheduler.EXTRA_SNOOZE, reminder)
                .putExtra(RING_TIME, ringTime);
        Notification notification = buildNotification(alarm, test, open);
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
        } else {
            startForeground(NOTIFICATION_ID, notification);
        }
        waiting=alarm;
        // Never leave a hidden or unreadable video as the only alarm.
        if (!reminder && alarm.showVideo(this)) volumeHandler.postDelayed(fallback,5000);
        else normalRing();
        if (!test) {
            try { startActivity(open); } catch (Throwable ignored) {}
        }
        AlarmReceiver.releaseWakeLock();
        return test ? START_NOT_STICKY : START_STICKY;
    }

    private void createChannel() {
        NotificationChannel ch = new NotificationChannel(CHANNEL, getString(R.string.ringing_channel_name), NotificationManager.IMPORTANCE_HIGH);
        ch.setDescription(getString(R.string.ringing_channel_description));
        ch.setSound(null, null);
        ch.enableVibration(false);
        ch.setLockscreenVisibility(Notification.VISIBILITY_PUBLIC);
        ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(ch);
    }

    private Intent buildRingIntent(AlarmModel a, boolean test, String json) {
        Intent open = new Intent(this, RingActivity.class)
                .putExtra(AlarmScheduler.EXTRA_ALARM_ID, a.id)
                .putExtra(EXTRA_TEST, test)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        if (test && json != null) open.putExtra(EXTRA_ALARM_JSON, json);
        return open;
    }

    private Notification buildNotification(AlarmModel a, boolean test, Intent open) {
        PendingIntent pi = PendingIntent.getActivity(
                this,
                test ? 78 : 77,
                open,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        String baseTitle = a.label == null || a.label.trim().isEmpty() ? getString(R.string.default_alarm_label) : a.label.trim();
        if (open.getBooleanExtra(AlarmScheduler.EXTRA_SNOOZE, false)) {
            baseTitle = getString(R.string.snooze) + " · " + baseTitle;
        }
        String instruction;
        if (!a.hasAnyChallenge()) instruction = getString(R.string.ring_instruction_swipe);
        else if (a.usesMemory() || a.usesLight() || (a.wakeModeMask & AlarmModel.EXTRA) != 0) instruction = a.modeChipText(this);
        else if (a.usesDraw()) instruction = a.usesQr() || a.usesMath()
                ? a.modeChipText(this) : getString(R.string.ring_instruction_draw);
        else if (a.usesQr() && a.usesMath()) instruction = getString(R.string.ring_instruction_qr_math);
        else if (a.usesQr()) instruction = getString(R.string.ring_instruction_qr);
        else instruction = getString(R.string.ring_instruction_math);

        String displayTime = open.getBooleanExtra(AlarmScheduler.EXTRA_SNOOZE, false)
                ? android.text.format.DateFormat.getTimeFormat(this).format(
                        new java.util.Date(open.getLongExtra(RING_TIME, System.currentTimeMillis())))
                : a.timeText();
        Notification.Builder builder = new Notification.Builder(this,CHANNEL)
                .setSmallIcon(R.drawable.ic_alarm)
                .setContentTitle((test ? getString(R.string.test_prefix) : "") + baseTitle + " · " + displayTime)
                .setContentText(instruction)
                .setCategory(Notification.CATEGORY_ALARM)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setOngoing(true)
                .setAutoCancel(false)
                .setContentIntent(pi);
        if (!test) builder.setFullScreenIntent(pi,true);
        return builder.build();
    }

    private void startSound(AlarmModel a) {
        stopPlayer();
        Uri uri = null;
        try {
            if (a.soundUri != null && !a.soundUri.isEmpty()) uri = BuiltInSounds.resolveUri(this, a.soundUri);
            if (uri == null) uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
            if (uri == null) uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);

            player = new MediaPlayer();
            player.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build());
            player.setWakeMode(this, PowerManager.PARTIAL_WAKE_LOCK);
            player.setDataSource(this,uri);
            player.setLooping(true);
            player.prepare();
            applyVolumeAndStart(a);
        } catch (Exception e) {
            Log.e("NoChoiceAlarm","Impossible de lire le son choisi",e);
            try {
                Uri fallback = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
                player = new MediaPlayer();
                player.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build());
                player.setDataSource(this,fallback);
                player.setLooping(true);
                player.prepare();
                applyVolumeAndStart(a);
            } catch (Exception ignored) {}
        }
    }

    private void applyVolumeAndStart(AlarmModel a) {
        float target = Math.max(0f,Math.min(1f,a.volumePercent/100f));
        if (a.volumeRampSeconds <= 0) {
            player.setVolume(target,target);
            player.start();
            return;
        }

        player.setVolume(0f,0f);
        player.start();
        long started = System.currentTimeMillis();
        long duration = a.volumeRampSeconds * 1000L;
        volumeRamp = new Runnable() {
            @Override public void run() {
                if (player == null) return;
                float fraction = Math.min(1f,(System.currentTimeMillis()-started)/(float)duration);
                float now = target * fraction;
                try { player.setVolume(now,now); } catch(Exception ignored) { return; }
                if (fraction < 1f) volumeHandler.postDelayed(this,250);
            }
        };
        volumeHandler.post(volumeRamp);
    }

    private void startVibration(AlarmModel alarm) {
        if (!alarm.vibrationEnabled) {
            if (vibrator != null) vibrator.cancel();
            vibrator = null;
            return;
        }

        try {
            if (Build.VERSION.SDK_INT >= 31) {
                VibratorManager manager = (VibratorManager) getSystemService(Context.VIBRATOR_MANAGER_SERVICE);
                vibrator = manager == null ? null : manager.getDefaultVibrator();
            } else {
                vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
            }

            if (vibrator != null && vibrator.hasVibrator()) {
                long[] pattern = switch (alarm.vibrationPattern) {
                    case 1 -> new long[]{0, 160, 120, 160, 1100};
                    case 2 -> new long[]{0, 120, 120, 120, 120, 520, 900};
                    case 3 -> new long[]{0, 1200, 850};
                    default -> new long[]{0, 700, 350, 700, 350};
                };
                VibrationEffect effect = VibrationEffect.createWaveform(pattern,0);
                AudioAttributes vibrationAttributes = new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build();
                vibrator.vibrate(effect, vibrationAttributes);
            }
        } catch (Throwable e) {
            Log.w("NoChoiceAlarm","Impossible d’activer la vibration",e);
        }
    }

    private void stopRamp() {
        if (volumeRamp != null) volumeHandler.removeCallbacks(volumeRamp);
        volumeRamp=null;
    }

    private void stopPlayer() {
        stopRamp();
        if (player != null) {
            try { player.stop(); } catch (Exception ignored) {}
            try { player.release(); } catch (Exception ignored) {}
            player = null;
        }
    }

    private void acquireServiceWakeLock() {
        try {
            if (serviceWakeLock == null) {
                PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
                if (pm != null) {
                    serviceWakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "NoChoiceAlarm:AlarmService");
                    serviceWakeLock.setReferenceCounted(false);
                }
            }
            if (serviceWakeLock != null && !serviceWakeLock.isHeld()) serviceWakeLock.acquire(10 * 60_000L);
        } catch (Throwable ignored) {}
    }

    private void releaseServiceWakeLock() {
        try {
            if (serviceWakeLock != null && serviceWakeLock.isHeld()) serviceWakeLock.release();
        } catch (Throwable ignored) {}
    }

    private void stopRinging() {
        volumeHandler.removeCallbacks(fallback);
        waiting=null;
        stopPlayer();
        if (vibrator != null) vibrator.cancel();
        vibrator = null;
        releaseServiceWakeLock();
        AlarmReceiver.releaseWakeLock();
        getSharedPreferences(ACTIVE_PREF,MODE_PRIVATE).edit().remove("id").remove("reminder").apply();
        activeId = -1;
        activeTest=false;
        stopForeground(STOP_FOREGROUND_REMOVE);
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm != null) nm.cancel(NOTIFICATION_ID);
    }

    @Override public void onDestroy() {
        if(running==this) running=null;
        stopRinging();
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
