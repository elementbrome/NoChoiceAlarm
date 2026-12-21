package com.qralarm.app;
import android.app.Activity;
import android.view.*;
import android.widget.*;
import android.graphics.*;

final class ChallengeStrip extends View {
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    final long id;
    private long last=-1;
    ChallengeStrip(Activity a,long alarm){super(a);id=alarm;}
    static void add(Activity c,LinearLayout root,AlarmModel alarm,int stage){
        java.util.List<Integer> bits=alarm.sequence();
        if(bits.size()>1){
            int[] icons={R.drawable.ic_qr_mode,R.drawable.ic_math_mode,R.drawable.ic_draw_mode,R.drawable.ic_memory,
                R.drawable.ic_light,R.drawable.ic_rotate,R.drawable.ic_stroop,R.drawable.ic_mirror,R.drawable.ic_smile};
            LinearLayout row=new LinearLayout(c);
            row.setGravity(Gravity.CENTER);
            int i=0,current=bits.indexOf(stage);
            for(int bit:bits){
                if(i>0){View line=new View(c);line.setBackgroundColor(i<=current?Ui.accent(c):Ui.stroke(c));
                    row.addView(line,Ui.dp(c,23),Ui.dp(c,2));}
                ImageView icon=new ImageView(c);
                icon.setImageResource(i<current?android.R.drawable.checkbox_on_background:icons[Integer.numberOfTrailingZeros(bit)]);
                icon.setContentDescription(c.getString(AlarmModel.titleFor(bit)));
                icon.setColorFilter(i<=current?Ui.accent(c):Ui.muted(c));
                int pad=Ui.dp(c,6);icon.setPadding(pad,pad,pad,pad);
                if(i==current)icon.setBackground(Ui.rounded(Ui.surfaceActive(c),16,c));
                row.addView(icon,Ui.dp(c,34),Ui.dp(c,34));
                if(i==current && android.animation.ValueAnimator.areAnimatorsEnabled()){
                    icon.setScaleX(.6f);icon.setScaleY(.6f);
                    icon.animate().scaleX(1).scaleY(1).setDuration(350).start();
                }
                i++;
            }
            root.addView(row,-1,Ui.dp(c,40));
        }
        if(Checks.sound(c)!=2||alarm.volumePercent==0)root.addView(new ChallengeStrip(c,alarm.id),-1,Ui.dp(c,26));
    }
    protected void onDraw(Canvas canvas){
        long ms=AlarmService.remaining(id);
        if(ms<=0||ms>30000){postInvalidateDelayed(250);return;}
        float ratio=ms/30000f;
        float y=getHeight()/2f,x=getWidth()-Ui.dp(getContext(),52),r=Ui.dp(getContext(),3);
        if(x<1)return;
        p.setColor(Ui.surface2(getContext()));
        canvas.drawRoundRect(0,y-r,x,y+r,r,r,p);
        p.setColor(ratio<=.2f?Ui.DANGER:ratio<=.5f?0xffef963e:Ui.accent(getContext()));
        boolean motion=android.animation.ValueAnimator.areAnimatorsEnabled();
        if(motion&&ratio<=.2f)p.setAlpha((int)(210+44*Math.sin(ms*.009)));
        canvas.drawRoundRect(0,y-r,x*ratio,y+r,r,r,p);
        long seconds=(ms+999)/1000;
        p.setTextSize(Ui.dp(getContext(),14));p.setTextAlign(Paint.Align.RIGHT);
        canvas.drawText(seconds+" s",getWidth()-2,y-(p.descent()+p.ascent())/2,p);
        if(seconds!=last){last=seconds;setContentDescription(seconds+" s");}
        postInvalidateDelayed(motion?50:250);
    }
}
