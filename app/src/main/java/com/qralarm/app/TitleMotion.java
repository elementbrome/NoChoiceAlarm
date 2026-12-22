package com.qralarm.app;

import android.animation.*;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.view.*;
import android.widget.TextView;

/** One transient overlay. The original TextView retains its layout and accessibility. */
final class TitleMotion extends Drawable implements View.OnAttachStateChangeListener {
    private final TextView label;
    private final int mode,ink,accent;
    private final Paint p,stars=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final String text;
    private final float[] x;
    private final float baseline,size,width;
    private final LinearGradient light;
    private final Matrix move=new Matrix();
    private final ValueAnimator clock=ValueAnimator.ofFloat(0,1);
    private float time;

    static void play(TextView label,int mode){
        if(!label.isAttachedToWindow() || label.getLayout()==null || label.getWidth()==0 ||
                label.getCurrentTextColor()==Color.TRANSPARENT || label.getLayout().getEllipsisCount(0)>0)return;
        new TitleMotion(label,mode).start();
    }
    private TitleMotion(TextView v,int kind){
        label=v;mode=kind;ink=v.getCurrentTextColor();accent=Ui.accent(v.getContext());
        text=v.getText().toString();
        p=new Paint(v.getPaint());
        p.setColor(ink);
        baseline=v.getBaseline();size=p.getTextSize();
        x=new float[text.length()+1];
        for(int i=0;i<x.length;i++)x[i]=v.getCompoundPaddingLeft()+v.getLayout().getPrimaryHorizontal(i);
        width=Math.max(1,Math.abs(x[text.length()]-x[0]));
        light=new LinearGradient(0,0,width,0,new int[]{ink,accent,0xff64ddeb,0xffc68aff,ink},null,Shader.TileMode.CLAMP);
        setBounds(0,0,v.getWidth(),v.getHeight());
    }
    private void start(){
        label.addOnAttachStateChangeListener(this);
        label.getOverlay().add(this);
        label.setTextColor(Color.TRANSPARENT);
        clock.setDuration(mode==2?1950:1550);
        clock.setInterpolator(new android.view.animation.LinearInterpolator());
        clock.addUpdateListener(a->{time=(float)a.getAnimatedValue();invalidateSelf();});
        clock.addListener(new AnimatorListenerAdapter(){
            @Override public void onAnimationEnd(Animator a){
                label.removeOnAttachStateChangeListener(TitleMotion.this);
                label.getOverlay().remove(TitleMotion.this);
                label.setTextColor(ink);
            }
        });
        clock.start();
    }
    @Override public void draw(Canvas c){
        float t=time,env=(float)Math.pow(Math.sin(Math.PI*t),2);
        if(mode==2){
            move.setTranslate(x[0]+width*(2*t-1),0);
            light.setLocalMatrix(move);p.setShader(light);
        }
        for(int i=0;i<text.length();i++){
            float u=Math.min(1,Math.max(0,t*1.72f-.72f*i/Math.max(1,text.length()-1)));
            float lift=(float)Math.pow(Math.sin(Math.PI*u),2);
            float swing=(float)(Math.sin(u*4*Math.PI)*lift);
            float cx=(x[i]+x[i+1])*.5f,cy=baseline-size*.36f;
            float dy=mode==1?-.115f*lift:mode==2?-.035f*env:-.065f*swing;
            float scale=1+(mode==1?.09f*lift:.035f*env);
            if(mode!=2)p.setColor(androidx.core.graphics.ColorUtils.blendARGB(ink,accent,lift));
            c.save();
            c.translate(0,size*dy);
            c.rotate(mode==3?12*swing:mode==1?4*swing:0,cx,cy);
            c.scale(scale,scale,cx,cy);
            c.drawText(text,i,i+1,x[i],baseline,p);
            c.restore();
            if(mode==2 || mode==1){
                float shine=mode==2?Math.max(0,1-Math.abs(2*t-.5f-i/(float)text.length())*5)*env:lift*lift;
                float r=size*.065f*shine,sy=baseline-size*(.74f+.12f*shine);
                stars.setColor(i%2==0?accent:0xffffb552);
                stars.setAlpha((int)(220*shine));
                stars.setStrokeWidth(size*.031f);
                c.drawLine(cx-r,sy,cx+r,sy,stars);
                c.drawLine(cx,sy-r,cx,sy+r,stars);
            }
        }
    }
    public void onViewDetachedFromWindow(View v){clock.cancel();}
    public void onViewAttachedToWindow(View v){}
    public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    public void setAlpha(int alpha){p.setAlpha(alpha);}
    public void setColorFilter(ColorFilter filter){p.setColorFilter(filter);}
}
