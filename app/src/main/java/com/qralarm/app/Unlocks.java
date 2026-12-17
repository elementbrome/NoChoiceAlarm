package com.qralarm.app;

import android.animation.*;
import android.content.Context;
import android.graphics.*;
import android.view.*;
import android.widget.*;

final class Unlocks {
    static final String[] KEYS={"emoji","effects","banner","lofi","palette","clock"};
    static final int[][] LEVELS={{0,10,17},{0,2,8,14},{0,4,12,19},{0,5,11,16},
            WakeRules.PALETTE_LEVEL,WakeRules.CLOCK_LEVEL};
    private static final int[][] BONUS={{-1,1,4},{-1,7,8,2},{-1,9,10,5},{-1,0,6,3}};
    static int selected(Context c,int type) {
        int id=WakeStats.prefs(c).getInt(WakeStats.key(c,KEYS[type]),0);
        return id>0 && id<LEVELS[type].length && LEVELS[type][id]<=WakeRules.level(WakeStats.visibleDays(c))?id:0;
    }
    static String name(Context c,int type,int id) {
        if(type==3 && id==0) return c.getString(R.string.lofi0);
        if(type>=4) return c.getResources().getStringArray(type==4?R.array.palette_names:R.array.clocks)[id];
        return c.getResources().getStringArray(R.array.bonuses)[BONUS[type][id]];
    }
    static void toggle(Context c,int type,int id) {
        if(LEVELS[type][id]>WakeRules.level(WakeStats.visibleDays(c))) return;
        WakeStats.prefs(c).edit().putInt(WakeStats.key(c,KEYS[type]),selected(c,type)==id?0:id).apply();
    }
    static String emoji(int pack,int slot) {
        return (pack==1?new String[]{"🌱","🌻","🍃"}:new String[]{"🪐","🌟","🚀"})[slot];
    }
    static void decorate(ImageButton button,int slot) {
        Context c=button.getContext();
        int pack=selected(c,0);
        if(pack==0) return;
        int size=Ui.dp(c,28);
        Bitmap image=Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888);
        Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(size*.78f);
        new Canvas(image).drawText(emoji(pack,slot),size/2f,(size-paint.ascent()-paint.descent())/2,paint);
        button.clearColorFilter();
        button.setImageBitmap(image);
    }

    static void animate(View v,int type) {
        int id=selected(v.getContext(),type);
        if(id==0 || !ValueAnimator.areAnimatorsEnabled()) return;
        if(type==2 && id==3) {
            ObjectAnimator.ofFloat(v,View.ROTATION,0,-4,3,-2,1,0).setDuration(850).start();
            return;
        }
        var effect=new android.graphics.drawable.Drawable() {
            @Override public void setAlpha(int alpha) { pen.setAlpha(alpha); }
            @Override public void setColorFilter(ColorFilter filter) { pen.setColorFilter(filter); }
            @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
            final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
            final int[] colors={Ui.accent(v.getContext()),0xffffb344,0xfffa759f,0xff75d7e6};
            float progress;
            @Override public void draw(Canvas canvas) {
                float w=v.getWidth(),h=v.getHeight(),p=progress,d=v.getResources().getDisplayMetrics().density;
                if(type==2) {
                    TextView label=(TextView)v;
                    String s=label.getText().toString();
                    pen.set(label.getPaint());
                    float x=label.getCompoundPaddingLeft();
                    for(int i=0;i<s.length();i++) {
                        float phase=Math.max(0,Math.min(1,p*2-i/(float)s.length()));
                        float wave=(float)Math.sin(Math.PI*phase);
                        pen.setColor((int)evaluator.evaluate(wave,original,colors[id==1?0:i%4]));
                        canvas.drawText(s,i,i+1,x,label.getBaseline()-wave*d*(id==1?4:1),pen);
                        x+=pen.measureText(s,i,i+1);
                    }
                } else if(id==1) {
                    pen.setStyle(Paint.Style.STROKE);
                    for(int i=0;i<3;i++) {
                        float t=Math.max(0,(p*1.5f-i*.25f));
                        if(t<=0 || t>1) continue;
                        pen.setColor(colors[i]); pen.setAlpha((int)(180*(1-t)));
                        pen.setStrokeWidth(d*3*(1-t));
                        canvas.drawCircle(w*.88f,h*.32f,w*t,pen);
                    }
                } else {
                    for(int i=0;i<32;i++) {
                        double a=i*2.39996;
                        float t=Math.max(0,p*1.25f-(i%5)*.0625f);
                        if(t<=0 || t>=1) continue;
                        float x=id==2?w*((i*.618f)%1)-t*h*.38f:w*(.65f+.44f*(float)Math.cos(a)*t);
                        float y=id==2?h*t:h*(.48f+.6f*(float)Math.sin(a)*t+.16f*t*t);
                        pen.setColor(colors[i%4]);pen.setAlpha((int)(240*Math.sin(Math.PI*t)));
                        pen.setStrokeWidth(d*1.7f);
                        float r=d*(2+i%4);
                        canvas.drawLine(x-r,y,x+r,y,pen);
                        canvas.drawLine(x,y-r,x,y+r,pen);
                        if(id==2) canvas.drawLine(x,y,x+d*4,y-d*11,pen);
                    }
                }
            }
            final ArgbEvaluator evaluator=new ArgbEvaluator();
            void play() {
                setBounds(0,0,v.getWidth(),v.getHeight());
                v.getOverlay().add(this);
                ValueAnimator animator=ValueAnimator.ofFloat(0,1);
                animator.setDuration(1150);
                animator.addUpdateListener(a->{progress=(float)a.getAnimatedValue();invalidateSelf();});
                animator.addListener(new AnimatorListenerAdapter(){
                    @Override public void onAnimationEnd(Animator a){
                        v.getOverlay().remove(effectView());
                        if(type==2) ((TextView)v).setTextColor(original);
                    }
                });
                if(type==2) ((TextView)v).setTextColor(Color.TRANSPARENT);
                animator.start();
            }
            final int original=type==2?((TextView)v).getCurrentTextColor():0;
            android.graphics.drawable.Drawable effectView(){return this;}
        };
        effect.play();
    }
}
