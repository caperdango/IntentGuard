package com.intentguard.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.PixelFormat;
import android.os.CountDownTimer;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.provider.Settings;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.core.app.NotificationCompat;

public class MonitorService extends Service {

    public static boolean isRunning = false;

    private static final String INSTAGRAM_PACKAGE = "com.instagram.android";
    private static final String CHANNEL_ID = "IntentGuardChannel";
    private static final int POLL_INTERVAL_MS = 500;
    private static final long COUNTDOWN_WARN_MS = 60_000;

    private Handler handler;
    private Runnable pollRunnable;
    private String lastForegroundApp = "";

    // Session state
    public static boolean intentConfirmed = false;
    public static long sessionEndTime = 0;
    public static String sessionReason = "";
    public static String sessionNext = "";

    // Countdown timer (lives in the service, reliable)
    private CountDownTimer sessionTimer;
    private CountDownTimer countdownOverlayTimer;

    // WindowManager overlay
    private WindowManager windowManager;
    private View countdownOverlayView;
    private boolean overlayShowing = false;

    // Analytics
    public static SessionLog currentSession = null;

    @Override
    public void onCreate() {
        super.onCreate();
        isRunning = true;
        windowManager = (WindowManager) getSystemService(WINDOW_SERVICE);
        createNotificationChannel();
        startForeground(1, buildNotification());

        handler = new Handler(Looper.getMainLooper());
        pollRunnable = this::checkForegroundApp;
        handler.post(pollRunnable);
    }

    private void checkForegroundApp() {
        String foreground = getForegroundAppCurrent();

        if (foreground != null && !foreground.equals(lastForegroundApp)) {
            String previous = lastForegroundApp;
            lastForegroundApp = foreground;

            if (INSTAGRAM_PACKAGE.equals(foreground)) {
                // Instagram came to foreground
                if (!intentConfirmed) {
                    dismissCountdownOverlay();
                    showIntentOverlay();
                } else if (sessionEndTime > 0 && System.currentTimeMillis() > sessionEndTime) {
                    // Timer already expired while away
                    endSession();
                    showDoneOverlay();
                }
                // else: valid active session, do nothing

            } else if (INSTAGRAM_PACKAGE.equals(previous)) {
                // Left Instagram — dismiss overlay if showing
                dismissCountdownOverlay();
                // Don't reset intentConfirmed here — if they come back within session time, let them in
            }
        }

        handler.postDelayed(pollRunnable, POLL_INTERVAL_MS);
    }

    /** Start a reliable CountDownTimer when session is confirmed from IntentActivity */
    public static MonitorService instance;

    public void startSessionTimer(long durationMs) {
        cancelSessionTimer();

        sessionEndTime = System.currentTimeMillis() + durationMs;
        intentConfirmed = true;

        sessionTimer = new CountDownTimer(durationMs, 500) {
            @Override
            public void onTick(long msUntilFinished) {
                // When 60s left, show countdown overlay (only if Instagram is in foreground)
                if (msUntilFinished <= COUNTDOWN_WARN_MS && !overlayShowing) {
                    if (INSTAGRAM_PACKAGE.equals(lastForegroundApp)) {
                        showCountdownOverlay(msUntilFinished);
                    }
                }
                // Keep overlay timer in sync
                if (overlayShowing && countdownOverlayView != null) {
                    updateCountdownOverlay(msUntilFinished);
                }
            }

            @Override
            public void onFinish() {
                dismissCountdownOverlay();
                endSession();
                if (INSTAGRAM_PACKAGE.equals(lastForegroundApp)) {
                    showDoneOverlay();
                }
                // If not in foreground, they'll see the gate when they return
            }
        }.start();
    }

    private void cancelSessionTimer() {
        if (sessionTimer != null) {
            sessionTimer.cancel();
            sessionTimer = null;
        }
    }

    private void endSession() {
        intentConfirmed = false;
        sessionEndTime = 0;
        cancelSessionTimer();
        // Log the session
        if (currentSession != null) {
            currentSession.endTimeMs = System.currentTimeMillis();
            SessionRepository.save(getApplicationContext(), currentSession);
            currentSession = null;
        }
    }

    // ── WindowManager Overlay ──────────────────────────────────────────────

    private void showCountdownOverlay(long msLeft) {
        if (!Settings.canDrawOverlays(this)) return;
        if (overlayShowing) return;

        LayoutInflater inflater = LayoutInflater.from(this);
        countdownOverlayView = inflater.inflate(R.layout.overlay_countdown, null);

        WindowManager.LayoutParams params = new WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        );
        params.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;

        windowManager.addView(countdownOverlayView, params);
        overlayShowing = true;

        updateCountdownOverlay(msLeft);

        Button btnStay = countdownOverlayView.findViewById(R.id.btnOverlayStay);
        if (btnStay != null) {
            btnStay.setOnClickListener(v -> {
                dismissCountdownOverlay();
                // Extend 5 min, restart timer
                long newDuration = 5 * 60 * 1000L;
                sessionNext = MonitorService.sessionNext;
                startSessionTimer(newDuration);
            });
        }
    }

    private void updateCountdownOverlay(long msLeft) {
        if (countdownOverlayView == null) return;
        TextView tvSecs = countdownOverlayView.findViewById(R.id.tvOverlaySecs);
        ProgressBar pb = countdownOverlayView.findViewById(R.id.overlayProgress);
        if (tvSecs != null) tvSecs.setText(String.valueOf(msLeft / 1000));
        if (pb != null) {
            pb.setMax((int) COUNTDOWN_WARN_MS);
            pb.setProgress((int) msLeft);
        }
    }

    public void dismissCountdownOverlay() {
        if (overlayShowing && countdownOverlayView != null) {
            try { windowManager.removeView(countdownOverlayView); } catch (Exception ignored) {}
            countdownOverlayView = null;
            overlayShowing = false;
        }
    }

    // ── Navigation ────────────────────────────────────────────────────────

    private void showIntentOverlay() {
        Intent intent = new Intent(this, IntentActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        startActivity(intent);
    }

    private void showDoneOverlay() {
        Intent intent = new Intent(this, DoneActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        startActivity(intent);
    }

    // ── Foreground detection ───────────────────────────────────────────────

    /** Returns the most recent foreground app from last 5s — reliable even when app hasn't changed */
    private String getForegroundAppCurrent() {
        UsageStatsManager usm = (UsageStatsManager) getSystemService(Context.USAGE_STATS_SERVICE);
        long now = System.currentTimeMillis();
        UsageEvents events = usm.queryEvents(now - 5000, now);
        UsageEvents.Event event = new UsageEvents.Event();
        String foreground = null;
        while (events.hasNextEvent()) {
            events.getNextEvent(event);
            if (event.getEventType() == UsageEvents.Event.MOVE_TO_FOREGROUND) {
                foreground = event.getPackageName();
            }
        }
        return foreground;
    }

    // ── Notification ──────────────────────────────────────────────────────

    private void createNotificationChannel() {
        NotificationChannel channel = new NotificationChannel(
            CHANNEL_ID, "IntentGuard Monitor", NotificationManager.IMPORTANCE_LOW);
        channel.setDescription("Monitors app launches to prompt intentional use");
        getSystemService(NotificationManager.class).createNotificationChannel(channel);
    }

    private Notification buildNotification() {
        return new NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("IntentGuard active")
            .setContentText("Watching for Instagram")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build();
    }

    @Override
    public IBinder onBind(Intent intent) { return null; }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        instance = this;
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        isRunning = false;
        instance = null;
        cancelSessionTimer();
        dismissCountdownOverlay();
        if (handler != null) handler.removeCallbacks(pollRunnable);
    }
}
