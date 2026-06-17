package com.intentguard.app;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import androidx.core.app.NotificationCompat;

public class MonitorService extends Service {

    public static boolean isRunning = false;

    private static final String INSTAGRAM_PACKAGE = "com.instagram.android";
    private static final String CHANNEL_ID = "IntentGuardChannel";
    private static final int POLL_INTERVAL_MS = 500;

    private Handler handler;
    private Runnable pollRunnable;
    private String lastForegroundApp = "";

    // State tracking
    public static boolean intentConfirmed = false;
    public static long sessionEndTime = 0;
    public static String sessionReason = "";
    public static String sessionNext = "";
    public static boolean countdownShown = false;
    private static final long COUNTDOWN_WARN_MS = 60_000; // 60 seconds warning

    @Override
    public void onCreate() {
        super.onCreate();
        isRunning = true;
        createNotificationChannel();
        startForeground(1, buildNotification());

        handler = new Handler(Looper.getMainLooper());
        pollRunnable = this::checkForegroundApp;
        handler.post(pollRunnable);
    }

    private void checkForegroundApp() {
        String foreground = getForegroundApp();

        if (foreground != null && !foreground.equals(lastForegroundApp)) {
            lastForegroundApp = foreground;

            if (INSTAGRAM_PACKAGE.equals(foreground)) {
                // Instagram just came to foreground
                if (!intentConfirmed) {
                    // Show intent gate overlay
                    showIntentOverlay();
                } else {
                    // Already confirmed — check if timer expired
                    if (System.currentTimeMillis() > sessionEndTime) {
                        intentConfirmed = false;
                        showIntentOverlay();
                    }
                }
            } else if (!INSTAGRAM_PACKAGE.equals(foreground)) {
                // Left Instagram — reset confirmation so next open triggers gate again
                if (intentConfirmed && System.currentTimeMillis() > sessionEndTime) {
                    intentConfirmed = false;
                }
                // If they left before time expired, reset so returning shows gate
                if (!intentConfirmed) {
                    // already reset
                }
            }
        }

        // While Instagram is open and time expired, show done screen
        if (INSTAGRAM_PACKAGE.equals(foreground) && intentConfirmed
                && sessionEndTime > 0
                && System.currentTimeMillis() > sessionEndTime) {
            intentConfirmed = false;
            sessionEndTime = 0;
            countdownShown = false;
            showDoneOverlay();
        }

        // Show countdown warning 60s before expiry
        if (INSTAGRAM_PACKAGE.equals(foreground) && intentConfirmed
                && sessionEndTime > 0 && !countdownShown
                && (sessionEndTime - System.currentTimeMillis()) <= COUNTDOWN_WARN_MS
                && (sessionEndTime - System.currentTimeMillis()) > 0) {
            countdownShown = true;
            showCountdownOverlay();
        }

        handler.postDelayed(pollRunnable, POLL_INTERVAL_MS);
    }

    private void showIntentOverlay() {
        Intent intent = new Intent(this, IntentActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        startActivity(intent);
    }

    private void showCountdownOverlay() {
        Intent intent = new Intent(this, DoneActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        intent.putExtra("mode", "countdown");
        startActivity(intent);
    }

    private void showDoneOverlay() {
        Intent intent = new Intent(this, DoneActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        startActivity(intent);
    }

    private String getForegroundApp() {
        UsageStatsManager usageStatsManager = (UsageStatsManager) getSystemService(Context.USAGE_STATS_SERVICE);
        long now = System.currentTimeMillis();
        UsageEvents usageEvents = usageStatsManager.queryEvents(now - 3000, now);
        UsageEvents.Event event = new UsageEvents.Event();
        String foreground = null;
        while (usageEvents.hasNextEvent()) {
            usageEvents.getNextEvent(event);
            if (event.getEventType() == UsageEvents.Event.MOVE_TO_FOREGROUND) {
                foreground = event.getPackageName();
            }
        }
        return foreground;
    }

    private void createNotificationChannel() {
        NotificationChannel channel = new NotificationChannel(
            CHANNEL_ID,
            "IntentGuard Monitor",
            NotificationManager.IMPORTANCE_LOW
        );
        channel.setDescription("Monitors app launches to prompt intentional use");
        NotificationManager manager = getSystemService(NotificationManager.class);
        manager.createNotificationChannel(channel);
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
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        isRunning = false;
        if (handler != null) handler.removeCallbacks(pollRunnable);
    }
}
