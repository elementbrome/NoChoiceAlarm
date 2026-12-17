package com.qralarm.app;

import android.app.*;
import android.content.*;
import android.media.*;
import android.os.BatteryManager;

public final class BatteryGuard extends BroadcastReceiver {
    private static final int ID=40827;
    private static final String CHANNEL="battery_guard";
    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("global_options",Context.MODE_PRIVATE);
    }

    static void plan(Context c) { check(c,false); }

    @Override public void onReceive(Context c,Intent intent) { check(c,true); }

    private static void check(Context c,boolean inspect) {
        SharedPreferences p=prefs(c);
        AlarmManager manager=c.getSystemService(AlarmManager.class);
        PendingIntent tick=PendingIntent.getBroadcast(c,ID,new Intent(c,BatteryGuard.class),
                PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
        long now=System.currentTimeMillis(), due=Long.MAX_VALUE;
        if(p.getBoolean("battery",false)) {
            for(AlarmModel a:AlarmStore.all(c)) if(a.enabled)
                due=Math.min(due,AlarmScheduler.nextTrigger(a,now));
        }
        NotificationManager nm=c.getSystemService(NotificationManager.class);
        if(due==Long.MAX_VALUE) {
            manager.cancel(tick);
            nm.cancel(ID);
            return;
        }
        int hours=p.getInt("hours",8), limit=p.getInt("threshold",10);
        long start=due-hours*3600000L;
        if(p.getLong("lastWarning",0)==due) {
            manager.cancel(tick);
            return;
        }
        // Sleeping devices may defer checks. Never replace the actual alarm clock.
        long next=Math.max(start,now+1000);
        if(inspect && now>=start) {
            Intent state=c.registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if(state!=null) {
                int level=state.getIntExtra(BatteryManager.EXTRA_LEVEL,-1);
                int scale=state.getIntExtra(BatteryManager.EXTRA_SCALE,0);
                int percent=level>=0 && scale>0 ? (level*100+scale-1)/scale : -1;
                boolean draining=state.getIntExtra(BatteryManager.EXTRA_PLUGGED,-1)==0
                        && state.getIntExtra(BatteryManager.EXTRA_STATUS,0)==BatteryManager.BATTERY_STATUS_DISCHARGING;
                if(WakeRules.shouldWarn(now,due,hours,limit,percent,draining,p.getLong("lastWarning",0))
                        && AlarmService.getActiveAlarmId(c)<0 && warn(c,nm,percent,due)) {
                    p.edit().putLong("lastWarning",due).apply();
                    return;
                }
            }
            next=now+10*60000L;
        }
        if(next>=due) { manager.cancel(tick); return; }
        try {
            manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,next,tick);
        } catch(SecurityException denied) {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,next,tick);
        }
    }

    private static boolean warn(Context c,NotificationManager nm,int percent,long due) {
        if(!nm.areNotificationsEnabled()) return false;
        NotificationChannel channel=new NotificationChannel(CHANNEL,c.getString(R.string.battery_guard),
                NotificationManager.IMPORTANCE_HIGH);
        channel.enableVibration(true);
        channel.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
                new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build());
        nm.createNotificationChannel(channel);
        if(nm.getNotificationChannel(CHANNEL).getImportance()==NotificationManager.IMPORTANCE_NONE) return false;
        String time=android.text.format.DateFormat.getTimeFormat(c).format(new java.util.Date(due));
        String message=c.getString(R.string.battery_detail,time);
        Notification alert=new Notification.Builder(c,CHANNEL)
                .setSmallIcon(R.drawable.ic_alarm).setCategory(Notification.CATEGORY_ALARM)
                .setContentTitle(c.getString(R.string.battery_low,percent))
                .setContentText(message).setStyle(new Notification.BigTextStyle().bigText(message))
                .setContentIntent(PendingIntent.getActivity(c,ID,new Intent(c,MainActivity.class),PendingIntent.FLAG_IMMUTABLE))
                .setAutoCancel(true).setTimeoutAfter(Math.min(30000L,due-System.currentTimeMillis())).build();
        if(due<=System.currentTimeMillis()) return false;
        alert.flags|=Notification.FLAG_INSISTENT;
        try { nm.notify(ID,alert); return true; }
        catch(SecurityException denied) { return false; }
    }
}
