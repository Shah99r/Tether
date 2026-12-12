package com.example.tether;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class HistoryActivity extends AppCompatActivity {

    private TetherDbHelper dbHelper;
    private SecurityLogAdapter adapter;
    private RecyclerView rvLogs;
    private TextView tvEmptyState;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!Prefs.sessionUnlocked(this)) {
            finish();
            return;
        }
        setContentView(R.layout.activity_history);

        dbHelper = new TetherDbHelper(this);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        Button btnClearLogs = findViewById(R.id.btnClearLogs);
        btnClearLogs.setOnClickListener(v -> showClearConfirmationDialog());

        rvLogs = findViewById(R.id.rvLogs);
        tvEmptyState = findViewById(R.id.tvEmptyState);

        rvLogs.setLayoutManager(new LinearLayoutManager(this));
        loadLogs();
    }

    private void loadLogs() {
        List<SecurityLog> logs = dbHelper.getAllLogs();
        if (logs == null || logs.isEmpty()) {
            rvLogs.setVisibility(View.GONE);
            tvEmptyState.setVisibility(View.VISIBLE);
        } else {
            rvLogs.setVisibility(View.VISIBLE);
            tvEmptyState.setVisibility(View.GONE);
            if (adapter == null) {
                adapter = new SecurityLogAdapter(this, logs);
                rvLogs.setAdapter(adapter);
            } else {
                adapter.updateData(logs);
            }
        }
    }

    private void showClearConfirmationDialog() {
        new AlertDialog.Builder(this)
                .setTitle("Clear History")
                .setMessage("Are you sure you want to delete all security history logs?")
                .setPositiveButton("Clear", (dialog, which) -> {
                    dbHelper.clearAllLogs();
                    loadLogs();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!Prefs.sessionUnlocked(this)) {
            finish();
            return;
        }
        loadLogs();
    }
}
