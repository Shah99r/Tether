package com.example.tether;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanFilter;
import android.bluetooth.le.ScanResult;
import android.bluetooth.le.ScanSettings;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.ParcelUuid;
import android.util.Log;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class BleScannerHelper {
    private static final String TAG = "BleScannerHelper";

    public interface BleDeviceFoundListener {
        void onDeviceFound(BluetoothDevice device, String deviceName, int rssi, ScanResult result);
    }

    private BluetoothLeScanner scanner;
    private ScanCallback scanCallback;
    private boolean isScanning = false;

    public boolean isScanning() {
        return isScanning;
    }

    @SuppressWarnings("MissingPermission")
    public boolean startScan(Context context, BleDeviceFoundListener listener) {
        if (!hasScanPermission(context)) {
            Log.e(TAG, "Scan permission missing");
            return false;
        }

        BluetoothManager bm = (BluetoothManager) context.getSystemService(Context.BLUETOOTH_SERVICE);
        if (bm == null) return false;
        BluetoothAdapter adapter = bm.getAdapter();
        if (adapter == null || !adapter.isEnabled()) return false;

        scanner = adapter.getBluetoothLeScanner();
        if (scanner == null) return false;

        ScanFilter filter = new ScanFilter.Builder()
                .setServiceUuid(new ParcelUuid(UUID.fromString(Prefs.TETHER_BLE_SERVICE_UUID)))
                .build();
        List<ScanFilter> filters = new ArrayList<>();
        filters.add(filter);

        ScanSettings settings = new ScanSettings.Builder()
                .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
                .build();

        scanCallback = new ScanCallback() {
            @Override
            public void onScanResult(int callbackType, ScanResult result) {
                super.onScanResult(callbackType, result);
                if (result == null || result.getDevice() == null) return;
                BluetoothDevice device = result.getDevice();
                String name = null;
                try {
                    if (hasConnectPermission(context)) {
                        name = device.getName();
                    }
                } catch (SecurityException ignored) {}

                if (name == null || name.isEmpty()) {
                    if (result.getScanRecord() != null) {
                        name = result.getScanRecord().getDeviceName();
                    }
                }
                if (name == null || name.isEmpty()) {
                    name = "Tether Device";
                }

                if (listener != null) {
                    listener.onDeviceFound(device, name, result.getRssi(), result);
                }
            }

            @Override
            public void onScanFailed(int errorCode) {
                super.onScanFailed(errorCode);
                Log.e(TAG, "Scan failed: " + errorCode);
                isScanning = false;
            }
        };

        try {
            if (hasScanPermission(context)) {
                scanner.startScan(filters, settings, scanCallback);
                isScanning = true;
                return true;
            }
        } catch (SecurityException se) {
            Log.e(TAG, "SecurityException starting scan", se);
        } catch (Throwable t) {
            Log.e(TAG, "Error starting scan", t);
        }
        isScanning = false;
        return false;
    }

    @SuppressWarnings("MissingPermission")
    public void stopScan(Context context) {
        if (scanner != null && scanCallback != null && hasScanPermission(context)) {
            try {
                scanner.stopScan(scanCallback);
            } catch (Throwable ignored) {}
        }
        isScanning = false;
    }

    public static boolean hasScanPermission(Context context) {
        if (Build.VERSION.SDK_INT >= 31) {
            return context.checkSelfPermission(android.Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED;
        } else {
            return context.checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        }
    }

    public static boolean hasConnectPermission(Context context) {
        if (Build.VERSION.SDK_INT >= 31) {
            return context.checkSelfPermission(android.Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED;
        }
        return true;
    }
}
