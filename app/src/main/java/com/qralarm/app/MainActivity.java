package com.qralarm.app;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {
    private static final int REQ_PERMS = 300;
    private AlarmListAdapter adapter;
    private TextView permissionWarning,upcoming;
    private LinearLayout copyNotice;
    private ListView list;
    private int currentPalette, currentTitle, currentTap;
    private boolean currentDarkTheme;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        currentPalette = WakeStats.palette(this);
        currentDarkTheme = Ui.isDark(this);
        buildUi();
    }

    private void buildUi() {
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Ui.bg(this));

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(0,0,0,Ui.dp(this,96));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setPadding(Ui.dp(this, 22), Ui.dp(this, 24), Ui.dp(this, 22), Ui.dp(this, 16));
        header.setBackgroundColor(Ui.bg(this));

        TextView title = Ui.displayText(this,getString(R.string.alarms_title),34,Ui.text(this));
        currentTap=Unlocks.selected(this,2);
        animatedTitle=title;
        title.setMaxLines(1);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        title.setAutoSizeTextTypeUniformWithConfiguration(16, 34, 1, android.util.TypedValue.COMPLEX_UNIT_SP);
        header.addView(title,new LinearLayout.LayoutParams(0,-2,1f));

        ImageButton stats = new ImageButton(this);
        stats.setImageResource(R.drawable.ic_stats);
        stats.setContentDescription(getString(R.string.stats_title));
        stats.setBackground(Ui.rounded(Ui.surface2(this), 14, this));
        stats.setColorFilter(Ui.accent(this));
        stats.setOnClickListener(v -> startActivity(new Intent(this, ProgressActivity.class)));
        header.addView(stats, new LinearLayout.LayoutParams(Ui.dp(this,48), Ui.dp(this,48)));

        currentTitle=WakeStats.title(this);
        View trophy;
        String description=getString(R.string.rewards_title);
        if(currentTitle<0) {
            ImageButton icon=new ImageButton(this);
            icon.setImageResource(R.drawable.ic_trophy);
            icon.setColorFilter(Ui.isDark(this) ? 0xFFFFC45E : 0xFF995600);
            trophy=icon;
        } else {
            String name=getResources().getStringArray(R.array.titles)[currentTitle];
            TextView badge=Ui.text(this,name.split(" ",2)[0],23,Ui.text(this),false);
            badge.setGravity(Gravity.CENTER);
            trophy=badge;
            description+=" · "+name;
        }
        trophy.setContentDescription(description);
        trophy.setBackground(Ui.rounded(Ui.surface2(this), 14, this));
        trophy.setOnClickListener(v -> startActivity(new Intent(this, ProgressActivity.class)
                .putExtra(ProgressActivity.REWARDS, true)));
        LinearLayout.LayoutParams trophySize = new LinearLayout.LayoutParams(Ui.dp(this,48), Ui.dp(this,48));
        trophySize.leftMargin = Ui.dp(this, 6);
        header.addView(trophy, trophySize);

        ImageButton settingsBtn = new ImageButton(this);
        settingsBtn.setImageResource(R.drawable.ic_settings);
        settingsBtn.setColorFilter(Ui.text(this));
        settingsBtn.setBackground(Ui.rounded(Ui.surface2(this),14,this));
        settingsBtn.setPadding(Ui.dp(this,8),Ui.dp(this,8),Ui.dp(this,8),Ui.dp(this,8));
        settingsBtn.setContentDescription(getString(R.string.settings_content_description));
        settingsBtn.setOnClickListener(v -> startActivity(new Intent(this, SettingsActivity.class)));
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(Ui.dp(this,48),Ui.dp(this,48));
        sp.leftMargin = Ui.dp(this,8);
        header.addView(settingsBtn,sp);

        content.addView(header, new LinearLayout.LayoutParams(-1, -2));
        upcoming=Ui.text(this,"",14,Ui.activeRepeatText(this),true);
        upcoming.setPadding(Ui.dp(this,22),0,Ui.dp(this,16),Ui.dp(this,14));
        upcoming.setVisibility(View.GONE);
        content.addView(upcoming,-1,-2);
        View separator = new View(this);
        separator.setBackgroundColor(Ui.stroke(this));
        content.addView(separator, new LinearLayout.LayoutParams(-1, Ui.dp(this, 1)));

        permissionWarning = Ui.text(this,"",14,Ui.warningText(this),true);
        permissionWarning.setPadding(Ui.dp(this,14),Ui.dp(this,10),Ui.dp(this,14),Ui.dp(this,10));
        permissionWarning.setBackground(Ui.rounded(Ui.warningBg(this),12,this));
        permissionWarning.setVisibility(View.GONE);
        permissionWarning.setOnClickListener(v -> {
            if (!runtimePermissionsGranted()) requestRuntimePermissions();
            else openFullScreenSettings();
        });
        LinearLayout.LayoutParams warnP = new LinearLayout.LayoutParams(-1,-2);
        warnP.leftMargin=Ui.dp(this,16); warnP.rightMargin=Ui.dp(this,16); warnP.topMargin=Ui.dp(this,14);
        content.addView(permissionWarning,warnP);

        list = new ListView(this);
        list.setDivider(null);
        list.setSelector(android.R.color.transparent);
        list.setClipToPadding(true);
        list.setPadding(0,Ui.dp(this,10),0,Ui.dp(this,10));
        list.setCacheColorHint(Color.TRANSPARENT);

        adapter = new AlarmListAdapter(this,new AlarmListAdapter.Listener() {
            @Override public void onToggle(AlarmModel alarm, boolean enabled) {
                AlarmModel current=AlarmStore.get(MainActivity.this,alarm.id);
                if(current==null || current.enabled==enabled){ refresh(); return; }
                if(!enabled && current.repeatMask!=0)
                    askSkip(current);
                else setEnabled(current,enabled);
            }

            @Override public void onGroup(java.util.Set<Long> ids,boolean enabled){
                AlarmStore.toggleGroup(MainActivity.this,ids,enabled);
                refresh();
            }

            @Override public void undoSkip(AlarmModel alarm){
                AlarmModel current=AlarmStore.get(MainActivity.this,alarm.id);
                if(current!=null && current.enabled && current.skipDay==alarm.skipDay)
                    skip(current,-1);
                else refresh();
            }
            @Override public void onReminderChanged(){updateUpcoming();}

            @Override public void onDuplicate(AlarmModel alarm) {
                duplicateAlarm(alarm);
            }

            @Override public void onDelete(AlarmModel alarm) {
                confirmDelete(alarm);
            }
        });
        list.setAdapter(adapter);
        list.setOnItemClickListener((p,v,pos,id)-> openEdit(adapter.getItem(pos).id));

        TextView empty = Ui.text(this,getString(R.string.empty_alarms),16,Ui.muted(this),false);
        empty.setGravity(Gravity.CENTER);
        empty.setLineSpacing(0,1.3f);

        content.addView(list,new LinearLayout.LayoutParams(-1,0,1f));
        root.addView(content,new FrameLayout.LayoutParams(-1,-1));
        root.addView(empty,new FrameLayout.LayoutParams(0,0));
        list.setEmptyView(empty);
        FrameLayout.LayoutParams ep = new FrameLayout.LayoutParams(-1,-2,Gravity.CENTER);
        ep.leftMargin=Ui.dp(this,35); ep.rightMargin=Ui.dp(this,35);
        empty.setLayoutParams(ep);

        TextView fab = Ui.text(this,"+",34,Color.WHITE,false);
        fab.setGravity(Gravity.CENTER);
        fab.setBackground(Ui.gradient(29,this));
        fab.setElevation(Ui.dp(this,10));
        fab.setOnClickListener(v -> openEdit(-1));
        FrameLayout.LayoutParams fp = new FrameLayout.LayoutParams(Ui.dp(this,60),Ui.dp(this,60),Gravity.BOTTOM|Gravity.END);
        fp.rightMargin=Ui.dp(this,22); fp.bottomMargin=Ui.dp(this,24);
        root.addView(fab,fp);
        copyNotice=new LinearLayout(this);
        copyNotice.setGravity(Gravity.CENTER_VERTICAL);
        copyNotice.setPadding(Ui.dp(this,14),Ui.dp(this,4),Ui.dp(this,8),Ui.dp(this,4));
        copyNotice.setBackground(Ui.outlined(Ui.surface2(this),Ui.stroke(this),18,this));
        copyNotice.setElevation(Ui.dp(this,6));
        copyNotice.setVisibility(View.GONE);
        FrameLayout.LayoutParams np=new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM);
        np.setMargins(Ui.dp(this,16),0,Ui.dp(this,94),Ui.dp(this,20));
        root.addView(copyNotice,np);
        setContentView(root);
        Ui.applySystemBarInsets(root,0,0,0,0);
        root.post(() -> Ui.hideStatusBar(this));
    }

    @Override protected void onResume() {
        super.onResume();
        if (currentTap!=Unlocks.selected(this,2) || currentTitle!=WakeStats.title(this) || Ui.isDark(this) != currentDarkTheme || currentPalette != WakeStats.palette(this)) {
            recreate();
            return;
        }
        if(currentTap!=0) animatedTitle.postDelayed(tick,5000);
        upcoming.removeCallbacks(updateClock);
        upcoming.postDelayed(updateClock,60000-System.currentTimeMillis()%60000);
        recoverActiveAlarm();
        refresh();
        updatePermissionWarning();
        if (runtimePermissionsGranted()) AlarmStatusNotifier.update(this);
    }

    private TextView animatedTitle;
    private final Runnable tick=new Runnable(){
        public void run(){
            if(animatedTitle.isShown() && hasWindowFocus()) Unlocks.animate(animatedTitle,2);
            animatedTitle.postDelayed(this,5000);
        }
    };
    @Override protected void onPause(){
        upcoming.removeCallbacks(updateClock);
        if(animatedTitle!=null) animatedTitle.removeCallbacks(tick);
        super.onPause();
    }

    private void recoverActiveAlarm() {
        long id = AlarmService.getActiveAlarmId(this);
        if (id < 0 || AlarmStore.get(this,id) == null) return;
        try {
            boolean reminder = AlarmService.isReminder(this, id);
            Intent service = new Intent(this,AlarmService.class).setAction(AlarmService.ACTION_START)
                    .putExtra(AlarmScheduler.EXTRA_ALARM_ID,id).putExtra(AlarmScheduler.EXTRA_SNOOZE, reminder);
            if (Build.VERSION.SDK_INT >= 26) startForegroundService(service); else startService(service);
            Intent ring = new Intent(this,RingActivity.class).putExtra(AlarmScheduler.EXTRA_ALARM_ID,id)
                    .putExtra(AlarmScheduler.EXTRA_SNOOZE, reminder);
            startActivity(ring);
        } catch (RuntimeException e) {
            // Never let a stale foreground-service state make the launcher activity crash.
            getSharedPreferences(AlarmService.ACTIVE_PREF,MODE_PRIVATE).edit().remove("id").apply();
        }
    }

    private final android.content.SharedPreferences.OnSharedPreferenceChangeListener reminderChanged =
            (prefs, key) -> {
                if (adapter != null) adapter.notifyDataSetChanged();
            };

    @Override protected void onStart() {
        super.onStart();
        getSharedPreferences(AlarmScheduler.DUE, MODE_PRIVATE)
                .registerOnSharedPreferenceChangeListener(reminderChanged);
    }

    @Override protected void onStop() {
        getSharedPreferences(AlarmScheduler.DUE, MODE_PRIVATE)
                .unregisterOnSharedPreferenceChangeListener(reminderChanged);
        super.onStop();
    }

    private void refresh() {
        if (adapter != null) adapter.setItems(AlarmStore.all(this));
        updateUpcoming();
        AlarmStatusNotifier.update(this);
    }

    private final Runnable updateClock=new Runnable(){
        public void run(){
            adapter.setItems(AlarmStore.all(MainActivity.this));
            updateUpcoming();
            upcoming.postDelayed(this,60000-System.currentTimeMillis()%60000);
        }
    };

    private void updateUpcoming(){
        long now=System.currentTimeMillis(), next=Long.MAX_VALUE;
        boolean reminder=false;
        for(int i=0;i<adapter.getCount();i++){
            AlarmModel a=adapter.getItem(i);
            long regular=Checks.regular(this,a.id);
            if(a.enabled && regular>now && regular<next){next=regular;reminder=false;}
            long due=AlarmScheduler.due(this,a.id);
            if(due>now && due<next){next=due;reminder=true;}
        }
        upcoming.setVisibility(next==Long.MAX_VALUE?View.GONE:View.VISIBLE);
        if(next==Long.MAX_VALUE)return;
        long minutes=(next-now+59999)/60000;
        long days=minutes/1440,hours=minutes/60%24;
        String remaining=(days>0?getString(R.string.days184,(int)days)+" ":"")
                +(hours>0?hours+" h ":"")+(minutes%60>0?minutes%60+" min":"");
        String text=getString(reminder?R.string.next_reminder184:R.string.upcoming184,ClockFormat.at(this,next));
        android.text.SpannableString subtitle=new android.text.SpannableString(text+"   ·   "+getString(R.string.in184,remaining.trim()));
        subtitle.setSpan(new android.text.style.ForegroundColorSpan(Ui.muted(this)),text.length(),subtitle.length(),33);
        upcoming.setText(subtitle);
    }

    private void setEnabled(AlarmModel alarm,boolean enabled){
        alarm.enabled=enabled;
        alarm.pausedByGroup=false;
        alarm.skipDay=-1;
        AlarmStore.save(this,alarm);
        AlarmScheduler.schedule(this,alarm);
        if(enabled){
            adapter.activated(alarm.id);
            Toast.makeText(this,AlarmScheduler.timeUntilText(this,alarm),Toast.LENGTH_LONG).show();
        }else AlarmScheduler.cancelSnooze(this,alarm.id);
        refresh();
    }

    private void skip(AlarmModel alarm,long day){
        alarm.skipDay=day;
        AlarmStore.save(this,alarm);
        AlarmScheduler.schedule(this,alarm);
        refresh();
    }

    private void askSkip(AlarmModel alarm){
        long now=System.currentTimeMillis();
        long scheduled=Checks.regular(this,alarm.id);
        long target=scheduled>now?scheduled:AlarmScheduler.nextTrigger(alarm,now);
        LinearLayout body=new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        int pad=Ui.dp(this,20);
        body.setPadding(pad,pad,pad,0);
        TextView date=Ui.text(this,AlarmScheduler.stamp(this,target),17,Ui.text(this),true);
        date.setGravity(Gravity.CENTER);
        body.addView(date,-1,-2);
        TextView once=choice(body,R.string.skip_once184,true);
        TextView off=choice(body,R.string.skip_all184,false);
        if(AlarmScheduler.skippedAt(alarm,now)!=0)once.setVisibility(View.GONE);
        AlertDialog dialog=Ui.dialogBuilder(this).setTitle(R.string.skip_title184).setView(body)
                .setNegativeButton(R.string.cancel,null).show();
        once.setOnClickListener(v->{
            dialog.dismiss();
            AlarmModel fresh=AlarmStore.get(this,alarm.id);
            if(fresh!=null && fresh.enabled && fresh.repeatMask!=0 && target>System.currentTimeMillis()
                    && Checks.regular(this,alarm.id)==scheduled)skip(fresh,AlarmScheduler.day(target));
            else refresh();
        });
        off.setOnClickListener(v->{
            dialog.dismiss();
            AlarmModel fresh=AlarmStore.get(this,alarm.id);
            if(fresh!=null)setEnabled(fresh,false);
        });
    }

    private TextView choice(LinearLayout body,int res,boolean primary){
        TextView action=Ui.text(this,getString(res),16,primary?Ui.activeRepeatText(this):Ui.text(this),true);
        action.setGravity(Gravity.CENTER);
        int p=Ui.dp(this,12);
        action.setPadding(p,p,p,p);
        action.setMinHeight(Ui.dp(this,52));
        action.setBackground(primary?Ui.outlined(Ui.surfaceActive(this),Ui.accent(this),16,this)
                :Ui.rounded(Ui.surface2(this),16,this));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.topMargin=p;
        body.addView(action,lp);
        return action;
    }

    private final Runnable hideCopy=()->copyNotice.setVisibility(View.GONE);
    private void showCopy(long id){
        int index=adapter.positionOf(id);
        if(index<0)return;
        list.setSelectionFromTop(index,Ui.dp(this,8));
        list.post(()->{
            int at=adapter.positionOf(id);
            View row=list.getChildAt(at-list.getFirstVisiblePosition());
            if(row==null || !android.animation.ValueAnimator.areAnimatorsEnabled())return;
            android.graphics.drawable.GradientDrawable glow=Ui.outlined(Color.TRANSPARENT,Ui.accent(this),20,this);
            View card=((android.view.ViewGroup)row).getChildAt(((android.view.ViewGroup)row).getChildCount()-1);
            card.setForeground(glow);
            android.animation.ObjectAnimator.ofInt(glow,"alpha",0,255,255,0).setDuration(1550).start();
        });
        copyNotice.removeCallbacks(hideCopy);
        copyNotice.removeAllViews();
        copyNotice.addView(Ui.text(this,getString(R.string.alarm_duplicated_disabled),13,Ui.text(this),false),
                new LinearLayout.LayoutParams(0,-2,1));
        TextView edit=Ui.text(this,getString(R.string.edit_copy184),14,Ui.activeRepeatText(this),true);
        edit.setGravity(Gravity.CENTER);
        edit.setMinHeight(Ui.dp(this,48));
        edit.setMinWidth(Ui.dp(this,68));
        edit.setOnClickListener(v->{
            hideCopy.run();
            if(AlarmStore.get(this,id)!=null)openEdit(id);
        });
        copyNotice.addView(edit);
        copyNotice.setVisibility(View.VISIBLE);
        copyNotice.postDelayed(hideCopy,6000);
    }

    private void openEdit(long id) {
        if (!runtimePermissionsGranted()) {
            Toast.makeText(this,R.string.grant_permissions_first,Toast.LENGTH_LONG).show();
            requestRuntimePermissions();
            return;
        }
        Intent i = new Intent(this,EditAlarmActivity.class);
        if (id >= 0) i.putExtra(AlarmScheduler.EXTRA_ALARM_ID,id);
        startActivity(i);
    }


    void duplicateAlarm(AlarmModel source) {
        if (!WakeRules.validModes(source.wakeModeMask)) {
            Toast.makeText(this, R.string.challenge_limit, Toast.LENGTH_LONG).show();
            return;
        }
        AlarmModel copy = AlarmModel.fromJsonString(source.toJsonString());
        if (copy == null) {
            Toast.makeText(this,R.string.duplicate_alarm_failed,Toast.LENGTH_SHORT).show();
            return;
        }

        long newId = System.currentTimeMillis();
        while (AlarmStore.get(this,newId) != null) newId++;
        copy.id = newId;
        copy.enabled = false;
        copy.skipDay=-1;
        copy.pausedByGroup=false;

        // A copied alarm that uses an individual QR must remain truly individual.
        if (!copy.useGlobalQr) copy.customQrToken = QrUtils.newToken();

        BatteryGuard.prefs(this).edit().putString("group_"+copy.id,GlobalOptions.group(this,source.id)).apply();
        AlarmStore.save(this,copy);
        refresh();
        showCopy(copy.id);
    }

    private void confirmDelete(AlarmModel a) {
        String lbl = a.label == null ? "" : a.label.trim();
        Ui.dialogBuilder(this)
                .setTitle(R.string.delete_alarm_title)
                .setMessage(a.timeText(this) + (lbl.isEmpty()?"":" · "+lbl))
                .setNegativeButton(R.string.cancel,null)
                .setPositiveButton(R.string.delete,(d,w)-> {
                    AlarmScheduler.cancelRegular(this,a.id);
                    AlarmScheduler.cancelSnooze(this,a.id);
                    AlarmStore.delete(this,a.id);
                    refresh();
                }).show();
    }

    private boolean runtimePermissionsGranted() {
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) return false;
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return false;
        if (Build.VERSION.SDK_INT <= 28 && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) return false;
        return true;
    }

    private void requestRuntimePermissions() {
        List<String> missing = new ArrayList<>();
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) missing.add(Manifest.permission.CAMERA);
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) missing.add(Manifest.permission.POST_NOTIFICATIONS);
        if (Build.VERSION.SDK_INT <= 28 && checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) missing.add(Manifest.permission.WRITE_EXTERNAL_STORAGE);
        if (missing.isEmpty()) {
            maybeRequestFullScreenAccess();
            return;
        }
        requestPermissions(missing.toArray(new String[0]),REQ_PERMS);
    }

    @Override public void onRequestPermissionsResult(int requestCode,String[] permissions,int[] grants) {
        super.onRequestPermissionsResult(requestCode,permissions,grants);
        updatePermissionWarning();
        if (requestCode==REQ_PERMS) {
            if (runtimePermissionsGranted()) { AlarmStatusNotifier.update(this); maybeRequestFullScreenAccess(); }
            else Ui.dialogBuilder(this)
                    .setTitle(R.string.permission_required_title)
                    .setMessage(R.string.permission_required_message)
                    .setNegativeButton(R.string.close,null)
                    .setPositiveButton(R.string.settings,(d,w)-> {
                        try { startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+getPackageName()))); }
                        catch(Exception ignored) {}
                    }).show();
        }
    }

    private void maybeRequestFullScreenAccess() {
        if (Build.VERSION.SDK_INT < 34) return;
        NotificationManager nm = (NotificationManager)getSystemService(NOTIFICATION_SERVICE);
        if (nm.canUseFullScreenIntent()) return;
        if (getPreferences(MODE_PRIVATE).getBoolean("fsi_prompted",false)) return;
        getPreferences(MODE_PRIVATE).edit().putBoolean("fsi_prompted",true).apply();
        Ui.dialogBuilder(this)
                .setTitle(R.string.fullscreen_title)
                .setMessage(R.string.fullscreen_message)
                .setNegativeButton(R.string.later,null)
                .setPositiveButton(R.string.open_settings,(d,w)-> openFullScreenSettings()).show();
    }

    private void openFullScreenSettings() {
        if (Build.VERSION.SDK_INT < 34) return;
        try { startActivity(new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:"+getPackageName()))); }
        catch (Exception ignored) {}
    }

    private void updatePermissionWarning() {
        StringBuilder sb = new StringBuilder();
        if (!runtimePermissionsGranted()) sb.append(getString(R.string.missing_permissions_warning));
        if (Build.VERSION.SDK_INT >= 34) {
            NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
            if (!nm.canUseFullScreenIntent()) {
                if (sb.length()>0) sb.append("\n");
                sb.append(getString(R.string.fullscreen_not_allowed_warning));
            }
        }
        permissionWarning.setText(sb.toString());
        permissionWarning.setVisibility(sb.length()==0?View.GONE:View.VISIBLE);
    }
    @Override public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) Ui.hideStatusBar(this);
    }

}
