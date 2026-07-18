package com.intentguard.app;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.SeekBar;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.textfield.TextInputEditText;

public class IntentActivity extends AppCompatActivity {

    private TextInputEditText etReason, etNext;
    private SeekBar seekDuration;
    private TextView tvDurationLabel;
    private Button btnEnter;

    // Slider: 1–60 min, step 1
    private static final int MIN_MINUTES = 1;
    private static final int MAX_MINUTES = 60;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_intent);

        etReason      = findViewById(R.id.etReason);
        etNext        = findViewById(R.id.etNext);
        seekDuration  = findViewById(R.id.seekDuration);
        tvDurationLabel = findViewById(R.id.tvDurationLabel);
        btnEnter      = findViewById(R.id.btnEnter);

        seekDuration.setMax(MAX_MINUTES - MIN_MINUTES); // 0–59 maps to 1–60
        seekDuration.setProgress(9); // default: 10 min

        updateDurationLabel(10);

        seekDuration.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                updateDurationLabel(progress + MIN_MINUTES);
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        btnEnter.setOnClickListener(v -> {
            String reason = etReason.getText() != null ? etReason.getText().toString().trim() : "";
            if (reason.isEmpty()) {
                etReason.setError("Please enter a reason");
                etReason.requestFocus();
                return;
            }

            int minutes = seekDuration.getProgress() + MIN_MINUTES;
            long durationMs = minutes * 60 * 1000L;

            MonitorService.sessionReason = reason;
            MonitorService.sessionNext   = etNext.getText() != null ? etNext.getText().toString().trim() : "";

            // Create session log entry
            MonitorService.currentSession = new SessionLog(
                reason,
                MonitorService.sessionNext,
                minutes,
                System.currentTimeMillis()
            );

            // Start reliable timer inside the service
            if (MonitorService.instance != null) {
                MonitorService.instance.startSessionTimer(durationMs);
            } else {
                // Fallback if instance not yet set
                MonitorService.intentConfirmed = true;
                MonitorService.sessionEndTime = System.currentTimeMillis() + durationMs;
            }

            // Launch Instagram
            Intent instagram = getPackageManager().getLaunchIntentForPackage("com.instagram.android");
            if (instagram != null) {
                instagram.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(instagram);
            }
            finish();
        });
    }

    private void updateDurationLabel(int minutes) {
        if (minutes < 60) {
            tvDurationLabel.setText(minutes + " min");
        } else {
            tvDurationLabel.setText("60 min");
        }
    }

    @Override
    public void onBackPressed() {
        Intent home = new Intent(Intent.ACTION_MAIN);
        home.addCategory(Intent.CATEGORY_HOME);
        home.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(home);
        finish();
    }
}
