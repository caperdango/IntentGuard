package com.intentguard.app;

import android.app.AppOpsManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

public class MainActivity extends AppCompatActivity {

    private TextView statusUsageStats, statusOverlay, statusService;
    private Button btnUsageStats, btnOverlay, btnStartService;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        statusUsageStats = findViewById(R.id.statusUsageStats);
        statusOverlay = findViewById(R.id.statusOverlay);
        statusService = findViewById(R.id.statusService);
        btnUsageStats = findViewById(R.id.btnUsageStats);
        btnOverlay = findViewById(R.id.btnOverlay);
        btnStartService = findViewById(R.id.btnStartService);

        btnUsageStats.setOnClickListener(v -> {
            Intent intent = new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS);
            startActivity(intent);
        });

        btnOverlay.setOnClickListener(v -> {
            Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName()));
            startActivity(intent);
        });

        btnStartService.setOnClickListener(v -> {
            Intent serviceIntent = new Intent(this, MonitorService.class);
            ContextCompat.startForegroundService(this, serviceIntent);
            updateStatus();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateStatus();
    }

    private void updateStatus() {
        boolean hasUsage = hasUsageStatsPermission();
        boolean hasOverlay = Settings.canDrawOverlays(this);
        boolean serviceRunning = MonitorService.isRunning;

        statusUsageStats.setText(hasUsage ? "✅ Granted" : "❌ Not granted");
        statusOverlay.setText(hasOverlay ? "✅ Granted" : "❌ Not granted");
        statusService.setText(serviceRunning ? "✅ Running" : "❌ Not running");

        btnUsageStats.setEnabled(!hasUsage);
        btnOverlay.setEnabled(!hasOverlay);
        btnStartService.setEnabled(hasUsage && hasOverlay);

        if (hasUsage && hasOverlay && !serviceRunning) {
            Intent serviceIntent = new Intent(this, MonitorService.class);
            ContextCompat.startForegroundService(this, serviceIntent);
        }
    }

    private boolean hasUsageStatsPermission() {
        AppOpsManager appOps = (AppOpsManager) getSystemService(Context.APP_OPS_SERVICE);
        int mode = appOps.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            android.os.Process.myUid(),
            getPackageName()
        );
        return mode == AppOpsManager.MODE_ALLOWED;
    }
}
