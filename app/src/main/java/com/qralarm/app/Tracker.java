package com.qralarm.app;

import android.graphics.*;
import android.media.FaceDetector;

// Process a reduced, upright luminance image. Only the current camera session owns this data.
final class Tracker {
    static final float[] SKIP_FRAME=new float[1];
    private final int width,height,rotation,w,h;
    private final int[] pixels,enhanced;
    private final Bitmap frame;
    private final FaceDetector detector;
    private final FaceDetector.Face[] faces=new FaceDetector.Face[2];
    private final PointF mid=new PointF();
    private float distance,roll,baseL,baseR,baseM,baseX;
    private int frames;
    private float baseBandL,baseBandR;
    private final float[] rows=new float[17];
    private float eyeBand(float side){
        double rad=Math.toRadians(roll);
        float dx=(float)Math.cos(rad)*distance,dy=(float)Math.sin(rad)*distance;
        for(int r=-8;r<=8;r++){
            float sum=0;
            for(int col=-6;col<=6;col++){
                float x=side+col*.018f,y=r*.016f;
                int u=Math.round(mid.x+x*dx-y*dy),v=Math.round(mid.y+x*dy+y*dx);
                if(u<0||u>=w||v<0||v>=h)return 0;
                sum+=pixels[v*w+u]&255;
            }
            rows[r+8]=sum/13f;
        }
        return Expression.aperture(rows);
    }
    private long seen,stableSince;
    private float lastRoll;
    private int darkFrames;
    private float gain=1;
    private float initialRoll;
    private float previousX,previousY,previousDistance;
    private final HeadTurn turn=new HeadTurn();
    private void resetBase(){turn.clear();frames=0;stableSince=0;lastRoll=0;}

    Tracker(int width,int height,int rotation){
        this.width=width;this.height=height;this.rotation=rotation;
        w=240;h=height*w/width;
        frame=Bitmap.createBitmap(w,h,Bitmap.Config.RGB_565);
        pixels=new int[w*h];
        enhanced=new int[w*h];
        detector=new FaceDetector(w,h,2);
    }
    float[] analyze(byte[] input,boolean prepareTurn,boolean turning){
        long luminance=0;int count=0;
        for(int j=0;j<h;j++)for(int i=0;i<w;i++){
            int x=i*width/w,y=j*height/h;
            int k=switch(rotation){
                case 90->(width-1-x)*height+y;
                case 180->(height-1-y)*width+width-1-x;
                case 270->x*height+height-1-y;
                default->y*width+x;
            };
            int l=input[k]&255;
            if(i>=w/4 && i<3*w/4 && j>=h/4 && j<3*h/4){
                luminance+=l;
                count++;
            }
            pixels[j*w+i]=0xff000000|l*65793;
        }
        // Meter the guide area, not the dark background. Only brighten the
        // detector bitmap, leaving the contrast measurements on raw luminance.
        float mean=luminance/(float)Math.max(1,count);
        darkFrames=mean<25?darkFrames+1:0;
        float target=Math.min(2.4f,Math.max(1,95/Math.max(1,mean)));
        gain+=.35f*(target-gain);
        if(gain>1.05f){
            for(int i=0;i<pixels.length;i++){
                int v=Math.min(255,Math.round((pixels[i]&255)*gain));
                enhanced[i]=0xff000000|v*65793;
            }
        }
        frame.setPixels(gain>1.05f?enhanced:pixels,0,w,0,0,w,h);
        long now=android.os.SystemClock.elapsedRealtime();
        int n=detector.findFaces(frame,faces);
        float motion=turning?turn.measure(pixels,w):Float.NaN;
        if(n==0 && turning && frames>=3 && now-seen<=850){
            if(Float.isNaN(motion))return SKIP_FRAME;
            // Only fresh patch matches may advance a turn during detector loss.
            return new float[]{distance*2.35f/w,mid.x/w,(mid.y+.35f*distance)/h,
                    1,1,initialRoll-roll,Float.NaN,0,motion};
        }
        if(n==0 && darkFrames>=4){resetBase();return new float[0];}
        if(n==1){
            if(now-seen>(turning?950:650))resetBase();
            seen=now;
            faces[0].getMidPoint(mid);
            distance=faces[0].eyesDistance();
            if(frames>0 && (Math.abs(distance-previousDistance)>(turning?.48f:.35f)*previousDistance
                    || Math.hypot(mid.x-previousX,mid.y-previousY)>.55f*previousDistance))resetBase();
            previousX=mid.x;previousY=mid.y;previousDistance=distance;
            roll=faces[0].pose(FaceDetector.Face.EULER_Z);
            if(roll==0 && distance>12){
                // Some platform detectors only report eye separation. Estimate the
                // eye line by matching the strongest symmetric contrast peaks.
                float best=0,estimated=0;
                for(int angle=-26;angle<=26;angle+=2){
                    roll=angle;
                    float a=contrast(-.5f,0,.15f,.083f);
                    float b=contrast(.5f,0,.15f,.083f);
                    float score=Math.min(a,b)+.25f*(a+b)-.18f*Math.abs(angle);
                    if(score>best){best=score;estimated=angle;}
                }
                roll=best>12?estimated:0;
            }
            roll=lastRoll=frames==0?roll:.62f*roll+.38f*lastRoll;
        }else{
            // Don't infer a wink or mouth movement from stale coordinates.
            // Ignore a short dropout without discarding the user's reference.
            if(n==0 && frames>0 && now-seen<=250)return SKIP_FRAME;
            resetBase();
            return null;
        }
        if(distance<1){resetBase();return null;}
        float ratio=distance*2.35f/w, cx=mid.x/w,cy=(mid.y+.35f*distance)/h;
        if(Expression.position(ratio,cx,cy,true)!=0){
            resetBase();
            return new float[]{ratio,cx,cy,1,1,0,0,0};
        }
        // Camera buffers are unmirrored: the user's left eye is on the right.
        float left=contrast(.5f,0,.2f,.15f),right=contrast(-.5f,0,.2f,.15f);
        float mouth=contrast(0,1.08f,.32f,.25f);
        float mass=0,moment=0;
        for(int i=-10;i<=10;i++){
            float x=i*.046f,v=contrast(x,.92f,.045f,.17f);
            mass+=v;moment+=x*v;
        }
        float center=moment/Math.max(1,mass);
        float bandL=eyeBand(.5f),bandR=eyeBand(-.5f);
        if(stableSince==0 || frames<3 || now-stableSince<240){
            if(Expression.position(ratio,cx,cy,false)!=0){
                resetBase();
                return new float[]{ratio,cx,cy,1,1,0,0,0};
            }
            if(stableSince==0)stableSince=now;
            float rate=1f/(++frames);
            initialRoll+=(roll-initialRoll)*rate;
            baseBandL+=(bandL-baseBandL)*rate;baseBandR+=(bandR-baseBandR)*rate;
            baseL+=(left-baseL)*rate;baseR+=(right-baseR)*rate;
            baseM+=(mouth-baseM)*rate;baseX+=(center-baseX)*rate;
            return new float[]{ratio,cx,cy,Math.min(1f,(now-stableSince)/240f)};
        }
        if(prepareTurn)turn.capture(pixels,w,mid.x,mid.y,distance);
        return new float[]{ratio,cx,cy,Expression.openness(bandL,baseBandL,left/Math.max(2,baseL)),
            Expression.openness(bandR,baseBandR,right/Math.max(2,baseR)),
            initialRoll-roll,baseX-center,(mouth-baseM)/Math.max(40,baseM*2),motion};
    }
    private float contrast(float x,float y,float rx,float ry){
        double rad=Math.toRadians(roll);
        int xx=Math.round(mid.x+(float)(distance*(x*Math.cos(rad)-y*Math.sin(rad))));
        int yy=Math.round(mid.y+(float)(distance*(y*Math.cos(rad)+x*Math.sin(rad))));
        int dx=Math.max(1,Math.round(distance*rx)),dy=Math.max(1,Math.round(distance*ry));
        float sum=0,square=0,count=0;
        for(int j=Math.max(0,yy-dy);j<Math.min(h,yy+dy);j++)
            for(int i=Math.max(0,xx-dx);i<Math.min(w,xx+dx);i++){
                int v=pixels[j*w+i]&255;sum+=v;square+=v*v;count++;
            }
        return count==0?0:(float)Math.sqrt(Math.max(0,square/count-(sum/count)*(sum/count)));
    }
}
