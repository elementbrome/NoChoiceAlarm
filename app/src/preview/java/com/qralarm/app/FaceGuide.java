package com.qralarm.app;

import android.content.Context;
import android.graphics.*;
import android.view.View;

final class FaceGuide extends View {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval=new RectF();
    private final Path shade=new Path();
    private float progress;
    private boolean aligned;

    FaceGuide(Context c) { super(c); }

    void show(boolean valid,float fraction) {
        aligned=valid;
        progress=fraction;
        invalidate();
    }

    @Override protected void onSizeChanged(int w,int h,int oldW,int oldH) {
        oval.set(w*.15f,h*.11f,w*.85f,h*.89f);
        shade.reset();
        shade.setFillType(Path.FillType.EVEN_ODD);
        shade.addRect(0,0,w,h,Path.Direction.CW);
        shade.addOval(oval,Path.Direction.CW);
    }

    @Override protected void onDraw(Canvas canvas) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0x7c17172b);
        canvas.drawPath(shade,paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeWidth(Ui.dp(getContext(),3));
        paint.setColor(aligned?0xff64ffd4:Color.WHITE);
        canvas.drawOval(oval,paint);
        if(!aligned) {
            float y=getHeight()*.43f;
            canvas.drawLine(getWidth()*.25f,y,getWidth()*.39f,y,paint);
            canvas.drawLine(getWidth()*.61f,y,getWidth()*.75f,y,paint);
        }
        paint.setStrokeWidth(Ui.dp(getContext(),6));
        paint.setColor(0xffffd064);
        canvas.drawArc(oval,-90,360*progress,false,paint);
    }
}
