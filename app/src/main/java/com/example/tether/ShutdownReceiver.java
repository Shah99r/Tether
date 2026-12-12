package com.example.tether;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class ShutdownReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context c, Intent intent) {
        if (!Intent.ACTION_SHUTDOWN.equals(intent.getAction())) return;
        String pin = Prefs.pin(c);
        String trusted = Prefs.trusted(c);
        if (pin.isEmpty() || trusted.isEmpty()) return;
        if (!Prefs.rebootAlert(c)) return;

        PendingResult pr = goAsync();
        try {
            new TetherDbHelper(c).insertLog("DEVICE_SHUTDOWN", "WARNING", "Device powering off", LocationHelper.lastKnownLink(c, null), null);
            SmsSender.send(c, trusted, c.getString(R.string.sms_shutdown,
                    LocationHelper.lastKnownLink(c, c.getString(R.string.word_unknown))));
        } catch (Throwable ignored) {
        } finally {
            pr.finish();
        }
    }
}
