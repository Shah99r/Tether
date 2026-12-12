package com.example.tether;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.os.Looper;

public class LocationHelper {

    public interface Callback {
        void onResult(String mapLink);
    }

    public static boolean hasPermission(Context c) {
        return c.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    public static String link(Location l) {
        return "https://maps.google.com/?q=" + l.getLatitude() + "," + l.getLongitude()
                + " (±" + (int) l.getAccuracy() + "m)";
    }

    public static String lastKnownLink(Context c, String fallback) {
        if (!hasPermission(c)) return fallback;
        Location l = bestLastKnown((LocationManager) c.getSystemService(Context.LOCATION_SERVICE));
        return l != null ? link(l) : fallback;
    }

    public static void request(Context c, final long timeoutMs, final Callback cb) {
        if (!hasPermission(c)) { cb.onResult(c.getString(R.string.sms_no_permission)); return; }
        LocationManager lm = (LocationManager) c.getSystemService(Context.LOCATION_SERVICE);

        Location last = bestLastKnown(lm);
        if (last != null && System.currentTimeMillis() - last.getTime() < 120000L) {
            cb.onResult(link(last));
            return;
        }

        final Location[] best = {last};
        final LocationListener listener = new LocationListener() {
            @Override public void onLocationChanged(Location l) {
                if (l != null && (best[0] == null || better(l, best[0]))) best[0] = l;
            }
            @Override public void onProviderDisabled(String p) { }
            @Override public void onProviderEnabled(String p) { }
            @Override public void onStatusChanged(String p, int s, Bundle e) { }
        };

        try { lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 0, 0, listener, Looper.getMainLooper()); } catch (Throwable ignored) { }
        try { lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 0, 0, listener, Looper.getMainLooper()); } catch (Throwable ignored) { }

        new android.os.Handler(Looper.getMainLooper()).postDelayed(() -> {
            try { lm.removeUpdates(listener); } catch (Throwable ignored) { }
            cb.onResult(best[0] != null ? link(best[0]) : c.getString(R.string.sms_no_fix));
        }, timeoutMs);
    }

    private static boolean better(Location a, Location b) {
        long ageA = Math.abs(System.currentTimeMillis() - a.getTime());
        long ageB = Math.abs(System.currentTimeMillis() - b.getTime());
        if (ageA < 60000 && ageB > 60000) return true;
        if (ageB < 60000 && ageA > 60000) return false;
        return a.getAccuracy() <= b.getAccuracy();
    }

    private static Location bestLastKnown(LocationManager lm) {
        Location best = null;
        for (String p : new String[]{LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER}) {
            try {
                Location l = lm.getLastKnownLocation(p);
                if (l != null && (best == null || better(l, best))) best = l;
            } catch (Throwable ignored) { }
        }
        return best;
    }
}
