package com.yourname.todonotes.tracker;

/** How an activity's time is judged. Stored in {@code activity_types.kind}. */
public final class ActivityKind {
    /** Counts toward the daily goal and turns the day green: study, work... */
    public static final int PRODUCTIVE = 0;
    /** Tracked but neither good nor bad: sleep, food... */
    public static final int NEUTRAL = 1;
    /** Counts against you: gossip, scrolling... More of it than productive time makes a bad day. */
    public static final int WASTED = 2;

    private ActivityKind() {
    }

    public static String label(int kind) {
        switch (kind) {
            case PRODUCTIVE:
                return "Productive";
            case WASTED:
                return "Time-waster";
            default:
                return "Neutral";
        }
    }
}
