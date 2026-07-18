package com.intentguard.app;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

public class DoneActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_done);

        TextView tvReason = findViewById(R.id.tvDoneReason);
        TextView tvNext   = findViewById(R.id.tvDoneNext);
        Button btnDone    = findViewById(R.id.btnDone);
        Button btnExtend  = findViewById(R.id.btnExtend);

        String reason = MonitorService.sessionReason;
        String next   = MonitorService.sessionNext;

        tvReason.setText("You came here to:\n\"" + (reason.isEmpty() ? "—" : reason) + "\"");

        if (next != null && !next.isEmpty()) {
            tvNext.setVisibility(View.VISIBLE);
            tvNext.setText("Next up → " + next);
        } else {
            tvNext.setVisibility(View.GONE);
        }

        btnDone.setOnClickListener(v -> {
            MonitorService.intentConfirmed = false;
            MonitorService.sessionEndTime  = 0;
            if (MonitorService.instance != null) MonitorService.instance.dismissCountdownOverlay();
            Intent home = new Intent(Intent.ACTION_MAIN);
            home.addCategory(Intent.CATEGORY_HOME);
            home.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(home);
            finish();
        });

        btnExtend.setOnClickListener(v -> {
            if (MonitorService.instance != null) {
                MonitorService.instance.startSessionTimer(5 * 60 * 1000L);
            }
            Intent instagram = getPackageManager().getLaunchIntentForPackage("com.instagram.android");
            if (instagram != null) {
                instagram.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(instagram);
            }
            finish();
        });
    }

    @Override
    public void onBackPressed() {
        // Block — force conscious choice
    }
}
