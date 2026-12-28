package com.qralarm.app;

import android.app.Activity;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.Arrays;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=34, qualifiers="fr-w320dp-h640dp-mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class LayoutTest {
    private Activity c;

    @Test public void queuePreservesOrderAndMode() {
        AlarmService service=Robolectric.buildService(AlarmService.class).create().get();
        AlarmModel a=new AlarmModel();
        a.id=81; AlarmStore.save(service,a);
        a.id=82; AlarmStore.save(service,a);
        service.enqueue(80,false);
        service.enqueue(81,true);
        service.enqueue(81,true);
        service.enqueue(82,false);
        android.content.Intent next=service.nextAlarm();
        assertEquals(81,next.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID,-1));
        assertTrue(next.getBooleanExtra(AlarmScheduler.EXTRA_SNOOZE,false));
        assertEquals(82,service.nextAlarm().getLongExtra(AlarmScheduler.EXTRA_ALARM_ID,-1));
        assertNull(service.nextAlarm());
    }

    @Test public void rewards() throws Exception {
        c=Robolectric.buildActivity(Activity.class).setup().get();
        WakeStats.prefs(c).edit().putInt("days",0).apply();
        Unlocks.toggle(c,3,1);
        assertEquals(0,Unlocks.selected(c,3));
        assertEquals(9,BuiltInSounds.availableCount(c));
        WakeStats.prefs(c).edit().putInt("days",1000).apply();
        assertEquals(12,BuiltInSounds.availableCount(c));
        for(int type:new int[]{1,2,4,5}) {
            Unlocks.toggle(c,type,1);
            assertEquals(1,Unlocks.selected(c,type));
            Unlocks.toggle(c,type,2);
            assertEquals(2,Unlocks.selected(c,type));
            Unlocks.toggle(c,type,2);
            assertEquals(0,Unlocks.selected(c,type));
        }
        ProgressActivity activity=Robolectric.buildActivity(ProgressActivity.class,
            new android.content.Intent(c,ProgressActivity.class).putExtra(ProgressActivity.REWARDS,true)).setup().get();
        LinearLayout row=new LinearLayout(activity);
        for(int t=1;t<6;t++) row.addView(activity.rewardCell(Unlocks.LEVELS[t][2],t,2,true),160,-2);
        draw(row,800,"rewards");
        LinearLayout achievements=activity.collection();
        LinearLayout wrapper=new LinearLayout(activity);
        ((ViewGroup)achievements.getParent()).removeView(achievements);
        wrapper.addView(achievements);
        draw(wrapper,284,"achievements");
        WakeStats.prefs(c).edit().putInt("days",45).apply();
        for(int t:new int[]{1,2,4,5}) {
            LinearLayout options=activity.optionRows(t,1,new android.app.Dialog(activity));
            assertEquals(Unlocks.LEVELS[t].length,options.getChildCount());
            for(int i=0;i<options.getChildCount();i++) {
                View option=options.getChildAt(i);
                assertEquals(Unlocks.LEVELS[t][(Integer)option.getTag()]<=5,option.isEnabled());
            }
            draw(options,260,"picker-"+t);
        }
        for(int level=0;level<=WakeRules.MAX_LEVEL;level++) {
            WakeStats.prefs(c).edit().putInt("days",WakeRules.GOALS[level]).apply();
            assertEquals(9+(level>=5?1:0)+(level>=11?1:0)+(level>=16?1:0)+(level>=21?1:0),BuiltInSounds.availableCount(c));
            assertNotNull(WakeStats.prize(c,level));
        }
    }

    @Test public void paletteContrast() {
        c=Robolectric.buildActivity(Activity.class).setup().get();
        for(String theme:new String[]{AppSettings.THEME_LIGHT,AppSettings.THEME_DARK}) {
            AppSettings.setThemeMode(c,theme);
            java.util.Set<Integer> backgrounds=new java.util.HashSet<>();
            for(int id=0;id<WakeRules.PALETTE_LEVEL.length;id++) {
                WakeStats.prefs(c).edit().putInt("days",1000).putInt("palette",id).apply();
                int bg=Ui.surfaceActive(c);
                assertTrue(backgrounds.add(bg));
                double a=Color.luminance(bg)+.05,b=Color.luminance(Ui.activeRepeatText(c))+.05;
                assertTrue("palette "+id, Math.max(a,b)/Math.min(a,b)>=4.5);
            }
        }
    }

    @Test public void volumeFloorAndRestore() {
        c=Robolectric.buildActivity(Activity.class).setup().get();
        android.media.AudioManager audio=c.getSystemService(android.media.AudioManager.class);
        int stream=android.media.AudioManager.STREAM_ALARM;
        audio.setStreamVolume(stream,4,0);
        BatteryGuard.prefs(c).edit().putBoolean("volume",true).apply();
        VolumeGuard guard=new VolumeGuard(new android.os.Handler(android.os.Looper.getMainLooper()));
        guard.start(c);
        audio.setStreamVolume(stream,1,0);
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(350));
        assertEquals(4,audio.getStreamVolume(stream));
        audio.setStreamVolume(stream,5,0);
        guard.stop();
        assertEquals(4,audio.getStreamVolume(stream));
        audio.setStreamVolume(stream,1,0);
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(350));
        assertEquals(1,audio.getStreamVolume(stream));
    }

    @Test public void betaSettings() throws Exception {
        c=Robolectric.buildActivity(Activity.class).setup().get();
        AlarmModel legacy=AlarmModel.fromJson(new org.json.JSONObject().put("mathDifficulty","easy"));
        assertEquals("normal",legacy.mathDifficulty);
        AlarmModel a=new AlarmModel();
        a.wakeModeMask=7;
        a.order="22109";
        a.shuffle=true;
        a.checkSeconds=20;
        a.mathDifficulty="custom";
        a.math.count=8;
        a.math.signed=true;
        AlarmModel copy=AlarmModel.fromJson(a.toJson());
        assertEquals(Arrays.asList(4,2,1),copy.sequence());
        assertTrue(copy.shuffle);
        assertEquals(20,copy.checkSeconds);
        assertEquals(8,copy.math.count);
        assertTrue(copy.math.signed);
        c.getSharedPreferences("clock_format",0).edit().putInt("mode",1).apply();
        assertEquals("12:00 AM",ClockFormat.time(c,0,0));
        assertEquals("12:00 PM",ClockFormat.time(c,12,0));
        assertEquals("07:30 PM",ClockFormat.time(c,19,30));
        c.getSharedPreferences("clock_format",0).edit().putInt("mode",2).apply();
        assertEquals("19:30",ClockFormat.time(c,19,30));
        for(int n=0;n<500;n++){
            MathChallenge easy=MathChallenge.generate("easy");
            assertTrue(easy.answer>=2 && easy.answer<=18);
            assertTrue(easy.expression.matches("[1-9] [+] [1-9]"));
            a.math.ops=1+n%15;
            a.math.terms=2+n%4;
            MathChallenge sample=a.math.sample();
            assertNotNull(sample);
            assertTrue(Math.abs(sample.answer)<=999999);
        }
        a.math.ops=8;a.math.min=a.math.max=0;
        assertNull(a.math.sample());
    }

    @Test public void settingsSelection(){
        c=Robolectric.buildActivity(Activity.class).setup().get();
        LinearLayout parent=new LinearLayout(c);
        new Options(c).group(parent,new String[]{"System","12 h","24 h"},0,i->{});
        LinearLayout buttons=(LinearLayout)parent.getChildAt(0);
        TextView system=(TextView)buttons.getChildAt(0),next=(TextView)buttons.getChildAt(1);
        assertTrue(system.isSelected());
        assertEquals(Color.WHITE,system.getCurrentTextColor());
        next.performClick();
        assertFalse(system.isSelected());
        assertEquals(Ui.text(c),system.getCurrentTextColor());
        assertTrue(next.isSelected());
        assertEquals(Color.WHITE,next.getCurrentTextColor());
    }

    @Test public void noStartupPermissionsDialog(){
        MainActivity home=Robolectric.buildActivity(MainActivity.class).setup().get();
        android.app.Dialog dialog=org.robolectric.shadows.ShadowDialog.getLatestDialog();
        assertTrue(dialog==null || !dialog.isShowing());
        assertFalse(home.isFinishing());
    }

    @Test public void remindersOnlyAndDefaultAlarm(){
        c=Robolectric.buildActivity(Activity.class).setup().get();
        AlarmModel alarm=new AlarmModel();
        assertFalse(alarm.hasAnyChallenge());
        assertTrue(alarm.sequence().isEmpty());
        alarm.id=903;alarm.snoozeMinutes=2;
        AlarmStore.save(c,alarm);
        Checks.change(c,true);
        long deadline=System.currentTimeMillis()+180000;
        AlarmScheduler.regularAt(c,alarm.id,deadline);
        AlarmScheduler.scheduleSnooze(c,alarm);
        long reminder=AlarmScheduler.due(c,alarm.id);
        Checks.scope(c,true);
        assertFalse(Checks.mainEnabled(c));
        assertEquals(30,Checks.seconds(c,2));
        assertEquals(reminder,AlarmScheduler.due(c,alarm.id));
        assertEquals(deadline,Checks.regular(c,alarm.id));
        Checks.receive(c,alarm.id,new android.content.Intent(Checks.YES)
                .putExtra(AlarmScheduler.DUE,deadline),deadline-15000);
        assertTrue(AlarmStore.get(c,alarm.id).enabled);
        Checks.scope(c,false);
        assertTrue(Checks.mainEnabled(c));
        Checks.change(c,false);
        assertEquals(0,Checks.seconds(c,2));
    }

    @Test public void experimentalTitles(){
        c=Robolectric.buildActivity(Activity.class).setup().get();
        android.content.SharedPreferences prefs=WakeStats.prefs(c);
        prefs.edit().putInt("title",10).putInt("mode256",12).putInt("days",1)
                .putInt("best",30).putInt("mode2",100).putInt("mode4",100)
                .putInt("memory",50).putInt("speed",1).putInt("seen",255)
                .putInt("triple",1).putInt("clean",20).apply();
        assertEquals(-1,WakeStats.title(c));
        assertEquals(1,WakeStats.achievements(prefs)[16]);
        prefs.edit().putInt("title",16).apply();
        assertEquals(16,WakeStats.title(c));
    }

    @Test public void scheduleAcrossZonesAndDst(){
        java.util.TimeZone original=java.util.TimeZone.getDefault();
        try{
            for(String name:new String[]{"Europe/Zurich","America/New_York","Asia/Kathmandu"}){
                java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone(name));
                java.time.ZoneId zone=java.time.ZoneId.systemDefault();
                for(String date:new String[]{"2027-03-07","2027-03-21","2027-10-24","2027-10-31"}){
                    java.time.LocalDate today=java.time.LocalDate.parse(date);
                    long after=today.atTime(10,0).atZone(zone).toInstant().toEpochMilli();
                    AlarmModel a=new AlarmModel();
                    a.hour=2;a.minute=30;a.repeatMask=64;
                    long first=AlarmScheduler.nextTrigger(a,after);
                    assertEquals(today.plusDays(7).toEpochDay(),AlarmScheduler.day(first));
                    a.skipDay=AlarmScheduler.day(first);
                    assertEquals(first,AlarmScheduler.skippedAt(a,after));
                    assertEquals(today.plusDays(14).toEpochDay(),AlarmScheduler.day(AlarmScheduler.nextTrigger(a,after)));
                    assertEquals(0,AlarmScheduler.skippedAt(a,first));
                    a.skipDay=-1;
                    assertEquals(first,AlarmScheduler.nextTrigger(a,after));
                }
            }
        }finally{java.util.TimeZone.setDefault(original);}
    }

    @Test public void skipGroupAndRestore() throws Exception{
        c=Robolectric.buildActivity(Activity.class).setup().get();
        AlarmModel old=AlarmModel.fromJson(new org.json.JSONObject("{\"id\":41,\"enabled\":false}"));
        assertFalse(old.pausedByGroup);
        assertEquals(-1,old.skipDay);
        AlarmStore.save(c,old);
        AlarmModel a=new AlarmModel();
        a.id=42;a.repeatMask=127;a.hour=8;a.snoozeMinutes=5;
        Checks.change(c,true);
        long first=AlarmScheduler.nextTrigger(a,System.currentTimeMillis());
        a.skipDay=AlarmScheduler.day(first);
        AlarmStore.save(c,a);
        AlarmScheduler.schedule(c,a);
        AlarmScheduler.scheduleSnooze(c,a);
        long actual=Checks.regular(c,a.id);
        assertTrue(actual>first);
        assertTrue(AlarmScheduler.due(c,a.id)>0);
        AlarmScheduler.rescheduleAll(c);
        assertEquals(actual,Checks.regular(c,a.id));
        new AlarmReceiver().receiveAt(c,new android.content.Intent().putExtra(AlarmScheduler.EXTRA_ALARM_ID,a.id)
                .putExtra(AlarmScheduler.DUE,first),first);
        assertEquals(actual,Checks.regular(c,a.id));
        java.util.Set<Long> group=new java.util.HashSet<>(Arrays.asList(41L,42L));
        AlarmStore.toggleGroup(c,group,false);
        assertEquals(0,Checks.regular(c,42));
        assertEquals(0,AlarmScheduler.due(c,42));
        assertTrue(AlarmStore.get(c,42).pausedByGroup);
        AlarmStore.toggleGroup(c,group,true);
        assertEquals(actual,Checks.regular(c,42));
        assertFalse(AlarmStore.get(c,41).enabled);
        assertTrue(AlarmStore.get(c,42).enabled);
        assertEquals(0,WakeStats.visibleDays(c));
        AlarmListAdapter adapter=new AlarmListAdapter(c,null);
        BatteryGuard.prefs(c).edit().putBoolean("grouping",true).apply();
        adapter.setItems(AlarmStore.all(c));
        assertEquals(2,adapter.getCount());
        draw(adapter.getView(0,null,new ListView(c)),280,"group184");
        draw(adapter.getView(1,null,new ListView(c)),280,"skip184");
        a.skipDay=-1;
        AlarmStore.save(c,a);
        AlarmScheduler.schedule(c,a);
        assertEquals(first,Checks.regular(c,42));
    }

    @Test public void duplicateIsVisibleAfterRestart(){
        MainActivity home=Robolectric.buildActivity(MainActivity.class).setup().get();
        AlarmModel a=new AlarmModel();
        a.id=71;a.hour=7;a.repeatMask=127;
        a.skipDay=AlarmScheduler.day(AlarmScheduler.nextTrigger(a,System.currentTimeMillis()));
        AlarmStore.save(home,a);
        AlarmModel b=new AlarmModel();
        b.id=72;
        AlarmStore.save(home,b);
        home.duplicateAlarm(a);
        AlarmListAdapter adapter=new AlarmListAdapter(home,null);
        adapter.setItems(AlarmStore.all(home));
        assertEquals(3,adapter.getCount());
        AlarmModel copy=adapter.getItem(2);
        assertNotEquals(a.id,copy.id);
        assertFalse(copy.enabled);
        assertEquals(-1,copy.skipDay);
        assertEquals(127,copy.repeatMask);
        copy.enabled=true;
        AlarmStore.save(home,copy);
        assertTrue(AlarmStore.get(home,copy.id).enabled);
        AlarmStore.delete(home,copy.id);
        assertEquals(2,AlarmStore.all(home).size());
    }

    @Test public void lofiCatalog() throws Exception{
        c=Robolectric.buildActivity(Activity.class).setup().get();
        SoundRows rows=new SoundRows(c,soundLabels());
        for(int i=10;i<=12;i++){
            assertEquals(i!=10,rows.isEnabled(rows.rowOf(i+1)));
            int resource=c.getResources().getIdentifier(BuiltInSounds.ALL[i].rawName,"raw",c.getPackageName());
            assertNotEquals(0,resource);
        }
        LinearLayout sounds=new LinearLayout(c);
        sounds.setOrientation(LinearLayout.VERTICAL);
        int lastLevel=0;
        for(int i=0;i<rows.getCount();i++){
            int id=rows.choice(i);
            assertEquals(i,rows.rowOf(id));
            assertEquals(soundLabels()[id],rows.getItem(i));
            if(rows.isEnabled(i))assertEquals(0,lastLevel);
            else {
                int level=BuiltInSounds.gate(id-1);
                assertTrue(level>lastLevel);
                lastLevel=level;
            }
            if(id>=7 && id<=13)sounds.addView(rows.getView(i,null,new ListView(c)),-1,-2);
        }
        assertEquals(21,lastLevel);
        draw(sounds,264,"sounds184");
        WakeStats.prefs(c).edit().putInt("days",1250).apply();
        assertEquals(13,BuiltInSounds.availableCount(c));
        SoundRows unlocked=new SoundRows(c,soundLabels());
        assertTrue(unlocked.isEnabled(unlocked.rowOf(11)));
        assertEquals(11,unlocked.rowOf(11));
    }

    private String[] soundLabels(){
        String[] labels=new String[BuiltInSounds.ALL.length+2];
        for(int i=0;i<BuiltInSounds.ALL.length;i++)labels[i+1]=c.getString(BuiltInSounds.ALL[i].nameResId);
        return labels;
    }

    @Test public void adminIsolation(){
        c=Robolectric.buildActivity(Activity.class).setup().get();
        android.content.SharedPreferences prefs=WakeStats.prefs(c);
        prefs.edit().putInt("days",5).putInt("palette",1).putBoolean("admin184",true).apply();
        assertEquals(BuildConfig.ADMIN_PREVIEW,WakeStats.preview(c));
        if(BuildConfig.ADMIN_PREVIEW){
            assertEquals(WakeRules.MAX_LEVEL,WakeRules.level(WakeStats.visibleDays(c)));
            Unlocks.toggle(c,4,12);
            Unlocks.toggle(c,2,3);
            assertEquals(12,WakeStats.palette(c));
            assertEquals(3,Unlocks.selected(c,2));
            WakeStats.verified(c);
        }
        prefs.edit().putBoolean("admin184",false).apply();
        assertEquals(5,WakeStats.visibleDays(c));
        assertEquals(1,WakeStats.palette(c));
        assertEquals(0,Unlocks.selected(c,2));
    }

    @Test public void earlyCheck(){
        c=Robolectric.buildActivity(Activity.class).setup().get();
        Checks.change(c,true);
        assertEquals(0,Checks.seconds(c,0));
        for(int m=1;m<=60;m++)assertEquals(30,Checks.seconds(c,m));
        assertEquals(30,Checks.seconds(c,2));
        assertEquals(30,Checks.seconds(c,60));
        AlarmModel a=new AlarmModel();a.id=801;a.enabled=true;a.repeatMask=0;
        AlarmStore.save(c,a);
        long deadline=System.currentTimeMillis()+90000;
        AlarmScheduler.regularAt(c,a.id,deadline);
        android.content.Intent yes=new android.content.Intent(Checks.YES).putExtra(AlarmScheduler.DUE,deadline);
        Checks.receive(c,a.id,yes,deadline-30001);
        assertTrue(AlarmStore.get(c,a.id).enabled);
        Checks.receive(c,a.id,yes,deadline-30000);
        assertFalse(AlarmStore.get(c,a.id).enabled);
        assertEquals(1,WakeStats.visibleDays(c));
        Checks.receive(c,a.id,yes,deadline-10000);
        assertEquals(1,WakeStats.visibleDays(c));
        assertEquals(0,AlarmScheduler.due(c,a.id));
    }

    @Test public void checkLifecycle(){
        c=Robolectric.buildActivity(Activity.class).setup().get();
        AlarmModel a=new AlarmModel();
        Checks.change(c,true);
        a.id=932;a.snoozeMinutes=1;a.checkSeconds=30;
        AlarmStore.save(c,a);
        // A minute of ringing cannot consume the reminder interval.
        org.robolectric.shadows.ShadowSystemClock.advanceBy(java.time.Duration.ofMinutes(1));
        assertEquals(0,AlarmScheduler.due(c,a.id));
        long now=System.currentTimeMillis();
        AlarmScheduler.scheduleSnooze(c,a);
        long deadline=AlarmScheduler.due(c,a.id);
        assertTrue(deadline>=now+60000 && deadline<=System.currentTimeMillis()+60000);
        long dismissed=deadline-60000;
        assertEquals(dismissed+30000,c.getSystemService(android.app.AlarmManager.class).getNextAlarmClock().getTriggerTime());

        AlarmReceiver receiver=new AlarmReceiver();
        android.content.Intent check=new android.content.Intent(AlarmScheduler.CHECK)
                .putExtra(AlarmScheduler.EXTRA_ALARM_ID,a.id).putExtra(AlarmScheduler.DUE,deadline);
        // Supply wall-clock timestamps explicitly; the scheduler also uses RTC.
        receiver.receiveAt(c,check,dismissed+29999);
        assertTrue(Arrays.stream(c.getSystemService(android.app.NotificationManager.class).getActiveNotifications())
                .noneMatch(item->("check"+a.id).equals(item.getTag())));
        Shadows.shadowOf(c.getSystemService(android.os.PowerManager.class)).setIsInteractive(true);
        receiver.receiveAt(c,check,dismissed+30000);
        android.app.Notification n=Arrays.stream(c.getSystemService(android.app.NotificationManager.class).getActiveNotifications())
                .filter(item->("check"+a.id).equals(item.getTag())).findFirst().orElseThrow().getNotification();
        assertNotNull(n);
        assertNull(n.fullScreenIntent);
        Shadows.shadowOf(c.getSystemService(android.os.PowerManager.class)).setIsInteractive(false);
        receiver.receiveAt(c,check,dismissed+31000);
        assertNotNull(Arrays.stream(c.getSystemService(android.app.NotificationManager.class).getActiveNotifications())
                .filter(item->("check"+a.id).equals(item.getTag())).findFirst().orElseThrow().getNotification().fullScreenIntent);
        assertEquals(c.getString(R.string.awake),n.actions[0].title.toString());
        android.content.Intent i=new android.content.Intent(AlarmScheduler.CANCEL)
                .putExtra(AlarmScheduler.EXTRA_ALARM_ID,a.id).putExtra(AlarmScheduler.DUE,deadline-1);
        receiver.receiveAt(c,i,deadline-1);
        assertEquals(deadline,AlarmScheduler.due(c,a.id));
        i.putExtra(AlarmScheduler.DUE,deadline);
        receiver.receiveAt(c,i,deadline-1);
        assertEquals(0,AlarmScheduler.due(c,a.id));
        assertNull(c.getSystemService(android.app.AlarmManager.class).getNextAlarmClock());
        a.snoozeMinutes=2;
        AlarmStore.save(c,a);
        long restarted=System.currentTimeMillis();
        AlarmScheduler.scheduleSnooze(c,a);
        long next=AlarmScheduler.due(c,a.id);
        assertTrue(next>=restarted+120000 && next<=System.currentTimeMillis()+120000);
        receiver.receiveAt(c,i,deadline-1);
        assertEquals(next,AlarmScheduler.due(c,a.id));
        receiver.receiveAt(c,i.putExtra(AlarmScheduler.DUE,next),next);
        assertEquals(next,AlarmScheduler.due(c,a.id));
        android.content.Intent fire=new android.content.Intent()
                .putExtra(AlarmScheduler.EXTRA_ALARM_ID,a.id).putExtra(AlarmScheduler.DUE,next)
                .putExtra(AlarmScheduler.EXTRA_SNOOZE,true);
        receiver.receiveAt(c,fire,next);
        assertEquals(0,AlarmScheduler.due(c,a.id));
        org.robolectric.shadows.ShadowSystemClock.advanceBy(java.time.Duration.ofMinutes(1));
        assertEquals(0,AlarmScheduler.due(c,a.id));
    }

    @Test public void compact() throws Exception { check(320,true); }
    @Test @Config(qualifiers="en-w412dp-h880dp-mdpi")
    public void wide() throws Exception { check(412,false); }

    private void check(int width,boolean dark) throws Exception {
        c=Robolectric.buildActivity(Activity.class).setup().get();
        AppSettings.setThemeMode(c,dark?AppSettings.THEME_DARK:AppSettings.THEME_LIGHT);
        BatteryGuard.prefs(c).edit().putBoolean("volume",true).putBoolean("battery",true).putBoolean("grouping",true)
                .putString("groups","[\"Travail\",\"Sport\"]").putString("group_9","Sport").apply();
        WakeStats.prefs(c).edit().putInt("days",1000).apply();
        LinearLayout settings=new LinearLayout(c);
        settings.setOrientation(LinearLayout.VERTICAL);
        settings.setPadding(36,16,36,16);
        GlobalOptions options=new GlobalOptions(c,settings);
        options.protections();
        options.categories();

        draw(settings,width,"settings");
        Options controls=new Options(c);
        LinearLayout extras=controls.col();
        AlarmModel sample=new AlarmModel();
        sample.checkSeconds=20;
        sample.wakeModeMask=7;
        SequenceView order=new SequenceView(c,sample,()->{});
        order.render();
        extras.addView(order);
        EditText minutes=new EditText(c);
        minutes.setText("1");
        controls.toggle(extras,R.string.wake_global,true);
        LinearLayout maths=controls.col();
        controls.mathControls(maths,sample);
        draw(maths,width-72,"math");
        assertEquals("custom",sample.mathDifficulty);
        Options.clockSettings(c,extras);
        draw(extras,width-56,"beta");
        ((LinearLayout)order.getChildAt(1)).getChildAt(2).performClick();
        assertEquals(Arrays.asList(2,1,4),sample.sequence());
        AlarmModel a=new AlarmModel(), b=new AlarmModel();
        a.id=9; a.hour=7; a.minute=30; a.label="Entraînement du matin";
        a.snoozeMinutes=15; a.wakeModeMask=AlarmModel.STROOP|AlarmModel.MODE_QR|AlarmModel.MODE_MATH;
        a.vibrationEnabled=true;
        AlarmListAdapter adapter=new AlarmListAdapter(c,null);
        adapter.setItems(Arrays.asList(b,a));
        assertEquals(9,adapter.getItem(0).id);
        c.getSharedPreferences("clock_format",0).edit().putInt("mode",1).apply();
        draw(adapter.getView(0,null,new ListView(c)),width,"card");
        WakeStats.prefs(c).edit().putInt("palette",dark?1:6).apply();
        draw(adapter.getView(0,null,new ListView(c)),width,"palette");
        for(int rank=0;rank<3;rank++) {
            MorningGame game=new MorningGame(c,AlarmModel.STROOP,rank,()->{},ignored->{});
            draw(game,width-56,"stroop-"+rank);
            assertEquals(rank+3,buttons(game));
        }
    }

    private int buttons(View v) {
        if(v.getVisibility()!=View.VISIBLE) return 0;
        if(v instanceof Button b) {
            assertEquals(Gravity.CENTER,b.getGravity() & (Gravity.HORIZONTAL_GRAVITY_MASK|Gravity.VERTICAL_GRAVITY_MASK));
            assertEquals(0,b.getLayout().getEllipsisCount(0));
            assertTrue(b.getText().toString(),b.getPaint().measureText(b.getText().toString())<=b.getWidth()+1);
            assertTrue(b.getHeight()>=48);
            return 1;
        }
        int result=0;
        if(v instanceof ViewGroup g)
            for(int i=0;i<g.getChildCount();i++) result+=buttons(g.getChildAt(i));
        return result;
    }

    private void draw(View v,int width,String name) throws IOException {
        v.setBackgroundColor(Ui.bg(c));
        v.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
        v.layout(0,0,width,v.getMeasuredHeight());
        assertTrue(v.getHeight()>0);
        Bitmap bitmap=Bitmap.createBitmap(width,v.getHeight(),Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(bitmap));
        File dir=new File("build/layouts");
        dir.mkdirs();
        try(FileOutputStream out=new FileOutputStream(new File(dir,name+"-"+width+".png"))) {
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG,100,out));
        }
    }
}
