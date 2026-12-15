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
    }

    private final Context context;
    private final Listener listener;
    private List<AlarmModel> items = new ArrayList<>();

    public AlarmListAdapter(Context c, Listener l) {
        context = c;
        listener = l;
    }

    public void setItems(List<AlarmModel> a) {
        items = a;
        notifyDataSetChanged();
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
            TextView active = Ui.text(context,context.getString(R.string.active_badge),11,Ui.accent(context),true);
            active.setLetterSpacing(.12f);
            identity.addView(active,new LinearLayout.LayoutParams(-2,-2));
        }

        TextView time = Ui.displayText(context, a.timeText(), 34, a.enabled ? Ui.text(context) : Ui.disabledText(context));
        LinearLayout.LayoutParams timeP = new LinearLayout.LayoutParams(-2,-2);
        timeP.topMargin = a.enabled ? Ui.dp(context,2) : 0;
        identity.addView(time,timeP);

        String labelText = a.label == null || a.label.trim().isEmpty() ? context.getString(R.string.default_alarm_label) : a.label.trim();
        TextView label = Ui.text(context, labelText, 16, a.enabled ? Ui.text(context) : Ui.disabledText(context), true);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2,-2);
        lp.topMargin = Ui.dp(context,2);
        identity.addView(label, lp);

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
        top.addView(copy,cpButton);

        ImageButton trash = new ImageButton(context);
        trash.setImageResource(R.drawable.ic_delete);
        trash.setBackground(Ui.rounded(Ui.surface2(context),16,context));
        trash.setPadding(Ui.dp(context,10),Ui.dp(context,10),Ui.dp(context,10),Ui.dp(context,10));
        trash.setContentDescription(context.getString(R.string.delete_alarm_content_description));
        trash.setFocusable(false);
        trash.setOnClickListener(v -> listener.onDelete(a));
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(Ui.dp(context,44),Ui.dp(context,44));
        tp.rightMargin = Ui.dp(context,8);
        top.addView(trash,tp);

        Switch sw = new Switch(context);
        sw.setChecked(a.enabled);
        sw.setShowText(false);
        sw.setFocusable(false);
        sw.setOnCheckedChangeListener((b,checked)->listener.onToggle(a,checked));
        top.addView(sw,new LinearLayout.LayoutParams(-2,-2));

        card.addView(top,new LinearLayout.LayoutParams(-1,-2));

        LinearLayout chips = new LinearLayout(context);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        chips.setGravity(Gravity.CENTER_VERTICAL);
        String[] texts = {a.modeChipText(context), a.snoozeChipText(context)};
        for (int i=0;i<texts.length;i++) {
            TextView chip = Ui.chip(context,texts[i]);
            chip.setSingleLine(false);
            chip.setEllipsize(null);
            chip.setMinHeight(Ui.dp(context, 36));
            if (!a.enabled) chip.setTextColor(Ui.muted(context));
            LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0,-2,i == 0 ? 1.45f : 1f);
            if (i>0) cp.leftMargin = Ui.dp(context,7);
            chips.addView(chip,cp);
        }
        LinearLayout.LayoutParams chipsP = new LinearLayout.LayoutParams(-1,-2);
        chipsP.topMargin=Ui.dp(context,14);
        card.addView(chips,chipsP);

        LinearLayout audio = new LinearLayout(context);
        audio.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout shell = new LinearLayout(context);
        shell.setOrientation(LinearLayout.VERTICAL);
        shell.setBackground(Ui.rounded(Ui.isDark(context) ? 0xFF0C111A : 0xFF283242, 20, context));
        shell.addView(card, new LinearLayout.LayoutParams(-1, -2));
        int inset = Ui.dp(context, 20);
        audio.setPadding(inset, Ui.dp(context, 9), inset, Ui.dp(context, 9));
        TextView sound = Ui.text(context, a.soundChipText(context), 12, 0xFFD1D9E6, false);
        sound.setMaxLines(2);
        sound.setEllipsize(android.text.TextUtils.TruncateAt.END);
        audio.addView(sound, new LinearLayout.LayoutParams(0, -2, 1f));
        if (a.vibrationEnabled) {
            TextView vibration = Ui.text(context, context.getString(R.string.vibration), 12, 0xFFE3EAF5, true);
            vibration.setPadding(inset, 0, 0, 0);
            audio.addView(vibration);
        }
        LinearLayout.LayoutParams audioParams = new LinearLayout.LayoutParams(-1, -2);
        shell.addView(audio, audioParams);

        long due = AlarmScheduler.due(context, a.id);
        if (due > 0) {
            String reminderTime = android.text.format.DateFormat.getTimeFormat(context).format(new java.util.Date(due));
            TextView cancel = Ui.text(context, context.getString(R.string.cancel_reminder_at, reminderTime),
                    14, Ui.text(context), true);
            cancel.setGravity(Gravity.CENTER);
            cancel.setMinHeight(Ui.dp(context, 48));
            cancel.setOnClickListener(v -> {
                if (AlarmScheduler.due(context, a.id) == due) AlarmScheduler.cancelSnooze(context, a.id);
                notifyDataSetChanged();
            });
            card.addView(cancel, new LinearLayout.LayoutParams(-1, -2));
        }

        LinearLayout wrapper = new LinearLayout(context);
        wrapper.setPadding(Ui.dp(context,16),Ui.dp(context,7),Ui.dp(context,16),Ui.dp(context,7));
        wrapper.addView(shell,new LinearLayout.LayoutParams(-1,-2));
        return wrapper;
    }
}
