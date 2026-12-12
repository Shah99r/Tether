package com.example.tether;

import android.app.Notification;
import android.app.Service;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothManager;
import android.bluetooth.le.AdvertiseCallback;
import android.bluetooth.le.AdvertiseData;
import android.bluetooth.le.AdvertiseSettings;
import android.bluetooth.le.BluetoothLeAdvertiser;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.IBinder;
import android.os.ParcelUuid;
import android.util.Log;

import java.util.UUID;

public class BleBeaconService extends Service {
    private static final String TAG = "BleBeaconService";
    private static final int NOTIF_ID = 1004;

    private BluetoothLeAdvertiser advertiser;
    private AdvertiseCallback advertiseCallback;

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        Notify.channels(this);

        Notification n = new Notification.Builder(this, Notify.CH_SERVICE)
                .setSmallIcon(R.drawable.ic_shield)
                .setContentTitle(getString(R.string.app_name))
                .setContentText("BLE Proximity Beacon Active")
                .setOngoing(true)
                .build();
        startForeground(NOTIF_ID, n);

        startBeacon();
        return START_STICKY;
    }

    private void startBeacon() {
        if (!hasAdvertisePermission()) {
            Log.e(TAG, "Missing bluetooth advertise permission");
            return;
        }

        BluetoothManager bm = (BluetoothManager) getSystemService(Context.BLUETOOTH_SERVICE);
        if (bm == null) return;
        BluetoothAdapter adapter = bm.getAdapter();
        if (adapter == null || !adapter.isEnabled()) return;

        advertiser = adapter.getBluetoothLeAdvertiser();
        if (advertiser == null) {
            Log.e(TAG, "BLE Advertising not supported on this device");
            return;
        }

        if (advertiseCallback != null) {
            try {
                if (hasAdvertisePermission()) {
                    advertiser.stopAdvertising(advertiseCallback);
                }
            } catch (Throwable ignored) {}
        }

        AdvertiseSettings settings = new AdvertiseSettings.Builder()
                .setAdvertiseMode(AdvertiseSettings.ADVERTISE_MODE_LOW_LATENCY)
                .setTxPowerLevel(AdvertiseSettings.ADVERTISE_TX_POWER_HIGH)
                .setConnectable(false)
                .build();

        String payload = Prefs.getBleDevicePayload(this);
        try {
            if (hasConnectPermission()) {
                adapter.setName(payload);
            }
        } catch (Throwable ignored) {}

        AdvertiseData data = new AdvertiseData.Builder()
                .setIncludeDeviceName(true)
                .addServiceUuid(new ParcelUuid(UUID.fromString(Prefs.TETHER_BLE_SERVICE_UUID)))
                .build();

        advertiseCallback = new AdvertiseCallback() {
            @Override
            public void onStartSuccess(AdvertiseSettings settingsInEffect) {
                super.onStartSuccess(settingsInEffect);
                Log.d(TAG, "BLE Advertising started successfully");
                new TetherDbHelper(BleBeaconService.this).insertLog("BLE_BEACON_STARTED", "INFO", "BLE beacon advertising started (" + payload + ")", null, null);
            }

            @Override
            public void onStartFailure(int errorCode) {
                super.onStartFailure(errorCode);
                Log.e(TAG, "BLE Advertising failed with code: " + errorCode);
            }
        };

        try {
            advertiser.startAdvertising(settings, data, advertiseCallback);
        } catch (Throwable t) {
            Log.e(TAG, "Failed to start advertising", t);
        }
    }

    private boolean hasAdvertisePermission() {
        if (Build.VERSION.SDK_INT >= 31) {
            return checkSelfPermission(android.Manifest.permission.BLUETOOTH_ADVERTISE) == PackageManager.PERMISSION_GRANTED;
        }
        return true;
    }

    private boolean hasConnectPermission() {
        if (Build.VERSION.SDK_INT >= 31) {
            return checkSelfPermission(android.Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED;
        }
        return true;
    }

    @SuppressWarnings("MissingPermission")
    @Override
    public void onDestroy() {
        super.onDestroy();
        if (advertiser != null && advertiseCallback != null) {
            try {
                advertiser.stopAdvertising(advertiseCallback);
            } catch (Throwable ignored) {}
        }
        stopForeground(STOP_FOREGROUND_REMOVE);
    }
}
