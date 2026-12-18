package com.qralarm.app;

import android.content.Context;
import java.util.*;

final class ClockFormat {
    static int mode(Context c){return c.getSharedPreferences("clock_format",0).getInt("mode",0);}
    static boolean twelve(Context c){
        return mode(c)==1 || (mode(c)==0 && !android.text.format.DateFormat.is24HourFormat(c));
    }
    static int hour(Context c,int hour){return twelve(c)?(hour+11)%12+1:hour;}
    static String time(Context c,int h,int m){
        return String.format(Locale.ROOT,"%02d:%02d",hour(c,h),m)+(twelve(c)?(h<12?" AM":" PM"):"");
    }
    static String at(Context c,long millis){
        Calendar cal=Calendar.getInstance();
        cal.setTimeInMillis(millis);
        return time(c,cal.get(Calendar.HOUR_OF_DAY),cal.get(Calendar.MINUTE));
    }
}
