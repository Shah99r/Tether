package com.example.tether;

import android.content.Context;
import android.content.SharedPreferences;

public class Prefs {
    private static final String FILE = "koruma_prefs";

    private static SharedPreferences sp(Context c) { return c.getSharedPreferences(FILE, Context.MODE_PRIVATE); }

    public static String pin(Context c) { return sp(c).getString("pin", ""); }
    public static void setPin(Context c, String v) { sp(c).edit().putString("pin", v).apply(); }

    public static String trusted(Context c) { return sp(c).getString("trusted", ""); }
    public static void setTrusted(Context c, String v) { sp(c).edit().putString("trusted", v).apply(); }

    public static String simSig(Context c) { return sp(c).getString("sim_sig", ""); }
    public static void setSimSig(Context c, String v) { sp(c).edit().putString("sim_sig", v).apply(); }

    public static boolean sessionUnlocked(Context c) { return sp(c).getBoolean("unlocked", false); }
    public static void setSessionUnlocked(Context c, boolean v) { sp(c).edit().putBoolean("unlocked", v).apply(); }

    public static int wrongPinCount(Context c) { return sp(c).getInt("wrong_pin", 0); }
    public static void setWrongPinCount(Context c, int v) { sp(c).edit().putInt("wrong_pin", v).apply(); }

    public static int wrongSmsCount(Context c) { return sp(c).getInt("wrong_sms", 0); }
    public static void setWrongSmsCount(Context c, int v) { sp(c).edit().putInt("wrong_sms", v).apply(); }

    public static boolean rebootAlert(Context c) { return sp(c).getBoolean("reboot_alert", true); }
    public static void setRebootAlert(Context c, boolean v) { sp(c).edit().putBoolean("reboot_alert", v).apply(); }

    public static final String TETHER_BLE_SERVICE_UUID = "0000FE9F-0000-1000-8000-00805F9B34FB";

    public static boolean getBleBeaconEnabled(Context c) { return sp(c).getBoolean("ble_beacon_enabled", false); }
    public static void setBleBeaconEnabled(Context c, boolean v) { sp(c).edit().putBoolean("ble_beacon_enabled", v).apply(); }

    public static String getBleDevicePayload(Context c) {
        String sig = simSig(c);
        if (sig != null && sig.length() >= 6) {
            return "Tether-" + sig.substring(0, 6).toUpperCase();
        }
        String name = android.os.Build.MODEL;
        if (name != null && !name.isEmpty()) {
            return "Tether-" + name.replaceAll("[^a-zA-Z0-9]", "");
        }
        return "Tether-Beacon";
    }
}
