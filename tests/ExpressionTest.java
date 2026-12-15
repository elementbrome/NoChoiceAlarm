package com.qralarm.app;
public class ExpressionTest {
    public static void main(String[] args) {
        Expression e=new Expression();
        for(int i=0;i<=6;i++) {
            e.reset();
            for(int n=0;n<20;n++) assert !e.sample(i,0,n*100,0,0,0,0,0,0);
            e.reset();
            boolean hit=false;
            for(int n=0;n<=10 && !hit;n++) {
                hit=e.sample(i,0,n*100,i==4?0:1,i==5?0:1,1,
                        i==2 && n==1?-20:0,i==3 && n==1?30:0,.15f);
            }
            assert hit:i;
        }
        assert !e.sample(0,0,0,1,1,1,0,0,0);
        assert !e.sample(0,0,1200,1,1,1,0,0,0);
        System.out.println("PASS: seven expressions and interrupted tracking");
    }
}
