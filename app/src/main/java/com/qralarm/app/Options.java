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
                if(deadline-alarm.checkSeconds*1000L>System.currentTimeMillis())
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
    EditText number(LinearLayout r,int value,int name){
        EditText e=new EditText(c);
        e.setInputType(2);
        e.setGravity(Gravity.CENTER);
        e.setTextColor(Ui.text(c));
        e.setTextSize(17);
        e.setMinHeight(dp(48));
        e.setBackground(Ui.rounded(Ui.surface2(c),12,c));
        e.setContentDescription(c.getString(name));
        e.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(3)});
        e.setSelectAllOnFocus(true);
        e.setText(""+value);
        cell(r,e);
        return e;
    }
    int value(EditText e){
        try{return Integer.parseInt(e.getText().toString());}catch(NumberFormatException ex){return -1;}
    }
    void watch(EditText field,Runnable update){
        field.addTextChangedListener(new android.text.TextWatcher(){
            public void beforeTextChanged(CharSequence s,int a,int b,int n){}
            public void onTextChanged(CharSequence s,int a,int b,int n){}
            public void afterTextChanged(android.text.Editable e){update.run();}
        });
    }
    void checkOptions(LinearLayout parent,AlarmModel a){
        Switch sw=toggle(parent,R.string.check_wake,a.checkSeconds>0);
        LinearLayout box=col();
        parent.addView(box,-1,-2);
        box.setVisibility(sw.isChecked()?View.VISIBLE:View.GONE);
        box.addView(Ui.text(c,c.getString(R.string.check_help),13,Ui.muted(c),false));
        LinearLayout presets=row(box);
        LinearLayout custom=row(box);
        EditText seconds=number(custom,a.checkSeconds>0?a.checkSeconds:20,R.string.seconds_range);
        cell(custom,Ui.text(c,c.getString(R.string.seconds_range),13,Ui.muted(c),false));
        int[] choices={10,20,30,60};
        for(int n:choices) cell(presets,button(n+" s",()->seconds.setText(""+n)));
        Runnable update=()->{
            int n=value(seconds);
            a.checkSeconds=sw.isChecked()?(n==0?-1:n):0;
            for(int i=0;i<4;i++)style((TextView)presets.getChildAt(i),choices[i]==n);
            seconds.setError(n<1||n>120?c.getString(R.string.seconds_range):null);
        };
        sw.setOnCheckedChangeListener((v,on)->{box.setVisibility(on?View.VISIBLE:View.GONE);update.run();});
        watch(seconds,update);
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
    void customMath(AlarmModel a,Runnable done){
        Dialog dialog=new Dialog(c);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout sheet=col();
        sheet.setPadding(dp(18),dp(10),dp(18),dp(16));
        sheet.setBackground(Ui.rounded(Ui.surface(c),24,c));
        label(sheet,R.string.custom_math).setTextSize(20);
        ScrollView scroll=new ScrollView(c);
        sheet.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout box=col();
        scroll.addView(box);
        MathOptions m=new MathOptions();
        m.ops=a.math.ops;m.count=a.math.count;m.terms=a.math.terms;m.signed=a.math.signed;
        TextView preview=button("",()->{});
        preview.setTextSize(19);
        preview.setContentDescription(c.getString(R.string.preview_math));
        sheet.addView(preview,-1,-2);
        LinearLayout actions=row(sheet);
        cell(actions,button(c.getString(R.string.cancel),dialog::dismiss));
        TextView apply=button(c.getString(R.string.ok),()->{
            a.math=m;a.mathDifficulty="custom";done.run();dialog.dismiss();
        });
        style(apply,true);cell(actions,apply);
        label(box,R.string.range_math);
        LinearLayout ranges=row(box), fields=row(box);
        EditText lo=number(fields,a.math.min,R.string.minimum);
        fields.addView(Ui.text(c,"  –  ",16,Ui.muted(c),false));
        EditText hi=number(fields,a.math.max,R.string.maximum);
        int[] mins={1,10,100},maxs={9,99,999};
        for(int i=0;i<3;i++){
            int j=i;
            cell(ranges,button(mins[i]+"–"+maxs[i],()->{lo.setText(""+mins[j]);hi.setText(""+maxs[j]);}));
        }
        Runnable refresh=()->{
            m.min=value(lo);m.max=value(hi);
            for(int i=0;i<3;i++) style((TextView)ranges.getChildAt(i),m.min==mins[i]&&m.max==maxs[i]);
            MathChallenge sample=m.sample();
            preview.setText(sample==null?c.getString(R.string.impossible_math):sample.expression+" = ?   ↻");
            preview.setContentDescription(c.getString(R.string.preview_math)+" "+preview.getText());
            apply.setEnabled(sample!=null);
            apply.setAlpha(sample!=null?1:.45f);
        };
        watch(lo,refresh);watch(hi,refresh);
        preview.setOnClickListener(v->{Ui.pop(v);refresh.run();});
        label(box,R.string.operators);
        LinearLayout ops=row(box);
        for(int i=0;i<4;i++){
            int bit=1<<i;
            TextView b=button(""+("+−×÷".charAt(i)),()->{});
            b.setTextSize(20);
            style(b,(m.ops&bit)!=0);
            b.setOnClickListener(v->{m.ops^=bit;style(b,(m.ops&bit)!=0);refresh.run();});
            cell(ops,b);
        }
        step(box,R.string.terms,m.terms,2,5,n->{m.terms=n;refresh.run();});
        step(box,R.string.problems,m.count,1,10,n->{m.count=n;refresh.run();});
        toggle(box,R.string.negatives,m.signed).setOnCheckedChangeListener((v,on)->{m.signed=on;refresh.run();});
        refresh.run();
        dialog.setContentView(sheet);
        Window w=dialog.getWindow();
        w.setBackgroundDrawableResource(android.R.color.transparent);
        w.setGravity(Gravity.BOTTOM);
        w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        if(android.animation.ValueAnimator.areAnimatorsEnabled()) w.setWindowAnimations(android.R.style.Animation_Dialog);
        dialog.show();
        w.setLayout(Math.min(dp(500),c.getResources().getDisplayMetrics().widthPixels),
                (int)(c.getResources().getDisplayMetrics().heightPixels*.84));
    }
}
