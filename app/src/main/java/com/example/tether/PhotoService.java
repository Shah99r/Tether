package com.example.tether;

import android.app.Notification;
import android.app.Service;
import android.content.Intent;
import android.hardware.Camera;
import android.os.Environment;
import android.os.IBinder;

import java.io.File;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class PhotoService extends Service {
    @Override
    public IBinder onBind(Intent i) { return null; }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Notify.channels(this);
        Notification n = new Notification.Builder(this, Notify.CH_SERVICE)
                .setSmallIcon(R.drawable.ic_shield)
                .setContentTitle(getString(R.string.app_name))
                .setContentText(getString(R.string.notif_photo))
                .setOngoing(true)
                .build();
        startForeground(1002, n);

        new Thread(this::capture).start();
        return START_NOT_STICKY;
    }

    private void capture() {
        String result;
        Camera cam = null;
        try {
            int frontId = -1;
            for (int i = 0; i < Camera.getNumberOfCameras(); i++) {
                Camera.CameraInfo info = new Camera.CameraInfo();
                Camera.getCameraInfo(i, info);
                if (info.facing == Camera.CameraInfo.CAMERA_FACING_FRONT) { frontId = i; break; }
            }
            if (frontId < 0) throw new IllegalStateException(getString(R.string.no_front_camera));
            cam = Camera.open(frontId);
            if (cam.getParameters().isZoomSupported()) {
                Camera.Parameters p = cam.getParameters();
                p.setZoom(Math.min(p.getMaxZoom(), 10));
                cam.setParameters(p);
            }
            cam.startPreview();
            Thread.sleep(700);

            final Camera c = cam;
            final Object lock = new Object();
            final String[] path = new String[1];
            synchronized (lock) {
                c.takePicture(null, null, (data, camera) -> {
                    try {
                        File dir = new File(Environment.getExternalStoragePublicDirectory(
                                Environment.DIRECTORY_PICTURES), "KorumaKam");
                        dir.mkdirs();
                        File f = new File(dir, "hirsiz_" + new SimpleDateFormat(
                                "yyyyMMdd_HHmmss", Locale.US).format(new Date()) + ".jpg");
                        FileOutputStream fo = new FileOutputStream(f);
                        fo.write(data);
                        fo.close();
                        path[0] = f.getAbsolutePath();
                    } catch (Throwable ignored) { }
                    synchronized (lock) { lock.notify(); }
                });
                lock.wait(8000);
            }
            result = path[0] != null ? getString(R.string.photo_saved, path[0])
                    : getString(R.string.photo_failed);
            if (path[0] != null) {
                new TetherDbHelper(this).insertLog("INTRUDER_PHOTO_CAPTURED", "CRITICAL", "Front camera image captured", LocationHelper.lastKnownLink(this, null), path[0]);
            } else {
                new TetherDbHelper(this).insertLog("INTRUDER_PHOTO_CAPTURED", "CRITICAL", "Photo capture failed", LocationHelper.lastKnownLink(this, null), null);
            }
        } catch (Throwable t) {
            result = getString(R.string.camera_error, t.getMessage());
            new TetherDbHelper(this).insertLog("INTRUDER_PHOTO_CAPTURED", "CRITICAL", "Photo capture error: " + t.getMessage(), LocationHelper.lastKnownLink(this, null), null);
        } finally {
            if (cam != null) try { cam.stopPreview(); cam.release(); } catch (Throwable ignored) { }
        }
        SmsSender.send(this, Prefs.trusted(this), getString(R.string.photo_result_fmt, result));
        stopSelf();
    }
}
