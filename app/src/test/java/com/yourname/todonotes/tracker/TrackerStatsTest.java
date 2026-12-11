package com.yourname.todonotes.tracker;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.yourname.todonotes.model.ActivityType;
import com.yourname.todonotes.model.TimeLog;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.Before;
import org.junit.Test;

public class TrackerStatsTest {
    private static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");
    private static final long M = 60_000L;
    private static final long H = 60 * M;
    private static final long GOAL = 4 * H;
    private static final int STUDY = 1;
    private static final int SLEEP = 2;
    private static final int GOSSIP = 3;
    /** A Monday. */
    private static final LocalDate MON = LocalDate.of(2026, 12, 7);

    private final Map<Integer, ActivityType> activities = new HashMap<>();

    @Before
    public void setUp() {
        activities.put(STUDY, activity(STUDY, "Study", ActivityKind.PRODUCTIVE));
        activities.put(SLEEP, activity(SLEEP, "Sleep", ActivityKind.NEUTRAL));
        activities.put(GOSSIP, activity(GOSSIP, "Gossip", ActivityKind.WASTED));
    }

    // ---- dailyTotals ----

    @Test
    public void sessionCrossingMidnightIsSplitBetweenTheTwoDays() {
        long start = at(MON, 23, 0);
        long end = at(MON.plusDays(1), 7, 0);

        Map<LocalDate, DayTotals> totals = totals(end, log(SLEEP, start, end));

        assertEquals(1 * H, totals.get(MON).getActivityMs(SLEEP));
        assertEquals(7 * H, totals.get(MON.plusDays(1)).getActivityMs(SLEEP));
        assertEquals(1 * H, totals.get(MON).getNeutralMs());
        assertEquals(0, totals.get(MON).getProductiveMs());
    }

    @Test
    public void sessionLongerThanADayFillsEveryDayItTouches() {
        long start = at(MON, 22, 0);
        long end = at(MON.plusDays(2), 2, 0);

        Map<LocalDate, DayTotals> totals = totals(end, log(STUDY, start, end));

        assertEquals(2 * H, totals.get(MON).getProductiveMs());
        assertEquals(24 * H, totals.get(MON.plusDays(1)).getProductiveMs());
        assertEquals(2 * H, totals.get(MON.plusDays(2)).getProductiveMs());
        assertEquals(3, totals.size());
    }

    @Test
    public void runningSessionCountsUpToNow() {
        long now = at(MON, 10, 30);

        Map<LocalDate, DayTotals> totals = totals(now, log(STUDY, at(MON, 9, 0), 0));

        assertEquals(90 * M, totals.get(MON).getProductiveMs());
    }

    @Test
    public void timeIsAddedUpPerKindAndPerActivity() {
        long now = at(MON, 23, 59);

        Map<LocalDate, DayTotals> totals = totals(now,
                log(STUDY, at(MON, 9, 0), at(MON, 11, 0)),
                log(GOSSIP, at(MON, 11, 0), at(MON, 11, 45)),
                log(STUDY, at(MON, 14, 0), at(MON, 15, 30)),
                log(SLEEP, at(MON, 0, 0), at(MON, 6, 0)));

        DayTotals day = totals.get(MON);
        assertEquals(3 * H + 30 * M, day.getProductiveMs());
        assertEquals(45 * M, day.getWastedMs());
        assertEquals(6 * H, day.getNeutralMs());
        assertEquals(3 * H + 30 * M, day.getActivityMs(STUDY));
        assertEquals(10 * H + 15 * M, day.getTotalMs());
        assertEquals(3, day.getActivityTotals().size());
    }

    @Test
    public void sessionsOfDeletedActivitiesAndEmptySessionsAreIgnored() {
        long now = at(MON, 20, 0);

        Map<LocalDate, DayTotals> totals = totals(now,
                log(99, at(MON, 9, 0), at(MON, 10, 0)),
                log(STUDY, at(MON, 12, 0), at(MON, 12, 0)));

        assertTrue(totals.isEmpty());
    }

    @Test
    public void dayWithAnExtraHourOnClockChangeIsSplitAtTheRealMidnight() {
        ZoneId london = ZoneId.of("Europe/London");
        // UK clocks go back on Sunday 25 October 2026, so that day lasts 25 hours.
        LocalDate day = LocalDate.of(2026, 10, 25);
        long start = TrackerStats.startOfDay(day, london);
        long end = TrackerStats.startOfDay(day.plusDays(1), london) + 2 * H;

        Map<LocalDate, DayTotals> totals = TrackerStats.dailyTotals(
                Collections.singletonList(log(SLEEP, start, end)), activities, end, london);

        assertEquals(25 * H, totals.get(day).getNeutralMs());
        assertEquals(2 * H, totals.get(day.plusDays(1)).getNeutralMs());
    }

    // ---- level ----

    @Test
    public void levelGrowsWithTheShareOfTheGoal() {
        assertEquals(HeatLevel.NONE, TrackerStats.level(null, GOAL, true));
        assertEquals(HeatLevel.LEVEL_1, TrackerStats.level(day(30 * M, 0, 0), GOAL, true));
        assertEquals(HeatLevel.LEVEL_2, TrackerStats.level(day(1 * H, 0, 0), GOAL, true));
        assertEquals(HeatLevel.LEVEL_3, TrackerStats.level(day(2 * H, 0, 0), GOAL, true));
        assertEquals(HeatLevel.LEVEL_3, TrackerStats.level(day(3 * H + 59 * M, 0, 0), GOAL, true));
        assertEquals(HeatLevel.LEVEL_4, TrackerStats.level(day(4 * H, 0, 0), GOAL, true));
        assertEquals(HeatLevel.LEVEL_4, TrackerStats.level(day(9 * H, 0, 0), GOAL, false));
    }

    @Test
    public void moreTimeWastedThanFocusedIsABadDay() {
        assertEquals(HeatLevel.BAD, TrackerStats.level(day(1 * H, 2 * H, 0), GOAL, true));
        assertEquals(HeatLevel.BAD, TrackerStats.level(day(1 * H, 2 * H, 0), GOAL, false));
        // Even when the goal was reached.
        assertEquals(HeatLevel.BAD, TrackerStats.level(day(5 * H, 6 * H, 0), GOAL, true));
        // Equal is not "more".
        assertEquals(HeatLevel.LEVEL_2, TrackerStats.level(day(1 * H, 1 * H, 0), GOAL, true));
    }

    @Test
    public void finishedDayWithNothingProductiveIsBadButTodayIsNotYet() {
        DayTotals onlySleep = day(0, 0, 8 * H);

        assertEquals(HeatLevel.BAD, TrackerStats.level(onlySleep, GOAL, true));
        assertEquals(HeatLevel.NONE, TrackerStats.level(onlySleep, GOAL, false));
    }

    @Test
    public void goalDayNeedsTheGoalAndNotMoreWasted() {
        assertTrue(TrackerStats.isGoalDay(day(4 * H, 1 * H, 0), GOAL));
        assertFalse(TrackerStats.isGoalDay(day(3 * H, 0, 0), GOAL));
        assertFalse(TrackerStats.isGoalDay(day(5 * H, 6 * H, 0), GOAL));
        assertFalse(TrackerStats.isGoalDay(null, GOAL));
    }

    // ---- streaks ----

    @Test
    public void todayDoesNotBreakTheStreakBeforeItsGoalIsReached() {
        Map<LocalDate, DayTotals> totals = days(
                MON, day(4 * H, 0, 0),
                MON.plusDays(1), day(5 * H, 0, 0),
                MON.plusDays(2), day(4 * H, 0, 0),
                MON.plusDays(3), day(1 * H, 0, 0));

        assertEquals(3, TrackerStats.currentStreak(totals, MON.plusDays(3), GOAL));
    }

    @Test
    public void todayCountsOnceItsGoalIsReached() {
        Map<LocalDate, DayTotals> totals = days(
                MON, day(4 * H, 0, 0),
                MON.plusDays(1), day(4 * H, 0, 0));

        assertEquals(2, TrackerStats.currentStreak(totals, MON.plusDays(1), GOAL));
    }

    @Test
    public void aMissedDayBreaksTheStreak() {
        Map<LocalDate, DayTotals> totals = days(
                MON, day(4 * H, 0, 0),
                MON.plusDays(1), day(1 * H, 0, 0),
                MON.plusDays(2), day(4 * H, 0, 0));

        assertEquals(1, TrackerStats.currentStreak(totals, MON.plusDays(3), GOAL));
        assertEquals(0, TrackerStats.currentStreak(totals, MON.plusDays(4), GOAL));
    }

    @Test
    public void bestStreakIsTheLongestRun() {
        Map<LocalDate, DayTotals> totals = days(
                MON, day(4 * H, 0, 0),
                MON.plusDays(1), day(4 * H, 0, 0),
                MON.plusDays(2), day(0, 3 * H, 0),
                MON.plusDays(3), day(4 * H, 0, 0),
                MON.plusDays(4), day(4 * H, 0, 0),
                MON.plusDays(5), day(4 * H, 0, 0));

        assertEquals(3, TrackerStats.bestStreak(totals, MON, MON.plusDays(6), GOAL));
        assertEquals(2, TrackerStats.bestStreak(totals, MON, MON.plusDays(2), GOAL));
    }

    // ---- heatmap range ----

    @Test
    public void heatmapStartsOnAMondayAndEndsWithThisWeek() {
        LocalDate thursday = LocalDate.of(2026, 12, 10);
        LocalDate start = TrackerStats.heatmapStart(thursday, TrackerStats.HEATMAP_WEEKS);

        assertEquals(DayOfWeek.MONDAY, start.getDayOfWeek());
        assertEquals(MON.minusWeeks(52), start);
        assertEquals(52, (thursday.toEpochDay() - start.toEpochDay()) / 7);
        assertEquals(MON.minusWeeks(52), TrackerStats.heatmapStart(MON, 53));
        assertEquals(MON.minusWeeks(52), TrackerStats.heatmapStart(MON.plusDays(6), 53));
    }

    // ---- motivation ----

    @Test
    public void motivationCallsOutWastedTime() {
        String text = TrackerStats.motivation(day(1 * H, 2 * H, 0), null, GOAL, 0);

        assertTrue(text, text.startsWith("😬 2h wasted today"));
    }

    @Test
    public void motivationCelebratesTheGoalAndTheStreak() {
        assertTrue(TrackerStats.motivation(day(4 * H, 0, 0), null, GOAL, 1).contains("Goal hit: 4h"));
        assertTrue(TrackerStats.motivation(day(4 * H, 0, 0), null, GOAL, 5).contains("5 days in a row"));
    }

    @Test
    public void motivationCountsDownToTheGoalRoundingUp() {
        assertTrue(TrackerStats.motivation(day(3 * H, 0, 0), null, GOAL, 0).contains("1h more focus"));
        String almost = TrackerStats.motivation(day(4 * H - 30_000L, 0, 0), null, GOAL, 0);
        assertTrue(almost, almost.contains("1m more focus"));
    }

    @Test
    public void motivationWithNothingDoneYetLooksAtYesterday() {
        assertTrue(TrackerStats.motivation(null, day(0, 0, 8 * H), GOAL, 0)
                .startsWith("Yesterday was a bad day"));
        assertTrue(TrackerStats.motivation(null, day(4 * H, 0, 0), GOAL, 0)
                .contains("don't break the chain"));
        assertTrue(TrackerStats.motivation(day(0, 0, 7 * H), null, GOAL, 0)
                .contains("Nothing productive yet today"));
    }

    // ---- helpers ----

    private static ActivityType activity(int id, String name, int kind) {
        ActivityType activity = new ActivityType(name, null, kind, 0, 0);
        activity.setId(id);
        return activity;
    }

    private static long at(LocalDate day, int hour, int minute) {
        return day.atTime(hour, minute).atZone(ZONE).toInstant().toEpochMilli();
    }

    private static TimeLog log(int activityId, long start, long end) {
        return new TimeLog(activityId, start, end);
    }

    private Map<LocalDate, DayTotals> totals(long now, TimeLog... logs) {
        return TrackerStats.dailyTotals(new ArrayList<>(Arrays.asList(logs)), activities, now, ZONE);
    }

    private static DayTotals day(long productive, long wasted, long neutral) {
        DayTotals day = new DayTotals(MON);
        day.add(STUDY, ActivityKind.PRODUCTIVE, productive);
        day.add(GOSSIP, ActivityKind.WASTED, wasted);
        day.add(SLEEP, ActivityKind.NEUTRAL, neutral);
        return day;
    }

    private static Map<LocalDate, DayTotals> days(Object... dateThenTotals) {
        Map<LocalDate, DayTotals> map = new HashMap<>();
        for (int i = 0; i < dateThenTotals.length; i += 2) {
            map.put((LocalDate) dateThenTotals[i], (DayTotals) dateThenTotals[i + 1]);
        }
        return map;
    }

    @Test
    public void emptyDayHasNoLogs() {
        DayTotals empty = new DayTotals(MON);
        assertFalse(empty.hasLogs());
        assertEquals(0, empty.getActivityMs(STUDY));
        assertNull(totals(at(MON, 12, 0)).get(MON));
        List<TimeLog> none = Collections.emptyList();
        assertTrue(TrackerStats.dailyTotals(none, activities, 0, ZONE).isEmpty());
    }
}
