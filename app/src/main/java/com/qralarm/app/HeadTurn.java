package com.qralarm.app;

// Match three small luminance patches from the last frontal frame. The nose
// moves farther than the outer cheeks during yaw. Subtract common motion
// (moving the phone sideways) and never sample the pupils.
final class HeadTurn {
    private final Patch left=new Patch(),right=new Patch(),nose=new Patch();
    private float span;
    private boolean valid;
    void clear(){valid=false;}
    void capture(int[] image,int w,float x,float y,float distance){
        span=distance;
        int row=Math.round(y+.48f*span);
        int radius=Math.max(4,Math.round(.21f*span));
        valid=left.capture(image,w,Math.round(x-.81f*span),row,radius)
            && right.capture(image,w,Math.round(x+.81f*span),row,radius)
            && nose.capture(image,w,Math.round(x),row,radius);
    }
    float measure(int[] image,int w){
        if(!valid)return Float.NaN;
        int range=Math.round(span*.38f);
        if(!left.find(image,w,range)||!right.find(image,w,range)
                ||Math.abs(left.dx-right.dx)>.27f*span
                ||Math.abs(left.dy-right.dy)>.30f*span
                ||!nose.find(image,w,range))return Float.NaN;
        if(Math.abs(nose.dy-(left.dy+right.dy)*.5f)>.12f*span)return Float.NaN;
        // Unmirrored front-camera data: user's right is image left.
        return ((left.dx+right.dx)*.5f-nose.dx)/span;
    }
    private static final class Patch {
        final float[] reference=new float[81];
        final int[] offsets=new int[81];
        int x,y,r,dx,dy;
        boolean capture(int[] data,int w,int cx,int cy,int radius){
            x=cx;y=cy;r=radius;
            if(x<r||x+r>=w||y<r||y+r>=data.length/w)return false;
            int k=0;float sum=0,power=0;
            for(int j=-4;j<=4;j++)for(int i=-4;i<=4;i++){
                offsets[k]=Math.round(j*r/4f)*w+Math.round(i*r/4f);
                reference[k]=data[y*w+x+offsets[k]]&255;
                sum+=reference[k++];
            }
            for(int i=0;i<81;i++){
                reference[i]-=sum/81;
                power+=reference[i]*reference[i];
            }
            if(power<81*16)return false;
            float scale=1/(float)Math.sqrt(power);
            for(int i=0;i<81;i++)reference[i]*=scale;
            return true;
        }
        boolean find(int[] data,int w,int range){
            int stride=Math.max(1,range/9);
            float best=-1;
            dx=dy=0;
            for(int step=stride;step>0;step/=2){
                int rx=step==stride?range:step*2,ry=step==stride?range/2:step*2;
                int mx=dx,my=dy;
                for(int j=my-ry/step*step;j<=my+ry;j+=step)
                    for(int i=mx-rx/step*step;i<=mx+rx;i+=step){
                        if(y+j<r||y+j+r>=data.length/w||x+i<r||x+i+r>=w)continue;
                        int pos=(y+j)*w+x+i,sum=0,sq=0;
                        float dot=0;
                        for(int k=0;k<81;k++){
                            int v=data[pos+offsets[k]]&255;
                            sum+=v;sq+=v*v;dot+=v*reference[k];
                        }
                        float variance=sq-sum*sum/81f;
                        if(variance<81*9)continue;
                        float score=dot/(float)Math.sqrt(variance)-.06f*(Math.abs(i)+Math.abs(j))/range;
                        if(score>best){best=score;dx=i;dy=j;}
                    }
            }
            return best>.63f;
        }
    }
}
