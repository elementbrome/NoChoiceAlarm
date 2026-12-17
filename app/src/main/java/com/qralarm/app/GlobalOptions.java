package com.qralarm.app;

import android.app.*;
import android.content.*;
import android.text.InputFilter;
import android.view.*;
import android.widget.*;
import java.util.*;
import org.json.JSONArray;

final class GlobalOptions {
    private final Activity c;
    private final SharedPreferences p;
    private final LinearLayout root;
    private int dp(int n) { return Ui.dp(c,n); }

    GlobalOptions(Activity activity, LinearLayout card) {
        c=activity;
        root=card;
        p=BatteryGuard.prefs(c);
    }

    private TextView action(String text,Runnable click) {
        TextView t=Ui.text(c,text,15,Ui.text(c),true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(10),dp(10),dp(10),dp(10));
        t.setMinHeight(dp(48));
        t.setBackground(Ui.rounded(Ui.surface2(c),14,c));
        t.setOnClickListener(v->click.run());
        return t;
    }

    private void toggle(String key,int title,int hint,LinearLayout details) {
        Switch sw=new Switch(c);
        Ui.tintSwitch(sw);
        sw.setText(title);
        sw.setTextSize(16);
        sw.setTextColor(Ui.text(c));
        sw.setSwitchPadding(dp(12));
        sw.setShowText(false);
        sw.setMinHeight(dp(52));
        sw.setChecked(p.getBoolean(key,false));
        if(key.equals("volume") && sw.isChecked()) sw.setText(c.getString(title)+"  🔒");
        root.addView(sw,-1,-2);
        TextView help=Ui.text(c,c.getString(hint),14,Ui.muted(c),false);
        help.setPadding(0,0,0,dp(10));
        root.addView(help,-1,-2);
        if(details!=null) {
            root.addView(details,-1,-2);
            details.setVisibility(sw.isChecked()?View.VISIBLE:View.GONE);
        }
        sw.setOnCheckedChangeListener((v,on)->{
            p.edit().putBoolean(key,on).apply();
            if(key.equals("volume")) sw.setText(c.getString(title)+(on?"  🔒":""));
            if(details!=null) details.setVisibility(on?View.VISIBLE:View.GONE);
            if(key.equals("battery")) {
                BatteryGuard.plan(c);
                if(on && !c.getSystemService(NotificationManager.class).areNotificationsEnabled())
                    Toast.makeText(c,R.string.need_notices,Toast.LENGTH_LONG).show();
            }
        });
    }

    void protections() {
        toggle("volume",R.string.lock_volume,R.string.lock_help,null);
        LinearLayout panel=new LinearLayout(c);
        panel.setOrientation(LinearLayout.VERTICAL);
        toggle("battery",R.string.battery_guard,R.string.battery_help,panel);
        range(panel,"threshold",R.string.battery_limit,5,30,10);
        range(panel,"hours",R.string.battery_window,1,12,8);
    }

    private void range(LinearLayout panel,String key,int label,int min,int max,int fallback) {
        int value=p.getInt(key,fallback);
        TextView text=Ui.text(c,c.getString(label,value),15,Ui.text(c),true);
        panel.addView(text,-1,-2);
        SeekBar bar=new SeekBar(c);
        bar.setMax(max);
        bar.setMin(min);
        bar.setProgress(value);
        bar.setContentDescription(text.getText());
        bar.setProgressTintList(android.content.res.ColorStateList.valueOf(Ui.accent(c)));
        bar.setThumbTintList(android.content.res.ColorStateList.valueOf(Ui.accent(c)));
        panel.addView(bar,-1,dp(48));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar b) {}
            public void onStopTrackingTouch(SeekBar b) { BatteryGuard.plan(c); }
            public void onProgressChanged(SeekBar b,int n,boolean user) {
                text.setText(c.getString(label,n));
                bar.setContentDescription(text.getText());
                if(!user) return;
                p.edit().putInt(key,n).apply();
                if(!b.isPressed()) BatteryGuard.plan(c);
            }
        });
    }

    static List<String> names(Context c) {
        List<String> result=new ArrayList<>();
        try {
            JSONArray list=new JSONArray(BatteryGuard.prefs(c).getString("groups","[]"));
            for(int i=0;i<list.length();i++) result.add(list.getString(i));
        } catch(org.json.JSONException ignored) {}
        return result;
    }

    static String group(Context c,long id) {
        return BatteryGuard.prefs(c).getString("group_"+id,"");
    }

    void categories() {
        LinearLayout panel=new LinearLayout(c);
        panel.setOrientation(LinearLayout.VERTICAL);
        toggle("grouping",R.string.categories,R.string.groups_help,panel);
        render(panel);
    }

    private void render(LinearLayout panel) {
        panel.removeAllViews();
        for(String name:names(c)) {
            TextView edit=action(name,()->edit(panel,name));
            edit.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams size=new LinearLayout.LayoutParams(-1,-2);
            size.bottomMargin=dp(6);
            panel.addView(edit,size);
        }
        TextView add=action(c.getString(R.string.new_group),()->edit(panel,null));
        add.setTextColor(Ui.accent(c));
        panel.addView(add,-1,-2);
    }

    private Runnable refresh;
    void rename(String old,Runnable refresh) {
        this.refresh=refresh;
        edit(null,old);
    }
    private void edit(LinearLayout panel,String old) {
        EditText field=new EditText(c);
        field.setSingleLine();
        field.setBackground(Ui.outlined(Ui.surface2(c),Ui.accent(c),14,c));
        field.setPadding(dp(14),dp(14),dp(14),dp(14));
        field.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
        field.setFilters(new InputFilter[]{new InputFilter.LengthFilter(32)});
        field.setHint(R.string.group_name);
        field.setTextColor(Ui.text(c));
        field.setHintTextColor(Ui.muted(c));
        field.setText(old);
        field.selectAll();
        FrameLayout wrap=new FrameLayout(c);
        wrap.setPadding(dp(20),dp(8),dp(20),0);
        wrap.addView(field,-1,-2);
        AlertDialog.Builder builder=Ui.dialogBuilder(c).setTitle(R.string.group_name).setView(wrap)
                .setNegativeButton(android.R.string.cancel,null).setPositiveButton(R.string.group_save,null);
        if(old!=null) builder.setNeutralButton(R.string.remove_group,(d,w)->
                Ui.dialogBuilder(c).setTitle(old).setMessage(R.string.keep_alarms)
                    .setNegativeButton(android.R.string.cancel,null)
                    .setPositiveButton(R.string.remove_group,(dialog,i)->save(panel,old,"")).show());
        AlertDialog dialog=builder.show();
        field.requestFocus();
        dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
        field.setOnEditorActionListener((v,action,event)->{
            if(action!=android.view.inputmethod.EditorInfo.IME_ACTION_DONE) return false;
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick();
            return true;
        });
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            String name=field.getText().toString().trim();
            boolean invalid=name.isEmpty() || name.equalsIgnoreCase(c.getString(R.string.other_group));
            for(String n:names(c)) if(!n.equals(old) && n.equalsIgnoreCase(name)) invalid=true;
            if(invalid) {field.setError(c.getString(R.string.invalid_group)); return;}
            save(panel,old,name);
            dialog.dismiss();
        });
    }

    private void save(LinearLayout panel,String old,String name) {
        List<String> all=names(c);
        SharedPreferences.Editor e=p.edit();
        if(old==null) all.add(name);
        else {
            if(name.isEmpty()) all.remove(old);
            else if(all.contains(old)) all.set(all.indexOf(old),name);
            for(AlarmModel alarm:AlarmStore.all(c)) if(group(c,alarm.id).equals(old))
                e.putString("group_"+alarm.id,name);
        }
        e.putString("groups",new JSONArray(all).toString()).apply();
        if(panel!=null) render(panel);
        if(refresh!=null) refresh.run();
    }
}
