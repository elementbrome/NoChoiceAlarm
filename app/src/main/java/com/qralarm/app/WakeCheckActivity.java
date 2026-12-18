package com.qralarm.app;

import android.app.Activity;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import android.graphics.*;

public final class WakeCheckActivity extends Activity {
    private long id,deadline;
    private int duration;
    private boolean preview;
    private Dial dial;
    private final Runnable tick=new Runnable(){
        public void run(){
            long left=deadline-System.currentTimeMillis();
            if(left<=0 || (!preview && AlarmScheduler.due(WakeCheckActivity.this,id)!=deadline) ||
                    AlarmService.getActiveAlarmId(WakeCheckActivity.this)>=0){
                finish();return;
            }
            dial.remaining=left;
            dial.invalidate();
            long seconds=(left+999)/1000;
            if(dial.last!=seconds){
                dial.last=seconds;
                dial.setContentDescription(seconds+" s");
            }
            dial.postDelayed(this,android.animation.ValueAnimator.areAnimatorsEnabled()?50:250);
        }
    };
    @Override protected void onCreate(Bundle saved){
        super.onCreate(saved);
        id=getIntent().getLongExtra(AlarmScheduler.EXTRA_ALARM_ID,-1);
        deadline=getIntent().getLongExtra(AlarmScheduler.DUE,0);
        preview=getIntent().getBooleanExtra(AlarmService.EXTRA_TEST,false);
        AlarmModel alarm=preview?AlarmModel.fromJsonString(getIntent().getStringExtra(AlarmService.EXTRA_ALARM_JSON)):AlarmStore.get(this,id);
        if(alarm==null || alarm.checkSeconds<=0 || (!preview && (AlarmScheduler.due(this,id)!=deadline ||
                !WakeRules.checkOpen(System.currentTimeMillis(),deadline,alarm.checkSeconds))) ||
                deadline<=System.currentTimeMillis()){finish();return;}
        duration=alarm.checkSeconds*1000;
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON |
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON);
        Ui.applyWindowBars(this);
        Options ui=new Options(this);
        ScrollView scroll=new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Ui.bg(this));
        LinearLayout root=ui.col();
        root.setGravity(Gravity.CENTER);
        scroll.addView(root);
        Ui.applySystemBarInsets(root,20,20,20,20);
        TextView title=Ui.displayText(this,getString(R.string.still_awake),26,Ui.text(this));
        title.setGravity(Gravity.CENTER);
        root.addView(title);
        dial=new Dial();
        int size=Math.min(ui.dp(280),getResources().getDisplayMetrics().widthPixels-ui.dp(48));
        root.addView(dial,size,size);
        TextView hint=Ui.text(this,getString(preview?R.string.check_preview:R.string.rings_in),15,Ui.muted(this),false);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(0,0,0,ui.dp(24));
        root.addView(hint);
        TextView confirm=ui.button(getString(R.string.awake),()->{
            if(!preview && deadline>System.currentTimeMillis() && AlarmScheduler.due(this,id)==deadline)
                AlarmScheduler.cancelSnooze(this,id);
            finish();
        });
        ui.style(confirm,true);
        confirm.setTextSize(20);
        confirm.setMinHeight(ui.dp(68));
        root.addView(confirm,Math.min(ui.dp(400),size+ui.dp(8)),-2);
        setContentView(scroll);
    }
    @Override protected void onStart(){super.onStart();if(dial!=null) tick.run();}
    @Override protected void onStop(){if(dial!=null)dial.removeCallbacks(tick);super.onStop();}

    private final class Dial extends View {
        final android.animation.ArgbEvaluator colors=new android.animation.ArgbEvaluator();
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        long remaining,last;
        Dial(){super(WakeCheckActivity.this);}
        @Override protected void onDraw(Canvas canvas){
            float x=getWidth()/2f,r=x*.84f;
            float fraction=Math.min(1,remaining/(float)duration);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeCap(Paint.Cap.ROUND);
            p.setStrokeWidth(x*.07f);
            p.setColor(Ui.surface2(getContext()));
            canvas.drawCircle(x,x,r,p);
            p.setColor((int)colors
                    .evaluate(1-fraction,Ui.accent(getContext()),Ui.DANGER));
            canvas.drawArc(x-r,x-r,x+r,x+r,-90,360*fraction,false,p);
            p.setStyle(Paint.Style.FILL);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTextSize(x*.28f);
            float rise=android.animation.ValueAnimator.areAnimatorsEnabled()?fraction*.12f:0;
            canvas.drawText("☀",x,x*(.68f+rise),p);
            p.setColor(Ui.text(getContext()));
            p.setTextSize(x*.49f);
            p.setFakeBoldText(true);
            canvas.drawText(""+((remaining+999)/1000),x,x*1.32f,p);
        }
    }
}
