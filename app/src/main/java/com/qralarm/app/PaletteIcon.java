package com.qralarm.app;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import java.util.ArrayList;

final class PaletteIcon {
    static void sync(Context c){
        PackageManager pm=c.getPackageManager();
        int selected=WakeStats.palette(c);
        ArrayList<ComponentName> changes=new ArrayList<>();
        try{
            for(int i=0;i<WakeRules.PALETTE_LEVEL.length;i++){
                ComponentName name=new ComponentName(c,c.getPackageName()+".Launcher"+i);
                int state=pm.getComponentEnabledSetting(name);
                boolean on=state==PackageManager.COMPONENT_ENABLED_STATE_DEFAULT?i==0:
                        state==PackageManager.COMPONENT_ENABLED_STATE_ENABLED;
                if(on!=(i==selected)){
                    if(i==selected)changes.add(0,name);else changes.add(name);
                }
            }
            if(changes.isEmpty())return;
            ComponentName chosen=new ComponentName(c,c.getPackageName()+".Launcher"+selected);
            if(Build.VERSION.SDK_INT>=33)batch(pm,changes,chosen);
            else for(ComponentName name:changes)
                pm.setComponentEnabledSetting(name,name.equals(chosen)?1:2,PackageManager.DONT_KILL_APP);
        }catch(IllegalArgumentException|SecurityException ex){
            Journal.event(c,"launcher icons unavailable",0);
        }
    }
    @android.annotation.TargetApi(33)
    private static void batch(PackageManager pm,ArrayList<ComponentName> changes,ComponentName chosen){
        ArrayList<PackageManager.ComponentEnabledSetting> batch=new ArrayList<>();
        for(ComponentName name:changes)batch.add(new PackageManager.ComponentEnabledSetting(
                name,name.equals(chosen)?1:2,PackageManager.DONT_KILL_APP));
        pm.setComponentEnabledSettings(batch);
    }
}
