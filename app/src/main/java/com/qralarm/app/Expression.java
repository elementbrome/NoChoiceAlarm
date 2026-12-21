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
    private long since=-1,last=-1;
    private float progress;
    private boolean ready;
    float progress(){return progress;}
    boolean ready(){return ready;}
    void reset(){since=last=-1;progress=0;ready=false;}
    static int position(float width,float x,float y,boolean moving){
        if(width<.32f)return 1;
        if(width>.91f)return 2;
        return Math.abs(x-.5f)>(moving?.26f:.16f)||Math.abs(y-.5f)>.22f?3:0;
    }
    boolean sample(int task,long now,float left,float right,float roll,float yaw,float mouth){
        if(last>=0&&now-last>700)reset();
        last=now;
        boolean centered=Math.abs(roll)<9&&Math.abs(yaw)<.09f;
        boolean neutral=centered&&left>.72f&&right>.72f&&mouth<.08f;
        boolean matches=!ready?neutral:switch(task){
            case TURN_L->yaw<-.13f && Math.abs(roll)<15;
            case TURN_R->yaw>.13f && Math.abs(roll)<15;
            case TILT_L->roll< -13;
            case TILT_R->roll>13;
            case LEFT->centered && left<.64f && right>.79f;
            case RIGHT->centered && right<.64f && left>.79f;
            default->centered && mouth>.11f;
        };
        if(!matches){since=-1;progress=0;return false;}
        if(since<0)since=now;
        progress=Math.min(1,(now-since)/(ready?240f:350f));
        if(progress<1)return false;
        if(!ready){ready=true;since=-1;progress=0;return false;}
        reset();return true;
    }
}
