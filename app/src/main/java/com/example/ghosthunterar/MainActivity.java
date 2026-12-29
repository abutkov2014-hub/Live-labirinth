package com.example.ghosthunterar;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.SurfaceTexture;
import android.hardware.camera2.*;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.view.*;
import android.widget.*;
import android.graphics.SurfaceTexture;
import android.graphics.Typeface;
import java.util.Arrays;

public class MainActivity extends Activity {
    private TextureView preview;
    private TextView ghost, status;
    private Button catchButton;
    private CameraDevice camera;
    private CameraCaptureSession session;
    private Handler cameraHandler;
    private HandlerThread cameraThread;
    private String cameraId;
    private boolean ghostVisible = false;
    private int caught = 0;
    private final Handler handler = new Handler();

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().getDecorView().setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION |
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
        FrameLayout root = new FrameLayout(this);
        preview = new TextureView(this);
        root.addView(preview, new FrameLayout.LayoutParams(-1,-1));

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.VERTICAL);
        top.setPadding(24,28,24,12);
        TextView title = new TextView(this);
        title.setText("👻 Ghost Hunter AR");
        title.setTextColor(Color.WHITE); title.setTextSize(23); title.setTypeface(null, Typeface.BOLD);
        status = new TextView(this); status.setTextColor(Color.WHITE); status.setTextSize(16);
        status.setText("Спіймано привидів: 0");
        top.addView(title); top.addView(status);
        FrameLayout.LayoutParams tp = new FrameLayout.LayoutParams(-1,-2,Gravity.TOP);
        root.addView(top,tp);

        ghost = new TextView(this);
        ghost.setText("👻"); ghost.setTextSize(100); ghost.setTextColor(Color.WHITE);
        ghost.setShadowLayer(25,0,0,Color.CYAN); ghost.setVisibility(View.GONE);
        FrameLayout.LayoutParams gp = new FrameLayout.LayoutParams(-2,-2,Gravity.CENTER);
        root.addView(ghost,gp);

        LinearLayout bottom = new LinearLayout(this);
        bottom.setGravity(Gravity.CENTER); bottom.setPadding(16,16,16,28);
        catchButton = new Button(this); catchButton.setText("✨ Спіймати!");
        catchButton.setEnabled(false);
        bottom.addView(catchButton);
        FrameLayout.LayoutParams bp = new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM);
        root.addView(bottom,bp);
        setContentView(root);

        catchButton.setOnClickListener(v -> catchGhost());
        preview.setSurfaceTextureListener(new TextureView.SurfaceTextureListener() {
            public void onSurfaceTextureAvailable(SurfaceTexture s,int w,int h) { checkPermissionAndOpen(); }
            public void onSurfaceTextureSizeChanged(SurfaceTexture s,int w,int h) {}
            public boolean onSurfaceTextureDestroyed(SurfaceTexture s) { return true; }
            public void onSurfaceTextureUpdated(SurfaceTexture s) {}
        });
    }

    private void checkPermissionAndOpen() {
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.CAMERA}, 10);
        else startCamera();
    }
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g) {
        super.onRequestPermissionsResult(r,p,g);
        if (r==10 && g.length>0 && g[0]==PackageManager.PERMISSION_GRANTED) startCamera();
        else Toast.makeText(this,"Для гри потрібен дозвіл на камеру.",Toast.LENGTH_LONG).show();
    }
    private void startCamera() {
        try {
            cameraThread = new HandlerThread("CameraThread"); cameraThread.start();
            cameraHandler = new Handler(cameraThread.getLooper());
            CameraManager manager = (CameraManager)getSystemService(Context.CAMERA_SERVICE);
            for (String id : manager.getCameraIdList()) {
                CameraCharacteristics c = manager.getCameraCharacteristics(id);
                Integer facing = c.get(CameraCharacteristics.LENS_FACING);
                if (facing != null && facing == CameraCharacteristics.LENS_FACING_BACK) { cameraId=id; break; }
            }
            if (cameraId == null) cameraId = manager.getCameraIdList()[0];
            if (checkSelfPermission(Manifest.permission.CAMERA)==PackageManager.PERMISSION_GRANTED)
                manager.openCamera(cameraId, new CameraDevice.StateCallback() {
                    public void onOpened(CameraDevice c) { camera=c; createPreview(); startGhostTimer(); }
                    public void onDisconnected(CameraDevice c) { c.close(); camera=null; }
                    public void onError(CameraDevice c,int e) { c.close(); camera=null; }
                }, cameraHandler);
        } catch(Exception e) { Toast.makeText(this,"Не вдалося запустити камеру.",Toast.LENGTH_LONG).show(); }
    }
    private void createPreview() {
        try {
            SurfaceTexture texture=preview.getSurfaceTexture();
            if(texture==null)return;
            texture.setDefaultBufferSize(1280,720);
            Surface surface=new Surface(texture);
            CaptureRequest.Builder request=camera.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW);
            request.addTarget(surface);
            camera.createCaptureSession(Arrays.asList(surface),new CameraCaptureSession.StateCallback(){
                public void onConfigured(CameraCaptureSession s){
                    session=s;
                    try { s.setRepeatingRequest(request.build(),null,cameraHandler); }
                    catch(CameraAccessException ignored){}
                }
                public void onConfigureFailed(CameraCaptureSession s){}
            },cameraHandler);
        } catch(Exception e) { }
    }
    private void startGhostTimer() {
        handler.postDelayed(new Runnable() {
            public void run() {
                if (camera==null) return;
                if (!ghostVisible) {
                    ghostVisible=true; ghost.setVisibility(View.VISIBLE); catchButton.setEnabled(true);
                    FrameLayout.LayoutParams lp=(FrameLayout.LayoutParams)ghost.getLayoutParams();
                    lp.gravity=Gravity.TOP|Gravity.LEFT;
                    int maxX=Math.max(1,preview.getWidth()-180), maxY=Math.max(1,preview.getHeight()-300);
                    lp.leftMargin=40+(int)(Math.random()*maxX);
                    lp.topMargin=150+(int)(Math.random()*maxY);
                    ghost.setLayoutParams(lp);
                    handler.postDelayed(() -> {
                        if(ghostVisible) {
                            ghostVisible=false; ghost.setVisibility(View.GONE); catchButton.setEnabled(false);
                            new AlertDialog.Builder(MainActivity.this).setTitle("Привид утік!")
                              .setMessage("Ти не встиг його спіймати. Спробуй ще раз.")
                              .setPositiveButton("Ще раз",null).show();
                        }
                    },6500);
                }
                handler.postDelayed(this,9000);
            }
        },2500);
    }
    private void catchGhost() {
        if(!ghostVisible)return;
        ghostVisible=false; ghost.setVisibility(View.GONE); catchButton.setEnabled(false);
        caught++; status.setText("Спіймано привидів: "+caught);
        Toast.makeText(this,"Упіймав! Шукай наступного.",Toast.LENGTH_SHORT).show();
    }
    @Override protected void onPause() { super.onPause(); if(session!=null){session.close();session=null;} if(camera!=null){camera.close();camera=null;} }
    @Override protected void onDestroy() { super.onDestroy(); handler.removeCallbacksAndMessages(null); if(cameraThread!=null)cameraThread.quitSafely(); }
}
