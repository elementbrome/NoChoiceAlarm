package com.qralarm.app;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.time.LocalDate;
import java.time.format.TextStyle;

public final class ProgressActivity extends Activity {
    static final String REWARDS = "rewards";
    private SharedPreferences stats;
    private LinearLayout root;
    private int days;
    private int palette;
    private boolean dark;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        stats = WakeStats.prefs(this);
        days = stats.getInt("days", 0);
        palette = WakeStats.palette(this);
        dark = Ui.isDark(this);
        boolean rewards = getIntent().getBooleanExtra(REWARDS, false);
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Ui.bg(this));
        root = column();
        root.setPadding(dp(18), dp(22), dp(18), dp(32));
        scroll.addView(root, new ScrollView.LayoutParams(-1, -2));
        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        ImageButton back = new ImageButton(this);
        back.setImageResource(R.drawable.ic_back);
        back.setContentDescription(getString(R.string.back_content_description));
        back.setBackground(Ui.rounded(Ui.surface2(this), 14, this));
        back.setColorFilter(Ui.text(this));
        back.setOnClickListener(v -> finish());
        top.addView(back, dp(48), dp(48));
        TextView title = Ui.displayText(this, getString(rewards ? R.string.rewards_title : R.string.stats_title),
                26, Ui.text(this));
        title.setPadding(dp(12), 0, 0, 0);
        top.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        root.addView(top);
        if (rewards) rewards(); else statistics();
        setContentView(scroll);
        Ui.applySystemBarInsets(scroll, 0, 0, 0, 0);
        Ui.showStatusBar(this);
    }

    @Override protected void onResume() {
        super.onResume();
        if (palette != WakeStats.palette(this) || dark != Ui.isDark(this) || days != stats.getInt("days", 0))
            recreate();
    }

    private int dp(int value) { return Ui.dp(this, value); }

    private LinearLayout column() {
        LinearLayout result = new LinearLayout(this);
        result.setOrientation(LinearLayout.VERTICAL);
        return result;
    }

    private LinearLayout card(boolean featured) {
        LinearLayout card = column();
        card.setPadding(dp(16), dp(16), dp(16), dp(16));
        card.setBackground(featured ? Ui.outlined(Ui.surfaceActive(this), Ui.accent(this), 22, this)
                : Ui.rounded(Ui.surface(this), 22, this));
        LinearLayout.LayoutParams size = new LinearLayout.LayoutParams(-1, -2);
        size.topMargin = dp(16);
        root.addView(card, size);
        return card;
    }

    private TextView line(LinearLayout parent, String text, int size, boolean bold) {
        TextView view = Ui.text(this, text, size, bold ? Ui.text(this) : Ui.muted(this), bold);
        view.setPadding(0, dp(3), 0, dp(3));
        parent.addView(view);
        return view;
    }

    private void statistics() {
        LocalDate today = LocalDate.now();
        long gap = today.toEpochDay() - stats.getLong("last", -1);
        int week = WakeRules.weekMask(stats.getInt("week", 0), gap);
        LinearLayout summary = card(true);
        line(summary, getString(R.string.stats_days), 15, true);
        line(summary, String.valueOf(days), 42, true);
        line(summary, getString((week & 1) != 0 ? R.string.today_won : R.string.today_empty), 14, false);
        LinearLayout history = card(false);
        line(history, getString(R.string.last_week), 18, true);
        LinearLayout strip = new LinearLayout(this);
        strip.setPadding(0, dp(12), 0, dp(10));
        strip.setBaselineAligned(false);
        for (int i = 6; i >= 0; i--) {
            LocalDate date = today.minusDays(i);
            boolean won = (week & (1 << i)) != 0;
            LinearLayout tile = column();
            tile.setGravity(Gravity.CENTER);
            tile.setPadding(0, dp(7), 0, dp(7));
            tile.setBackground(Ui.outlined(won ? Ui.surfaceActive(this) : Ui.surface2(this),
                    i == 0 ? Ui.accent(this) : Color.TRANSPARENT, 12, this));
            tile.setContentDescription(date + " " + getString(won ? R.string.day_won : R.string.day_empty));
            TextView day = line(tile, date.getDayOfWeek().getDisplayName(TextStyle.NARROW, AppLocale.uiLocale(this)), 12, false);
            day.setGravity(Gravity.CENTER);
            TextView number = line(tile, String.valueOf(date.getDayOfMonth()), 14, true);
            number.setGravity(Gravity.CENTER);
            View dot = new View(this);
            dot.setBackground(Ui.rounded(won ? Ui.accent(this) : Ui.stroke(this), 4, this));
            LinearLayout.LayoutParams dotSize = new LinearLayout.LayoutParams(dp(7), dp(7));
            dotSize.topMargin = dp(4);
            dotSize.gravity = Gravity.CENTER_HORIZONTAL;
            tile.addView(dot, dotSize);
            LinearLayout.LayoutParams width = new LinearLayout.LayoutParams(0, -2, 1);
            if (i < 6) width.leftMargin = dp(3);
            strip.addView(tile, width);
        }
        history.addView(strip);
        line(history, getString(R.string.week_score, Integer.bitCount(week)), 14, false);
        LinearLayout totals = card(false);
        metric(totals, R.string.stats_streak, gap >= 0 && gap <= 1 ? stats.getInt("streak", 0) : 0);
        metric(totals, R.string.stats_best, stats.getInt("best", 0));
        metric(totals, R.string.stats_total, stats.getInt("total", 0));
        metric(totals, R.string.stats_scheduled, stats.getInt("scheduled", 0));
        int samples=stats.getInt("samples",0);
        LinearLayout insights=card(false);
        line(insights,getString(R.string.insights),18,true);
        if(samples>0) {
            metric(insights,R.string.mean,(int)(stats.getLong("time",0)/samples/1000));
            metric(insights,R.string.fast,(int)(stats.getLong("fastest",0)/1000));
        }
        metric(insights,R.string.misses,stats.getInt("errors",0));
        int[] labels={R.string.mode_qr,R.string.mode_math,R.string.mode_draw,R.string.mode_memory,R.string.mode_light,
                R.string.rotation,R.string.stroop,R.string.mirror,R.string.smile};
        for(int i=0;i<labels.length;i++) {
            int value=stats.getInt("mode"+(1<<i),0);
            if (value>0) metric(insights,labels[i],value);
        }
        LinearLayout historyCard=card(false);
        line(historyCard,getString(R.string.year),18,true);
        line(historyCard,getString(R.string.legend),13,false);
        android.widget.HorizontalScrollView timeline=new android.widget.HorizontalScrollView(this);
        LinearLayout grid=new LinearLayout(this);
        int[] colors={Ui.stroke(this),Ui.DANGER,0xFFE19A35,0xFF199976};
        String[] states=getResources().getStringArray(R.array.states);
        for (int w=0;w<53;w++) {
            LinearLayout col=column();
            for(int d=0;d<7;d++) {
                int ago=(52-w)*7+today.getDayOfWeek().getValue()-1-d;
                LocalDate date=today.minusDays(ago);
                View dot=new View(this);
                if (ago>=0 && ago<365) {
                    int value=stats.getInt("day"+date.toEpochDay(),0);
                    if(value==0 && ago<7 && (week & (1<<ago))!=0) value=3;
                    dot.setBackground(Ui.rounded(colors[value],4,this));
                    String desc=date+" · "+states[value];
                    dot.setContentDescription(desc);
                    dot.setOnClickListener(v->android.widget.Toast.makeText(this,desc,android.widget.Toast.LENGTH_SHORT).show());
                }
                LinearLayout.LayoutParams cell=new LinearLayout.LayoutParams(dp(15),dp(15));
                cell.setMargins(dp(2),dp(2),dp(2),dp(2));
                col.addView(dot,cell);
            }
            grid.addView(col);
        }
        timeline.addView(grid);
        historyCard.addView(timeline);
        timeline.post(()->timeline.scrollTo(grid.getWidth(),0));
        line(historyCard,getString(R.string.tracking),13,false);
    }

    LinearLayout collection() {
        int[] scores=WakeStats.achievements(stats);
        String[] names=getResources().getStringArray(R.array.titles);
        String[] hints=getResources().getStringArray(R.array.hints);
        boolean preview=WakeStats.preview(this);
        int unlocked=0;
        for(int i:WakeRules.ACTIVE_TITLES) if(preview || scores[i]>=WakeRules.TARGETS[i]) unlocked++;
        LinearLayout box=card(false);
        line(box,getString(R.string.collection)+"   "+unlocked+"/"+WakeRules.ACTIVE_TITLES.length,18,true);
        TextView hint=line(box,getString(R.string.wear),14,false);
        hint.setPadding(0,dp(6),0,dp(16));
        hint.setLineSpacing(dp(3),1);
        LinearLayout grid=column();
        box.addView(grid,-1,-2);
        TextView name=line(box,"",17,true);
        name.setPadding(0,dp(16),0,dp(4));
        TextView detail=line(box,"",14,false);
        name.setGravity(Gravity.CENTER);
        detail.setGravity(Gravity.CENTER);
        int[] chosen={WakeStats.title(this)};
        TextView[] cells=new TextView[WakeRules.ACTIVE_TITLES.length+1];
        int columns=getResources().getConfiguration().screenWidthDp<350?4:5;
        LinearLayout row=null;
        for(int i=0;i<cells.length;i++) {
            int id=i==0?-1:WakeRules.ACTIVE_TITLES[i-1];
            int index=i;
            boolean won=id<0 || preview || scores[id]>=WakeRules.TARGETS[id];
            if(i%columns==0) {
                row=new LinearLayout(this);
                grid.addView(row,-1,-2);
            }
            TextView tile=Ui.text(this,id<0?"🏆":won?names[id].split(" ",2)[0]:"🔒",21,Ui.text(this),true);
            cells[i]=tile;
            tile.setGravity(Gravity.CENTER);
            tile.setAlpha(won?1:.58f);
            tile.setContentDescription(id<0?getString(R.string.default_trophy):won?names[id]:hints[id]);
            LinearLayout.LayoutParams spec=new LinearLayout.LayoutParams(0,dp(51),1);
            spec.setMargins(dp(3),dp(4),dp(3),dp(4));
            row.setWeightSum(columns);
            row.addView(tile,spec);
            tile.setOnClickListener(v->{
                Ui.pop(tile);
                name.setText(id<0?getString(R.string.default_trophy):won?names[id]:getString(R.string.secret));
                detail.setText(id<0?"":hints[id]+"  ·  "+(preview?WakeRules.TARGETS[id]:Math.min(scores[id],WakeRules.TARGETS[id]))+" / "+WakeRules.TARGETS[id]);
                detail.setVisibility(id<0?View.GONE:View.VISIBLE);
                if(won && id!=chosen[0]) {
                    stats.edit().putInt(WakeStats.key(this,"title"),id).apply();
                    chosen[0]=id;
                }
                for(int n=0;n<cells.length;n++) {
                    cells[n].setSelected((n==0?-1:WakeRules.ACTIVE_TITLES[n-1])==chosen[0]);
                    cells[n].setBackground(Ui.outlined(n==index?Ui.surfaceActive(this):Ui.surface2(this),
                            (n==0?-1:WakeRules.ACTIVE_TITLES[n-1])==chosen[0]?Ui.accent(this):Ui.stroke(this),14,this));
                }
            });
        }
        int current=chosen[0]<0?0:1+java.util.Arrays.binarySearch(WakeRules.ACTIVE_TITLES,chosen[0]);
        cells[current].performClick();
        return box;
    }

    private void timeline(int level) {
        LinearLayout box=card(false);
        line(box,getString(R.string.roadmap),18,true);
        android.widget.HorizontalScrollView rail=new android.widget.HorizontalScrollView(this);
        rail.setHorizontalScrollBarEnabled(false);
        LinearLayout steps=new LinearLayout(this);
        steps.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        rail.addView(steps);
        box.addView(rail,-1,-2);
        TextView tip=line(box,getString(R.string.reward_tip),14,false);
        tip.setPadding(0,dp(16),0,dp(2));
        tip.setLineSpacing(dp(3),1);
        int focus=getIntent().getIntExtra("focus",Math.min(level+1,WakeRules.MAX_LEVEL));
        int targetType=getIntent().getIntExtra("focus_type",-1);
        for(int n=0;n<=WakeRules.MAX_LEVEL;n++) {
            for(int type=1;type<Unlocks.LEVELS.length;type++) {
                for(int id=type==3?0:1;id<Unlocks.LEVELS[type].length;id++) {
                    if(Unlocks.LEVELS[type][id]!=n) continue;
                    LinearLayout cell=rewardCell(n,type,id,n<=level);
                    steps.addView(cell,new LinearLayout.LayoutParams(dp(160),-1));
                    if(n==focus && (targetType==-1 || targetType==type)) {
                        rail.post(()->rail.scrollTo(cell.getLeft()-(rail.getWidth()-cell.getWidth())/2,0));
                        targetType=-2;
                    }
                }
            }
        }
    }

    LinearLayout rewardCell(int n,int type,int id,boolean won) {
        LinearLayout cell=column();
        cell.setGravity(Gravity.CENTER_HORIZONTAL);
        boolean active=won && type!=3 && Unlocks.selected(this,type)==id;
        android.widget.FrameLayout node=new android.widget.FrameLayout(this);
        View connector=new View(this);
        connector.setBackgroundColor(won?Ui.accent(this):Ui.stroke(this));
        node.addView(connector,new android.widget.FrameLayout.LayoutParams(-1,dp(3),Gravity.CENTER));
        TextView dot=Ui.text(this,won?"✓":String.valueOf(n),15,won?Color.WHITE:Ui.text(this),true);
        dot.setGravity(Gravity.CENTER);
        dot.setBackground(won?Ui.gradient(24,this):Ui.outlined(Ui.surface(this),Ui.stroke(this),24,this));
        node.addView(dot,new android.widget.FrameLayout.LayoutParams(dp(40),dp(40),Gravity.CENTER));
        cell.addView(node,-1,dp(62));
        LinearLayout prize=column();
        prize.setGravity(Gravity.CENTER);
        prize.setPadding(dp(8),dp(12),dp(8),dp(12));
        prize.setBackground(Ui.outlined(active?Ui.surfaceActive(this):Ui.surface2(this),
                active?Ui.accent(this):Ui.stroke(this),18,this));
        cell.addView(prize,new LinearLayout.LayoutParams(dp(152),-2));
        line(prize,n==0?getString(R.string.included):getString(R.string.stats_level,n),12,true).setGravity(Gravity.CENTER);
        String sample=switch(type) {
            case 1 -> new String[]{"","◎","☄","✴"}[id];
            case 2 -> getString(R.string.alarms_title);
            case 3 -> "♫";
            case 5 -> "07:30";
            default -> "";
        };
        TextView preview=line(prize,sample,20,true);
        preview.setGravity(Gravity.CENTER);
        preview.setMinHeight(dp(46));
        if(type==4) {
            preview.setLayoutParams(new LinearLayout.LayoutParams(dp(64),dp(46)));
            preview.setBackground(new android.graphics.drawable.InsetDrawable(WakeStats.swatch(this,id),0,dp(10),0,dp(10)));
        }
        if(type==5) WakeStats.styleTime(this,preview,id);
        TextView reward=line(prize,Unlocks.name(this,type,id),15,true);
        reward.setGravity(Gravity.CENTER);
        reward.setMinLines(2);
        if(!won) {
            TextView threshold=line(prize,"🔒  "+WakeRules.GOALS[n]+" pts",13,false);
            threshold.setGravity(Gravity.CENTER);
        }
        prize.setSelected(active);
        if(type!=3) prize.setOnClickListener(v->showOptions(type,id));
        return cell;
    }

    private void showOptions(int type,int origin) {
        android.app.Dialog dialog=new android.app.Dialog(this);
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE);
        LinearLayout body=column();
        body.setPadding(dp(16),dp(14),dp(16),dp(12));
        int title=switch(type) {
            case 1 -> R.string.activation;
            case 2 -> R.string.banner_title;
            case 4 -> R.string.palette_title;
            default -> R.string.clock_style;
        };
        line(body,getString(title),20,true).setGravity(Gravity.CENTER);
        ScrollView list=new ScrollView(this);
        LinearLayout rows=optionRows(type,origin,dialog);
        list.addView(rows,-1,-2);
        LinearLayout.LayoutParams area=new LinearLayout.LayoutParams(-1,-2,1);
        area.setMargins(0,dp(12),0,dp(8));
        body.addView(list,area);
        TextView close=line(body,getString(R.string.picker_close),16,true);
        close.setGravity(Gravity.CENTER);
        close.setMinHeight(dp(48));
        close.setBackground(Ui.rounded(Ui.surface2(this),16,this));
        close.setOnClickListener(v->dialog.dismiss());
        dialog.setContentView(body);
        android.view.Window window=dialog.getWindow();
        window.setBackgroundDrawable(Ui.rounded(Ui.surface(this),24,this));
        window.setDimAmount(.62f);
        int width=Math.min(dp(420),getResources().getDisplayMetrics().widthPixels-dp(28));
        body.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
        window.setLayout(width,Math.min(body.getMeasuredHeight(),(int)(getResources().getDisplayMetrics().heightPixels*.8f)));
        dialog.show();
        list.post(()->{
            View target=rows.findViewWithTag(origin);
            if(target!=null) list.scrollTo(0,target.getTop()-(list.getHeight()-target.getHeight())/2);
        });
    }

    LinearLayout optionRows(int type,int origin,android.app.Dialog dialog) {
        LinearLayout rows=column();
        int current=Unlocks.selected(this,type);
        int level=WakeRules.level(WakeStats.visibleDays(this));
        int[] gates=Unlocks.LEVELS[type];
        for(int n=0;n<=WakeRules.MAX_LEVEL;n++) for(int i=0;i<gates.length;i++) {
            if(gates[i]!=n) continue;
            int id=i,gate=n;
            boolean active=current==id, unlocked=level>=gate;
            LinearLayout row=new LinearLayout(this);
            row.setTag(id);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(12),dp(10),dp(10),dp(10));
            row.setMinimumHeight(dp(68));
            row.setBackground(Ui.outlined(active?Ui.surfaceActive(this):Ui.surface2(this),
                    active?Ui.accent(this):Ui.stroke(this),16,this));
            LinearLayout.LayoutParams size=new LinearLayout.LayoutParams(-1,-2);
            size.bottomMargin=dp(6);
            rows.addView(row,size);
            if(type==4) {
                View chip=new View(this);
                chip.setBackground(WakeStats.swatch(this,id));
                row.addView(chip,dp(40),dp(32));
            }
            LinearLayout labels=column();
            labels.setPadding(type==4?dp(10):0,0,dp(6),0);
            row.addView(labels,new LinearLayout.LayoutParams(0,-2,1));
            String name=Unlocks.name(this,type,id);
            if(type<=2 && name.contains(" · ")) name=name.substring(name.indexOf(" · ")+3);
            line(labels,name,15,true);
            if(type==5) WakeStats.styleTime(this,line(labels,"07:30",19,true),id);
            String requirement=gate==0?getString(R.string.included):getString(R.string.stats_level,gate);
            line(labels,requirement+(unlocked?"":"  ·  "+WakeRules.GOALS[gate]+" pts"),12,false);
            TextView status=Ui.text(this,!unlocked?"🔒":active?"✓":"○",20,
                    active?Ui.activeRepeatText(this):Ui.muted(this),true);
            status.setGravity(Gravity.CENTER);
            status.setContentDescription(!unlocked?getString(R.string.palette_locked,gate):
                    getString(active?R.string.reward_on:R.string.reward_unlocked));
            row.addView(status,dp(30),-2);
            row.setSelected(active);
            row.setEnabled(unlocked);
            if(active && id!=0) line(labels,getString(R.string.reward_off),13,true).setTextColor(Ui.activeRepeatText(this));
            if(unlocked) row.setOnClickListener(v->{
                dialog.dismiss();
                if(active && id==0) return;
                Unlocks.toggle(this,type,id);
                getIntent().putExtra("focus",gates[origin]).putExtra("focus_type",type);
                recreate();
            });
        }
        return rows;
    }

    private void metric(LinearLayout parent, int key, int value) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(dp(46));
        row.addView(Ui.text(this, getString(key), 15, Ui.muted(this), false),
                new LinearLayout.LayoutParams(0, -2, 1));
        row.addView(Ui.text(this, String.valueOf(value), 19, Ui.text(this), true));
        parent.addView(row);
    }

    private void rewards() {
        int shown=WakeStats.visibleDays(this);
        int level = WakeRules.level(shown);
        int next = Math.min(WakeRules.MAX_LEVEL, level + 1);
        int goal = WakeRules.GOALS[next];

        LinearLayout hero = card(true);
        if(WakeStats.preview(this))line(hero,getString(R.string.admin_on),13,false);
        TextView badge = line(hero, getString(R.string.stats_level, level), 15, true);
        android.graphics.drawable.Drawable trophy = getDrawable(R.drawable.ic_trophy).mutate();
        trophy.setTint(dark ? 0xFFFFC45E : 0xFF995600);
        badge.setCompoundDrawablesWithIntrinsicBounds(trophy, null, null, null);
        badge.setCompoundDrawablePadding(dp(8));
        line(hero, Math.min(shown, goal) + " / " + goal, 32, true);
        android.widget.FrameLayout track = new android.widget.FrameLayout(this);
        track.setBackground(Ui.rounded(Ui.stroke(this), 8, this));
        View fill = new View(this);
        fill.setBackground(Ui.gradient(8, this));
        track.addView(fill, -1, -1);
        fill.setPivotX(0);
        fill.setScaleX(0);
        LinearLayout.LayoutParams bar = new LinearLayout.LayoutParams(-1, dp(14));
        bar.setMargins(0, dp(8), 0, dp(10));
        hero.addView(track, bar);
        int previous=WakeRules.GOALS[next-1];
        float fraction=Math.min(1f,(shown-previous)/(float)(goal-previous));
        fill.animate().scaleX(fraction).setDuration(550).start();
        line(hero, level == WakeRules.MAX_LEVEL ? getString(R.string.all_won)
                : getString(R.string.next_reward, WakeStats.prize(this,next), goal - shown), 15, true);
        timeline(level);
        collection();
        LinearLayout rules = card(false);
        line(rules, getString(R.string.reward_rules), 17, true);
        line(rules, getString(R.string.stats_rule), 14, false);
    }
}
