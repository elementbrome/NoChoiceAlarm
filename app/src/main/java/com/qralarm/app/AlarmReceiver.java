package com.qralarm.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.PowerManager;

public class AlarmReceiver extends BroadcastReceiver {
    private static PowerManager.WakeLock receiverWakeLock;

    public static synchronized void acquireWakeLock(Context context) {
        try {
            if (receiverWakeLock == null) {
                PowerManager pm = (PowerManager) context.getApplicationContext().getSystemService(Context.POWER_SERVICE);
                if (pm != null) {
                    receiverWakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "NoChoiceAlarm:AlarmTrigger");
                    receiverWakeLock.setReferenceCounted(false);
                }
            }
            if (receiverWakeLock != null) receiverWakeLock.acquire(15_000L);
        } catch (Throwable ignored) {}
    }

    public static synchronized void releaseWakeLock() {
        try {
            if (receiverWakeLock != null && receiverWakeLock.isHeld()) receiverWakeLock.release();
        } catch (Throwable ignored) {}
    }

    @Override public void onReceive(Context context, Intent intent) {
        receiveAt(context,intent,System.currentTimeMillis());
    }

    void receiveAt(Context context, Intent intent,long now) {
        long id = intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID,-1);
        boolean snooze = intent.getBooleanExtra(AlarmScheduler.EXTRA_SNOOZE,false);
        if (id < 0) return;
        if(Checks.EARLY.equals(intent.getAction())||Checks.YES.equals(intent.getAction())){
            Checks.receive(context,id,intent,now);return;
        }
        boolean recovery = AlarmScheduler.RECOVER.equals(intent.getAction());
        boolean cancel = AlarmScheduler.CANCEL.equals(intent.getAction());
        if (AlarmScheduler.CHECK.equals(intent.getAction())) {
            long deadline=AlarmScheduler.due(context,id);
            if(deadline!=intent.getLongExtra(AlarmScheduler.DUE,-1) || deadline<=now) return;
            AlarmModel alarm=AlarmStore.get(context,id);
            if(alarm==null || alarm.checkSeconds<=0 || AlarmService.getActiveAlarmId(context)==id) return;
            if(now<WakeRules.checkStart(deadline,alarm.checkSeconds)) AlarmScheduler.rearm(context,alarm,deadline);
            else if(WakeRules.checkOpen(now,deadline,alarm.checkSeconds)) ReminderNotification.check(context,alarm,deadline);
            return;
        }
        if (cancel || snooze) {
            long due = AlarmScheduler.due(context, id);
            if (due == 0 || due != intent.getLongExtra(AlarmScheduler.DUE, -1)) return;
            if (cancel && now>=due) return;
            if (snooze && now<due) {
                AlarmModel pending=AlarmStore.get(context,id);
                if(pending!=null) AlarmScheduler.rearm(context,pending,due);
                return;
            }
            if(cancel && "awake".equals(intent.getData()==null?"":intent.getData().getHost())){
                AlarmModel pending=AlarmStore.get(context,id);
                if(pending==null || !WakeRules.checkOpen(now,due,pending.checkSeconds))return;
                Checks.credit(context,id,due);
                android.widget.Toast.makeText(context,Checks.greeting(pending.hour),0).show();
            }
            AlarmScheduler.cancelSnooze(context, id);
            if (cancel) return;
        }
        if (recovery) {
            if (AlarmService.getActiveAlarmId(context) != id) return;
            snooze = AlarmService.isReminder(context, id);
        }
        AlarmModel a = AlarmStore.get(context,id);
        if (a == null) return;
        if(!snooze&&!recovery){
            long token=intent.getLongExtra(AlarmScheduler.DUE,0);
            if(!a.enabled || (token!=0 && token!=Checks.regular(context,id)))return;
            AlarmScheduler.cancelRegular(context,id);
        }
        Journal.event(context,snooze?"reminder fired":"alarm fired",id);
        acquireWakeLock(context);
        if (!snooze && !recovery) {
            AlarmScheduler.cancelSnooze(context, id);
            AlarmScheduler.onRegularFired(context,a);
            BatteryGuard.plan(context);
        }
        Intent s = new Intent(context, AlarmService.class)
                .setAction(AlarmService.ACTION_START)
                .putExtra(AlarmScheduler.EXTRA_ALARM_ID,id)
                .putExtra(AlarmScheduler.EXTRA_SNOOZE,snooze);
        if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(s); else context.startService(s);
    }
}
