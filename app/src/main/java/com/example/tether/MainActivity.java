package com.example.tether;

import androidx.appcompat.app.AppCompatActivity;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        if (!Prefs.sessionUnlocked(this)) {
            startActivity(new Intent(this, PinActivity.class));
            finish();
            return;
        }
        setContentView(R.layout.activity_main);

        EditText etTrusted = findViewById(R.id.etTrusted);
        etTrusted.setText(Prefs.trusted(this));

        findViewById(R.id.btnSave).setOnClickListener(v -> saveTrusted(etTrusted));
        findViewById(R.id.btnSetPermissions).setOnClickListener(v ->
                startActivity(new Intent(this, PermissionsActivity.class)));
        findViewById(R.id.btnResetPin).setOnClickListener(v ->
                startActivity(new Intent(this, ResetPinActivity.class)));
        findViewById(R.id.btnHistory).setOnClickListener(v ->
                startActivity(new Intent(this, HistoryActivity.class)));
    }

    private void saveTrusted(EditText etTrusted) {
        String t = etTrusted.getText().toString().trim();
        if (t.isEmpty()) {
            Toast.makeText(this, R.string.err_trusted_missing, Toast.LENGTH_SHORT).show();
            return;
        }

        Prefs.setTrusted(this, t);
        SimChangeReceiver.refreshSignature(this);
        Toast.makeText(this, R.string.msg_saved, Toast.LENGTH_SHORT).show();
        updateStatus();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!Prefs.sessionUnlocked(this)) {
            startActivity(new Intent(this, PinActivity.class));
            finish();
            return;
        }
        updateStatus();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (isFinishing()) {
            Prefs.setSessionUnlocked(this, false);
        }
    }

    private void updateStatus() {
        DevicePolicyManager dpm = (DevicePolicyManager) getSystemService(Context.DEVICE_POLICY_SERVICE);
        boolean admin = dpm != null && dpm.isAdminActive(new ComponentName(this, AdminReceiver.class));
        PowerManager pm = (PowerManager) getSystemService(Context.POWER_SERVICE);
        boolean batt = pm != null && pm.isIgnoringBatteryOptimizations(getPackageName());

        String ok = getString(R.string.val_ok);
        String no = getString(R.string.val_missing);

        boolean smsOk = checkSelfPermission(android.Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED
                && checkSelfPermission(android.Manifest.permission.SEND_SMS) == PackageManager.PERMISSION_GRANTED;
        boolean bgLoc = Build.VERSION.SDK_INT < 29 || checkSelfPermission(android.Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED;

        StringBuilder sb = new StringBuilder(getString(R.string.status_title)).append("\n");
        sb.append(getString(R.string.status_pin, Prefs.pin(this).isEmpty()
                ? getString(R.string.val_notset) : ok)).append("\n");
        sb.append(getString(R.string.status_trusted, Prefs.trusted(this).isEmpty()
                ? no : "✔ " + Prefs.trusted(this))).append("\n");
        sb.append(getString(R.string.status_admin, admin
                ? getString(R.string.val_active) : getString(R.string.val_disabled))).append("\n");
        sb.append(getString(R.string.status_sms, smsOk ? ok : no)).append("\n");
        sb.append(getString(R.string.status_location, LocationHelper.hasPermission(this) ? ok : no)).append("\n");
        sb.append(getString(R.string.status_bgloc, bgLoc ? ok : getString(R.string.val_off_bg))).append("\n");
        sb.append(getString(R.string.status_battery, batt
                ? getString(R.string.val_exempt) : getString(R.string.val_disabled))).append("\n");
        sb.append(getString(R.string.status_simsig, Prefs.simSig(this).isEmpty()
                ? getString(R.string.val_pending) : ok)).append("\n");
        sb.append("• ").append(getString(Prefs.rebootAlert(this)
                ? R.string.val_ok : R.string.val_disabled)).append(" ")
                .append(getString(R.string.lbl_reboot_alert));

        TextView tv = findViewById(R.id.tvStatus);
        if (tv != null) {
            tv.setText(sb.toString());
        }
    }
}
