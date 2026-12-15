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
        frame.addView(view,new FrameLayout.LayoutParams(Ui.dp(a,156),Ui.dp(a,208),Gravity.CENTER));
        area.addView(frame,-1,Ui.dp(a,240));
        frame.setVisibility(View.GONE);
        launch=new Button(a);
        launch.setText(R.string.start_face);
        launch.setAllCaps(false);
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
        active=requested=busy=false;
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
            rotation=(info.orientation+host.getWindowManager().getDefaultDisplay().getRotation()*90)%360;
            camera.setDisplayOrientation((360-rotation)%360);
            camera.setPreviewTexture(view.getSurfaceTexture());
            detector=FaceDetection.getClient(new FaceDetectorOptions.Builder()
                    .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
                    .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
                    .setContourMode(FaceDetectorOptions.CONTOUR_MODE_ALL)
                    .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE).build());
            camera.setPreviewCallback((data,source)->{
                if (source!=camera || busy || data==null) return;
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
            prompt.setText(labels[tasks[step]]);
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
    private void evaluate(List<Face> faces) {
        if (faces.size()!=1) { check.reset(); prompt.setText(R.string.face_ready); return; }
        Face f=faces.get(0);
        if (check.sample(tasks[step],rank,android.os.SystemClock.elapsedRealtime(),
                score(f.getLeftEyeOpenProbability()),score(f.getRightEyeOpenProbability()),
                score(f.getSmilingProbability()),f.getHeadEulerAngleX(),f.getHeadEulerAngleY(),lipGap(f))) {
            bar.setProgress(++step*1000/tasks.length);
            if (step==tasks.length) {stop(); done.run(); return;}
        }
        prompt.setText(labels[tasks[step]]);
    }
    public void onSurfaceTextureAvailable(SurfaceTexture t,int w,int h) { open(); }
    public boolean onSurfaceTextureDestroyed(SurfaceTexture t) { if (camera!=null) fail(); return true; }
    public void onSurfaceTextureUpdated(SurfaceTexture t) {}
    public void onSurfaceTextureSizeChanged(SurfaceTexture t,int w,int h) {}
}
