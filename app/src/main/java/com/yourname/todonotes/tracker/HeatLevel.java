package com.yourname.todonotes.tracker;

/** The colour of one day in the heatmap. */
public enum HeatLevel {
    /** Nothing logged (or, for today, nothing productive yet). */
    NONE,
    /** More time wasted than productive, or a finished day with no productive time at all. */
    BAD,
    /** Productive time below a quarter of the goal. */
    LEVEL_1,
    /** At least a quarter of the goal. */
    LEVEL_2,
    /** At least half of the goal. */
    LEVEL_3,
    /** Goal reached. These days make up the streak. */
    LEVEL_4
}
