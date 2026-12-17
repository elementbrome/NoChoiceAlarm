package com.qralarm.app;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.time.LocalDate;

final class WakeStats {
    private static final int[][] COLORS = {
            {Ui.ACCENT_START, Ui.ACCENT_END},
            {0xFF5156CD, 0xFF9360DD},
            {0xFFB3375B, 0xFFE3713B},
            {0xFF1161AD, 0xFF0095AE},
            {0xFF126146,0xFF269873}, {0xFF263653,0xFF49558E},
            {0xFF922153,0xFFD33A86}, {0xFF4139AD,0xFF207DB0},
            {0xFF903810,0xFFBB791D}, {0xFF126272,0xFF6971D5},
            {0xFF643386,0xFFBB4566}
    };

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("wake_stats", Context.MODE_PRIVATE);
    }

    static boolean preview(Context c) {
        return SmileCamera.AVAILABLE && prefs(c).getBoolean("preview_unlock",false);
    }

    static int visibleDays(Context c) {
        return preview(c) ? WakeRules.GOALS[WakeRules.MAX_LEVEL] : prefs(c).getInt("days",0);
    }

    static String key(Context c,String name) {
        return preview(c) ? "preview_"+name : name;
    }

    static int title(Context c) {
        SharedPreferences p=prefs(c);
        int id=p.getInt(key(c,"title"),-1);
        return id>=0 && id<WakeRules.TARGETS.length &&
                (preview(c) || achievements(p)[id]>=WakeRules.TARGETS[id]) ? id : -1;
    }

    static int palette(Context c) {
        SharedPreferences p = prefs(c);
        int id = p.getInt(key(c,"palette"), 0);
        return WakeRules.available(id,visibleDays(c)) ? id : 0;
    }

    static int color(Context c, int index) {
        return COLORS[palette(c)][index];
    }

    static void record(Activity c, AlarmModel alarm, boolean test, boolean reminder, boolean scheduled, boolean abandoned, int errors, int finishedGames) {
        if (preview(c) || test || AlarmService.getActiveAlarmId(c) != alarm.id) return;
        SharedPreferences p = prefs(c);
        SharedPreferences.Editor edit = p.edit();
        if (!reminder) edit.putInt("total", p.getInt("total", 0) + 1);
        if (scheduled) edit.putInt("scheduled", p.getInt("scheduled", 0) + 1);
        long day = LocalDate.now().toEpochDay();
        long last = p.getLong("last", -1);
        if (!reminder) {
            long start=c.getSharedPreferences(AlarmService.ACTIVE_PREF,Context.MODE_PRIVATE)
                    .getLong(AlarmService.RING_TIME,0);
            long elapsed=System.currentTimeMillis()-start;
            if (start>0 && elapsed>=0 && elapsed<86400000L && !abandoned) {
                edit.putLong("time",p.getLong("time",0)+elapsed);
                edit.putInt("samples",p.getInt("samples",0)+1);
                edit.putLong("fastest",Math.min(elapsed,p.getLong("fastest",Long.MAX_VALUE)));
                if (alarm.hasAnyChallenge() && elapsed<5000) edit.putInt("speed",1);
            }
            String key="day"+day;
            int result=abandoned?1:scheduled?2:3;
            edit.putInt(key,Math.max(result,p.getInt(key,0)));
            for (String old:p.getAll().keySet()) if (old.matches("day[0-9]+") && Long.parseLong(old.substring(3))<day-364)
                edit.remove(old);
            edit.putInt("errors",p.getInt("errors",0)+errors);
            if (!abandoned && alarm.hasAnyChallenge()) {
                int mask=alarm.wakeModeMask;
                edit.putInt("seen",p.getInt("seen",0)|mask);
                for (int bit=1;bit<=AlarmModel.SMILE;bit<<=1)
                    if ((mask & bit)!=0) edit.putInt("mode"+bit,p.getInt("mode"+bit,0)+1);
                if (Integer.bitCount(mask)==3) edit.putInt("triple",1);
                if (errors==0) {
                    edit.putInt("clean",p.getInt("clean",0)+1);
                    if (alarm.usesMemory() && alarm.memoryLevel>0) edit.putInt("memory",p.getInt("memory",0)+1);
                }
                if ((finishedGames & AlarmModel.SMILE)!=0 && day>p.getLong("faceLast",-1)) {
                    int streak=p.getLong("faceLast",-1)==day-1?p.getInt("faceRun",0)+1:1;
                    edit.putLong("faceLast",day).putInt("faceRun",streak)
                            .putInt("faceBest",Math.max(streak,p.getInt("faceBest",0)))
                            .putInt("faceDays",p.getInt("faceDays",0)+1);
                    if (alarm.levels[3]==2) edit.putInt("expressions",1);
                }
                if (alarm.levels[3]==2 && (finishedGames & AlarmModel.SMILE)!=0 && errors==0)
                    edit.putInt("brutal",p.getInt("brutal",0)+1);
            }
        }
        if (!abandoned && !scheduled && WakeRules.earnsPoint(test, reminder, alarm.snoozeMinutes, day, last)) {
            int days = p.getInt("days", 0) + 1;
            int streak = last == day - 1 ? p.getInt("streak", 0) + 1 : 1;
            edit.putInt("days", days).putLong("last", day).putInt("streak", streak)
                    .putInt("best", Math.max(streak, p.getInt("best", 0)));
            int mask = WakeRules.weekMask(p.getInt("week", 0), day - last);
            edit.putInt("week", (mask | 1) & 127);
            int level = WakeRules.level(days);
            String message = level > WakeRules.level(days - 1)
                    ? c.getString(R.string.palette_unlocked, level, prize(c,level))
                    : c.getString(R.string.point_earned, days);
            Toast.makeText(c, message, Toast.LENGTH_LONG).show();
        }
        int[] before = achievements(p);
        edit.apply();
        int[] after = achievements(p);
        for (int i=after.length-1;i>=0;i--) {
            if (before[i]<WakeRules.TARGETS[i] && after[i]>=WakeRules.TARGETS[i]) {
                Toast.makeText(c,c.getResources().getStringArray(R.array.titles)[i],Toast.LENGTH_LONG).show();
                break;
            }
        }
    }

    static String prize(Context c,int level) {
        int[][] gates={WakeRules.PALETTE_LEVEL,WakeRules.CLOCK_LEVEL,WakeRules.BONUS_LEVEL};
        int[] names={R.array.palette_names,R.array.clocks,R.array.bonuses};
        for(int k=0;k<gates.length;k++) for(int i=0;i<gates[k].length;i++)
            if(gates[k][i]==level) return c.getResources().getStringArray(names[k])[i];
        throw new IllegalArgumentException("Missing reward "+level);
    }

    static int[] achievements(SharedPreferences p) {
        int best=p.getInt("best",0), smiles=p.getInt("mode256",0);
        int[] values={p.getInt("days",0),best,best,p.getInt("mode2",0),p.getInt("mode4",0),
                p.getInt("memory",0),p.getInt("speed",0),(p.getInt("seen",0)&255)==255?1:0,
                p.getInt("triple",0),p.getInt("clean",0),smiles,p.getInt("faceBest",0),
                p.getInt("expressions",0),smiles,p.getInt("brutal",0),p.getInt("faceDays",0),1};
        for(int i=0;i<values.length-1;i++) if(values[i]<WakeRules.TARGETS[i]) values[values.length-1]=0;
        return values;
    }

    static void clock(Context c,TextView text) {
        int id=prefs(c).getInt(key(c,"clock"),0);
        if(id<=0 || id>=WakeRules.CLOCK_LEVEL.length || WakeRules.CLOCK_LEVEL[id]>WakeRules.level(visibleDays(c))) return;
        styleTime(c,text,id);
    }

    private static void styleTime(Context c,TextView t,int id) {
        String[] families={"sans-serif-medium","monospace","serif","sans-serif-condensed","sans-serif-black",
                "monospace","sans-serif-black","serif","sans-serif-condensed","sans-serif-black"};
        t.setTypeface(android.graphics.Typeface.create(families[id],switch(id) {
            case 0,5,9 -> android.graphics.Typeface.BOLD;
            case 6,7 -> android.graphics.Typeface.BOLD_ITALIC;
            default -> android.graphics.Typeface.NORMAL;
        }));
        t.setLetterSpacing(id==8?.10f:id>=5?-.03f:0);
        if(id==5) {
            t.setTextColor(Ui.isDark(c)?0xff63ffd7:0xff006354);
            t.setShadowLayer(Ui.dp(c,5),0,0,0x8830dfbf);
        } else if(id==6) {
            t.setShadowLayer(1,Ui.dp(c,2),Ui.dp(c,2),0x99ed4e87);
        } else if(id==8) {
            t.setTypeface(android.graphics.Typeface.create("sans-serif-thin",0));
        } else if(id==9) {
            android.text.SpannableString value=new android.text.SpannableString(t.getText());
            int[] colors=Ui.isDark(c)?new int[]{0xffff8fa3,0xffffda78,0xff64e6ca,0xff8fc7ff,0xffd5acff}
                    :new int[]{0xffb61a55,0xff974708,0xff006456,0xff2452ae,0xff763399};
            for(int i=0;i<value.length();i++) value.setSpan(new android.text.style.ForegroundColorSpan(colors[i%5]),i,i+1,33);
            t.setText(value);
        }
    }

    static android.graphics.drawable.GradientDrawable swatch(Context c, int id) {
        android.graphics.drawable.GradientDrawable chip = Ui.gradient(COLORS[id][0], COLORS[id][1], 10, c);
        chip.setSize(Ui.dp(c, 48), Ui.dp(c, 24));
        return chip;
    }

    static void paletteOptions(Activity c, LinearLayout root) {
        picker(c,root,true);
        TextView h=Ui.text(c,c.getString(R.string.clock_style),17,Ui.text(c),true);
        h.setPadding(0,Ui.dp(c,18),0,Ui.dp(c,10));
        root.addView(h);
        picker(c,root,false);
        Unlocks.options(c,root);
    }

    private static void picker(Activity c,LinearLayout root,boolean colors) {
        int[] gates=colors?WakeRules.PALETTE_LEVEL:WakeRules.CLOCK_LEVEL;
        String[] names=c.getResources().getStringArray(colors?R.array.palette_names:R.array.clocks);
        String key=key(c,colors?"palette":"clock");
        int selected=prefs(c).getInt(key,0);
        android.widget.HorizontalScrollView strip=new android.widget.HorizontalScrollView(c);
        strip.setHorizontalScrollBarEnabled(false);
        LinearLayout items=new LinearLayout(c);
        strip.addView(items);
        root.addView(strip,new LinearLayout.LayoutParams(-1,-2));

        for(int i=0;i<gates.length;i++) {
            int id=i;
            boolean ok=WakeRules.level(visibleDays(c))>=gates[i];
            boolean current=i==selected;
            LinearLayout cell=new LinearLayout(c);
            cell.setGravity(Gravity.CENTER);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setPadding(0,Ui.dp(c,12),0,Ui.dp(c,12));
            cell.setBackground(Ui.outlined(current?Ui.surfaceActive(c):Ui.surface2(c),
                    current?Ui.accent(c):Ui.stroke(c),16,c));
            if(colors) {
                android.view.View paint=new android.view.View(c);
                paint.setBackground(swatch(c,i));
                cell.addView(paint,Ui.dp(c,60),Ui.dp(c,26));
            } else {
                TextView time=Ui.text(c,"07:30",20,Ui.text(c),true);
                styleTime(c,time,i);
                cell.addView(time);
            }
            TextView label=Ui.text(c,names[i],13,Ui.text(c),true);
            label.setPadding(0,Ui.dp(c,7),0,0);
            cell.addView(label);
            cell.addView(Ui.text(c,current?"✓":ok?"":c.getString(R.string.palette_locked,gates[i]),12,Ui.muted(c),false));
            for(int k=0;k<cell.getChildCount();k++) {
                android.view.View child=cell.getChildAt(k);
                if(child instanceof TextView text) {
                    text.setGravity(Gravity.CENTER);
                    text.setIncludeFontPadding(false);
                    text.setMinHeight(Ui.dp(c,k==0?30:24));
                }
            }
            cell.setSelected(current);
            cell.setEnabled(ok);
            if(ok && !current) cell.setOnClickListener(v->{
                prefs(c).edit().putInt(key,id).apply();
                c.recreate();
            });
            LinearLayout.LayoutParams size=new LinearLayout.LayoutParams(Ui.dp(c,112),-1);
            size.setMarginEnd(Ui.dp(c,8));
            items.addView(cell,size);
            if(current) strip.post(()->strip.scrollTo(Math.max(0,cell.getLeft()-Ui.dp(c,24)),0));
        }
    }
}
