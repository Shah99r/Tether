package com.example.tether;

import android.Manifest;
import androidx.appcompat.app.AppCompatActivity;
import android.app.admin.DevicePolicyManager;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class PermissionsActivity extends AppCompatActivity {

    private static final int REQ_PERMS = 1;
    private static final int REQ_ADMIN = 2;
    private static final int REQ_BG_LOC = 3;
    private static final int REQ_BLE_PERMS = 4;
    private static final int REQ_ENABLE_BT = 5;

    private Button btnAdmin;
    private Button btnPerms;
    private Button btnBattery;
    private Button btnEnableBle;

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        if (!Prefs.sessionUnlocked(this)) {
            startActivity(new Intent(this, PinActivity.class));
            finish();
            return;
        }
        setContentView(R.layout.activity_permissions);

        btnAdmin = findViewById(R.id.btnAdmin);
        btnPerms = findViewById(R.id.btnPerms);
        btnBattery = findViewById(R.id.btnBattery);
        btnEnableBle = findViewById(R.id.btnEnableBle);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        btnAdmin.setOnClickListener(v -> requestAdmin());
        btnPerms.setOnClickListener(v -> requestPerms());
        btnBattery.setOnClickListener(v -> battery());
        btnEnableBle.setOnClickListener(v -> requestBleBeacon());

        CheckBox cb = findViewById(R.id.cbRebootAlert);
        cb.setChecked(Prefs.rebootAlert(this));
        cb.setOnCheckedChangeListener((b, checked) -> Prefs.setRebootAlert(this, checked));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!Prefs.sessionUnlocked(this)) {
            startActivity(new Intent(this, PinActivity.class));
            finish();
            return;
        }
        updateStatuses();
    }

    private boolean hasBlePermissions() {
        if (Build.VERSION.SDK_INT >= 31) {
            return checkSelfPermission(Manifest.permission.BLUETOOTH_ADVERTISE) == PackageManager.PERMISSION_GRANTED
                    && checkSelfPermission(Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED
                    && checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED;
        } else {
            return checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        }
    }

    private void updateStatuses() {
        DevicePolicyManager dpm = (DevicePolicyManager) getSystemService(Context.DEVICE_POLICY_SERVICE);
        boolean admin = dpm != null && dpm.isAdminActive(new ComponentName(this, AdminReceiver.class));
        btnAdmin.setText(admin ? R.string.btn_enabled : R.string.btn_not_enabled);
        btnAdmin.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                getColor(admin ? R.color.accent : R.color.btn_disabled)));

        boolean smsOk = checkSelfPermission(Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED
                && checkSelfPermission(Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED;
        boolean locOk = LocationHelper.hasPermission(this);
        boolean camOk = checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED;
        boolean permsOk = smsOk && locOk && camOk;
        btnPerms.setText(permsOk ? R.string.btn_enabled : R.string.btn_not_enabled);
        btnPerms.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                getColor(permsOk ? R.color.accent : R.color.btn_disabled)));

        PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
        boolean batt = pm != null && pm.isIgnoringBatteryOptimizations(getPackageName());
        btnBattery.setText(batt ? R.string.btn_enabled : R.string.btn_not_enabled);
        btnBattery.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                getColor(batt ? R.color.accent : R.color.btn_disabled)));

        boolean blePerms = hasBlePermissions();
        boolean bleEnabled = Prefs.getBleBeaconEnabled(this);
        if (!blePerms) {
            btnEnableBle.setText("Permissions Missing");
            btnEnableBle.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                    getColor(R.color.btn_disabled)));
        } else if (bleEnabled) {
            btnEnableBle.setText("Broadcasting");
            btnEnableBle.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                    getColor(R.color.accent)));
        } else {
            btnEnableBle.setText("Disabled");
            btnEnableBle.setBackgroundTintList(android.content.res.ColorStateList.valueOf(
                    getColor(R.color.btn_disabled)));
        }
    }

    private void requestAdmin() {
        ComponentName admin = new ComponentName(this, AdminReceiver.class);
        DevicePolicyManager dpm = (DevicePolicyManager) getSystemService(Context.DEVICE_POLICY_SERVICE);
        if (dpm != null && dpm.isAdminActive(admin)) {
            toast(getString(R.string.msg_admin_active));
            updateStatuses();
            return;
        }
        Intent i = new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, admin)
                .putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                        getString(R.string.admin_explanation));
        startActivityForResult(i, REQ_ADMIN);
    }

    private void requestPerms() {
        List<String> need = new ArrayList<>();
        add(need, Manifest.permission.RECEIVE_SMS);
        add(need, Manifest.permission.SEND_SMS);
        add(need, Manifest.permission.ACCESS_FINE_LOCATION);
        add(need, Manifest.permission.READ_PHONE_STATE);
        add(need, Manifest.permission.CAMERA);
        if (Build.VERSION.SDK_INT >= 33) add(need, Manifest.permission.POST_NOTIFICATIONS);
        if (!need.isEmpty()) requestPermissions(need.toArray(new String[0]), REQ_PERMS);

        try {
            requestPermissions(new String[]{Manifest.permission.READ_PHONE_NUMBERS}, 5);
        } catch (Throwable ignored) { }
    }

    private void add(List<String> l, String p) {
        if (checkSelfPermission(p) != PackageManager.PERMISSION_GRANTED) l.add(p);
    }

    private void battery() {
        try {
            PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
            if (pm.isIgnoringBatteryOptimizations(getPackageName())) {
                toast(getString(R.string.msg_battery_already));
                updateStatuses();
                return;
            }
            startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                    Uri.parse("package:" + getPackageName())));
        } catch (Throwable e) {
            toast(getString(R.string.msg_battery_manual));
        }
    }

    private void requestBleBeacon() {
        if (!hasBlePermissions()) {
            if (Build.VERSION.SDK_INT >= 31) {
                requestPermissions(new String[]{
                        Manifest.permission.BLUETOOTH_ADVERTISE,
                        Manifest.permission.BLUETOOTH_SCAN,
                        Manifest.permission.BLUETOOTH_CONNECT
                }, REQ_BLE_PERMS);
            } else {
                requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, REQ_BLE_PERMS);
            }
            return;
        }

        BluetoothManager bm = (BluetoothManager) getSystemService(Context.BLUETOOTH_SERVICE);
        BluetoothAdapter btAdapter = bm != null ? bm.getAdapter() : null;
        if (btAdapter != null && !btAdapter.isEnabled()) {
            try {
                Intent enableBtIntent = new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE);
                startActivityForResult(enableBtIntent, REQ_ENABLE_BT);
            } catch (Throwable t) {
                toast("Please turn on Bluetooth");
            }
            return;
        }

        toggleBleBeaconService();
    }

    private void toggleBleBeaconService() {
        boolean newState = !Prefs.getBleBeaconEnabled(this);
        Prefs.setBleBeaconEnabled(this, newState);
        Intent i = new Intent(this, BleBeaconService.class);
        if (newState) {
            try {
                startForegroundService(i);
            } catch (Throwable t) {
                try { startService(i); } catch (Throwable ignored) {}
            }
            toast("BLE Beacon Enabled");
        } else {
            stopService(i);
            toast("BLE Beacon Disabled");
        }
        updateStatuses();
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] results) {
        super.onRequestPermissionsResult(code, perms, results);
        if (code == REQ_PERMS) {
            boolean allGranted = true;
            for (int r : results) if (r != PackageManager.PERMISSION_GRANTED) allGranted = false;

            if (allGranted && Build.VERSION.SDK_INT >= 29
                    && checkSelfPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                    != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.ACCESS_BACKGROUND_LOCATION}, REQ_BG_LOC);
                return;
            }
            toast(getString(allGranted ? R.string.msg_perms_ok : R.string.msg_perms_denied));
            updateStatuses();
        } else if (code == REQ_BG_LOC) {
            updateStatuses();
        } else if (code == REQ_BLE_PERMS) {
            boolean allGranted = true;
            for (int r : results) if (r != PackageManager.PERMISSION_GRANTED) allGranted = false;
            if (allGranted) {
                BluetoothManager bm = (BluetoothManager) getSystemService(Context.BLUETOOTH_SERVICE);
                BluetoothAdapter btAdapter = bm != null ? bm.getAdapter() : null;
                if (btAdapter != null && !btAdapter.isEnabled()) {
                    try {
                        startActivityForResult(new Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE), REQ_ENABLE_BT);
                    } catch (Throwable ignored) {}
                } else {
                    Prefs.setBleBeaconEnabled(this, true);
                    Intent i = new Intent(this, BleBeaconService.class);
                    try { startForegroundService(i); } catch (Throwable t) { startService(i); }
                    toast("BLE Beacon Enabled");
                }
            } else {
                toast("BLE permissions required for Beacon");
            }
            updateStatuses();
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == REQ_ADMIN) {
            updateStatuses();
        } else if (req == REQ_ENABLE_BT) {
            if (hasBlePermissions()) {
                Prefs.setBleBeaconEnabled(this, true);
                Intent i = new Intent(this, BleBeaconService.class);
                try { startForegroundService(i); } catch (Throwable t) { startService(i); }
                toast("BLE Beacon Enabled");
            }
            updateStatuses();
        }
    }

    private void toast(String m) { Toast.makeText(this, m, Toast.LENGTH_SHORT).show(); }
}
