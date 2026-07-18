package com.intentguard.app;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.text.SimpleDateFormat;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class DashboardActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        List<SessionLog> sessions = SessionRepository.load(this);
        Collections.reverse(sessions); // newest first

        // ── Summary stats ──────────────────────────────────────────────
        TextView tvTotalSessions = findViewById(R.id.tvTotalSessions);
        TextView tvTotalMins     = findViewById(R.id.tvTotalMins);
        TextView tvAvgMins       = findViewById(R.id.tvAvgMins);
        TextView tvTopReason     = findViewById(R.id.tvTopReason);

        int total = sessions.size();
        int totalMins = 0;
        java.util.Map<String, Integer> reasonCount = new java.util.HashMap<>();

        for (SessionLog s : sessions) {
            int actual = s.actualMinutes();
            totalMins += (actual > 0 ? actual : s.plannedMinutes);
            String r = s.reason.toLowerCase().trim();
            reasonCount.put(r, reasonCount.getOrDefault(r, 0) + 1);
        }

        tvTotalSessions.setText(String.valueOf(total));
        tvTotalMins.setText(String.valueOf(totalMins));
        tvAvgMins.setText(total > 0 ? String.valueOf(totalMins / total) : "—");

        String top = "—";
        int topCount = 0;
        for (java.util.Map.Entry<String, Integer> e : reasonCount.entrySet()) {
            if (e.getValue() > topCount) { topCount = e.getValue(); top = e.getKey(); }
        }
        tvTopReason.setText(top);

        // ── Session list ───────────────────────────────────────────────
        RecyclerView rv = findViewById(R.id.rvSessions);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(new SessionAdapter(sessions));

        // ── Back ───────────────────────────────────────────────────────
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
    }

    // ── Adapter ───────────────────────────────────────────────────────────

    static class SessionAdapter extends RecyclerView.Adapter<SessionAdapter.VH> {
        private final List<SessionLog> data;
        private final SimpleDateFormat sdf = new SimpleDateFormat("MMM d, h:mm a", Locale.getDefault());

        SessionAdapter(List<SessionLog> data) { this.data = data; }

        @Override
        public VH onCreateViewHolder(ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_session, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(VH h, int pos) {
            SessionLog s = data.get(pos);
            h.tvReason.setText(s.reason);
            h.tvTime.setText(sdf.format(new Date(s.startTimeMs)));
            int actual = s.actualMinutes();
            String duration = (actual > 0)
                ? actual + " min (planned " + s.plannedMinutes + ")"
                : s.plannedMinutes + " min planned";
            h.tvDuration.setText(duration);
            if (s.next != null && !s.next.isEmpty()) {
                h.tvNext.setVisibility(View.VISIBLE);
                h.tvNext.setText("→ " + s.next);
            } else {
                h.tvNext.setVisibility(View.GONE);
            }
        }

        @Override public int getItemCount() { return data.size(); }

        static class VH extends RecyclerView.ViewHolder {
            TextView tvReason, tvTime, tvDuration, tvNext;
            VH(View v) {
                super(v);
                tvReason   = v.findViewById(R.id.tvSessionReason);
                tvTime     = v.findViewById(R.id.tvSessionTime);
                tvDuration = v.findViewById(R.id.tvSessionDuration);
                tvNext     = v.findViewById(R.id.tvSessionNext);
            }
        }
    }
}
