package com.qralarm.app;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.os.Build;

final class Checks {
    static final String EARLY="com.qralarm.app.EARLY", YES="com.qralarm.app.YES";
    static SharedPreferences prefs(Context c){return c.getSharedPreferences("checks182",0);}
    static boolean enabled(Context c){return prefs(c).getBoolean("enabled",false);}
    static int seconds(Context c,int minutes){return enabled(c)?WakeRules.reminderSeconds(minutes):0;}
    static boolean remindersOnly(Context c){return prefs(c).getBoolean("remindersOnly",false);}
    static boolean mainEnabled(Context c){return enabled(c)&&!remindersOnly(c);}
    static void scope(Context c,boolean only){
        if(remindersOnly(c)==only)return;
        prefs(c).edit().putBoolean("remindersOnly",only).apply();
        for(AlarmModel a:AlarmStore.all(c)){
            long when=regular(c,a.id);
            clear(c,a.id);
            if(mainEnabled(c)&&a.enabled&&when>System.currentTimeMillis())plan(c,a.id,when);
        }
    }
    static int sound(Context c){return prefs(c).getInt("audio",0);}
    static void migrate(Context c){
        if(prefs(c).contains("enabled"))return;
        boolean on=false;
        try{
            org.json.JSONArray list=new org.json.JSONArray(c.getSharedPreferences("qr_alarm_store",0).getString("alarms","[]"));
            for(int i=0;i<list.length();i++){
                org.json.JSONObject o=list.getJSONObject(i);
                if(o.optInt("checkSeconds")>0 && o.optInt("snoozeMinutes")>0)on=true;
            }
        }catch(org.json.JSONException ignored){}
        prefs(c).edit().putBoolean("enabled",on).apply();
    }
    static void change(Context c,boolean on){
        prefs(c).edit().putBoolean("enabled",on).apply();
        for(AlarmModel a:AlarmStore.all(c)){
            long when=regular(c,a.id);
            clear(c,a.id);
            if(on && a.enabled && when>System.currentTimeMillis())plan(c,a.id,when);
            AlarmScheduler.clearCheck(c,a.id);
        }
        AlarmScheduler.restoreReminders(c);
    }
    static long regular(Context c,long id){return prefs(c).getLong("due"+id,0);}
    private static Intent signal(Context c,long id){
        return new Intent(c,AlarmReceiver.class).setAction(EARLY).setData(Uri.parse("nca://early/"+id))
                .putExtra(AlarmScheduler.EXTRA_ALARM_ID,id);
    }
    static void clear(Context c,long id){
        PendingIntent p=PendingIntent.getBroadcast(c,0,signal(c,id),PendingIntent.FLAG_NO_CREATE|PendingIntent.FLAG_IMMUTABLE);
        if(p!=null){c.getSystemService(AlarmManager.class).cancel(p);p.cancel();}
        c.getSystemService(NotificationManager.class).cancel("early"+id,182);
    }
    static void plan(Context c,long id,long at){
        prefs(c).edit().putLong("due"+id,at).apply();
        Journal.event(c,"alarm scheduled "+at,id);
        long start=WakeRules.checkStart(at,WakeRules.CHECK_SECONDS);
        if(!mainEnabled(c)||start<System.currentTimeMillis())return;
        PendingIntent p=PendingIntent.getBroadcast(c,0,signal(c,id).putExtra(AlarmScheduler.DUE,at),
            PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        try{c.getSystemService(AlarmManager.class).setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,start,p);}
        catch(SecurityException e){Journal.event(c,"exact check unavailable",id);}
    }
    static void receive(Context c,long id,Intent i,long now){
        long at=i.getLongExtra(AlarmScheduler.DUE,0);
        AlarmModel a=AlarmStore.get(c,id);
        if(!mainEnabled(c)||a==null||!a.enabled||at!=regular(c,id)||!WakeRules.checkOpen(now,at,WakeRules.CHECK_SECONDS))return;
        if(YES.equals(i.getAction())){
            AlarmScheduler.cancelRegular(c,id);
            if(a.repeatMask==0){a.enabled=false;AlarmStore.save(c,a);}
            else AlarmScheduler.regularAt(c,id,AlarmScheduler.nextTrigger(a,at+1000));
            BatteryGuard.plan(c);
            AlarmStatusNotifier.update(c);
            WakeStats.verified(c);
            Journal.event(c,"early confirmation",id);
            if(!i.getBooleanExtra("screen",false))android.widget.Toast.makeText(c,greeting(a.hour),android.widget.Toast.LENGTH_SHORT).show();
            return;
        }
        NotificationManager nm=c.getSystemService(NotificationManager.class);
        NotificationChannel ch=new NotificationChannel("early182b",c.getString(R.string.early_title),NotificationManager.IMPORTANCE_HIGH);
        ch.setSound(null,null);ch.enableVibration(false);nm.createNotificationChannel(ch);
        Uri uri=Uri.parse("nca://confirm/"+id+"/"+at);
        PendingIntent yes=PendingIntent.getBroadcast(c,0,new Intent(i).setAction(YES).setData(uri),PendingIntent.FLAG_IMMUTABLE);
        PendingIntent open=PendingIntent.getActivity(c,0,new Intent(c,WakeCheckActivity.class).setData(uri)
                .putExtra("early",true).putExtra(AlarmScheduler.EXTRA_ALARM_ID,id).putExtra(AlarmScheduler.DUE,at),PendingIntent.FLAG_IMMUTABLE);
        try{
            Notification.Builder builder=new Notification.Builder(c,ch.getId()).setCategory(Notification.CATEGORY_ALARM).setSmallIcon(R.drawable.ic_alarm)
                .setContentTitle(c.getString(R.string.early_title)).setContentText(a.timeText(c))
                .setWhen(at).setShowWhen(true).setUsesChronometer(true).setChronometerCountDown(true)
                .setTimeoutAfter(at-now).setContentIntent(open).setOnlyAlertOnce(true)
                .addAction(new Notification.Action.Builder(android.R.drawable.checkbox_on_background,c.getString(R.string.awake),yes).build());
            ReminderNotification.fullScreenWhenAsleep(c,builder,open);
            nm.notify("early"+id,182,builder.build());
            Journal.event(c,"early notification",id);
        }catch(SecurityException ex){Journal.event(c,"notification denied",id);}
    }
    static void credit(Context c,long id,long deadline){
        if(prefs(c).getLong("credit"+id,0)==deadline)WakeStats.verified(c);
    }
    static int greeting(int h){return h<5?R.string.night_hi:h<12?R.string.day_hi:h<18?R.string.pm_hi:h<22?R.string.eve_hi:R.string.night_hi;}
}
