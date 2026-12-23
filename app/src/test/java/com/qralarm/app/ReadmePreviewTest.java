package com.qralarm.app;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=34)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class ReadmePreviewTest {
    private static final int WIDTH = 412;

    @Test @Config(qualifiers="en-rUS-w412dp-h900dp-mdpi")
    public void english() throws IOException { previews("en"); }

    @Test @Config(qualifiers="fr-w412dp-h900dp-mdpi")
    public void french() throws IOException { previews("fr"); }

    private TextView find(View v, String text) {
        if (v instanceof TextView t && text.equalsIgnoreCase(t.getText().toString())) return t;
        if (v instanceof ViewGroup g) {
            for (int i=0; i<g.getChildCount(); i++) {
                TextView match = find(g.getChildAt(i),text);
                if (match != null) return match;
            }
        }
        return null;
    }

    private void measure(View view) {
        view.measure(View.MeasureSpec.makeMeasureSpec(WIDTH,View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
        view.layout(0,0,WIDTH,view.getMeasuredHeight());
    }

    private void save(View v, int top, int bottom, String name) throws IOException {
        Bitmap bitmap = Bitmap.createBitmap(WIDTH,bottom-top,Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        canvas.drawColor(Ui.bg(v.getContext()));
        canvas.translate(0,-top);
        v.draw(canvas);
        File dir = new File("build/layouts");
        dir.mkdirs();
        try (FileOutputStream stream = new FileOutputStream(new File(dir,name+".png"))) {
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG,100,stream));
        }
    }

    private void previews(String lang) throws IOException {
        AppSettings.setThemeMode(org.robolectric.RuntimeEnvironment.getApplication(),AppSettings.THEME_DARK);
        EditAlarmActivity activity = Robolectric.buildActivity(EditAlarmActivity.class).setup().get();
        View content = activity.findViewById(android.R.id.content);
        TextView modes = find(content,activity.getString(R.string.wake_up_mode));
        assertNotNull(modes);
        ViewGroup form = (ViewGroup)modes.getParent();
        measure(form);
        save(form,0,find(form,activity.getString(R.string.volume)).getTop()-8,"create-"+lang);
        int start = modes.getTop()-16;
        int end = find(form,activity.getString(R.string.snooze)).getTop()-8;
        save(form,start,end,"modes-"+lang);
        for (int i=0; i<3; i++) {
            ViewGroup row = (ViewGroup)form.getChildAt(form.indexOfChild(modes)+2+i);
            assertEquals(3,row.getChildCount());
            row.getChildAt(i==0 ? 1 : 0).performClick();
        }
        measure(form);
        save(form,start,start+566,"order-"+lang);
        Options controls = new Options(activity);
        android.widget.LinearLayout math = controls.col();
        math.setPadding(20,18,20,18);
        AlarmModel alarm = new AlarmModel();
        controls.mathControls(math,alarm);
        measure(math);
        save(math,0,math.getHeight(),"math-"+lang);
        android.widget.LinearLayout settings = controls.col();
        settings.setPadding(20,12,20,12);
        BatteryGuard.prefs(activity).edit().putBoolean("volume",true).apply();
        new GlobalOptions(activity,settings).protections();
        measure(settings);
        save(settings,0,settings.getHeight(),"options-"+lang);
        android.widget.LinearLayout list = controls.col();
        AlarmListAdapter adapter = new AlarmListAdapter(activity,null);
        AlarmModel second = new AlarmModel();
        alarm.id=1; alarm.hour=7; alarm.minute=30; alarm.vibrationEnabled=true;
        alarm.label=lang.equals("fr")?"Café du matin":"Morning coffee";
        alarm.wakeModeMask=AlarmModel.MODE_QR | AlarmModel.MODE_MATH;
        second.id=2; second.hour=8; second.minute=15;
        second.label=lang.equals("fr")?"Entraînement":"Workout";
        second.wakeModeMask=AlarmModel.MODE_MEMORY | AlarmModel.STROOP;
        adapter.setItems(java.util.Arrays.asList(alarm,second));
        for (int i=0; i<2; i++) list.addView(adapter.getView(i,null,new android.widget.ListView(activity)));
        measure(list);
        save(list,0,list.getHeight(),"list-"+lang);
        MorningGame rotation = new MorningGame(activity,AlarmModel.ROTATION,0,()->{},ignored->{});
        measure(rotation);
        save(rotation,-12,rotation.getHeight()+12,"rotation-"+lang);
        for (int mode : new int[]{AlarmModel.MIRROR,AlarmModel.STROOP}) {
            MorningGame game = new MorningGame(activity,mode,0,()->{},ignored->{});
            measure(game);
            save(game,-12,game.getHeight()+12,(mode==AlarmModel.MIRROR?"mirror-":"ink-")+lang);
        }
    }
}
