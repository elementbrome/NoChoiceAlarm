package com.qralarm.app;
public class ExpressionTest {
    public static void main(String[] args){
        float open=Expression.aperture(new float[]{110,110,45,40,39,42,110,110});
        float shut=Expression.aperture(new float[]{90,90,90,30,30,90,90,90});
        float closed=Expression.openness(shut,open,1.05f);
        assert closed<.79f;
        for(int eye:new int[]{Expression.LEFT,Expression.RIGHT}){
            Expression w=new Expression();
            for(int i=0;i<6;i++)assert !w.sample(eye,i*90,1,1,0,0,0);
            for(int i=6;i<11;i++)assert !w.sample(eye,i*90,closed,closed,0,0,0);
            for(int i=11;i<16;i++)assert !w.sample(eye,i*90,eye==4?1:closed,eye==4?closed:1,0,0,0);
            for(int i=16;i<=18;i++)assert w.sample(eye,i*90,eye==4?closed:1,eye==4?1:closed,0,0,0)==(i==18);
        }
        for(int i=0;i<300;i++){
            int[] tasks=Expression.sequence(i%3);
            assert tasks.length==new int[]{2,3,5}[i%3];
            assert java.util.Arrays.stream(tasks).distinct().count()==tasks.length;
        }
        for(int t=0;t<7;t++){
            Expression e=new Expression();
            for(int i=0;i<6;i++)assert !e.sample(t,i*100,1,1,0,0,0);
            assert e.ready();
            int end=t==4||t==5||t<2?8:9;
            for(int i=6;i<=end;i++){
                boolean ok=e.sample(t,i*100,t==4?0:1,t==5?0:1,t==2?-18:t==3?18:0,t==0?-.2f:t==1?.2f:0,t==6?.3f:0);
                assert ok==(i==end);
            }
            assert !e.ready();
        }
        assert Expression.position(.30f,.68f,.5f,false)==0;
        assert Expression.position(.22f,.5f,.5f,false)==1;
        for(int t=0;t<7;t++){
            Expression weak=new Expression();
            for(int i=0;i<=6;i++)assert !weak.sample(t,i*100,1,1,0,0,0);
            assert weak.ready();
            boolean hit=false;
            for(int i=7;i<12 && !hit;i++)
                hit=weak.sample(t,i*100,t==4?.82f:1,t==5?.82f:1,t==2?-12:t==3?12:0,
                        t==0?-.11f:t==1?.11f:0,t==6?.1f:0);
            assert hit:t;
        }
        // A tilted phone, uneven eye contrast and exposure shift used to
        // prevent the neutral step from ever completing.
        for(int t=0;t<7;t++){
            Expression e=new Expression();
            for(int i=0;i<15;i++){
                assert !e.sample(t,i*80,.60f,.92f,13+i%2,.11f,.12f);
            }
            assert e.ready();
            boolean hit=false;
            for(int i=15;i<22 && !hit;i++){
                hit=e.sample(t,i*80,t==4?.32f:.60f,t==5?.45f:.92f,
                    13+(t==2?-16:t==3?16:0),.11f+(t==0?-.14f:t==1?.14f:0),
                    .12f+(t==6?.12f:0));
            }
            assert hit:t;
        }
        for(int task:new int[]{Expression.TURN_L,Expression.TURN_R}){
            float sign=task==Expression.TURN_R?1:-1;
            Expression turn=new Expression();
            for(int i=0;i<8;i++)assert !turn.sample(task,i*80,.4f,.8f,0,0,0);
            // A false mouth signal must not override an opposite cheek motion.
            for(int i=8;i<14;i++)assert !turn.sample(task,i*80,.2f,.4f,0,.11f*sign,0,-.08f*sign);
            assert turn.ready();
            // Lose frontal landmarks, then recover via fresh patch matches.
            assert !turn.sample(task,1800,.4f,.2f,0,Float.NaN,0,.08f*sign);
            assert !turn.sample(task,1880,.2f,.4f,0,Float.NaN,0,.06f*sign);
            assert turn.sample(task,1960,.2f,.4f,0,Float.NaN,0,.06f*sign);
        }
        Expression dim=new Expression();
        for(int i=0;i<20;i++)assert !dim.sample(4,i*80,.12f,.9f,0,0,0);
        assert dim.ready();
        Expression noise=new Expression();
        for(int i=0;i<12;i++)assert !noise.sample(2,i*80,1,1,i%2==0?-16:16,0,0);
        assert !noise.ready();
        for(int i=12;i<20;i++)assert !noise.sample(2,i*80,1,1,0,0,0);
        assert noise.ready();
        assert !noise.sample(2,1600,1,1,-14,0,0);
        assert !noise.sample(2,1850,1,1,-14,0,0);
        assert !noise.sample(2,2800,1,1,-14,0,0);
        assert !noise.ready();
        System.out.println("PASS: neutral pose, seven actions and unique 2/3/5 sequences");
    }
}
