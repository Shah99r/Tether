package com.example.tether;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.telephony.SubscriptionManager;
import android.telephony.TelephonyManager;

import java.security.MessageDigest;

public class SimChangeReceiver extends BroadcastReceiver {

    private static final int SIM_STATE_LOADED = 10;

    @Override
    public void onReceive(Context c, Intent intent) {
        String action = intent.getAction();
        if (action == null) return;
        if (Intent.ACTION_BOOT_COMPLETED.equals(action)) {
            checkBleBeacon(c);
            if (Prefs.rebootAlert(c) && !Prefs.trusted(c).isEmpty()) {
                new TetherDbHelper(c).insertLog("DEVICE_REBOOTED", "WARNING", "Device booted; alert dispatched", LocationHelper.lastKnownLink(c, null), null);
                Intent i = new Intent(c, LocateService.class);
                i.putExtra("silent", true);
                i.putExtra("reason", "reboot");
                try { c.startForegroundService(i); } catch (Throwable ignored) { }
            }
            check(c);
        } else if (Intent.ACTION_USER_PRESENT.equals(action)) {
            check(c);
        } else if ("android.telephony.action.SIM_CARD_STATE_CHANGED".equals(action)) {
            checkBleBeacon(c);
            int state = intent.getIntExtra("android.telephony.extra.SIM_STATE", -1);
            if (state == SIM_STATE_LOADED) check(c);
        }
    }

    private void checkBleBeacon(Context c) {
        if (Prefs.getBleBeaconEnabled(c)) {
            Intent bleIntent = new Intent(c, BleBeaconService.class);
            try {
                c.startForegroundService(bleIntent);
            } catch (Throwable t) {
                try { c.startService(bleIntent); } catch (Throwable ignored) {}
            }
            new TetherDbHelper(c).insertLog("BLE_BEACON_STARTED", "INFO", "BLE beacon auto-started on boot/sim event", null, null);
        }
    }

    public static boolean hasPhonePerm(Context c) {
        return c.checkSelfPermission(Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED;
    }

    private static int simState(Context c) {
        TelephonyManager tm = (TelephonyManager) c.getSystemService(TelephonyManager.class);
        return tm.getSimState();
    }

    public static void refreshSignature(Context c) {
        if (!hasPhonePerm(c)) return;
        if (TelephonyManager.SIM_STATE_READY != simState(c)) return;
        String sig = currentSig(c);
        if (sig != null) Prefs.setSimSig(c, sig);
    }

    private void check(Context c) {
        String pin = Prefs.pin(c);
        String trusted = Prefs.trusted(c);
        if (pin.isEmpty() || trusted.isEmpty()) return;
        if (!hasPhonePerm(c)) return;
        if (TelephonyManager.SIM_STATE_READY != simState(c)) return;

        String sig = currentSig(c);
        if (sig == null) return;
        String saved = Prefs.simSig(c);

        if (saved.isEmpty()) { Prefs.setSimSig(c, sig); return; }

        if (!saved.equals(sig)) {
            Prefs.setSimSig(c, sig);
            new TetherDbHelper(c).insertLog("SIM_CARD_CHANGED", "CRITICAL", "New SIM detected: " + operatorName(c) + " (" + lineNumber(c) + ")", LocationHelper.lastKnownLink(c, null), null);
            Intent i = new Intent(c, LocateService.class);
            i.putExtra("silent", true);
            try { c.startForegroundService(i); } catch (Throwable ignored) { }
            SmsSender.send(c, trusted, c.getString(R.string.sms_sim_alert, operatorName(c), lineNumber(c)));
        }
    }

    private static String currentSig(Context c) {
        StringBuilder sb = new StringBuilder();
        try {
            TelephonyManager tm = (TelephonyManager) c.getSystemService(TelephonyManager.class);
            sb.append(tm.getSimOperator());
            SubscriptionManager sm = c.getSystemService(SubscriptionManager.class);
            if (sm != null && sm.getActiveSubscriptionInfoCount() > 0) {
                sb.append("|").append(sm.getActiveSubscriptionInfoForSimSlotIndex(0).getIccId());
            } else {
                sb.append("|").append(tm.getSimSerialNumber() != null ? tm.getSimSerialNumber() : "");
            }
            sb.append("|").append(lineNumber(c));
        } catch (Throwable t) {
            if (sb.length() < 3) return null;
        }
        return sha(sb.toString());
    }

    private static String lineNumber(Context c) {
        try {
            TelephonyManager tm = (TelephonyManager) c.getSystemService(TelephonyManager.class);
            String n = tm.getLine1Number();
            return n != null ? n : "";
        } catch (Throwable t) { return ""; }
    }

    private static String operatorName(Context c) {
        try {
            TelephonyManager tm = (TelephonyManager) c.getSystemService(TelephonyManager.class);
            String n = tm.getSimOperatorName();
            return n != null && !n.isEmpty() ? n : tm.getSimOperator();
        } catch (Throwable t) { return "?"; }
    }

    private static String sha(String s) {
        try {
            MessageDigest d = MessageDigest.getInstance("SHA-256");
            byte[] h = d.digest(s.getBytes("UTF-8"));
            StringBuilder out = new StringBuilder();
            for (byte b : h) out.append(String.format("%02x", b));
            return out.toString();
        } catch (Throwable t) { return s; }
    }
}
