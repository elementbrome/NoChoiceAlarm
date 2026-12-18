package com.qralarm.app;

import org.json.*;
import java.util.Random;

final class MathOptions {
    int min=1,max=9,ops=1,count=1,terms=2;
    boolean signed;
    private static final Random RNG=new Random();

    MathOptions(){}
    MathOptions(JSONObject o) {
        if(o==null) return;
        min=Math.max(0,Math.min(999,o.optInt("min",1)));
        max=Math.max(min,Math.min(999,o.optInt("max",9)));
        ops=o.optInt("ops",1)&15;
        terms=Math.max(2,Math.min(5,o.optInt("terms",2)));
        count=Math.max(1,Math.min(10,o.optInt("count",1)));
        signed=o.optBoolean("signed");
    }
    JSONObject json() throws JSONException {
        return new JSONObject().put("min",min).put("max",max).put("ops",ops)
                .put("count",count).put("terms",terms).put("signed",signed);
    }

    // Keep each intermediate answer integral and small enough for the input field.
    MathChallenge sample() {
        if(min<0 || max>999 || max<min || ops==0) return null;
        for(int attempt=0;attempt<80;attempt++) {
            int value=min+RNG.nextInt(max-min+1);
            String expression=Integer.toString(value);
            int i=1;
            for(;i<terms;i++) {
                int choices=ops;
                int op=-1, n=0;
                while(choices!=0) {
                    int k=RNG.nextInt(Integer.bitCount(choices));
                    int bits=choices;
                    while(k-->0) bits&=bits-1;
                    int candidate=Integer.numberOfTrailingZeros(bits);
                    choices&=~(1<<candidate);
                    int upper=max;
                    if(candidate==1&&!signed) upper=Math.min(upper,value);
                    if(candidate==2&&value!=0) upper=Math.min(upper,999999/Math.abs(value));
                    if(candidate==0) upper=Math.min(upper,999999-value);
                    if(upper<min) continue;
                    n=min+RNG.nextInt(upper-min+1);
                    if(candidate==3) {
                        int found=0;
                        for(int d=Math.max(min,1);d<=upper;d++)
                            if(value%d==0 && RNG.nextInt(++found)==0) n=d;
                        if(found==0) continue;
                    }
                    op=candidate;
                    break;
                }
                if(op<0) break;
                if(i>1 && op>=2) expression="("+expression+")";
                expression+=" "+"+−×÷".charAt(op)+" "+n;
                value=switch(op){case 0->value+n;case 1->value-n;case 2->value*n;default->value/n;};
            }
            if(i==terms && Math.abs(value)<=999999) return new MathChallenge(expression,value);
        }
        return null;
    }
}
