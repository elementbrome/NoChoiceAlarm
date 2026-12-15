package com.qralarm.app;

final class Expression {
    static final int OPEN=0, SMILE=1, NOD=2, SHAKE=3, LEFT=4, RIGHT=5, MOUTH=6;
    private int phase;
    private long since=-1, last=-1;

    void reset() { phase=0; since=last=-1; }

    boolean sample(int task,int rank,long now,float left,float right,float smile,
                   float pitch,float yaw,float mouth) {
        if (last>=0 && now-last>800) reset();
        last=now;
        boolean front=Math.abs(pitch)<17 && Math.abs(yaw)<16;
        if (task==NOD || task==SHAKE) {
            float value=task==NOD?pitch:yaw;
            if (phase==0 && front && Math.abs(value)<9) phase=1;
            else if (phase==1 && (task==NOD?value < -15:Math.abs(value)>22)) phase=2;
            else if (phase==2 && front && Math.abs(value)<9) {reset(); return true;}
            return false;
        }
        boolean both=left>.68f && right>.68f;
        boolean ok=front && switch(task) {
            case OPEN -> both;
            case SMILE -> both && smile>.65f;
            case LEFT -> left>=0 && left<.35f && right>.65f;
            case RIGHT -> right>=0 && right<.35f && left>.65f;
            case MOUTH -> mouth>.085f;
            default -> false;
        };
        if (!ok) since=-1;
        else if (since<0) since=now;
        else if (now-since >= (task<=SMILE ? (rank+1)*1000 : 300)) {
            reset(); return true;
        }
        return false;
    }
}
