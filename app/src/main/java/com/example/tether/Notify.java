package com.example.tether;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;

public class Notify {
    public static final String CH_SERVICE = "koruma_service";
    public static final String CH_ALERT = "koruma_alert";

    public static void channels(Context c) {
        NotificationManager nm = c.getSystemService(NotificationManager.class);
        NotificationChannel s = new NotificationChannel(CH_SERVICE, c.getString(R.string.ch_service_name),
                NotificationManager.IMPORTANCE_LOW);
        NotificationChannel a = new NotificationChannel(CH_ALERT, c.getString(R.string.ch_alert_name),
                NotificationManager.IMPORTANCE_HIGH);
        a.setLockscreenVisibility(android.app.Notification.VISIBILITY_PUBLIC);
        nm.createNotificationChannel(s);
        nm.createNotificationChannel(a);
    }
}
