package com.qralarm.app;
public class ExpressionTest {
    public static void main(String[] args){
        for(int i=0;i<300;i++){
            int[] tasks=Expression.sequence(i%3);
            assert tasks.length==new int[]{2,3,5}[i%3];
            assert java.util.Arrays.stream(tasks).distinct().count()==tasks.length;
        }
        for(int t=0;t<7;t++){
            Expression e=new Expression();
            for(int i=0;i<6;i++)assert !e.sample(t,i*100,1,1,0,0,0);
            assert e.ready();
            for(int i=6;i<=9;i++){
                boolean ok=e.sample(t,i*100,t==4?0:1,t==5?0:1,t==2?-18:t==3?18:0,t==0?-.2f:t==1?.2f:0,t==6?.3f:0);
                assert ok==(i==9);
            }
            assert !e.ready();
        }
        System.out.println("PASS: neutral pose, seven actions and unique 2/3/5 sequences");
    }
}
