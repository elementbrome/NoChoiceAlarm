package com.qralarm.app;

import android.app.Activity;
import android.widget.*;

import android.graphics.*;
import android.hardware.Camera;
import android.view.*;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.face.*;
import java.util.List;

@SuppressWarnings("deprecation")
final class SmileCamera implements TextureView.SurfaceTextureListener {
    static final boolean AVAILABLE=true;
    private final Activity host;
    private final TextView prompt;
    private final ProgressBar bar;
    private final TextureView view;
    private final Button launch;
    private final int rank;
    private final Runnable done, alternative;
    private final Expression check=new Expression();
    private final int[] tasks;
    private final String[] labels;
    private final FaceGuide guide;
    private final TextView checkmark;
    private int width,height,display;
    private boolean celebrating;
    private Camera camera;
    private FaceDetector detector;
    private boolean active, requested, busy;
    private int step, rotation;
    private float brightness;
    private final FrameLayout frame;

    SmileCamera(Activity a,LinearLayout area,TextView title,ProgressBar progress,int level,Runnable finish,Runnable fallback) {
        host=a; prompt=title; bar=progress; rank=level; done=finish; alternative=fallback;
        labels=a.getResources().getStringArray(R.array.expressions);
        tasks=level==0 ? new int[]{0,1} : level==1 ? new int[]{0,1,2,3} : new int[]{0,1,2,3,4,5,6};
        frame=new FrameLayout(a);
        view=new TextureView(a);
        view.setSurfaceTextureListener(this);
        guide=new FaceGuide(a);
        checkmark=Ui.text(a,"✓",46,Color.WHITE,true);
        checkmark.setGravity(Gravity.CENTER);
        checkmark.setBackground(Ui.rounded(0xf0008669,42,a));
        checkmark.setVisibility(View.GONE);
        frame.addView(view);
        frame.addView(guide);
        frame.addView(checkmark,new FrameLayout.LayoutParams(Ui.dp(a,80),Ui.dp(a,80),Gravity.CENTER));
        area.addView(frame,-1,Ui.dp(a,274));
        frame.setVisibility(View.GONE);
        frame.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
            if(camera!=null && display!=host.getWindowManager().getDefaultDisplay().getRotation()) {
                stop();
                start();
            } else if(width>0 && height>0) fit();
        });
        launch=new Button(a);
        launch.setText(R.string.start_face);
        launch.setAllCaps(false);
        launch.setTextColor(Color.WHITE);
        launch.setBackground(Ui.gradient(18,a));
        launch.setMinHeight(Ui.dp(a,56));
        launch.setOnClickListener(v->{
            if (!active || requested) return;
            requested=true;
            launch.setVisibility(View.GONE);
            frame.setVisibility(View.VISIBLE);
            frame.setBackgroundColor(0xfffff4df);
            if (view.isAvailable()) open();
        });
        area.addView(launch,-1,-2);
    }

    void start() {
        active=true;
        brightness=host.getWindow().getAttributes().screenBrightness;
        prompt.setText(R.string.face_ready);
    }
    private void light(float value) {
        WindowManager.LayoutParams p=host.getWindow().getAttributes();
        p.screenBrightness=value;
        host.getWindow().setAttributes(p);
    }
    void stop() {
        if (requested) light(brightness);
        view.removeCallbacks(next);
        active=requested=busy=celebrating=false;
        checkmark.setVisibility(View.GONE);
        guide.show(false,0);
        check.reset();
        if (camera!=null) {
            Camera old=camera; camera=null;
            try {old.setPreviewCallback(null); old.stopPreview();} catch(RuntimeException ignored) {}
            old.release();
        }
        if (detector!=null) { detector.close(); detector=null; }
        frame.setVisibility(View.GONE);
        launch.setVisibility(View.VISIBLE);
    }
    private void fail() {
        stop();
        active=true;
        alternative.run();
    }
    private void fit() {
        int maxW=frame.getWidth()-Ui.dp(host,14), maxH=frame.getHeight()-Ui.dp(host,14);
        if(maxW<=0 || maxH<=0) return;
        float factor=Math.min(maxW/(float)width,maxH/(float)height);
        int w=Math.round(width*factor), h=Math.round(height*factor);
        if(view.getLayoutParams().width==w && view.getLayoutParams().height==h) return;
        view.setLayoutParams(new FrameLayout.LayoutParams(w,h,Gravity.CENTER));
        guide.setLayoutParams(new FrameLayout.LayoutParams(w,h,Gravity.CENTER));
    }
    private FaceDetector engine(boolean mouth) {
        FaceDetectorOptions.Builder options=new FaceDetectorOptions.Builder()
                .setMinFaceSize(.2f)
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST);
        if (mouth) options.setContourMode(FaceDetectorOptions.CONTOUR_MODE_ALL);
        else options.setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
                .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL);
        return FaceDetection.getClient(options.build());
    }
    private void open() {
        if (!active || !requested || camera!=null) return;
        try {
            Camera.CameraInfo info=new Camera.CameraInfo();
            for (int i=0;i<Camera.getNumberOfCameras();i++) {
                Camera.getCameraInfo(i,info);
                if (info.facing==Camera.CameraInfo.CAMERA_FACING_FRONT) {camera=Camera.open(i); break;}
            }
            if (camera==null) {fail(); return;}
            Camera.Parameters params=camera.getParameters();
            Camera.Size size=params.getSupportedPreviewSizes().stream()
                    .min(java.util.Comparator.comparingInt(s->Math.abs(s.width-640)+Math.abs(s.height-480))).get();
            params.setPreviewSize(size.width,size.height);
            params.setPreviewFormat(ImageFormat.NV21);
            camera.setParameters(params);
            display=host.getWindowManager().getDefaultDisplay().getRotation();
            rotation=(info.orientation+display*90)%360;
            width=rotation%180==0?size.width:size.height;
            height=rotation%180==0?size.height:size.width;
            fit();
            camera.setDisplayOrientation((360-rotation)%360);
            camera.setPreviewTexture(view.getSurfaceTexture());
            detector=engine(tasks[step]==Expression.MOUTH);
            camera.setPreviewCallback((data,source)->{
                if (source!=camera || busy || celebrating || data==null) return;
                busy=true;
                try {
                    InputImage image=InputImage.fromByteArray(data.clone(),size.width,size.height,rotation,InputImage.IMAGE_FORMAT_NV21);
                    detector.process(image).addOnCompleteListener(result->{
                        if (camera!=source || !active) return;
                        busy=false;
                        if (!result.isSuccessful()) {fail(); return;}
                        evaluate(result.getResult());
                    });
                } catch(RuntimeException ex) { fail(); }
            });
            camera.startPreview();
            light(.78f);
            prompt.setText(R.string.face_ready);
        } catch(Exception ex) {fail();}
    }

    private static float score(Float f) { return f==null?-1:f; }
    private static float lipGap(Face f) {
        FaceContour top=f.getContour(FaceContour.UPPER_LIP_BOTTOM);
        FaceContour bottom=f.getContour(FaceContour.LOWER_LIP_TOP);
        if (top==null || bottom==null || top.getPoints().isEmpty() || bottom.getPoints().isEmpty()) return 0;
        PointF a=top.getPoints().get(top.getPoints().size()/2);
        PointF b=bottom.getPoints().get(bottom.getPoints().size()/2);
        return (b.y-a.y)/Math.max(1,f.getBoundingBox().height());
    }
    private final Runnable next=this::continueGame;
    private void continueGame() {
        if(!active || !requested || !celebrating) return;
        if(++step==tasks.length) {stop(); done.run(); return;}
        if(tasks[step]==Expression.MOUTH) {
            detector.close();
            detector=engine(true);
        }
        celebrating=false;
        checkmark.setVisibility(View.GONE);
        guide.show(true,0);
        showTask();
    }
    private void showTask() {
        String text=(step+1)+" / "+tasks.length+"   "+labels[tasks[step]];
        if(!text.contentEquals(prompt.getText())) prompt.setText(text);
    }
    private void evaluate(List<Face> faces) {
        int task=tasks[step];
        boolean motion=task==Expression.NOD || task==Expression.SHAKE;
        int position=3;
        if(faces.size()==1) {
            Rect box=faces.get(0).getBoundingBox();
            position=Expression.position(box.width()/(float)width,box.exactCenterX()/width,
                    box.exactCenterY()/height,motion);
        }
        if(position!=0) {
            check.reset();
            guide.show(false,0);
            prompt.setText(position==1?R.string.closer:position==2?R.string.further:R.string.face_ready);
            return;
        }
        Face f=faces.get(0);
        showTask();
        boolean hit=check.sample(task,rank,android.os.SystemClock.elapsedRealtime(),
                score(f.getLeftEyeOpenProbability()),score(f.getRightEyeOpenProbability()),
                score(f.getSmilingProbability()),f.getHeadEulerAngleX(),f.getHeadEulerAngleY(),lipGap(f));
        guide.show(true,hit?1:check.progress());
        if(hit) {
            celebrating=true;
            bar.setProgress((step+1)*1000/tasks.length,true);
            checkmark.setVisibility(View.VISIBLE);
            checkmark.setScaleX(.4f);
            checkmark.setScaleY(.4f);
            checkmark.animate().scaleX(1).scaleY(1).setDuration(280)
                    .setInterpolator(new android.view.animation.OvershootInterpolator()).start();
            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
            view.postDelayed(next,470);
        } else if(motion && check.progress()>.5f) prompt.setText(R.string.return_center);
    }
    public void onSurfaceTextureAvailable(SurfaceTexture t,int w,int h) { open(); }
    public boolean onSurfaceTextureDestroyed(SurfaceTexture t) { if (camera!=null) fail(); return true; }
    public void onSurfaceTextureUpdated(SurfaceTexture t) {}
    public void onSurfaceTextureSizeChanged(SurfaceTexture t,int w,int h) {}
}
