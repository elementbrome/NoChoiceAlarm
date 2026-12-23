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
        save(form,start,Math.min(start+700,form.getHeight()),"order-"+lang);
        for (int mode : new int[]{AlarmModel.MIRROR,AlarmModel.STROOP}) {
            MorningGame game = new MorningGame(activity,mode,0,()->{},ignored->{});
            measure(game);
            save(game,-12,game.getHeight()+12,(mode==AlarmModel.MIRROR?"mirror-":"ink-")+lang);
        }
    }
}
