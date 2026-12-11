package com.yourname.todonotes.tracker;

import java.util.Locale;

public final class DurationFormat {
    private DurationFormat() {
    }

    /** "2h 30m", "45m", "3h", "0m". Seconds are dropped. */
    public static String compact(long ms) {
        long minutes = Math.max(0, ms) / 60_000L;
        long hours = minutes / 60;
        long rest = minutes % 60;
        if (hours == 0) {
            return rest + "m";
        }
        if (rest == 0) {
            return hours + "h";
        }
        return hours + "h " + rest + "m";
    }

    /** Like {@link #compact}, but a started minute counts: for time still to go. */
    public static String compactRoundedUp(long ms) {
        return compact(ms <= 0 ? 0 : ms + 59_999L);
    }

    /** "1:05:09", for a running timer. */
    public static String clock(long ms) {
        long seconds = Math.max(0, ms) / 1000L;
        return String.format(Locale.US, "%d:%02d:%02d",
                seconds / 3600, (seconds % 3600) / 60, seconds % 60);
    }
}
