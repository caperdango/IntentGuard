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
    private Button btnUsageStats, btnOverlay, btnStartService, btnDashboard;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        statusUsageStats = findViewById(R.id.statusUsageStats);
        statusOverlay    = findViewById(R.id.statusOverlay);
        statusService    = findViewById(R.id.statusService);
        btnUsageStats    = findViewById(R.id.btnUsageStats);
        btnOverlay       = findViewById(R.id.btnOverlay);
        btnStartService  = findViewById(R.id.btnStartService);
        btnDashboard     = findViewById(R.id.btnDashboard);

        btnUsageStats.setOnClickListener(v ->
            startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)));

        btnOverlay.setOnClickListener(v ->
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName()))));

        btnStartService.setOnClickListener(v -> {
            ContextCompat.startForegroundService(this, new Intent(this, MonitorService.class));
            updateStatus();
        });

        btnDashboard.setOnClickListener(v ->
            startActivity(new Intent(this, DashboardActivity.class)));
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateStatus();
    }

    private void updateStatus() {
        boolean hasUsage   = hasUsageStatsPermission();
        boolean hasOverlay = Settings.canDrawOverlays(this);
        boolean running    = MonitorService.isRunning;

        statusUsageStats.setText(hasUsage   ? "✅ Granted"    : "❌ Not granted");
        statusOverlay.setText(hasOverlay     ? "✅ Granted"    : "❌ Not granted");
        statusService.setText(running        ? "✅ Running"    : "❌ Not running");

        btnUsageStats.setEnabled(!hasUsage);
        btnOverlay.setEnabled(!hasOverlay);
        btnStartService.setEnabled(hasUsage && hasOverlay);

        if (hasUsage && hasOverlay && !running) {
            ContextCompat.startForegroundService(this, new Intent(this, MonitorService.class));
        }
    }

    private boolean hasUsageStatsPermission() {
        AppOpsManager appOps = (AppOpsManager) getSystemService(Context.APP_OPS_SERVICE);
        int mode = appOps.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            android.os.Process.myUid(), getPackageName());
        return mode == AppOpsManager.MODE_ALLOWED;
    }
}
