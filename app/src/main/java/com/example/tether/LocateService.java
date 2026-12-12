package com.example.tether;

import android.app.Notification;
import android.app.Service;
import android.content.Intent;
import android.os.Handler;
import android.os.IBinder;

public class LocateService extends Service {

    @Override
    public IBinder onBind(Intent i) { return null; }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Notify.channels(this);
        String replyTo = intent != null ? intent.getStringExtra("reply") : null;
        boolean silent = intent != null && intent.getBooleanExtra("silent", false);
        String reason = intent != null ? intent.getStringExtra("reason") : null;

        Notification n = new Notification.Builder(this, Notify.CH_SERVICE)
                .setSmallIcon(R.drawable.ic_shield)
                .setContentTitle(silent ? getString(R.string.app_name) : getString(R.string.notif_locate_title))
                .setContentText(silent ? getString(R.string.notif_locate_silent_text)
                        : getString(R.string.notif_locating))
                .setOngoing(true)
                .build();
        startForeground(1003, n);

        String target = silent ? Prefs.trusted(this) : replyTo;
        int msgRes;
        if ("reboot".equals(reason)) msgRes = R.string.sms_reboot_fmt;
        else if (silent) msgRes = R.string.sms_locate_sim;
        else msgRes = R.string.sms_locate_cmd;

        Handler h = new Handler();
        LocationHelper.request(this, 20000L, link -> {
            new TetherDbHelper(this).insertLog("LOCATION_TRACKED", "INFO", "Coordinates resolved", link, null);
            SmsSender.send(this, target, getString(msgRes, link,
                    new java.text.SimpleDateFormat("dd.MM HH:mm:ss",
                            java.util.Locale.getDefault()).format(new java.util.Date())));
            h.post(this::stopSelf);
        });
        return START_NOT_STICKY;
    }
}
