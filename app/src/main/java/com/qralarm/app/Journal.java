package com.qralarm.app;

import android.app.*;
import android.content.*;
import android.os.*;
import android.widget.*;
import java.nio.file.*;
import java.io.*;
import java.time.*;
import java.util.*;

public final class Journal extends Application {
    private static final int CAP=1000000;
    private static final long KEEP=7*86400000L;
    private static final java.util.concurrent.ScheduledExecutorService io=java.util.concurrent.Executors.newSingleThreadScheduledExecutor();
    private static File file(Context c){return new File(c.getNoBackupFilesDir(),"events.txt");}
    @Override public void onCreate(){
        super.onCreate();
        Checks.migrate(this);
        // Some launchers close the current task when its entry alias changes.
        registerActivityLifecycleCallbacks(new ActivityLifecycleCallbacks(){
            int visible;
            final Handler main=new Handler(Looper.getMainLooper());
            final Runnable sync=()->{
                if(visible==0 && AlarmService.getActiveAlarmId(Journal.this)<0)
                    PaletteIcon.sync(Journal.this);
            };
            public void onActivityStarted(Activity a){visible++;main.removeCallbacks(sync);}
            public void onActivityStopped(Activity a){
                if(--visible==0 && !a.isChangingConfigurations())main.postDelayed(sync,800);
            }
            public void onActivityCreated(Activity a,Bundle b){}
            public void onActivityDestroyed(Activity a){}
            public void onActivityPaused(Activity a){}
            public void onActivityResumed(Activity a){}
            public void onActivitySaveInstanceState(Activity a,Bundle b){}
        });
        Thread.UncaughtExceptionHandler prior=Thread.getDefaultUncaughtExceptionHandler();
        if(prior!=null)Thread.setDefaultUncaughtExceptionHandler((thread,error)->{
            try{
                String trace="crash "+error.getClass().getSimpleName();
                for(StackTraceElement entry:error.getStackTrace())if(entry.getClassName().startsWith(getPackageName()) && trace.length()<500)
                    trace+=" "+entry.getClassName()+"."+entry.getMethodName()+":"+entry.getLineNumber();
                append(this,trace);
            }finally{prior.uncaughtException(thread,error);}
        });
        io.execute(()->{
            trim(this,0);
            if(Build.VERSION.SDK_INT>=30)try{
                List<ApplicationExitInfo> exits=getSystemService(ActivityManager.class).getHistoricalProcessExitReasons(null,0,1);
                if(!exits.isEmpty()&&exits.get(0).getTimestamp()>System.currentTimeMillis()-KEEP)
                    append(this,"previous process exit reason="+exits.get(0).getReason());
            }catch(RuntimeException ignored){}
            for(AlarmModel a:AlarmStore.all(this)){
                long due=Checks.regular(this,a.id);
                if(a.enabled && due>0 && due<System.currentTimeMillis()-60000)event(this,"possible missed alarm",a.id);
            }
        });
        event(this,"app start",0);
    }
    static void event(Context context,String type,long id){
        Context c=context.getApplicationContext();
        io.execute(()->append(c,type+(id==0?"":" #"+Integer.toHexString(Long.hashCode(id)&65535))));
    }
    private static synchronized void append(Context c,String type){
        try{
            File f=file(c);
            if(f.length()>CAP-2048)trim(c,200000);
            try(FileWriter out=new FileWriter(f,true)){out.write(Instant.now()+" "+type+"\n");}
        }catch(Exception ignored){}
    }
    private static File export(Context c){return new File(c.getCacheDir(),"reports/NoChoiceAlarm.txt");}
    private static synchronized String trim(Context c,int reserve){
        File f=file(c);
        try{
            if(export(c).lastModified()<System.currentTimeMillis()-3600000)export(c).delete();
            if(!f.exists())return "";
            StringBuilder kept=new StringBuilder();
            Instant cutoff=Instant.now().minusMillis(KEEP);
            for(String line:Files.readAllLines(f.toPath())){
                try{if(Instant.parse(line.split(" ",2)[0]).isAfter(cutoff))kept.append(line).append('\n');}
                catch(RuntimeException ignored){}
            }
            int excess=kept.length()+reserve-CAP;
            if(excess>0)kept.delete(0,kept.indexOf("\n",excess)+1);
            String data=kept.toString();
            Files.write(f.toPath(),data.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return data;
        }catch(Exception e){return "";}
    }
    static void view(Activity c){
        io.execute(()->{
            String report="NoChoice Alarm "+BuildConfig.VERSION_NAME+" · Android "+Build.VERSION.RELEASE+" · "+Build.MANUFACTURER+" "+Build.MODEL
                +"\nNotifications="+c.getSystemService(NotificationManager.class).areNotificationsEnabled()
                +" · Exact="+(Build.VERSION.SDK_INT<31||c.getSystemService(AlarmManager.class).canScheduleExactAlarms())
                +" · Fullscreen="+(Build.VERSION.SDK_INT<34||c.getSystemService(NotificationManager.class).canUseFullScreenIntent())
                +" · Camera="+(c.checkSelfPermission(android.Manifest.permission.CAMERA)==0)
                +" · Battery exempt="+c.getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(c.getPackageName())
                +" · Restricted="+(Build.VERSION.SDK_INT>=28&&c.getSystemService(ActivityManager.class).isBackgroundRestricted())
                +"\nUTC\n"+trim(c,0);
            c.runOnUiThread(()->{
                if(c.isFinishing()||c.isDestroyed())return;
                Options ui=new Options(c);
                LinearLayout panel=ui.col();
                panel.setPadding(ui.dp(18),ui.dp(16),ui.dp(18),ui.dp(16));
                panel.setBackground(Ui.rounded(Ui.surface(c),22,c));
                ui.label(panel,R.string.diag);
                ListView list=new ListView(c);
                list.setAdapter(new ArrayAdapter<String>(c,android.R.layout.simple_list_item_1,report.split("\n")){
                    public android.view.View getView(int i,android.view.View v,android.view.ViewGroup g){
                        TextView t=Ui.text(c,getItem(i),12,Ui.text(c),false);
                        t.setPadding(0,ui.dp(7),0,ui.dp(7));return t;
                    }
                });
                panel.addView(list,new LinearLayout.LayoutParams(-1,0,1));
                Dialog d=new Dialog(c);
                d.requestWindowFeature(1);d.setContentView(panel);
                TextView share=ui.button(c.getString(R.string.send_log),()->share(c,report));
                ui.style(share,true);panel.addView(share);
                panel.addView(ui.button(c.getString(R.string.wipe_log),()->new AlertDialog.Builder(c).setMessage(R.string.wipe_q)
                    .setNegativeButton(android.R.string.cancel,null).setPositiveButton(android.R.string.ok,(v,i)->{
                        d.dismiss();io.execute(()->{file(c).delete();export(c).delete();});
                    }).show()));
                d.show();d.getWindow().setBackgroundDrawableResource(android.R.color.transparent);
                d.getWindow().setLayout(-1,(int)(c.getResources().getDisplayMetrics().heightPixels*.83));
            });
        });
    }
    private static void share(Activity c,String data){
        io.execute(()->{
            try{
                File f=export(c);f.getParentFile().mkdirs();
                Files.write(f.toPath(),data.getBytes(java.nio.charset.StandardCharsets.UTF_8));
                android.net.Uri uri=androidx.core.content.FileProvider.getUriForFile(c,c.getPackageName()+".reports",f);
                Intent send=new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_STREAM,uri)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                c.runOnUiThread(()->{if(!c.isDestroyed())c.startActivity(Intent.createChooser(send,c.getString(R.string.send_log)));});
                io.schedule(()->{if(f.lastModified()<=System.currentTimeMillis()-3600000)f.delete();},1,java.util.concurrent.TimeUnit.HOURS);
            }catch(Exception ignored){event(c,"report export failed",0);}
        });
    }
}
