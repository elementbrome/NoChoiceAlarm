package com.qralarm.app;

import android.app.*;
import android.content.Context;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.function.IntConsumer;

final class Options {
    final Context c;
    Options(Context c){this.c=c;}
    int dp(int n){return Ui.dp(c,n);}
    LinearLayout col(){LinearLayout v=new LinearLayout(c);v.setOrientation(LinearLayout.VERTICAL);return v;}
    LinearLayout row(LinearLayout parent){
        LinearLayout v=new LinearLayout(c);
        v.setGravity(Gravity.CENTER_VERTICAL);
        v.setBaselineAligned(false);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);
        p.topMargin=dp(6);
        parent.addView(v,p);
        return v;
    }
    void cell(LinearLayout row,View v){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);
        if(row.getChildCount()>0)p.setMarginStart(dp(5));
        row.addView(v,p);
    }
    TextView label(LinearLayout parent,int id){
        TextView v=Ui.text(c,c.getString(id),14,Ui.text(c),true);
        v.setPadding(0,dp(16),0,dp(4));
        parent.addView(v,-1,-2);
        return v;
    }
    void style(TextView v,boolean on){
        v.setSelected(on);
        v.setTextColor(on?Ui.activeRepeatText(c):Ui.text(c));
        v.setBackground(on?Ui.outlined(Ui.surfaceActive(c),Ui.accent(c),14,c):Ui.rounded(Ui.surface2(c),14,c));
    }
    TextView button(String text,Runnable action){
        TextView v=Ui.text(c,text,14,Ui.text(c),true);
        v.setGravity(Gravity.CENTER);
        v.setMinHeight(dp(48));
        v.setPadding(dp(4),dp(6),dp(4),dp(6));
        style(v,false);
        v.setOnClickListener(x->{Ui.pop(x);action.run();});
        return v;
    }
    Switch toggle(LinearLayout parent,int id,boolean checked){
        Switch sw=new Switch(c);
        sw.setText(id);
        sw.setTextSize(15);
        sw.setTextColor(Ui.text(c));
        sw.setChecked(checked);
        sw.setMinHeight(dp(52));
        sw.setSwitchPadding(dp(6));
        Ui.tintSwitch(sw);
        parent.addView(sw,-1,-2);
        return sw;
    }
    void group(LinearLayout parent,String[] labels,int selected,IntConsumer change){
        LinearLayout r=row(parent);
        for(int i=0;i<labels.length;i++){
            int index=i;
            TextView b=button(labels[i],()->{
                for(int j=0;j<r.getChildCount();j++)style((TextView)r.getChildAt(j),j==index);
                change.accept(index);
            });
            style(b,i==selected);
            cell(r,b);
        }
    }
    static void clockSettings(Activity a,LinearLayout p){
        Options ui=new Options(a);
        ui.label(p,R.string.clock_format);
        ui.group(p,new String[]{a.getString(R.string.theme_system),"12 h","24 h"},ClockFormat.mode(a),i->{
            a.getSharedPreferences("clock_format",0).edit().putInt("mode",i).apply();
            AlarmStatusNotifier.update(a);
            for(AlarmModel alarm:AlarmStore.all(a)){
                long deadline=AlarmScheduler.due(a,alarm.id);
                if(WakeRules.checkStart(deadline,alarm.checkSeconds)>System.currentTimeMillis())
                    ReminderNotification.show(a,alarm,deadline);
            }
        });
    }
    Runnable period(LinearLayout parent,java.util.function.IntSupplier hour,IntConsumer change){
        if(!ClockFormat.twelve(c)) return ()->{};
        LinearLayout container=col();
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(54),-2);
        p.setMarginStart(dp(6));
        parent.addView(container,p);
        Runnable refresh=()->{
            for(int i=0;i<2;i++)style((TextView)container.getChildAt(i),hour.getAsInt()/12==i);
        };
        for(int i=0;i<2;i++){
            int offset=12*i;
            container.addView(button(i==0?"AM":"PM",()->{
                change.accept(hour.getAsInt()%12+offset);
                refresh.run();
            }),-1,-2);
        }
        refresh.run();
        return refresh;
    }
    void checkOptions(LinearLayout parent,AlarmModel a,EditText minutes){
        Switch sw=toggle(parent,R.string.check_wake,a.checkSeconds>0);
        sw.setTextSize(16);
        LinearLayout box=col();
        parent.addView(box,-1,-2);
        LinearLayout r=row(box);
        r.setBackground(Ui.rounded(Ui.surface(c),16,c));
        TextView duration=Ui.text(c,"",21,Ui.text(c),true);
        duration.setGravity(Gravity.CENTER);
        int[] seconds={a.checkSeconds>0?Math.max(5,Math.round(a.checkSeconds/5f)*5):20};
        TextView timing=Ui.text(c,"",14,Ui.text(c),true);
        timing.setGravity(Gravity.CENTER);
        timing.setPadding(0,dp(10),0,0);
        box.addView(timing,-1,-2);
        Runnable update=()->{
            int interval=WakeRules.minutes(minutes.getText().toString());
            int max=WakeRules.maxCheck(interval);
            int selected=WakeRules.checkDuration(interval,seconds[0]);
            int wait=interval*60-selected;
            timing.setText(c.getString(R.string.check_timing,wait/60,wait%60,interval, max));
            box.setVisibility(sw.isChecked()?View.VISIBLE:View.GONE);
            a.checkSeconds=sw.isChecked()?selected:0;
            duration.setText(selected+" s");
            for(int i:new int[]{0,2}){
                boolean enabled=i==0?selected>5:selected<max;
                r.getChildAt(i).setEnabled(enabled);
                r.getChildAt(i).setAlpha(enabled?1f:.35f);
            }
        };
        for(int delta:new int[]{-5,5}){
            TextView b=button(delta<0?"‹":"›",()->{
                seconds[0]=Math.max(5,Math.min(WakeRules.maxCheck(WakeRules.minutes(minutes.getText().toString())),a.checkSeconds+delta));
                update.run();
            });
            b.setTextSize(30);
            b.setBackgroundColor(android.graphics.Color.TRANSPARENT);
            b.setContentDescription((delta<0?"−":"+")+"5 s");
            r.addView(b,dp(64),-2);
            if(delta<0)cell(r,duration);
        }
        TextView hint=Ui.text(c,c.getString(R.string.check_help),13,Ui.muted(c),false);
        hint.setPadding(0,dp(8),0,dp(8));
        box.addView(hint);
        NotificationManager nm=c.getSystemService(NotificationManager.class);
        TextView access=button("",()->{
            android.content.Intent settings=new android.content.Intent(!nm.areNotificationsEnabled()
                    ?android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS
                    :android.provider.Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT);
            settings.putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,c.getPackageName());
            if(nm.areNotificationsEnabled())settings.setData(android.net.Uri.parse("package:"+c.getPackageName()));
            if(settings.resolveActivity(c.getPackageManager())!=null)c.startActivity(settings);
        });
        Runnable permissions=()->{
            boolean blocked=!nm.areNotificationsEnabled();
            boolean limited=android.os.Build.VERSION.SDK_INT>=34 && !nm.canUseFullScreenIntent();
            access.setText(blocked?R.string.access_notifications:R.string.access_fullscreen);
            access.setVisibility(blocked||limited?View.VISIBLE:View.GONE);
        };
        box.addView(access,-1,-2);
        access.getViewTreeObserver().addOnWindowFocusChangeListener(focused->{if(focused)permissions.run();});
        permissions.run();
        minutes.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){}
            public void afterTextChanged(android.text.Editable s){update.run();}
        });
        sw.setOnCheckedChangeListener((v,on)->update.run());
        update.run();
    }
    void step(LinearLayout box,int title,int initial,int min,int max,IntConsumer change){
        label(box,title);
        LinearLayout r=row(box);
        TextView score=Ui.text(c,""+initial,18,Ui.text(c),true);
        score.setGravity(Gravity.CENTER);
        int[] val={initial};
        for(int delta:new int[]{-1,1}){
            TextView b=button(delta<0?"−":"+",()->{
                val[0]=Math.max(min,Math.min(max,val[0]+delta));
                score.setText(""+val[0]);
                change.accept(val[0]);
            });
            b.setContentDescription(c.getString(title)+(delta<0?" −":" +"));
            cell(r,b);
            if(delta<0) cell(r,score);
        }
    }
    void mathControls(LinearLayout box,AlarmModel a){
        MathOptions m=a.math;
        if(!"custom".equals(a.mathDifficulty)){
            boolean brutal=AlarmModel.MATH_BRUTAL.equals(a.mathDifficulty);
            boolean hard=AlarmModel.MATH_HARD.equals(a.mathDifficulty);
            boolean easy=AlarmModel.MATH_EASY.equals(a.mathDifficulty);
            m.min=easy?1:10;m.max=easy?9:99;
            m.ops=easy?1:hard?4:brutal?15:3;
            m.terms=brutal?5:2;
            m.count=1;m.signed=false;
            a.mathDifficulty="custom";
        }
        label(box,R.string.range_math);
        LinearLayout ranges=row(box);
        int[] mins={1,10,100},maxs={9,99,999};
        // Retain legacy custom bounds until the user picks a different range.
        TextView legacy=Ui.text(c,m.min+" – "+m.max,14,Ui.accent(c),true);
        box.addView(legacy);
        TextView preview=Ui.text(c,"",20,Ui.text(c),true);
        preview.setGravity(Gravity.CENTER);
        preview.setPadding(dp(8),dp(6),dp(8),dp(14));
        Runnable refresh=()->{
            boolean preset=false;
            for(int i=0;i<3;i++){
                boolean selected=m.min==mins[i]&&m.max==maxs[i];
                style((TextView)ranges.getChildAt(i),selected);
                preset|=selected;
            }
            legacy.setVisibility(preset?View.GONE:View.VISIBLE);
            MathChallenge sample=m.sample();
            preview.setText(sample==null?c.getString(R.string.impossible_math):sample.expression+" = "+sample.answer);
            preview.setTextColor(sample==null?Ui.DANGER:Ui.text(c));
        };
        for(int i=0;i<3;i++){
            int j=i;
            cell(ranges,button(mins[i]+"–"+maxs[i],()->{m.min=mins[j];m.max=maxs[j];refresh.run();}));
        }
        label(box,R.string.operators);
        LinearLayout ops=row(box);
        for(int i=0;i<4;i++){
            int bit=1<<i;
            TextView b=button(""+("+−×÷".charAt(i)),()->{});
            b.setTextSize(20);
            style(b,(m.ops&bit)!=0);
            b.setOnClickListener(v->{if(m.ops==bit)return; m.ops^=bit;style(b,(m.ops&bit)!=0);refresh.run();});
            cell(ops,b);
        }
        step(box,R.string.terms,m.terms,2,5,n->{m.terms=n;refresh.run();});
        step(box,R.string.problems,m.count,1,10,n->{m.count=n;refresh.run();});
        toggle(box,R.string.negatives,m.signed).setOnCheckedChangeListener((v,on)->{m.signed=on;refresh.run();});
        refresh.run();
        LinearLayout card=col();
        card.setBackground(Ui.rounded(Ui.surface2(c),16,c));
        TextView heading=label(card,R.string.example_math);
        heading.setGravity(Gravity.CENTER);
        heading.setTextColor(Ui.accent(c));
        card.addView(preview,-1,-2);
        card.setOnClickListener(v->{Ui.pop(v);refresh.run();});
        card.setContentDescription(c.getString(R.string.preview_math));
        box.addView(card,-1,-2);
    }
}
