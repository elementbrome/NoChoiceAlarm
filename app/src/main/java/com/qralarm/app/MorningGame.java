package com.qralarm.app;

import android.app.Activity;
import android.hardware.*;
import android.view.*;
import android.widget.*;
import java.util.Random;
import java.util.function.Consumer;

final class MorningGame extends LinearLayout implements SensorEventListener {
    private final Activity host;
    private final int mode, rank;
    private final Random rng = new Random();
    private final Runnable error;
    private final Consumer<Boolean> finish;
    private final TextView prompt;
    private final ProgressBar bar;
    private final LinearLayout area;
    private final Button rescue;
    private final SensorManager sensors;
    private SmileCamera camera;
    private int count, target = -1, total;
    private long since;
    private boolean active, ended, backup;

    MorningGame(Activity a, int bit, int level, Runnable miss, Consumer<Boolean> done) {
        super(a);
        host=a; mode=bit; rank=level; error=miss; finish=done;
        sensors=a.getSystemService(SensorManager.class);
        setOrientation(VERTICAL);
        setGravity(Gravity.CENTER_HORIZONTAL);
        int gap=Ui.dp(a,12);
        setPadding(0,gap,0,gap);
        bar=new ProgressBar(a,null,android.R.attr.progressBarStyleHorizontal);
        bar.setMax(1000);
        bar.setProgressTintList(android.content.res.ColorStateList.valueOf(Ui.accent(a)));
        addView(bar,-1,Ui.dp(a,12));
        prompt=Ui.text(a,"",23,Ui.text(a),true);
        prompt.setGravity(Gravity.CENTER);
        prompt.setMinHeight(Ui.dp(a,68));
        addView(prompt,-1,-2);
        area=new LinearLayout(a);
        area.setOrientation(VERTICAL);
        area.setGravity(Gravity.CENTER);
        addView(area,-1,-2);
        rescue=button(a.getString(R.string.alternative),this::useAlternative);
        rescue.setVisibility(GONE);
        LayoutParams fallbackSize=new LayoutParams(-1,-2);
        fallbackSize.topMargin=Ui.dp(a,20);
        rescue.setElevation(0);
        addView(rescue,fallbackSize);
        if (mode==AlarmModel.ROTATION) {
            total=2+2*rank;
            direction();
        } else if (mode==AlarmModel.STROOP) {
            total=4+3*rank;
            stroop();
        } else if (mode==AlarmModel.MIRROR) {
            total=rank+1;
            mirror();
        } else {
            camera=new SmileCamera(a,area,prompt,bar,rank,()->complete(false),this::unavailable);
        }
    }

    private void useAlternative() {
        if (backup || ended) return;
        stop();
        backup=true;
        rescue.setVisibility(GONE);
        bar.setProgress(0);
        TextView hint=Ui.text(host,host.getString(R.string.stroop_help),16,Ui.text(host),true);
        hint.setGravity(Gravity.CENTER);
        addView(hint,1);
        count=0; total=3; target=-1;
        stroop();
    }

    private Button button(String text, Runnable click) {
        Button b=new Button(host);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(Ui.text(host));
        b.setBackground(Ui.outlined(Ui.surface2(host),Ui.stroke(host),14,host));
        b.setMinHeight(Ui.dp(host,52));
        b.setOnClickListener(v->{ if (!ended && v.isAttachedToWindow()) click.run(); });
        return b;
    }

    private void complete(boolean replaced) {
        if (ended) return;
        ended=true;
        stop();
        finish.accept(replaced);
    }

    private boolean advance() {
        bar.setProgress(++count*1000/total,true);
        performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
        if (count<total) return true;
        complete(backup);
        return false;
    }

    private void stroop() {
        area.removeAllViews();
        int n=backup ? 3 : rank+3;
        String[] names=getResources().getStringArray(R.array.inks);
        int[] colors=Ui.isDark(host)
                ? new int[]{0xffff646c,0xff65aaff,0xff44dc92,0xffc58aff,0xffffa444}
                : new int[]{0xffc92136,0xff1258bf,0xff007541,0xff8026b4,0xffb34b00};
        int old=target;
        do { target=rng.nextInt(n); } while (old==target);
        int word=(target+1+rng.nextInt(n-1))%n;
        prompt.setText(names[word].toUpperCase(java.util.Locale.ROOT));
        prompt.setTextSize(36);
        prompt.setLetterSpacing(.07f);
        prompt.setTextColor(colors[target]);
        Ui.pop(prompt);
        TextView instruction=Ui.text(host,host.getString(R.string.pick_ink,count+1,total),15,Ui.text(host),true);
        instruction.setGravity(Gravity.CENTER);
        instruction.setMinHeight(Ui.dp(host,44));
        area.addView(instruction,-1,-2);
        int offset=rng.nextInt(n);
        LinearLayout row=null;
        int columns=n==4 || getResources().getConfiguration().screenWidthDp<360
                || getResources().getConfiguration().fontScale>1.15f ? 2 : 3;
        for(int i=0;i<n;i++) {
            if(i%columns==0) {
                row=new LinearLayout(host);
                row.setGravity(Gravity.CENTER);
                area.addView(row,-1,-2);
            }
            final int id=(i+offset)%n;
            Button b=button(names[id],()->{
                if(id==target) {
                    if(advance()) stroop();
                } else {
                    error.run();
                    instruction.setText(R.string.try_ink);
                    instruction.setTextColor(Ui.DANGER);
                    prompt.animate().translationX(Ui.dp(host,7)).setDuration(65)
                            .withEndAction(()->prompt.animate().translationX(0).setDuration(90)).start();
                }
            });
            android.graphics.drawable.GradientDrawable ball=Ui.rounded(colors[id],26,host);
            ball.setSize(Ui.dp(host,46),Ui.dp(host,46));
            b.setCompoundDrawablesWithIntrinsicBounds(null,ball,null,null);
            b.setGravity(Gravity.CENTER);
            b.setTextAlignment(TEXT_ALIGNMENT_CENTER);
            b.setMinWidth(0);
            b.setMinimumWidth(0);
            b.setIncludeFontPadding(false);
            b.setMaxLines(1);
            b.setAutoSizeTextTypeUniformWithConfiguration(10,15,1,android.util.TypedValue.COMPLEX_UNIT_SP);
            b.setMinHeight(Ui.dp(host,102));
            b.setCompoundDrawablePadding(Ui.dp(host,7));
            b.setPadding(Ui.dp(host,4),Ui.dp(host,10),Ui.dp(host,4),Ui.dp(host,10));

            LayoutParams lp=new LayoutParams(0,-2,1);
            int gap=Ui.dp(host,4);
            lp.setMargins(gap,gap,gap,gap);
            row.addView(b,lp);
        }
    }

    private void mirror() {
        area.removeAllViews();
        String[] words=getResources().getStringArray(R.array.words);
        int old=target;
        do { target=rank*6+rng.nextInt(6); } while (old==target);
        String word=words[target];
        prompt.setText(word);
        prompt.setTextSize(29);
        prompt.setLetterSpacing(.06f);
        prompt.setScaleX(-1);
        LetterBoxes input=new LetterBoxes(host,word,error,()->{
            if (ended || !isAttachedToWindow()) return;
            if(count+1==total) host.getSystemService(android.view.inputmethod.InputMethodManager.class)
                    .hideSoftInputFromWindow(getWindowToken(),0);
            if (advance()) mirror();
        });
        area.addView(input,-1,Ui.dp(host,66));
    }

    private void direction() {
        int old=target;
        do { target=rng.nextInt(rank==0 ? 2 : 4); } while (target==old || (old<0 && target==2));
        prompt.setText(getResources().getStringArray(R.array.angles)[target]);
        area.removeAllViews();
        ImageView phone=new ImageView(host);
        phone.setImageResource(R.drawable.ic_phone_goal);
        phone.setColorFilter(Ui.accent(host));
        area.addView(phone,Ui.dp(host,132),Ui.dp(host,132));
        float angle=new float[]{90,-90,0,180}[target];
        phone.setRotation(angle==0 ? 90 : 0);
        phone.animate().rotation(angle).setDuration(480).start();
        TextView step=Ui.chip(host,(count+1)+" / "+total);
        LayoutParams counter=new LayoutParams(-2,-2);
        counter.topMargin=Ui.dp(host,10);
        area.addView(step,counter);
        since=0;
    }

    @Override public void onSensorChanged(SensorEvent event) {
        if (!active || ended || backup) return;
        float x=event.values[0], y=event.values[1];
        float axis=switch(target) {case 0 -> -x; case 1 -> x; case 2 -> y; default -> -y;};
        if (axis<7.8f || Math.abs(target<2 ? y:x)>4) { since=0; return; }
        if (since==0) since=event.timestamp;
        if (event.timestamp-since>=450000000L && advance()) direction();
    }
    @Override public void onAccuracyChanged(Sensor sensor,int accuracy) {}

    private final Runnable offer=()->{ if(active) rescueButton(); };
    private void rescueButton() { rescue.setVisibility(VISIBLE); }
    private void unavailable() {
        prompt.setText(R.string.unavailable);
        rescueButton();
    }
    void start() {
        if (active || ended || backup) return;
        active=true;
        if (mode==AlarmModel.ROTATION) postDelayed(offer,20000);
        if(camera!=null)rescueButton();
        if (mode==AlarmModel.ROTATION) {
            Sensor s=sensors==null?null:sensors.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            if (s==null || !sensors.registerListener(this,s,SensorManager.SENSOR_DELAY_UI)) unavailable();
        }
        if (camera!=null) camera.start();
    }
    void stop() {
        active=false;
        since=0;
        removeCallbacks(offer);
        if (sensors!=null) sensors.unregisterListener(this);
        if (camera!=null) camera.stop();
    }
}
