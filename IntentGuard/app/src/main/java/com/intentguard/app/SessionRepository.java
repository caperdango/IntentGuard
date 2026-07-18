package com.intentguard.app;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

public class SessionRepository {
    private static final String PREFS = "intentguard_sessions";
    private static final String KEY   = "sessions";
    private static final int MAX_SESSIONS = 200;

    public static void save(Context ctx, SessionLog log) {
        SharedPreferences prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        List<SessionLog> all = load(ctx);
        all.add(log);
        if (all.size() > MAX_SESSIONS) all = all.subList(all.size() - MAX_SESSIONS, all.size());
        JSONArray arr = new JSONArray();
        for (SessionLog s : all) arr.put(toJson(s));
        prefs.edit().putString(KEY, arr.toString()).apply();
    }

    public static List<SessionLog> load(Context ctx) {
        SharedPreferences prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        List<SessionLog> result = new ArrayList<>();
        String raw = prefs.getString(KEY, "[]");
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) result.add(fromJson(arr.getJSONObject(i)));
        } catch (JSONException ignored) {}
        return result;
    }

    private static JSONObject toJson(SessionLog s) {
        JSONObject o = new JSONObject();
        try {
            o.put("reason", s.reason);
            o.put("next", s.next);
            o.put("planned", s.plannedMinutes);
            o.put("start", s.startTimeMs);
            o.put("end", s.endTimeMs);
        } catch (JSONException ignored) {}
        return o;
    }

    private static SessionLog fromJson(JSONObject o) throws JSONException {
        SessionLog s = new SessionLog(
            o.optString("reason"),
            o.optString("next"),
            o.optInt("planned"),
            o.optLong("start")
        );
        s.endTimeMs = o.optLong("end");
        return s;
    }
}
