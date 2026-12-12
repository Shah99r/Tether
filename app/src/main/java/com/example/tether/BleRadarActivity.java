package com.example.tether;

import android.animation.ObjectAnimator;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothManager;
import android.bluetooth.le.BluetoothLeScanner;
import android.bluetooth.le.ScanCallback;
import android.bluetooth.le.ScanFilter;
import android.bluetooth.le.ScanResult;
import android.bluetooth.le.ScanSettings;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.Bundle;
import android.os.ParcelUuid;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.util.Log;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class BleRadarActivity extends AppCompatActivity implements SensorEventListener {
    private static final String TAG = "BleRadarActivity";

    public static final String EXTRA_DEVICE_ADDRESS = "EXTRA_DEVICE_ADDRESS";
    public static final String EXTRA_DEVICE_NAME = "EXTRA_DEVICE_NAME";

    private String targetAddress;
    private String targetName;

    private TextView tvDeviceName;
    private TextView tvDeviceAddress;
    private TextView tvProximityBadge;
    private TextView tvDistance;
    private TextView tvRssi;
    private ImageView ivCompassArrow;

    private BluetoothLeScanner scanner;
    private ScanCallback scanCallback;

    private SensorManager sensorManager;
    private Sensor rotationVectorSensor;
    private Sensor accelerometer;
    private Sensor magnetometer;

    private float[] gravity = new float[3];
    private float[] geomagnetic = new float[3];
    private boolean hasGravity = false;
    private boolean hasGeomagnetic = false;

    private float currentAzimuth = 0f;
    private float peakSignalAzimuth = 0f;
    private float currentArrowRotation = 0f;

    private double smoothedRssi = 0;
    private long lastVibrateTime = 0;

    private final double[] sectorRssi = new double[36];
    private final boolean[] sectorHasData = new boolean[36];

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ble_radar);

        targetAddress = getIntent().getStringExtra(EXTRA_DEVICE_ADDRESS);
        targetName = getIntent().getStringExtra(EXTRA_DEVICE_NAME);
        if (targetName == null || targetName.isEmpty()) {
            targetName = "Tether Device";
        }

        tvDeviceName = findViewById(R.id.tvDeviceName);
        tvDeviceAddress = findViewById(R.id.tvDeviceAddress);
        tvProximityBadge = findViewById(R.id.tvProximityBadge);
        tvDistance = findViewById(R.id.tvDistance);
        tvRssi = findViewById(R.id.tvRssi);
        ivCompassArrow = findViewById(R.id.ivCompassArrow);

        tvDeviceName.setText(targetName);
        tvDeviceAddress.setText(targetAddress != null ? targetAddress : "BLE Beacon");

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        Button btnRingAlarm = findViewById(R.id.btnRingAlarm);
        Button btnStopTracking = findViewById(R.id.btnStopTracking);

        btnRingAlarm.setOnClickListener(v -> ringAlarmOnTarget());
        btnStopTracking.setOnClickListener(v -> finish());

        setupSensors();
    }

    private void setupSensors() {
        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        if (sensorManager != null) {
            rotationVectorSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
            if (rotationVectorSensor == null) {
                accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
                magnetometer = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD);
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (sensorManager != null) {
            if (rotationVectorSensor != null) {
                sensorManager.registerListener(this, rotationVectorSensor, SensorManager.SENSOR_DELAY_UI);
            } else {
                if (accelerometer != null) sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_UI);
                if (magnetometer != null) sensorManager.registerListener(this, magnetometer, SensorManager.SENSOR_DELAY_UI);
            }
        }
        startBleTracking();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (sensorManager != null) {
            sensorManager.unregisterListener(this);
        }
        stopBleTracking();
    }

    private boolean hasScanPermission() {
        if (Build.VERSION.SDK_INT >= 31) {
            return checkSelfPermission(android.Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED;
        } else {
            return checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        }
    }

    @SuppressWarnings("MissingPermission")
    private void startBleTracking() {
        if (!hasScanPermission()) {
            Toast.makeText(this, "BLE Scan permission missing", Toast.LENGTH_SHORT).show();
            return;
        }

        BluetoothManager bm = (BluetoothManager) getSystemService(Context.BLUETOOTH_SERVICE);
        if (bm == null) return;
        BluetoothAdapter adapter = bm.getAdapter();
        if (adapter == null || !adapter.isEnabled()) return;

        scanner = adapter.getBluetoothLeScanner();
        if (scanner == null) return;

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
                if (targetAddress != null && !targetAddress.equalsIgnoreCase(device.getAddress())) {
                    return;
                }

                int rawRssi = result.getRssi();
                processRssiUpdate(rawRssi);
            }

            @Override
            public void onScanFailed(int errorCode) {
                super.onScanFailed(errorCode);
                Log.e(TAG, "Tracking scan failed: " + errorCode);
            }
        };

        try {
            if (hasScanPermission()) {
                scanner.startScan(filters, settings, scanCallback);
            }
        } catch (SecurityException se) {
            Log.e(TAG, "SecurityException starting tracking scan", se);
        } catch (Throwable t) {
            Log.e(TAG, "Error starting tracking scan", t);
        }
    }

    @SuppressWarnings("MissingPermission")
    private void stopBleTracking() {
        if (scanner != null && scanCallback != null && hasScanPermission()) {
            try {
                scanner.stopScan(scanCallback);
            } catch (Throwable ignored) {}
        }
    }

    private void processRssiUpdate(int rawRssi) {
        if (smoothedRssi == 0) {
            smoothedRssi = rawRssi;
        } else {
            smoothedRssi = 0.3 * rawRssi + 0.7 * smoothedRssi;
        }

        double txPower = -59.0;
        double distance = Math.pow(10.0, (txPower - smoothedRssi) / (10.0 * 2.5));

        runOnUiThread(() -> {
            tvRssi.setText(String.format(Locale.US, "%.0f dBm", smoothedRssi));
            tvDistance.setText(String.format(Locale.US, "%.1f m", distance));

            updateProximityBadge(distance);
            recordPeakAzimuth(smoothedRssi);
            triggerVibrationIfNear(smoothedRssi);
        });
    }

    private void updateProximityBadge(double distance) {
        if (distance < 1.5) {
            tvProximityBadge.setText("Immediate (< 1.5m)");
            tvProximityBadge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#00C853")));
        } else if (distance <= 5.0) {
            tvProximityBadge.setText("Near (1.5m – 5m)");
            tvProximityBadge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#FFC107")));
        } else {
            tvProximityBadge.setText("Far (> 5m)");
            tvProximityBadge.setBackgroundTintList(ColorStateList.valueOf(Color.parseColor("#455A64")));
        }
    }

    private void recordPeakAzimuth(double rssiVal) {
        int sector = (int) (currentAzimuth / 10.0) % 36;
        if (sector < 0) sector += 36;

        if (!sectorHasData[sector] || rssiVal > sectorRssi[sector]) {
            sectorRssi[sector] = rssiVal;
            sectorHasData[sector] = true;
        }

        int bestSector = -1;
        double maxRssi = -999;
        for (int i = 0; i < 36; i++) {
            if (sectorHasData[i] && sectorRssi[i] > maxRssi) {
                maxRssi = sectorRssi[i];
                bestSector = i;
            }
        }

        if (bestSector != -1) {
            peakSignalAzimuth = bestSector * 10.0f + 5.0f;
        }
        updateArrowRotation();
    }

    private void triggerVibrationIfNear(double rssiVal) {
        if (rssiVal > -60.0) {
            long now = System.currentTimeMillis();
            long interval = Math.max(150, (long) ((-rssiVal - 30.0) * 15.0));
            if (now - lastVibrateTime >= interval) {
                lastVibrateTime = now;
                Vibrator v = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
                if (v != null && v.hasVibrator()) {
                    if (Build.VERSION.SDK_INT >= 26) {
                        v.vibrate(VibrationEffect.createOneShot(40, VibrationEffect.DEFAULT_AMPLITUDE));
                    } else {
                        v.vibrate(40);
                    }
                }
            }
        }
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() == Sensor.TYPE_ROTATION_VECTOR) {
            float[] rotationMatrix = new float[9];
            SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values);
            float[] orientation = new float[3];
            SensorManager.getOrientation(rotationMatrix, orientation);
            float az = (float) Math.toDegrees(orientation[0]);
            currentAzimuth = (az + 360) % 360;
            updateArrowRotation();
        } else if (event.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
            System.arraycopy(event.values, 0, gravity, 0, 3);
            hasGravity = true;
            calculateAzimuthFromAccelMag();
        } else if (event.sensor.getType() == Sensor.TYPE_MAGNETIC_FIELD) {
            System.arraycopy(event.values, 0, geomagnetic, 0, 3);
            hasGeomagnetic = true;
            calculateAzimuthFromAccelMag();
        }
    }

    private void calculateAzimuthFromAccelMag() {
        if (hasGravity && hasGeomagnetic) {
            float[] R = new float[9];
            float[] I = new float[9];
            if (SensorManager.getRotationMatrix(R, I, gravity, geomagnetic)) {
                float[] orientation = new float[3];
                SensorManager.getOrientation(R, orientation);
                float az = (float) Math.toDegrees(orientation[0]);
                currentAzimuth = (az + 360) % 360;
                updateArrowRotation();
            }
        }
    }

    private void updateArrowRotation() {
        float targetAngle = (peakSignalAzimuth - currentAzimuth + 360) % 360;
        if (Math.abs(targetAngle - currentArrowRotation) > 1.0f) {
            ObjectAnimator.ofFloat(ivCompassArrow, "rotation", currentArrowRotation, targetAngle)
                    .setDuration(150)
                    .start();
            currentArrowRotation = targetAngle;
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {
    }

    private void ringAlarmOnTarget() {
        String trusted = Prefs.trusted(this);
        String pin = Prefs.pin(this);
        if (!trusted.isEmpty() && !pin.isEmpty()) {
            SmsSender.send(this, trusted, pin + " alarm");
            Toast.makeText(this, "Sent Remote Siren SMS Command to Trusted Number", Toast.LENGTH_LONG).show();
            new TetherDbHelper(this).insertLog("BLE_RADAR_ALARM", "WARNING", "Dispatched remote alarm SMS from BLE Radar", null, null);
        } else {
            Toast.makeText(this, "Trusted number or PIN not set — triggering local alarm alert", Toast.LENGTH_LONG).show();
            Intent i = new Intent(this, AlarmService.class);
            try { startForegroundService(i); } catch (Throwable t) { startService(i); }
        }
    }
}
