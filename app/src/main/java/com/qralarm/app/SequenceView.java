package com.qralarm.app;

import android.content.*;
import android.view.*;
import android.widget.*;
import java.util.*;

final class SequenceView extends LinearLayout {
    private final AlarmModel alarm;
    private final Options ui;
    private final Runnable refresh;
    private int dragging=-1;
    SequenceView(Context c,AlarmModel a,Runnable refresh){
        super(c);
        setOrientation(VERTICAL);
        ui=new Options(c);
        alarm=a;
        this.refresh=refresh;
    }

    private void move(int from,int to){
        List<Integer> bits=alarm.sequence();
        if(from==to || from<0 || from>=bits.size() || to<0 || to>=bits.size()) return;
        bits.add(to,bits.remove(from));
        alarm.setSequence(bits);
        performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        refresh.run();
        View moved=getChildAt(to+1);
        if(!android.animation.ValueAnimator.areAnimatorsEnabled())return;
        moved.setTranslationY(ui.dp(from>to?12:-12));
        moved.animate().translationY(0).setDuration(175).start();
    }

    void render(){
        removeAllViews();
        List<Integer> bits=alarm.sequence();
        setVisibility(bits.size()>1?VISIBLE:GONE);
        if(bits.size()<2)return;
        ui.label(this,R.string.sequence);
        Context c=getContext();
        for(int i=0;i<bits.size();i++){
            int index=i;
            String name=c.getString(AlarmModel.titleFor(bits.get(i)));
            LinearLayout r=ui.row(this);
            r.setBackground(Ui.rounded(Ui.surface(c),14,c));
            TextView grip=ui.button((alarm.shuffle?"↝":(i+1)+".")+"  "+name+(alarm.shuffle?"":"   ⠿"),()->{});
            grip.setGravity(Gravity.CENTER_VERTICAL);
            grip.setPadding(ui.dp(12),ui.dp(6),ui.dp(4),ui.dp(6));
            grip.setBackground(null);
            ui.cell(r,grip);
            if(alarm.shuffle){grip.setClickable(false);continue;}
            grip.setOnClickListener(v->Toast.makeText(c,R.string.drag_hint,Toast.LENGTH_SHORT).show());
            grip.setOnLongClickListener(v->{
                dragging=index;
                v.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);
                return v.startDragAndDrop(ClipData.newPlainText("challenge",name),new DragShadowBuilder(r),this,0);
            });
            r.setOnDragListener((v,e)->{
                if(e.getLocalState()!=this)return false;
                switch(e.getAction()){
                    case DragEvent.ACTION_DRAG_ENTERED -> v.setBackground(Ui.outlined(Ui.surfaceActive(c),Ui.accent(c),14,c));
                    case DragEvent.ACTION_DRAG_EXITED,DragEvent.ACTION_DRAG_ENDED -> v.setBackground(Ui.rounded(Ui.surface(c),14,c));
                    case DragEvent.ACTION_DROP -> v.post(()->move(dragging,index));
                }
                return true;
            });
            for(int delta:new int[]{-1,1}){
                TextView b=ui.button(delta<0?"↑":"↓",()->move(index,index+delta));
                b.setContentDescription(c.getString(delta<0?R.string.move_up:R.string.move_down,name));
                if(i+delta<0||i+delta>=bits.size())b.setVisibility(INVISIBLE);
                r.addView(b,ui.dp(48),-2);
            }
        }
        ui.toggle(this,R.string.shuffle,alarm.shuffle).setOnCheckedChangeListener((v,on)->{
            alarm.shuffle=on;refresh.run();
        });
    }
}
