package com.qralarm.app;

import android.content.Context;
import org.json.JSONArray;
import java.util.ArrayList;
import java.util.List;

public final class AlarmStore {
    private static final String PREFS = "qr_alarm_store";
    private static final String KEY = "alarms";

    private AlarmStore() {}

    public static synchronized List<AlarmModel> all(Context context) {
        List<AlarmModel> out = new ArrayList<>();
        String raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "[]");
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) out.add(AlarmModel.fromJson(arr.getJSONObject(i)));
        } catch (Exception ignored) {}
        for(AlarmModel a:out)a.checkSeconds=Checks.seconds(context,a.snoozeMinutes);
        return out;
    }

    public static synchronized AlarmModel get(Context c, long id) {
        for (AlarmModel a : all(c)) if (a.id == id) return a;
        return null;
    }

    public static synchronized void save(Context c, AlarmModel alarm) {
        List<AlarmModel> list = all(c);
        Journal.event(c,"alarm saved",alarm.id);
        boolean found = false;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id == alarm.id) {
                list.set(i, alarm);
                found = true;
                break;
            }
        }
        if (!found) list.add(alarm);
        write(c, list);
    }

    public static synchronized void delete(Context c, long id) {
        List<AlarmModel> list = all(c);
        Journal.event(c,"alarm deleted",id);
        list.removeIf(a -> a.id == id);
        BatteryGuard.prefs(c).edit().remove("group_"+id).apply();
        write(c, list);
    }

    static synchronized void toggleGroup(Context c, java.util.Set<Long> ids, boolean on) {
        List<AlarmModel> all=all(c);
        boolean restore=false;
        for(AlarmModel a:all) if(ids.contains(a.id) && a.pausedByGroup) restore=true;
        List<AlarmModel> changed=new ArrayList<>();
        for(AlarmModel a:all){
            if(!ids.contains(a.id)) continue;
            if(!on) AlarmScheduler.cancelSnooze(c,a.id);
            if(on==a.enabled || (on && restore && !a.pausedByGroup)) continue;
            a.pausedByGroup=!on;
            a.enabled=on;
            changed.add(a);
        }
        write(c,all);
        for(AlarmModel a:changed) AlarmScheduler.schedule(c,a);
    }

    private static void write(Context c, List<AlarmModel> list) {
        JSONArray arr = new JSONArray();
        for (AlarmModel a : list) {
            try { arr.put(a.toJson()); } catch (Exception ignored) {}
        }
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, arr.toString()).apply();
        AlarmStatusNotifier.update(c);
        if(BatteryGuard.prefs(c).getBoolean("battery",false)) BatteryGuard.plan(c);
    }
}
