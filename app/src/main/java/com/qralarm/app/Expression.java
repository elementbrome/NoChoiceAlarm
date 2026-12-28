package com.qralarm.app;

final class Expression {
    static final int TURN_L=0,TURN_R=1,TILT_L=2,TILT_R=3,LEFT=4,RIGHT=5,MOUTH=6;
    static int[] sequence(int level){
        java.util.List<Integer> choices=new java.util.ArrayList<>(java.util.Arrays.asList(TURN_L,TURN_R,TILT_L,TILT_R,MOUTH));
        if(level>0){choices.add(LEFT);choices.add(RIGHT);}
        java.util.Collections.shuffle(choices);
        int[] tasks=new int[level==0?2:level==1?3:5];
        for(int i=0;i<tasks.length;i++)tasks[i]=choices.get(i);
        return tasks;
    }
    // Equivalent width of the dark band through the eye, in sampled rows.
    // Relative darkness cancels uniform changes in screen illumination.
    static float aperture(float[] rows){
        float low=255,high=0;
        for(float v:rows){low=Math.min(low,v);high=Math.max(high,v);}
        if(high-low<7)return 0;
        float width=0;
        for(float v:rows)width+=Math.max(0,(high-v)/(high-low)-.32f);
        return width;
    }
    static float openness(float band,float base,float contrast){
        if(band<=0 || base<1.6f)return contrast;
        return Math.min(contrast,.82f*band/base+.18f*contrast);
    }
    private long since=-1,last=-1,lastMatch=-1;
    private float originRoll,originYaw,originMouth,originLeft,originRight;
    private int samples,matchedFrames;
    private void anchor(float left,float right,float roll,float yaw,float mouth){
        float weight=1f/++samples;
        originLeft+=(left-originLeft)*weight;
        originRight+=(right-originRight)*weight;
        originRoll+=(roll-originRoll)*weight;
        originYaw+=(yaw-originYaw)*weight;
        originMouth+=(mouth-originMouth)*weight;
    }
    private float progress;
    private boolean ready;
    float progress(){return progress;}
    boolean ready(){return ready;}
    void reset(){since=last=lastMatch=-1;samples=matchedFrames=0;progress=0;ready=false;}
    static int position(float width,float x,float y,boolean moving){
        if(width<.28f)return 1;
        if(width>.97f)return 2;
        return Math.abs(x-.5f)>(moving?.28f:.20f)||Math.abs(y-.5f)>.25f?3:0;
    }
    boolean sample(int task,long now,float left,float right,float roll,float yaw,float mouth){
        return sample(task,now,left,right,roll,yaw,mouth,Float.NaN);
    }
    boolean sample(int task,long now,float left,float right,float roll,float yaw,float mouth,float turn){
        boolean turning=task==TURN_L || task==TURN_R;
        if(last>=0&&now-last>(turning?1100:700))reset();
        last=now;
        // The camera has already located one centered face. Capture its resting
        // pose, including natural asymmetry and changes in exposure between tasks.
        if(!ready){
            if(Float.isNaN(yaw))return false;
            if(samples==0 || Math.abs(roll-originRoll)>10 || (!turning && Math.abs(yaw-originYaw)>.075f)){
                samples=0;
                since=now;
            }
            anchor(left,right,roll,yaw,mouth);
            progress=Math.min(1,(now-since)/260f);
            if(samples>=3 && progress>=1){
                ready=true;
                since=-1;
                progress=0;
            }
            return false;
        }
        roll-=originRoll;
        yaw-=originYaw;
        mouth-=originMouth;
        left=originLeft<.25f?1:left/originLeft;
        right=originRight<.25f?1:right/originRight;
        if(lastMatch>=0 && now-lastMatch>420){since=-1;matchedFrames=0;}
        float direction=task==TURN_R?1:-1;
        float motion=turn*direction;
        float threshold=matchedFrames>0?.045f:.065f;
        boolean rotated=motion>=threshold || ((Float.isNaN(motion)||motion>-.025f)
                && direction*yaw>(matchedFrames>0?.052f:.078f));
        boolean matches=switch(task){
            case TURN_L,TURN_R->rotated && Math.abs(roll)<21;
            case TILT_L->roll< -11;
            case TILT_R->roll>11;
            case LEFT->Math.abs(roll)<13 && Math.abs(yaw)<.13f && left<.84f && right>.80f && right-left>.16f;
            case RIGHT->Math.abs(roll)<13 && Math.abs(yaw)<.13f && right<.84f && left>.80f && left-right>.16f;
            default->Math.abs(roll)<14 && Math.abs(yaw)<.12f && mouth>.078f;
        };
        if(!matches){
            if(now-lastMatch>115){since=-1;matchedFrames=0;progress=0;}
            return false;
        }
        lastMatch=now;
        if(since<0){since=now;matchedFrames=0;}
        matchedFrames++;
        float hold=task==LEFT||task==RIGHT?140f:turning?150f:210f;
        progress=Math.min(1,(now-since)/hold);
        if(progress<1 || matchedFrames<3)return false;
        reset();return true;
    }
}
