package com.yourname.todonotes.tracker;

import androidx.annotation.Nullable;
import com.yourname.todonotes.model.ActivityType;
import com.yourname.todonotes.model.TimeLog;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The tracker's arithmetic: per-day totals, heatmap colours, streaks and the daily nudge. */
public final class TrackerStats {
    /** The heatmap shows a year, like GitHub's: 53 week columns ending with this week. */
    public static final int HEATMAP_WEEKS = 53;

    private TrackerStats() {
    }

    /**
     * Adds up logged time per calendar day in {@code zone}. A session that crosses midnight is
     * split, so each day gets only the part that happened on it (a 23:00-07:00 sleep gives
     * 1h to the first day and 7h to the next). A running session counts up to {@code now}.
     * Sessions of activities missing from {@code activities} are skipped.
     */
    public static Map<LocalDate, DayTotals> dailyTotals(List<TimeLog> logs,
            Map<Integer, ActivityType> activities, long now, ZoneId zone) {
        Map<LocalDate, DayTotals> totals = new HashMap<>();
        for (TimeLog log : logs) {
            ActivityType activity = activities.get(log.getActivityId());
            if (activity == null) {
                continue;
            }
            long start = log.getStartTime();
            long end = log.endOr(now);
            LocalDate day = Instant.ofEpochMilli(start).atZone(zone).toLocalDate();
            while (start < end) {
                long nextMidnight = startOfDay(day.plusDays(1), zone);
                long pieceEnd = Math.min(end, nextMidnight);
                DayTotals dayTotals = totals.get(day);
                if (dayTotals == null) {
                    dayTotals = new DayTotals(day);
                    totals.put(day, dayTotals);
                }
                dayTotals.add(activity.getId(), activity.getKind(), pieceEnd - start);
                start = pieceEnd;
                day = day.plusDays(1);
            }
        }
        return totals;
    }

    public static long startOfDay(LocalDate day, ZoneId zone) {
        return day.atStartOfDay(zone).toInstant().toEpochMilli();
    }

    /**
     * The heatmap colour of a day. {@code dayIsOver} is false for today: a day that has only
     * just started is not called bad for having no productive time yet.
     */
    public static HeatLevel level(@Nullable DayTotals day, long goalMs, boolean dayIsOver) {
        if (day == null || !day.hasLogs()) {
            return HeatLevel.NONE;
        }
        long productive = day.getProductiveMs();
        if (day.getWastedMs() > productive) {
            return HeatLevel.BAD;
        }
        if (productive == 0) {
            return dayIsOver ? HeatLevel.BAD : HeatLevel.NONE;
        }
        if (productive >= goalMs) {
            return HeatLevel.LEVEL_4;
        }
        if (productive * 2 >= goalMs) {
            return HeatLevel.LEVEL_3;
        }
        if (productive * 4 >= goalMs) {
            return HeatLevel.LEVEL_2;
        }
        return HeatLevel.LEVEL_1;
    }

    /** Goal reached without wasting more than that: the days a streak is made of. */
    public static boolean isGoalDay(@Nullable DayTotals day, long goalMs) {
        return level(day, goalMs, true) == HeatLevel.LEVEL_4;
    }

    /**
     * Goal days in a row up to today. Today only counts once its goal is reached, and until
     * then it does not break the streak either.
     */
    public static int currentStreak(Map<LocalDate, DayTotals> totals, LocalDate today, long goalMs) {
        LocalDate day = isGoalDay(totals.get(today), goalMs) ? today : today.minusDays(1);
        int streak = 0;
        while (isGoalDay(totals.get(day), goalMs)) {
            streak++;
            day = day.minusDays(1);
        }
        return streak;
    }

    /** The longest run of goal days between {@code from} and {@code to}, both included. */
    public static int bestStreak(Map<LocalDate, DayTotals> totals, LocalDate from, LocalDate to,
            long goalMs) {
        int best = 0;
        int run = 0;
        for (LocalDate day = from; !day.isAfter(to); day = day.plusDays(1)) {
            if (isGoalDay(totals.get(day), goalMs)) {
                run++;
                best = Math.max(best, run);
            } else {
                run = 0;
            }
        }
        return best;
    }

    /** Monday of the first column of a heatmap of {@code weeks} weeks ending with today's week. */
    public static LocalDate heatmapStart(LocalDate today, int weeks) {
        LocalDate monday = today.minusDays(today.getDayOfWeek().getValue() - 1);
        return monday.minusWeeks(weeks - 1);
    }

    /** One line that cheers you on, or calls you out. */
    public static String motivation(@Nullable DayTotals today, @Nullable DayTotals yesterday,
            long goalMs, int streak) {
        long productive = today == null ? 0 : today.getProductiveMs();
        long wasted = today == null ? 0 : today.getWastedMs();
        if (wasted > productive) {
            return "😬 " + DurationFormat.compact(wasted)
                    + " wasted today, more than you focused. Switch to something that counts.";
        }
        if (productive >= goalMs) {
            if (streak > 1) {
                return "🎉 Goal hit, " + streak + " days in a row. Keep the streak alive!";
            }
            return "🎉 Goal hit: " + DurationFormat.compact(productive)
                    + " of real focus today.";
        }
        if (productive == 0) {
            HeatLevel yesterdayLevel = level(yesterday, goalMs, true);
            if (yesterdayLevel == HeatLevel.LEVEL_4) {
                return "🔥 You hit your goal yesterday. Start a focus timer and don't break the chain.";
            }
            if (yesterdayLevel == HeatLevel.BAD) {
                return "Yesterday was a bad day. Make today different: start a focus timer.";
            }
            return "⏳ Nothing productive yet today. Start a focus timer.";
        }
        return "💪 " + DurationFormat.compactRoundedUp(goalMs - productive)
                + " more focus to hit today's goal.";
    }
}
