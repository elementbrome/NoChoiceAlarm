package com.qralarm.app;

import android.content.Context;
import android.view.*;
import android.widget.*;

final class SoundRows extends ArrayAdapter<String> {
    // Positions change with progression. Keep catalog IDs stable for saved alarms.
    private final java.util.List<Integer> order=new java.util.ArrayList<>();
    SoundRows(Context c,String[] values){
        super(c,android.R.layout.simple_list_item_single_choice,values);
        order.add(0);
        java.util.List<Integer> locked=new java.util.ArrayList<>();
        for(int id=1;id<values.length-1;id++){
            (BuiltInSounds.available(c,id-1)?order:locked).add(id);
        }
        order.add(values.length-1);
        locked.sort(java.util.Comparator.comparingInt(id->BuiltInSounds.gate(id-1)));
        order.addAll(locked);
    }
    int choice(int row){return order.get(row);}
    int rowOf(int id){return order.indexOf(id);}
    @Override public String getItem(int row){return super.getItem(choice(row));}
    @Override public boolean areAllItemsEnabled(){return false;}
    @Override public boolean isEnabled(int pos){
        pos=choice(pos);
        return pos==0 || pos==getCount()-1 || BuiltInSounds.available(getContext(),pos-1);
    }
    @Override public View getView(int pos,View recycled,ViewGroup parent){
        Context c=getContext();
        CheckedTextView row=(CheckedTextView)super.getView(pos,recycled,parent);
        boolean open=isEnabled(pos);
        String title=getItem(pos);
        pos=choice(pos);
        String detail=pos>=7 && pos<getCount()-1?"Lo-Fi edition":"";
        if(!open)detail+="   ·   🔒 "+c.getString(R.string.stats_level,BuiltInSounds.gate(pos-1));
        android.text.SpannableString label=new android.text.SpannableString(title+(detail.isEmpty()?"":"\n"+detail));
        if(!detail.isEmpty()){
            int start=title.length()+1;
            label.setSpan(new android.text.style.RelativeSizeSpan(.79f),start,label.length(),33);
            label.setSpan(new android.text.style.ForegroundColorSpan(open?Ui.activeRepeatText(c):Ui.muted(c)),start,label.length(),33);
        }
        row.setSingleLine(false);
        row.setEllipsize(null);
        row.setTextSize(16);
        row.setTextColor(open?Ui.text(c):Ui.muted(c));
        row.setText(label);
        row.setEnabled(open);
        row.setCheckMarkTintList(android.content.res.ColorStateList.valueOf(open?Ui.accent(c):Ui.stroke(c)));
        row.setPaddingRelative(Ui.dp(c,16),Ui.dp(c,10),Ui.dp(c,12),Ui.dp(c,10));
        row.setMinHeight(Ui.dp(c,54));
        row.setLayoutParams(new AbsListView.LayoutParams(-1,-2));
        return row;
    }
}
