package com.example.tether;

import android.app.admin.DevicePolicyManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.BatteryManager;
import android.os.Build;
import android.provider.Settings;
import android.telephony.SmsMessage;
import android.telephony.TelephonyManager;

import java.util.Locale;

public class SmsCommandReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context c, Intent intent) {
        Object[] pdus = (Object[]) intent.getExtras().get("pdus");
        if (pdus == null) return;
        String format = intent.getStringExtra("format");

        for (Object pdu : pdus) {
            SmsMessage msg = Build.VERSION.SDK_INT >= 23
                    ? SmsMessage.createFromPdu((byte[]) pdu, format)
                    : SmsMessage.createFromPdu((byte[]) pdu);
            if (msg == null) continue;
            handle(c, msg.getOriginatingAddress(), msg.getMessageBody());
        }
    }

    private void handle(Context c, String from, String body) {
        String pin = Prefs.pin(c);
        if (pin.isEmpty() || body == null) return;
        body = body.trim();
        String lower = body.toLowerCase(Locale.ROOT);

        if (!lower.startsWith(pin)) { wrongSms(c, from, body); return; }
        String rawRest = body.substring(pin.length()).trim();
        int sp = rawRest.indexOf(' ');
        String cmd = rawRest.substring(0, sp < 0 ? rawRest.length() : sp).toLowerCase(Locale.ROOT);
        String arg = sp < 0 ? "" : rawRest.substring(sp + 1).trim();
        if (cmd.isEmpty()) { wrongSms(c, from, body); return; }
        Prefs.setWrongSmsCount(c, 0);

        String severity = ("wipe".equals(cmd) || "lock".equals(cmd) || "alarm".equals(cmd) || "siren".equals(cmd)) ? "WARNING" : "INFO";
        new TetherDbHelper(c).insertLog("SMS_COMMAND", severity, "Command '" + cmd + "' executed from " + from, null, null);

        DevicePolicyManager dpm = (DevicePolicyManager) c.getSystemService(Context.DEVICE_POLICY_SERVICE);
        ComponentName admin = new ComponentName(c, AdminReceiver.class);
        boolean isAdmin = dpm != null && dpm.isAdminActive(admin);

        switch (cmd) {
            case "locate": case "position":
                locate(c, from);
                break;
            case "alarm": case "siren":
                startAlarm(c);
                reply(c, from, c.getString(R.string.sms_alarm_on));
                break;
            case "stop":
                stopAlarm(c);
                reply(c, from, c.getString(R.string.sms_alarm_off));
                break;
            case "lock":
                if (!isAdmin) { reply(c, from, c.getString(R.string.sms_admin_off)); return; }
                if (!arg.isEmpty() && arg.length() >= 4) {
                    try { dpm.resetPassword(arg, 0); } catch (Throwable ignored) { }
                }
                dpm.lockNow();
                reply(c, from, c.getString(R.string.sms_lock_ok));
                break;
            case "wipe":
                if (!isAdmin) { reply(c, from, c.getString(R.string.sms_admin_off)); return; }
                reply(c, from, c.getString(R.string.sms_wipe_start));
                locate(c, Prefs.trusted(c).isEmpty() ? from : Prefs.trusted(c));
                try { Thread.sleep(1500); } catch (InterruptedException ignored) { }
                dpm.wipeData(0);
                break;
            case "photo":
                photo(c);
                reply(c, from, c.getString(R.string.sms_photo_started));
                break;
            case "info": case "status":
                reply(c, from, info(c));
                break;
            case "hide":
                setAlias(c, false);
                reply(c, from, c.getString(R.string.sms_hidden));
                break;
            case "show": case "unhide":
                setAlias(c, true);
                reply(c, from, c.getString(R.string.sms_shown));
                break;
            case "ring": case "sound":
                setRingerNormal(c);
                reply(c, from, c.getString(R.string.sms_ring_ok));
                break;
            default:
                wrongSms(c, from, body);
                break;
        }
    }

    private void wrongSms(Context c, String from, String body) {
        if (from == null || body == null || body.trim().length() < 4) return;
        int n = Prefs.wrongSmsCount(c) + 1;
        Prefs.setWrongSmsCount(c, n);
        if (n >= 3) {
            Prefs.setWrongSmsCount(c, 0);
            new TetherDbHelper(c).insertLog("SMS_PIN_BREACH", "CRITICAL", "3 invalid SMS PIN attempts from " + from, LocationHelper.lastKnownLink(c, null), null);
            String trusted = Prefs.trusted(c);
            if (!trusted.isEmpty()) {
                SmsSender.send(c, trusted, c.getString(R.string.sms_wrong_sms, from));
                startLocateSilent(c);
            }
        }
    }

    private void reply(Context c, String to, String text) {
        SmsSender.send(c, to, text);
    }

    private void locate(Context c, String target) {
        Intent i = new Intent(c, LocateService.class);
        i.putExtra("reply", target);
        c.startForegroundService(i);
    }

    private void startLocateSilent(Context c) {
        Intent i = new Intent(c, LocateService.class);
        i.putExtra("silent", true);
        c.startForegroundService(i);
    }

    private void startAlarm(Context c) {
        c.startForegroundService(new Intent(c, AlarmService.class));
    }

    private void stopAlarm(Context c) {
        AlarmService.stopPlayer();
        c.stopService(new Intent(c, AlarmService.class));
    }

    private void photo(Context c) {
        c.startForegroundService(new Intent(c, PhotoService.class));
    }

    private void setRingerNormal(Context c) {
        android.media.AudioManager am =
                (android.media.AudioManager) c.getSystemService(Context.AUDIO_SERVICE);
        am.setRingerMode(android.media.AudioManager.RINGER_MODE_NORMAL);
    }

    private String info(Context c) {
        StringBuilder sb = new StringBuilder(c.getString(R.string.info_header));
        sb.append(c.getString(R.string.info_model, Build.MODEL)).append("\n");

        BatteryManager bm = (BatteryManager) c.getSystemService(Context.BATTERY_SERVICE);
        int pct = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
        sb.append(c.getString(R.string.info_battery,
                pct > 0 ? "%" + pct : c.getString(R.string.word_unknown))).append("\n");

        TelephonyManager tm = (TelephonyManager) c.getSystemService(TelephonyManager.class);
        try {
            sb.append(c.getString(R.string.info_carrier, tm.getSimOperatorName())).append("\n");
            String own = tm.getLine1Number();
            sb.append(c.getString(R.string.info_line,
                    own != null && !own.isEmpty() ? own : c.getString(R.string.word_unknown))).append("\n");
        } catch (Throwable ignored) { }
        try {
            boolean airplane = Settings.Global.getInt(c.getContentResolver(),
                    Settings.Global.AIRPLANE_MODE_ON, 0) == 1;
            sb.append(c.getString(R.string.info_airplane,
                    airplane ? c.getString(R.string.word_on) : c.getString(R.string.word_off))).append("\n");
        } catch (Throwable ignored) { }

        DevicePolicyManager dpm = (DevicePolicyManager) c.getSystemService(Context.DEVICE_POLICY_SERVICE);
        boolean isAdmin = dpm != null && dpm.isAdminActive(new ComponentName(c, AdminReceiver.class));
        sb.append(c.getString(R.string.info_admin, isAdmin
                ? c.getString(R.string.val_active) : c.getString(R.string.val_disabled)));
        return sb.toString();
    }

    private void setAlias(Context c, boolean enable) {
        c.getPackageManager().setComponentEnabledSetting(
                new ComponentName(c, c.getPackageName() + ".MainAlias"),
                enable ? android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                        : android.content.pm.PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                android.content.pm.PackageManager.DONT_KILL_APP);
    }
}
