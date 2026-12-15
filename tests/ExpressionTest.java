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
        assert Expression.position(.2f,.5f,.5f,false)==1;
        assert Expression.position(.9f,.5f,.5f,false)==2;
        assert Expression.position(.52f,.15f,.5f,false)==3;
        assert Expression.position(.5f,.5f,.5f,false)==0;
        e.reset();
        for(int t=0;t<=1200;t+=100) {
            boolean hit=e.sample(Expression.OPEN,0,t,t==300?0:1,1,0,0,0,0);
            if(hit) {assert t==1000;break;}
            assert t<1000;
        }
        e.reset();
        for(int t=0;t<12;t++) assert !e.sample(Expression.LEFT,0,t*100,0,0,0,0,0,0);
        e.reset();
        for(int t=0;t<12;t++) assert !e.sample(Expression.NOD,0,t*100,1,1,0,-17,0,0);
        System.out.println("PASS: seven expressions and interrupted tracking");
    }
}
