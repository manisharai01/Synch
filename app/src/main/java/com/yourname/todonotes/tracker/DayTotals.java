package com.yourname.todonotes.tracker;

import java.time.LocalDate;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/** How much time one calendar day got, per kind and per activity. */
public final class DayTotals {
    private final LocalDate date;
    private long productiveMs;
    private long neutralMs;
    private long wastedMs;
    private final Map<Integer, Long> activityMs = new HashMap<>();

    public DayTotals(LocalDate date) {
        this.date = date;
    }

    public void add(int activityId, int kind, long ms) {
        if (ms <= 0) {
            return;
        }
        if (kind == ActivityKind.PRODUCTIVE) {
            productiveMs += ms;
        } else if (kind == ActivityKind.WASTED) {
            wastedMs += ms;
        } else {
            neutralMs += ms;
        }
        Long old = activityMs.get(activityId);
        activityMs.put(activityId, old == null ? ms : old + ms);
    }

    public LocalDate getDate() {
        return date;
    }

    public long getProductiveMs() {
        return productiveMs;
    }

    public long getNeutralMs() {
        return neutralMs;
    }

    public long getWastedMs() {
        return wastedMs;
    }

    public long getTotalMs() {
        return productiveMs + neutralMs + wastedMs;
    }

    public boolean hasLogs() {
        return getTotalMs() > 0;
    }

    public long getActivityMs(int activityId) {
        Long ms = activityMs.get(activityId);
        return ms == null ? 0 : ms;
    }

    /** Activity id to milliseconds, for every activity with time on this day. */
    public Map<Integer, Long> getActivityTotals() {
        return Collections.unmodifiableMap(activityMs);
    }
}
