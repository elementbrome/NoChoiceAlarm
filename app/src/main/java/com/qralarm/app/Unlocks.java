package com.qralarm.app;

import android.animation.*;
import android.app.Activity;
import android.content.Context;
import android.view.*;
import android.view.animation.OvershootInterpolator;
import android.widget.*;

final class Unlocks {
    private static final String[] KEYS={"icons","motion","title_motion"};
    private static final int[][] IMAGES={
        {R.drawable.ic_stats,R.drawable.ic_trophy,R.drawable.ic_settings},
        {R.drawable.graph_line,R.drawable.award_line,R.drawable.gear_line},
        {R.drawable.graph_pixel,R.drawable.award_pixel,R.drawable.gear_pixel}
    };

    static int selected(Context c,int type) {
        int id=WakeStats.prefs(c).getInt(WakeStats.key(c,KEYS[type]),0);
        return id>0 && id<=(type==0?2:1) && unlocked(c,gate(type,id)) ? id : 0;
    }

    private static int gate(int type,int id) {
        if(id==0) return 0;
        int index=type==0?(id==1?1:4):type==1?2:5;
        return WakeRules.BONUS_LEVEL[index];
    }

    private static boolean unlocked(Context c,int level) {
        return WakeRules.level(WakeStats.visibleDays(c))>=level;
    }

    static int icon(Context c,int slot) { return IMAGES[selected(c,0)][slot]; }

    static void options(Activity c,LinearLayout parent) {
        int[] labels={R.string.icons,R.string.activation,R.string.title_tap};
        for(int t=0;t<KEYS.length;t++) {
            int type=t;
            TextView label=Ui.text(c,c.getString(labels[t]),16,Ui.text(c),true);
            label.setPadding(0,Ui.dp(c,18),0,Ui.dp(c,8));
            parent.addView(label,-1,-2);
            HorizontalScrollView strip=new HorizontalScrollView(c);
            strip.setHorizontalScrollBarEnabled(false);
            LinearLayout row=new LinearLayout(c);
            strip.addView(row);
            parent.addView(strip,-1,-2);
            int current=selected(c,type);
            for(int n=0;n<=(t==0?2:1);n++) {
                int id=n,level=gate(type,id);
                boolean enabled=unlocked(c,level), active=current==id;
                LinearLayout tile=new LinearLayout(c);
                tile.setOrientation(LinearLayout.VERTICAL);
                tile.setGravity(Gravity.CENTER);
                tile.setBackground(Ui.outlined(active?Ui.surfaceActive(c):Ui.surface2(c),
                        active?Ui.accent(c):Ui.stroke(c),16,c));
                tile.setPadding(Ui.dp(c,6),Ui.dp(c,12),Ui.dp(c,6),Ui.dp(c,12));
                if(type==0) {
                    LinearLayout images=new LinearLayout(c);
                    for(int image:IMAGES[id]) {
                        ImageView v=new ImageView(c);
                        v.setImageResource(image);
                        v.setColorFilter(Ui.text(c));
                        images.addView(v,Ui.dp(c,30),Ui.dp(c,26));
                    }
                    tile.addView(images);
                }
                String name=id==0?c.getString(type==0?R.string.original_pack:R.string.no_motion)
                        :WakeStats.prize(c,level);
                TextView text=Ui.text(c,name,14,Ui.text(c),true);
                text.setGravity(Gravity.CENTER);
                text.setMinHeight(Ui.dp(c,32));
                tile.addView(text,-1,-2);
                TextView state=Ui.text(c,active?"✓":enabled?"":c.getString(R.string.palette_locked,level),
                        12,Ui.muted(c),false);
                state.setGravity(Gravity.CENTER);
                tile.addView(state,-1,-2);
                tile.setSelected(active);
                tile.setEnabled(enabled);
                if(enabled) tile.setOnClickListener(v->{
                    if(v.isSelected()) { if(id>0) animate(v,type); return; }
                    WakeStats.prefs(c).edit().putInt(WakeStats.key(c,KEYS[type]),id).apply();
                    int index=row.indexOfChild(v);
                    for(int i=0;i<row.getChildCount();i++) {
                        LinearLayout item=(LinearLayout)row.getChildAt(i);
                        if(!item.isEnabled()) continue;
                        item.setSelected(i==index);
                        item.setBackground(Ui.outlined(i==index?Ui.surfaceActive(c):Ui.surface2(c),
                                i==index?Ui.accent(c):Ui.stroke(c),16,c));
                        ((TextView)item.getChildAt(item.getChildCount()-1)).setText(i==index?"✓":"");
                    }
                    if(id>0) animate(v,type);
                });
                LinearLayout.LayoutParams size=new LinearLayout.LayoutParams(Ui.dp(c,132),-1);
                size.setMarginEnd(Ui.dp(c,8));
                row.addView(tile,size);
                if(active) strip.post(()->strip.scrollTo(Math.max(0,tile.getLeft()-Ui.dp(c,24)),0));
            }
        }
        TextView note=Ui.text(c,c.getString(R.string.bonus_sounds),13,Ui.muted(c),false);
        note.setPadding(0,Ui.dp(c,14),0,0);
        parent.addView(note,-1,-2);
    }

    static void animate(View v,int type) {
        if(!ValueAnimator.areAnimatorsEnabled()) return;
        ObjectAnimator anim;
        if(type==2) {
            anim=ObjectAnimator.ofPropertyValuesHolder(v,
                PropertyValuesHolder.ofFloat(View.ROTATION,0,-5,4,-3,2,0),
                PropertyValuesHolder.ofFloat(View.TRANSLATION_Y,0,-Ui.dp(v.getContext(),6),0,0,0,0));
        } else {
            anim=ObjectAnimator.ofPropertyValuesHolder(v,
                PropertyValuesHolder.ofFloat(View.SCALE_X,.94f,1f),
                PropertyValuesHolder.ofFloat(View.SCALE_Y,.94f,1f),
                PropertyValuesHolder.ofFloat(View.ALPHA,.65f,1f));
            anim.setInterpolator(new OvershootInterpolator(1.7f));
        }
        anim.setDuration(type==2?540:380);
        anim.start();
    }
}
