package com.qralarm.app;

import android.app.Activity;
import android.graphics.*;
import android.text.*;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;

// One input connection keeps paste, deletion and hardware keyboards consistent.
final class LetterBoxes extends EditText {
    private final String word;
    private final Paint ink=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int accent, surface, foreground, border;
    private boolean wrong, validated;

    LetterBoxes(Activity a,String word,Runnable miss,Runnable success) {
        super(a);
        this.word=word;
        accent=Ui.accent(a); surface=Ui.surface2(a); foreground=Ui.text(a); border=Ui.stroke(a);
        setBackground(null);
        setSingleLine();
        setHorizontallyScrolling(false);
        setCursorVisible(false);
        setLongClickable(false);
        setTextColor(Color.TRANSPARENT);
        setHighlightColor(Color.TRANSPARENT);
        setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS |
                InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS | InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD);
        setFilters(new InputFilter[]{new InputFilter.AllCaps(),new InputFilter.LengthFilter(word.length())});
        setContentDescription(a.getString(R.string.letters,word.length()));
        ink.setTextAlign(Paint.Align.CENTER);
        ink.setTypeface(Typeface.DEFAULT_BOLD);
        addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s,int start,int count,int after) {}
            public void onTextChanged(CharSequence s,int start,int before,int count) {}
            public void afterTextChanged(Editable s) {
                invalidate();
                if(validated || s.length()!=word.length()) return;
                if(word.equalsIgnoreCase(s.toString())) {
                    validated=true;
                    post(()->{if(isAttachedToWindow()) success.run();});
                } else {
                    miss.run();
                    wrong=true;
                    s.clear();
                    announceForAccessibility(a.getString(R.string.wrong_answer));
                    Ui.pop(LetterBoxes.this);
                    postDelayed(()->{wrong=false;invalidate();},360);
                }
            }
        });
    }

    @Override protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        post(()->{requestFocus(); keyboard();});
    }
    @Override public void onWindowFocusChanged(boolean focused) {
        super.onWindowFocusChanged(focused);
        if(focused && hasFocus()) keyboard();
    }
    private void keyboard() {
        getContext().getSystemService(InputMethodManager.class).showSoftInput(this,InputMethodManager.SHOW_IMPLICIT);
    }
    @Override protected void onSelectionChanged(int start,int end) {
        super.onSelectionChanged(start,end);
        if(word!=null && (end!=length() || start!=end)) setSelection(length());
    }
    @Override protected void onDraw(Canvas c) {
        float unit=getResources().getDisplayMetrics().density;
        float width=Math.min(getWidth()/(float)word.length(),52*unit);
        float left=(getWidth()-width*word.length())/2f;
        ink.setTextSize(Math.min(width*.62f,24*unit));
        for(int i=0;i<word.length();i++,left+=width) {
            boolean selected=i==length();
            ink.setStyle(Paint.Style.FILL);
            ink.setColor(surface);
            c.drawRoundRect(left+3*unit,6*unit,left+width-3*unit,getHeight()-6*unit,9*unit,9*unit,ink);
            ink.setStyle(Paint.Style.STROKE);
            ink.setStrokeWidth((selected?2:1)*unit);
            ink.setColor(wrong?Ui.DANGER:selected?accent:border);
            c.drawRoundRect(left+3*unit,6*unit,left+width-3*unit,getHeight()-6*unit,9*unit,9*unit,ink);
            if(i<length()) {
                ink.setStyle(Paint.Style.FILL);
                ink.setColor(foreground);
                c.drawText(getText(),i,i+1,left+width/2,(getHeight()-ink.ascent()-ink.descent())/2,ink);
            }
        }
    }
}
