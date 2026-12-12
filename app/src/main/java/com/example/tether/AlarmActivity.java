package com.example.tether;

import androidx.appcompat.app.AppCompatActivity;
import android.content.Intent;
import android.os.Bundle;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

public class AlarmActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle s) {
        super.onCreate(s);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
                | WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setContentView(R.layout.activity_alarm);

        Button stop = findViewById(R.id.btnStopAlarm);
        EditText et = findViewById(R.id.etAlarmPin);
        stop.setOnClickListener(v -> {
            if (et.getText().toString().equals(Prefs.pin(this))) {
                stopService(new Intent(this, AlarmService.class));
                finishAffinity();
            } else {
                Toast.makeText(this, "Yanlış PIN", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
