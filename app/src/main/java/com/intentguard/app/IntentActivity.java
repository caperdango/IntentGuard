package com.intentguard.app;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

public class IntentActivity extends AppCompatActivity {

    private EditText etReason, etNext;
    private ChipGroup chipGroupDuration;
    private Button btnEnter;
    private int selectedMinutes = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_intent);

        etReason = findViewById(R.id.etReason);
        etNext = findViewById(R.id.etNext);
        chipGroupDuration = findViewById(R.id.chipGroupDuration);
        btnEnter = findViewById(R.id.btnEnter);

        // Duration chip selection
        chipGroupDuration.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (!checkedIds.isEmpty()) {
                Chip chip = group.findViewById(checkedIds.get(0));
                if (chip != null) {
                    selectedMinutes = (int) chip.getTag();
                }
            } else {
                selectedMinutes = 0;
            }
        });

        // Set tags on chips
        setChipTags();

        btnEnter.setOnClickListener(v -> {
            String reason = etReason.getText().toString().trim();
            if (reason.isEmpty()) {
                etReason.setError("Please enter a reason");
                etReason.requestFocus();
                return;
            }
            if (selectedMinutes <= 0) {
                Toast.makeText(this, "Please select a duration", Toast.LENGTH_SHORT).show();
                return;
            }

            // Commit the session
            MonitorService.intentConfirmed = true;
            MonitorService.sessionEndTime = System.currentTimeMillis() + (selectedMinutes * 60 * 1000L);
            MonitorService.sessionReason = reason;
            MonitorService.sessionNext = etNext.getText().toString().trim();

            // Launch Instagram
            Intent instagram = getPackageManager().getLaunchIntentForPackage("com.instagram.android");
            if (instagram != null) {
                instagram.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(instagram);
            }
            finish();
        });
    }

    private void setChipTags() {
        // Find chips by id and assign minute values
        int[] chipIds = {
            R.id.chip5, R.id.chip10, R.id.chip15, R.id.chip20, R.id.chip30
        };
        int[] minutes = { 5, 10, 15, 20, 30 };
        for (int i = 0; i < chipIds.length; i++) {
            Chip chip = findViewById(chipIds[i]);
            if (chip != null) chip.setTag(minutes[i]);
        }
    }

    @Override
    public void onBackPressed() {
        // Do nothing — force the user to fill in the form or go home
        Intent home = new Intent(Intent.ACTION_MAIN);
        home.addCategory(Intent.CATEGORY_HOME);
        home.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(home);
        finish();
    }
}
