package com.intentguard.app;

public class SessionLog {
    public String reason;
    public String next;
    public int plannedMinutes;
    public long startTimeMs;
    public long endTimeMs; // 0 if session interrupted/still running

    public SessionLog(String reason, String next, int plannedMinutes, long startTimeMs) {
        this.reason = reason;
        this.next = next;
        this.plannedMinutes = plannedMinutes;
        this.startTimeMs = startTimeMs;
        this.endTimeMs = 0;
    }

    public int actualMinutes() {
        if (endTimeMs == 0) return 0;
        return (int) ((endTimeMs - startTimeMs) / 60000);
    }
}
