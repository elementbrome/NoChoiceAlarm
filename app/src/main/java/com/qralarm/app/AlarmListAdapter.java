package com.qralarm.app;

import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

public class AlarmListAdapter extends BaseAdapter {
    public interface Listener {
        void onToggle(AlarmModel alarm, boolean enabled);
        void onDuplicate(AlarmModel alarm);
        void onDelete(AlarmModel alarm);
        default void onGroup(java.util.Set<Long> ids,boolean enabled){}
        default void undoSkip(AlarmModel alarm){}
        default void onReminderChanged(){}
    }

    private final Context context;
    private final Listener listener;
    private List<AlarmModel> items = new ArrayList<>();

    public AlarmListAdapter(Context c, Listener l) {
        context = c;
        listener = l;
    }

    public void setItems(List<AlarmModel> a) {
        items = new ArrayList<>(a);
        grouped=BatteryGuard.prefs(context).getBoolean("grouping",false);
        if(grouped) {
            groups=GlobalOptions.names(context);
            groups.add("");
            items.sort(java.util.Comparator.comparingInt(alarm->groups.indexOf(group(alarm))));
        }
        notifyDataSetChanged();
    }

    int positionOf(long id){
        for(int i=0;i<items.size();i++)if(items.get(i).id==id)return i;
        return -1;
    }
    private long activatedId=-1;
    void activated(long id) {
        if(Unlocks.selected(context,1)!=0) activatedId=id;
    }

    private boolean grouped;
    private List<String> groups;
    private String group(AlarmModel a) {
        String name=GlobalOptions.group(context,a.id);
        return groups.contains(name)?name:"";
    }
    private void assign(AlarmModel a) {
        String[] names=groups.toArray(new String[0]);
        names[names.length-1]=context.getString(R.string.other_group);
        Ui.dialogBuilder(context).setTitle(R.string.assign_group)
                .setSingleChoiceItems(names,groups.indexOf(group(a)),(d,i)->{
                    BatteryGuard.prefs(context).edit().putString("group_"+a.id,groups.get(i)).apply();
                    d.dismiss();
                    setItems(AlarmStore.all(context));
                }).setNegativeButton(android.R.string.cancel,null).show();
    }

    @Override public int getCount() { return items.size(); }
    @Override public AlarmModel getItem(int position) { return items.get(position); }
    @Override public long getItemId(int position) { return items.get(position).id; }

    @Override public View getView(int position, View convert, ViewGroup parent) {
        AlarmModel a = getItem(position);

        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(Ui.dp(context,18), Ui.dp(context,16), Ui.dp(context,14), Ui.dp(context,14));
        card.setBackground(a.enabled
                ? Ui.outlined(Ui.surfaceActive(context), Ui.accent(context), 20, context)
                : Ui.rounded(Ui.surface(context),20,context));
        card.setElevation(Ui.dp(context,a.enabled ? 5 : 2));

        LinearLayout top = new LinearLayout(context);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        LinearLayout identity = new LinearLayout(context);
        identity.setOrientation(LinearLayout.VERTICAL);

        if (a.enabled) {
            TextView active = Ui.text(context,context.getString(R.string.active_badge),11,Ui.activeRepeatText(context),true);
            active.setLetterSpacing(.12f);
            identity.addView(active,new LinearLayout.LayoutParams(-2,-2));
        }

        TextView time = Ui.displayText(context, a.timeText(context), 34, a.enabled ? Ui.text(context) : Ui.disabledText(context));
        WakeStats.clock(time.getContext(),time);
        if(ClockFormat.twelve(context)){
            android.text.SpannableString stamp=new android.text.SpannableString(time.getText());
            stamp.setSpan(new android.text.style.RelativeSizeSpan(.45f),stamp.length()-2,stamp.length(),33);
            stamp.setSpan(new android.text.style.ForegroundColorSpan(Ui.muted(context)),stamp.length()-2,stamp.length(),33);
            time.setText(stamp);
        }
        time.setPaddingRelative(0,0,Ui.dp(context,8),0);
        time.setHorizontallyScrolling(false);
        time.setMaxLines(1);
        time.setAutoSizeTextTypeUniformWithConfiguration(15,34,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        LinearLayout.LayoutParams timeP = new LinearLayout.LayoutParams(-2,-2);
        timeP.topMargin = a.enabled ? Ui.dp(context,2) : 0;
        timeP.width=-1;
        identity.addView(time,timeP);

        if (a.label != null && !a.label.trim().isEmpty()) {
            TextView label = Ui.text(context, a.label.trim(), 16,
                    a.enabled ? Ui.text(context) : Ui.disabledText(context), true);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
            lp.topMargin = Ui.dp(context, 2);
            identity.addView(label, lp);
        }

        TextView repeat = Ui.text(context, a.repeatText(context), 13, a.enabled ? Ui.activeRepeatText(context) : Ui.muted(context), false);
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(-2,-2);
        rp.topMargin = Ui.dp(context,3);
        identity.addView(repeat, rp);

        top.addView(identity, new LinearLayout.LayoutParams(0,-2,1f));

        ImageButton copy = new ImageButton(context);
        copy.setImageResource(R.drawable.ic_copy);
        copy.setColorFilter(Ui.text(context));
        copy.setBackground(Ui.rounded(Ui.surface2(context),16,context));
        copy.setPadding(Ui.dp(context,10),Ui.dp(context,10),Ui.dp(context,10),Ui.dp(context,10));
        copy.setContentDescription(context.getString(R.string.duplicate_alarm_content_description));
        copy.setFocusable(false);
        copy.setOnClickListener(v -> listener.onDuplicate(a));
        LinearLayout.LayoutParams cpButton = new LinearLayout.LayoutParams(Ui.dp(context,44),Ui.dp(context,44));
        cpButton.rightMargin = Ui.dp(context,8);
        boolean compact=(ClockFormat.twelve(context) && context.getResources().getConfiguration().screenWidthDp<400) || context.getResources().getConfiguration().screenWidthDp<360 ||
                context.getResources().getConfiguration().fontScale>1.2f;
        LinearLayout actions=new LinearLayout(context);
        actions.setGravity(Gravity.CENTER_VERTICAL|Gravity.END);
        actions.addView(copy,cpButton);

        ImageButton trash = new ImageButton(context);
        trash.setImageResource(R.drawable.ic_delete);
        trash.setBackground(Ui.rounded(Ui.surface2(context),16,context));
        trash.setPadding(Ui.dp(context,10),Ui.dp(context,10),Ui.dp(context,10),Ui.dp(context,10));
        trash.setContentDescription(context.getString(R.string.delete_alarm_content_description));
        trash.setFocusable(false);
        trash.setOnClickListener(v -> listener.onDelete(a));
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(Ui.dp(context,44),Ui.dp(context,44));
        tp.rightMargin = Ui.dp(context,8);
        actions.addView(trash,tp);
        if(!compact) top.addView(actions,-2,-2);

        Switch sw = new Switch(context);
        Ui.tintSwitch(sw);
        sw.setChecked(a.enabled);
        sw.setShowText(false);
        sw.setFocusable(false);
        sw.setOnCheckedChangeListener((v,target)->{
            if(!target && a.repeatMask!=0)sw.setChecked(true);
            listener.onToggle(a,target);
        });
        top.addView(sw,new LinearLayout.LayoutParams(-2,-2));

        card.addView(top,new LinearLayout.LayoutParams(-1,-2));
        if(compact) card.addView(actions,-1,-2);

        LinearLayout chips = new LinearLayout(context);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        chips.setGravity(Gravity.CENTER_VERTICAL);
        if (a.vibrationEnabled) {
            android.widget.ImageView vibration = new android.widget.ImageView(context);
            vibration.setImageResource(R.drawable.ic_vibration);
            vibration.setColorFilter(a.enabled ? Ui.text(context) : Ui.muted(context));
            vibration.setContentDescription(context.getString(R.string.vibration));
            vibration.setScaleType(android.widget.ImageView.ScaleType.CENTER);
            vibration.setBackground(Ui.rounded(Ui.surface2(context), 14, context));
            int size = Ui.dp(context, 36);
            LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(size, size);
            iconParams.setMarginEnd(Ui.dp(context, 7));
            chips.addView(vibration, iconParams);
        }
        String[] texts = {a.modeChipText(context), a.snoozeChipText(context)};
        for (int i=0;i<texts.length;i++) {
            TextView chip = Ui.chip(context,texts[i]);
            chip.setSingleLine(false);
            chip.setEllipsize(null);
            chip.setMinHeight(Ui.dp(context, 36));
            if (!a.enabled) chip.setTextColor(Ui.muted(context));
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0,-2,i == 0 ? 1.45f : 1f);
            if (i>0) cp.setMarginStart(Ui.dp(context,7));
            chips.addView(chip,cp);
        }
        LinearLayout.LayoutParams chipsP = new LinearLayout.LayoutParams(-1,-2);
        chipsP.topMargin=Ui.dp(context,14);
        card.addView(chips,chipsP);

        long skipped=AlarmScheduler.skippedAt(a,System.currentTimeMillis());
        if(skipped!=0){
            TextView undo=Ui.text(context,context.getString(R.string.skip_undo184,
                    AlarmScheduler.stamp(context,skipped)),14,Ui.activeRepeatText(context),true);
            undo.setBackground(Ui.rounded(Ui.surface2(context),12,context));
            undo.setPadding(Ui.dp(context,10),Ui.dp(context,6),Ui.dp(context,10),Ui.dp(context,6));
            undo.setGravity(Gravity.CENTER);
            undo.setMinHeight(Ui.dp(context,48));
            undo.setFocusable(false);
            undo.setOnClickListener(v->listener.undoSkip(a));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
            lp.topMargin=Ui.dp(context,10);
            card.addView(undo,lp);
        }
        long due = AlarmScheduler.due(context, a.id);
        if (due > 0) {
            long start=WakeRules.checkStart(due,a.checkSeconds);
            boolean pendingCheck=a.checkSeconds>0 && start>System.currentTimeMillis();
            String reminderTime = ClockFormat.at(context,pendingCheck?start:due);
            TextView cancel = Ui.text(context, context.getString(pendingCheck?R.string.check_cancel:R.string.cancel_reminder_at, reminderTime),
                    14, Ui.text(context), true);
            cancel.setGravity(Gravity.CENTER);
            cancel.setMinHeight(Ui.dp(context, 48));
            cancel.setOnClickListener(v -> {
                if (AlarmScheduler.due(context, a.id) == due && System.currentTimeMillis()<due) AlarmScheduler.cancelSnooze(context, a.id);
                notifyDataSetChanged();
                listener.onReminderChanged();
            });
            card.addView(cancel, new LinearLayout.LayoutParams(-1, -2));
        }

        LinearLayout wrapper = new LinearLayout(context);
        wrapper.setOrientation(LinearLayout.VERTICAL);
        if(grouped) {
            String name=group(a);
            String label=name.isEmpty()?context.getString(R.string.other_group):name;
            if(position==0 || !group(getItem(position-1)).equals(name)) {
                TextView heading=Ui.text(context,label,17,Ui.text(context),true);
                heading.setPadding(Ui.dp(context,4),Ui.dp(context,8),0,Ui.dp(context,10));
                if(!name.isEmpty() && context instanceof android.app.Activity host) {
                    heading.setMinHeight(Ui.dp(context,48));
                    heading.setGravity(Gravity.CENTER_VERTICAL);
                    heading.setOnClickListener(v->new GlobalOptions(host,null).rename(name,()->setItems(AlarmStore.all(context))));
                    heading.setFocusable(false);
                }
                LinearLayout section=new LinearLayout(context);
                section.setGravity(Gravity.CENTER_VERTICAL);
                section.addView(heading,new LinearLayout.LayoutParams(0,-2,1));
                java.util.Set<Long> ids=new java.util.HashSet<>();
                int activeCount=0;
                for(int k=position;k<items.size() && group(getItem(k)).equals(name);k++){
                    AlarmModel member=getItem(k);
                    ids.add(member.id);
                    if(member.enabled)activeCount++;
                }
                TextView count=Ui.text(context,activeCount+" / "+ids.size(),13,
                        activeCount>0?Ui.activeRepeatText(context):Ui.muted(context),true);
                count.setPadding(Ui.dp(context,6),0,Ui.dp(context,8),0);
                section.addView(count);
                Switch all=new Switch(context);
                Ui.tintSwitch(all);
                all.setShowText(false);
                all.setChecked(activeCount>0);
                all.setMinHeight(Ui.dp(context,48));
                all.setFocusable(false);
                all.setContentDescription(label+" · "+count.getText());
                all.setOnCheckedChangeListener((v,on)->listener.onGroup(ids,on));
                section.addView(all);
                wrapper.addView(section,-1,-2);
            }
            TextView move=Ui.text(context,context.getString(R.string.move_group)+"  ›",14,Ui.activeRepeatText(context),true);
            move.setContentDescription(context.getString(R.string.assign_group)+" · "+label);
            move.setGravity((compact?Gravity.START:Gravity.END)|Gravity.CENTER_VERTICAL);
            move.setMinHeight(Ui.dp(context,48));
            move.setOnClickListener(v->assign(a));
            move.setFocusable(false);
            if(compact) actions.addView(move,0,new LinearLayout.LayoutParams(0,-2,1));
            else card.addView(move,-1,-2);
        }
        wrapper.setPadding(Ui.dp(context,16),Ui.dp(context,7),Ui.dp(context,16),Ui.dp(context,7));
        wrapper.addView(card,new LinearLayout.LayoutParams(-1,-2));
        if(a.enabled && activatedId==a.id) {
            card.post(()->{
                if(card.isAttachedToWindow() && activatedId==a.id) {
                    activatedId=-1;
                    Unlocks.animate(card,1);
                }
            });
        }
        return wrapper;
    }
}
