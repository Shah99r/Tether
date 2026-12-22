package com.example.tether;

import androidx.appcompat.app.AppCompatActivity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.Toast;

public class ResetPinActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        if (!Prefs.sessionUnlocked(this)) {
            startActivity(new Intent(this, PinActivity.class));
            finish();
            return;
        }
        setContentView(R.layout.activity_reset_pin);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        EditText etCurrent = findViewById(R.id.etCurrentPin);
        EditText etNew = findViewById(R.id.etNewPin);
        EditText etConfirm = findViewById(R.id.etConfirmNewPin);

        findViewById(R.id.btnUpdatePin).setOnClickListener(v -> {
            String current = etCurrent.getText().toString();
            String newPin = etNew.getText().toString();
            String confirm = etConfirm.getText().toString();

            PinValidator.Result result = PinValidator.validateChange(
                    current, Prefs.pin(this), newPin, confirm);
            if (result == PinValidator.Result.WRONG_CURRENT) {
                Toast.makeText(this, R.string.err_current_pin_wrong, Toast.LENGTH_SHORT).show();
                return;
            }
            if (result == PinValidator.Result.TOO_SHORT) {
                Toast.makeText(this, R.string.err_pin_digits, Toast.LENGTH_SHORT).show();
                return;
            }
            if (result == PinValidator.Result.MISMATCH) {
                Toast.makeText(this, R.string.err_pin_mismatch, Toast.LENGTH_SHORT).show();
                return;
            }

            Prefs.setPin(this, newPin);
            Toast.makeText(this, R.string.msg_pin_updated, Toast.LENGTH_SHORT).show();
            finish();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!Prefs.sessionUnlocked(this)) {
            startActivity(new Intent(this, PinActivity.class));
            finish();
        }
    }
}
