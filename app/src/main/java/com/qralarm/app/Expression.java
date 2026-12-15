package com.qralarm.app;

final class Expression {
    static final int OPEN=0, NOD=1, SHAKE=2, LEFT=3, RIGHT=4, MOUTH=5;

    static int[] sequence(int level) {
        return switch(level) {
            case 0 -> new int[]{OPEN,NOD};
            case 1 -> new int[]{OPEN,NOD,SHAKE,LEFT};
            default -> new int[]{OPEN,NOD,SHAKE,LEFT,RIGHT,MOUTH};
        };
    }

    private int phase;
    private long since=-1, last=-1, lost=-1;
    private float baseline;
    private float progress;
    float progress() { return progress; }

    static int position(float width,float x,float y,boolean moving) {
        if(width<(moving?.26f:.32f)) return 1;
        if(width>(moving?.95f:.84f)) return 2;
        if(Math.abs(x-.5f)>(moving?.26f:.16f) || Math.abs(y-.5f)>(moving?.27f:.19f)) return 3;
        return 0;
    }

    void reset() { phase=0; since=last=lost=-1; progress=0; }

    boolean sample(int task,int rank,long now,float detectorLeft,float detectorRight,
                   float pitch,float yaw,float mouth) {
        if (last>=0 && now-last>650) reset();
        last=now;
        boolean front=Math.abs(pitch)<23 && Math.abs(yaw)<19;
        if (task==NOD || task==SHAKE) {
            float value=task==NOD?pitch:yaw;
            if (phase==0 && front) {
                phase=1;
                baseline=value;
                since=now;
                progress=.25f;
            } else if (phase>0 && now-since>5500) reset();
            else if (phase==1 && (task==NOD ? value-baseline < -12 : Math.abs(value-baseline)>18)) {
                phase=2;
                progress=.72f;
            } else if (phase==2 && front && Math.abs(value-baseline)<8) {
                reset(); return true;
            }
            return false;
        }
        // The front preview mirrors the detector's eye coordinates.
        float left=detectorRight, right=detectorLeft;
        float threshold=since<0?.63f:.47f;
        boolean both=left>threshold && right>threshold;
        boolean ok=front && switch(task) {
            case OPEN -> both;
            case LEFT -> left>=0 && left<.4f && right>.57f && right-left>.35f;
            case RIGHT -> right>=0 && right<.4f && left>.57f && left-right>.35f;
            case MOUTH -> mouth>.073f;
            default -> false;
        };
        if (!ok) {
            if (lost<0) lost=now;
            if (now-lost>200) reset();
            return false;
        }
        if (lost>=0 && since>=0) {
            if(now-lost>260) since=-1;
            else since+=now-lost;
        }
        lost=-1;
        if (since<0) since=now;
        long duration=task==OPEN ? 900+rank*300 : 220;
        progress=Math.min(1f,(now-since)/(float)duration);
        if (progress>=1) { reset(); return true; }
        return false;
    }
}
