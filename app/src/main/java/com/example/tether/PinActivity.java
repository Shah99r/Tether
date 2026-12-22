package com.example.tether;

import androidx.appcompat.app.AppCompatActivity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class PinActivity extends AppCompatActivity {

    private static final int WRONG_LIMIT = 3;

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        setContentView(R.layout.activity_pin);

        TextView tvTitle = findViewById(R.id.tvPinTitle);
        LinearLayout layoutUnlock = findViewById(R.id.layoutUnlock);
        LinearLayout layoutSetup = findViewById(R.id.layoutSetup);

        EditText etEntry = findViewById(R.id.etPinEntry);
        Button btnUnlock = findViewById(R.id.btnUnlock);

        EditText etNew = findViewById(R.id.etNewPin);
        EditText etConfirm = findViewById(R.id.etConfirmPin);
        Button btnSetup = findViewById(R.id.btnSetupPin);

        boolean isFirstTime = Prefs.pin(this).isEmpty();

        if (isFirstTime) {
            tvTitle.setText(R.string.pin_setup_title);
            layoutSetup.setVisibility(View.VISIBLE);
            layoutUnlock.setVisibility(View.GONE);

            btnSetup.setOnClickListener(v -> {
                String p1 = etNew.getText().toString();
                String p2 = etConfirm.getText().toString();

                PinValidator.Result result = PinValidator.validateSetup(p1, p2);
                if (result == PinValidator.Result.TOO_SHORT) {
                    Toast.makeText(this, R.string.err_pin_digits, Toast.LENGTH_SHORT).show();
                    return;
                }
                if (result == PinValidator.Result.MISMATCH) {
                    Toast.makeText(this, R.string.err_pin_mismatch, Toast.LENGTH_SHORT).show();
                    return;
                }

                Prefs.setPin(this, p1);
                Prefs.setSessionUnlocked(this, true);
                Prefs.setWrongPinCount(this, 0);
                Toast.makeText(this, R.string.msg_saved, Toast.LENGTH_SHORT).show();
                startActivity(new Intent(this, MainActivity.class));
                finish();
            });
        } else {
            if (Prefs.sessionUnlocked(this)) {
                startActivity(new Intent(this, MainActivity.class));
                finish();
                return;
            }

            tvTitle.setText(R.string.pin_screen_title);
            layoutUnlock.setVisibility(View.VISIBLE);
            layoutSetup.setVisibility(View.GONE);

            btnUnlock.setOnClickListener(v -> {
                String entry = etEntry.getText().toString();
                if (entry.equals(Prefs.pin(this))) {
                    Prefs.setSessionUnlocked(this, true);
                    Prefs.setWrongPinCount(this, 0);
                    new TetherDbHelper(this).insertLog("APP_UNLOCKED", "INFO", "Dashboard unlocked via PIN", null, null);
                    startActivity(new Intent(this, MainActivity.class));
                    finish();
                } else {
                    int wrong = Prefs.wrongPinCount(this) + 1;
                    Prefs.setWrongPinCount(this, wrong);
                    Toast.makeText(this, getString(R.string.wrong_pin_fmt, wrong, WRONG_LIMIT), Toast.LENGTH_SHORT).show();
                    if (wrong >= WRONG_LIMIT) {
                        Prefs.setWrongPinCount(this, 0);
                        new TetherDbHelper(this).insertLog("INTRUDER_PIN_BREACH", "CRITICAL", "3 failed local PIN attempts", LocationHelper.lastKnownLink(this, null), null);
                        intruderAlert();
                    }
                }
            });
        }
    }

    private void intruderAlert() {
        String trusted = Prefs.trusted(this);
        if (!trusted.isEmpty()) {
            SmsSender.send(this, trusted, getString(R.string.sms_intruder_app));
        }
        try { startForegroundService(new Intent(this, PhotoService.class)); } catch (Throwable ignored) { }
    }

    @Override
    public void onBackPressed() {
        super.onBackPressed();
        finishAffinity();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!Prefs.pin(this).isEmpty() && Prefs.sessionUnlocked(this)) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
        }
    }
}
