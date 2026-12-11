package com.yourname.todonotes.tracker;

import android.content.Context;
import android.content.SharedPreferences;

/** The tracker's settings. For now only the daily goal of productive time. */
public final class TrackerSettings {
    public static final int DEFAULT_GOAL_MINUTES = 4 * 60;

    private static final String PREFS = "tracker";
    private static final String KEY_GOAL_MINUTES = "daily_goal_minutes";

    private final SharedPreferences prefs;

    public TrackerSettings(Context context) {
        prefs = context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public int getGoalMinutes() {
        return prefs.getInt(KEY_GOAL_MINUTES, DEFAULT_GOAL_MINUTES);
    }

    public long getGoalMs() {
        return getGoalMinutes() * 60_000L;
    }

    public void setGoalMinutes(int minutes) {
        prefs.edit().putInt(KEY_GOAL_MINUTES, minutes).apply();
    }

    /** Back to the defaults. Used by tests. */
    public void clear() {
        prefs.edit().clear().commit();
    }
}
