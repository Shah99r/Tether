package com.example.tether;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Locale;

/**
 * Pure-Java business logic extracted from the Android components so it can be
 * unit tested with JUnit without an emulator or Android framework runtime.
 */
public final class TetherLogic {

    public static final double TX_POWER = -59.0;
    public static final double PATH_LOSS_EXPONENT = 2.5;
    public static final double EMA_RAW_WEIGHT = 0.3;
    public static final double EMA_OLD_WEIGHT = 0.7;
    public static final double IMMEDIATE_DISTANCE_M = 1.5;
    public static final double NEAR_DISTANCE_M = 5.0;
    public static final double VIBRATION_RSSI_THRESHOLD = -60.0;
    public static final long MIN_VIBRATION_INTERVAL_MS = 150L;
    public static final long FRESH_LOCATION_MS = 60000L;

    public static final String ZONE_IMMEDIATE = "Immediate (< 1.5m)";
    public static final String ZONE_NEAR = "Near (1.5m \u2013 5m)";
    public static final String ZONE_FAR = "Far (> 5m)";
    public static final String COLOR_IMMEDIATE = "#00C853";
    public static final String COLOR_NEAR = "#FFC107";
    public static final String COLOR_FAR = "#455A64";

    private TetherLogic() {
    }

    // ---- BLE radar RSSI / distance / proximity ----

    public static double smoothRssi(double previousSmoothed, int rawRssi) {
        if (previousSmoothed == 0) {
            return rawRssi;
        }
        return EMA_RAW_WEIGHT * rawRssi + EMA_OLD_WEIGHT * previousSmoothed;
    }

    public static double estimateDistanceMeters(double smoothedRssi) {
        return Math.pow(10.0, (TX_POWER - smoothedRssi) / (10.0 * PATH_LOSS_EXPONENT));
    }

    public static String proximityLabel(double distanceMeters) {
        if (distanceMeters < IMMEDIATE_DISTANCE_M) return ZONE_IMMEDIATE;
        if (distanceMeters <= NEAR_DISTANCE_M) return ZONE_NEAR;
        return ZONE_FAR;
    }

    public static String proximityColor(double distanceMeters) {
        if (distanceMeters < IMMEDIATE_DISTANCE_M) return COLOR_IMMEDIATE;
        if (distanceMeters <= NEAR_DISTANCE_M) return COLOR_NEAR;
        return COLOR_FAR;
    }

    public static boolean shouldVibrate(double rssi) {
        return rssi > VIBRATION_RSSI_THRESHOLD;
    }

    public static long vibrationIntervalMs(double rssi) {
        return Math.max(MIN_VIBRATION_INTERVAL_MS, (long) ((-rssi - 30.0) * 15.0));
    }

    public static int sectorIndex(float azimuthDegrees) {
        int sector = (int) (azimuthDegrees / 10.0) % 36;
        if (sector < 0) sector += 36;
        return sector;
    }

    public static float peakAzimuth(int sector) {
        return sector * 10.0f + 5.0f;
    }

    public static float arrowRotationTarget(float peakSignalAzimuth, float currentAzimuth) {
        return (peakSignalAzimuth - currentAzimuth + 360) % 360;
    }

    // ---- BLE beacon payload ----

    public static String blePayload(String simSig, String model) {
        if (simSig != null && simSig.length() >= 6) {
            return "Tether-" + simSig.substring(0, 6).toUpperCase(Locale.ROOT);
        }
        if (model != null && !model.isEmpty()) {
            return "Tether-" + model.replaceAll("[^a-zA-Z0-9]", "");
        }
        return "Tether-Beacon";
    }

    // ---- Remote SMS command parsing ----

    public static boolean isCommandAuthorized(String pin, String body) {
        if (pin == null || pin.isEmpty() || body == null) return false;
        return body.trim().toLowerCase(Locale.ROOT).startsWith(pin);
    }

    public static String extractCommand(String pin, String body) {
        if (!isCommandAuthorized(pin, body)) return "";
        String rest = body.trim().substring(pin.length()).trim();
        int sp = rest.indexOf(' ');
        return (sp < 0 ? rest : rest.substring(0, sp)).toLowerCase(Locale.ROOT);
    }

    public static String extractArgument(String pin, String body) {
        if (!isCommandAuthorized(pin, body)) return "";
        String rest = body.trim().substring(pin.length()).trim();
        int sp = rest.indexOf(' ');
        return sp < 0 ? "" : rest.substring(sp + 1).trim();
    }

    public static String commandSeverity(String cmd) {
        if (cmd == null) return "INFO";
        String c = cmd.toLowerCase(Locale.ROOT);
        return ("wipe".equals(c) || "lock".equals(c) || "alarm".equals(c) || "siren".equals(c))
                ? "WARNING" : "INFO";
    }

    // ---- Location helpers ----

    public static String formatLocationLink(double latitude, double longitude, float accuracyMeters) {
        return "https://maps.google.com/?q=" + latitude + "," + longitude
                + " (\u00b1" + (int) accuracyMeters + "m)";
    }

    public static boolean isBetterLocation(long timeA, float accuracyA,
                                           long timeB, float accuracyB, long now) {
        long ageA = Math.abs(now - timeA);
        long ageB = Math.abs(now - timeB);
        if (ageA < FRESH_LOCATION_MS && ageB > FRESH_LOCATION_MS) return true;
        if (ageB < FRESH_LOCATION_MS && ageA > FRESH_LOCATION_MS) return false;
        return accuracyA <= accuracyB;
    }

    // ---- SIM signature hashing ----

    public static String sha256Hex(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder out = new StringBuilder();
            for (byte b : hash) out.append(String.format("%02x", b));
            return out.toString();
        } catch (Throwable t) {
            return input;
        }
    }
}
