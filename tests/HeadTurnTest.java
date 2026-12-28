package com.qralarm.app;

public class HeadTurnTest {
    static int[] frame(int shift,int nose,int light){
        int[] image=new int[240*240];
        for(int y=0;y<240;y++)for(int x=0;x<240;x++){
            int u=x-shift;
            if(Math.abs(u-120)<29)u-=nose;
            image[y*240+x]=(int)(110+light+30*Math.sin(u*.19+y*.18)
                +23*Math.cos(u*.31-y*.24)+18*Math.sin(u*y*.0022));
        }
        return image;
    }
    public static void main(String[] args){
        HeadTurn t=new HeadTurn();
        t.capture(frame(0,0,0),240,120,90,60);
        for(int shift=-6;shift<=6;shift++){
            for(int nose=-6;nose<=6;nose+=6){
                float result=t.measure(frame(shift,nose,15),240);
                assert Math.abs(result+nose/60f)<.035f:shift+" "+nose+" "+result;
            }
        }
        assert Float.isNaN(t.measure(new int[240*240],240));
        t.clear();
        assert Float.isNaN(t.measure(frame(0,0,0),240));
        System.out.println("PASS: 39 motion cases, missing texture and reset");
    }
}
