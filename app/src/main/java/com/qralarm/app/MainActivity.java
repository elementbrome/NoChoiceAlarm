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
    private TextView permissionWarning;
    private boolean permissionsFlowStarted;
    private int currentPalette, currentTitle, currentPack, currentTap;
    private boolean currentDarkTheme;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        currentPalette = WakeStats.palette(this);
        currentDarkTheme = Ui.isDark(this);
        buildUi();
        if (!getPreferences(MODE_PRIVATE).getBoolean("intro_shown",false)) {
            getPreferences(MODE_PRIVATE).edit().putBoolean("intro_shown",true).apply();
            Ui.dialogBuilder(this)
                    .setTitle(R.string.permissions_needed_title)
                    .setMessage(R.string.permissions_needed_message)
                    .setCancelable(false)
                    .setPositiveButton(R.string.continue_button,(d,w)->requestRuntimePermissions())
                    .show();
        }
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
        currentPack=Unlocks.selected(this,0);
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
        Unlocks.decorate(stats,0);
        header.addView(stats, new LinearLayout.LayoutParams(Ui.dp(this,48), Ui.dp(this,48)));

        currentTitle=WakeStats.title(this);
        View trophy;
        String description=getString(R.string.rewards_title);
        if(currentTitle<0) {
            ImageButton icon=new ImageButton(this);
            icon.setImageResource(R.drawable.ic_trophy);
            icon.setColorFilter(Ui.isDark(this) ? 0xFFFFC45E : 0xFF995600);
            Unlocks.decorate(icon,1);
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
        Unlocks.decorate(settingsBtn,2);
        header.addView(settingsBtn,sp);

        content.addView(header, new LinearLayout.LayoutParams(-1, -2));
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

        ListView list = new ListView(this);
        list.setDivider(null);
        list.setSelector(android.R.color.transparent);
        list.setClipToPadding(true);
        list.setPadding(0,Ui.dp(this,10),0,Ui.dp(this,10));
        list.setCacheColorHint(Color.TRANSPARENT);

        adapter = new AlarmListAdapter(this,new AlarmListAdapter.Listener() {
            @Override public void onToggle(AlarmModel alarm, boolean enabled) {
                alarm.enabled=enabled;
                if(enabled) adapter.activated(alarm.id);
                AlarmStore.save(MainActivity.this,alarm);
                if (enabled) {
                    AlarmScheduler.schedule(MainActivity.this,alarm);
                    Toast.makeText(MainActivity.this,AlarmScheduler.timeUntilText(MainActivity.this,alarm),Toast.LENGTH_LONG).show();
                } else {
                    AlarmScheduler.cancelRegular(MainActivity.this,alarm.id);
                    AlarmScheduler.cancelSnooze(MainActivity.this,alarm.id);
                }
                refresh();
            }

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
        setContentView(root);
        Ui.applySystemBarInsets(root,0,0,0,0);
        root.post(() -> Ui.hideStatusBar(this));
    }

    @Override protected void onResume() {
        super.onResume();
        if (currentPack!=Unlocks.selected(this,0) || currentTap!=Unlocks.selected(this,2) || currentTitle!=WakeStats.title(this) || Ui.isDark(this) != currentDarkTheme || currentPalette != WakeStats.palette(this)) {
            recreate();
            return;
        }
        if(currentTap!=0) animatedTitle.postDelayed(tick,5000);
        recoverActiveAlarm();
        refresh();
        updatePermissionWarning();
        if (getPreferences(MODE_PRIVATE).getBoolean("intro_shown",false) && !permissionsFlowStarted) {
            if (runtimePermissionsGranted()) { AlarmStatusNotifier.update(this); maybeRequestFullScreenAccess(); }
        }
    }

    private TextView animatedTitle;
    private final Runnable tick=new Runnable(){
        public void run(){
            if(animatedTitle.isShown() && hasWindowFocus()) Unlocks.animate(animatedTitle,2);
            animatedTitle.postDelayed(this,5000);
        }
    };
    @Override protected void onPause(){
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
        AlarmStatusNotifier.update(this);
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


    private void duplicateAlarm(AlarmModel source) {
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

        // A copied alarm that uses an individual QR must remain truly individual.
        if (!copy.useGlobalQr) copy.customQrToken = QrUtils.newToken();

        BatteryGuard.prefs(this).edit().putString("group_"+copy.id,GlobalOptions.group(this,source.id)).apply();
        AlarmStore.save(this,copy);
        refresh();
        Toast.makeText(this,R.string.alarm_duplicated_disabled,Toast.LENGTH_SHORT).show();
    }

    private void confirmDelete(AlarmModel a) {
        String lbl = a.label == null ? "" : a.label.trim();
        Ui.dialogBuilder(this)
                .setTitle(R.string.delete_alarm_title)
                .setMessage(a.timeText() + (lbl.isEmpty()?"":" · "+lbl))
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
        permissionsFlowStarted=true;
        requestPermissions(missing.toArray(new String[0]),REQ_PERMS);
    }

    @Override public void onRequestPermissionsResult(int requestCode,String[] permissions,int[] grants) {
        super.onRequestPermissionsResult(requestCode,permissions,grants);
        permissionsFlowStarted=false;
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
