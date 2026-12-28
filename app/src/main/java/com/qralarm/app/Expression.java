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
    private long since=-1,last=-1;
    private float progress;
    private boolean ready;
    float progress(){return progress;}
    boolean ready(){return ready;}
    void reset(){since=last=-1;progress=0;ready=false;}
    static int position(float width,float x,float y,boolean moving){
        if(width<.28f)return 1;
        if(width>.97f)return 2;
        return Math.abs(x-.5f)>(moving?.28f:.20f)||Math.abs(y-.5f)>.25f?3:0;
    }
    boolean sample(int task,long now,float left,float right,float roll,float yaw,float mouth){
        if(last>=0&&now-last>700)reset();
        last=now;
        boolean centered=Math.abs(roll)<10&&Math.abs(yaw)<.085f;
        boolean neutral=centered&&left>.72f&&right>.72f&&mouth<.08f;
        boolean matches=!ready?neutral:switch(task){
            case TURN_L->yaw<-.105f && Math.abs(roll)<15;
            case TURN_R->yaw>.105f && Math.abs(roll)<15;
            case TILT_L->roll< -11;
            case TILT_R->roll>11;
            case LEFT->Math.abs(roll)<13 && Math.abs(yaw)<.13f && left<.84f && right>.80f && right-left>.16f;
            case RIGHT->Math.abs(roll)<13 && Math.abs(yaw)<.13f && right<.84f && left>.80f && left-right>.16f;
            default->centered && mouth>.095f;
        };
        if(!matches){since=-1;progress=0;return false;}
        if(since<0)since=now;
        float hold=task==LEFT||task==RIGHT?140f:210f;
        progress=Math.min(1,(now-since)/(ready?hold:280f));
        if(progress<1)return false;
        if(!ready){ready=true;since=-1;progress=0;return false;}
        reset();return true;
    }
}
