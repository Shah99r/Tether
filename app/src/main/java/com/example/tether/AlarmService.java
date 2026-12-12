package com.example.tether;

import android.app.Notification;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.os.IBinder;
import android.os.PowerManager;

public class AlarmService extends Service {
    private static MediaPlayer player;
    private static PowerManager.WakeLock wake;

    @Override
    public IBinder onBind(Intent i) { return null; }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Notify.channels(this);

        AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
        try { am.setRingerMode(AudioManager.RINGER_MODE_NORMAL); } catch (Throwable ignored) { }
        am.setStreamVolume(AudioManager.STREAM_MUSIC, am.getStreamMaxVolume(AudioManager.STREAM_MUSIC), 0);
        am.setStreamVolume(AudioManager.STREAM_RING, am.getStreamMaxVolume(AudioManager.STREAM_RING), 0);

        if (player == null) {
            player = MediaPlayer.create(this, R.raw.alarm);
            player.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build());
            player.setLooping(true);
            player.setOnCompletionListener(mp -> mp.start());
        }
        try { player.start(); } catch (Throwable ignored) { }

        PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
        if (wake == null) {
            wake = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK | PowerManager.ACQUIRE_CAUSES_WAKEUP, "koruma:alarm");
            wake.setReferenceCounted(false);
        }
        wake.acquire(30 * 60 * 1000L);

        startForeground(1001, buildNotification(getString(R.string.notif_alarm)));
        return START_STICKY;
    }

    private Notification buildNotification(String text) {
        android.app.PendingIntent pi = android.app.PendingIntent.getActivity(this, 0,
                new Intent(this, AlarmActivity.class).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                android.app.PendingIntent.FLAG_UPDATE_CURRENT | android.app.PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b = new Notification.Builder(this, Notify.CH_SERVICE)
                .setSmallIcon(R.drawable.ic_shield)
                .setContentTitle("Koruma Kam ALARM")
                .setContentText(text)
                .setOngoing(true);
        if (android.os.Build.VERSION.SDK_INT >= 29) b.setFullScreenIntent(pi, true);
        return b.build();
    }

    public static boolean isPlaying() { return player != null && player.isPlaying(); }

    public static void stopPlayer() {
        try { if (player != null) { player.stop(); player.release(); player = null; } } catch (Throwable ignored) { }
        try { if (wake != null && wake.isHeld()) wake.release(); } catch (Throwable ignored) { }
    }

    @Override
    public void onDestroy() { stopPlayer(); stopForeground(STOP_FOREGROUND_REMOVE); }
}
