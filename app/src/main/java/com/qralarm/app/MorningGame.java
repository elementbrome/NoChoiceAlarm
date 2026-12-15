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
        addView(rescue,-1,-2);
        if (mode==AlarmModel.ROTATION) {
            total=3+2*rank;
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
        b.setOnClickListener(v->{ if (!ended && isAttachedToWindow()) click.run(); });
        return b;
    }

    private void complete(boolean replaced) {
        if (ended) return;
        ended=true;
        stop();
        finish.accept(replaced);
    }

    private boolean advance() {
        bar.setProgress(++count*1000/total);
        if (count<total) return true;
        complete(backup);
        return false;
    }

    private void stroop() {
        area.removeAllViews();
        int n=backup ? 3 : rank+3;
        String[] names=getResources().getStringArray(R.array.inks);
        int[] colors={0xffd72b35,0xff215ccc,0xff00834e,0xff9424bd,0xffcc5900};
        int old=target;
        do { target=rng.nextInt(n); } while (old==target);
        int word=(target+1+rng.nextInt(n-1))%n;
        prompt.setText(names[word]);
        prompt.setTextColor(colors[target]);
        prompt.setBackground(Ui.rounded(0xffffffff,16,host));
        int offset=rng.nextInt(n);
        for (int i=0;i<n;i++) {
            final int id=(i+offset)%n;
            Button b=button(names[id],()->{
                if (id==target) { if (advance()) stroop(); }
                else { error.run(); Toast.makeText(host,R.string.stroop_help,Toast.LENGTH_SHORT).show(); stroop(); }
            });
            LayoutParams lp=new LayoutParams(-1,-2);
            lp.topMargin=Ui.dp(host,7);
            area.addView(b,lp);
        }
    }

    private void mirror() {
        area.removeAllViews();
        String[] words=getResources().getStringArray(R.array.words);
        int old=target;
        do { target=rank*6+rng.nextInt(6); } while (old==target);
        String word=words[target];
        prompt.setText(word);
        prompt.setScaleX(-1);
        EditText input=new EditText(host);
        input.setTextColor(Ui.text(host));
        input.setGravity(Gravity.CENTER);
        input.setSingleLine();
        input.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_DONE);
        area.addView(input,-1,-2);
        Button check=button(host.getString(R.string.validate),()->{
            if (!word.equalsIgnoreCase(input.getText().toString().trim())) {
                error.run();
                input.setError(host.getString(R.string.wrong_answer));
                input.selectAll();
                return;
            }
            host.getSystemService(android.view.inputmethod.InputMethodManager.class)
                    .hideSoftInputFromWindow(input.getWindowToken(),0);
            if (advance()) mirror();
        });
        area.addView(check,-1,-2);
        input.setOnEditorActionListener((v,id,event)->{
            if(id!=android.view.inputmethod.EditorInfo.IME_ACTION_DONE) return false;
            check.performClick(); return true;
        });
    }

    private void direction() {
        int old=target;
        do { target=rng.nextInt(rank==0 ? 2 : 4); } while (target==old);
        prompt.setText(getResources().getStringArray(R.array.angles)[target]);
        since=0;
    }

    @Override public void onSensorChanged(SensorEvent event) {
        if (!active || ended || backup) return;
        float x=event.values[0], y=event.values[1];
        float axis=switch(target) {case 0 -> x; case 1 -> -x; case 2 -> y; default -> -y;};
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
        if (mode==AlarmModel.ROTATION || camera!=null) postDelayed(offer,20000);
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
