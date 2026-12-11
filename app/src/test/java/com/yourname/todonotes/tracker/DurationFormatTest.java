package com.yourname.todonotes.tracker;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class DurationFormatTest {
    private static final long M = 60_000L;
    private static final long H = 60 * M;

    @Test
    public void compactShowsHoursAndMinutes() {
        assertEquals("0m", DurationFormat.compact(0));
        assertEquals("0m", DurationFormat.compact(59_999));
        assertEquals("1m", DurationFormat.compact(M));
        assertEquals("45m", DurationFormat.compact(45 * M));
        assertEquals("3h", DurationFormat.compact(3 * H));
        assertEquals("2h 30m", DurationFormat.compact(2 * H + 30 * M + 59_000));
        assertEquals("25h 1m", DurationFormat.compact(25 * H + M));
        assertEquals("0m", DurationFormat.compact(-5 * M));
    }

    @Test
    public void compactRoundedUpCountsAStartedMinute() {
        assertEquals("0m", DurationFormat.compactRoundedUp(0));
        assertEquals("1m", DurationFormat.compactRoundedUp(1));
        assertEquals("1m", DurationFormat.compactRoundedUp(M));
        assertEquals("2m", DurationFormat.compactRoundedUp(M + 1));
        assertEquals("1h", DurationFormat.compactRoundedUp(59 * M + 1));
    }

    @Test
    public void clockShowsHoursMinutesSeconds() {
        assertEquals("0:00:00", DurationFormat.clock(0));
        assertEquals("0:00:59", DurationFormat.clock(59_999));
        assertEquals("1:02:03", DurationFormat.clock(H + 2 * M + 3_000));
        assertEquals("10:00:00", DurationFormat.clock(10 * H));
        assertEquals("0:00:00", DurationFormat.clock(-1));
    }
}
