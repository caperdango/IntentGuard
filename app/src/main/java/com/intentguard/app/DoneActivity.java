package com.intentguard.app;

import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

public class DoneActivity extends AppCompatActivity {

    private CountDownTimer countDownTimer;
    private String mode = "done";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        mode = getIntent().getStringExtra("mode");
        if ("countdown".equals(mode)) {
            setContentView(R.layout.activity_countdown);
            setupCountdown();
        } else {
            setContentView(R.layout.activity_done);
            setupDone();
        }
    }

    private void setupCountdown() {
        TextView tvSecondsLeft = findViewById(R.id.tvSecondsLeft);
        ProgressBar progressBar = findViewById(R.id.countdownProgress);
        Button btnStayMore = findViewById(R.id.btnStayMore);

        long msLeft = MonitorService.sessionEndTime - System.currentTimeMillis();
        if (msLeft <= 0) {
            showDoneScreen();
            return;
        }

        progressBar.setMax((int) msLeft);
        progressBar.setProgress((int) msLeft);

        countDownTimer = new CountDownTimer(msLeft, 100) {
            @Override
            public void onTick(long millisUntilFinished) {
                int secs = (int) (millisUntilFinished / 1000);
                tvSecondsLeft.setText(String.valueOf(secs));
                progressBar.setProgress((int) millisUntilFinished);
            }

            @Override
            public void onFinish() {
                MonitorService.intentConfirmed = false;
                MonitorService.sessionEndTime = 0;
                showDoneScreen();
            }
        }.start();

        btnStayMore.setOnClickListener(v -> {
            // +5 more minutes
            MonitorService.intentConfirmed = true;
            MonitorService.countdownShown = false;
            MonitorService.sessionEndTime = System.currentTimeMillis() + (5 * 60 * 1000L);
            Intent instagram = getPackageManager().getLaunchIntentForPackage("com.instagram.android");
            if (instagram != null) {
                instagram.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(instagram);
            }
            finish();
        });
    }

    private void showDoneScreen() {
        if (countDownTimer != null) countDownTimer.cancel();
        Intent intent = new Intent(this, DoneActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        intent.putExtra("mode", "done");
        startActivity(intent);
        finish();
    }

    private void setupDone() {
        TextView tvReason = findViewById(R.id.tvDoneReason);
        TextView tvNext = findViewById(R.id.tvDoneNext);
        Button btnDone = findViewById(R.id.btnDone);
        Button btnExtend = findViewById(R.id.btnExtend);

        String reason = MonitorService.sessionReason;
        String next = MonitorService.sessionNext;

        tvReason.setText("You came here to:\n\"" + (reason.isEmpty() ? "scroll" : reason) + "\"");

        if (next != null && !next.isEmpty()) {
            tvNext.setVisibility(View.VISIBLE);
            tvNext.setText("Next up → " + next);
        } else {
            tvNext.setVisibility(View.GONE);
        }

        btnDone.setOnClickListener(v -> {
            MonitorService.intentConfirmed = false;
            MonitorService.sessionEndTime = 0;
            MonitorService.countdownShown = false;
            Intent home = new Intent(Intent.ACTION_MAIN);
            home.addCategory(Intent.CATEGORY_HOME);
            home.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(home);
            finish();
        });

        btnExtend.setOnClickListener(v -> {
            MonitorService.intentConfirmed = true;
            MonitorService.countdownShown = false;
            MonitorService.sessionEndTime = System.currentTimeMillis() + (5 * 60 * 1000L);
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
        // Block back
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (countDownTimer != null) countDownTimer.cancel();
    }
}
