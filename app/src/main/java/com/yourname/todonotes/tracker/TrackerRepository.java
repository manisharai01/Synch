package com.yourname.todonotes.tracker;

import androidx.annotation.Nullable;
import com.yourname.todonotes.db.AppDatabase;
import com.yourname.todonotes.model.ActivityType;
import com.yourname.todonotes.model.TimeLog;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Reads and changes the tracker's activities and sessions. One timer runs at a time. */
public class TrackerRepository {
    /** Colours given in turn to activities you add yourself. */
    static final int[] PALETTE = {
            0xFF3949AB, 0xFF8E24AA, 0xFF00ACC1, 0xFF6D4C41,
            0xFFC0CA33, 0xFFD81B60, 0xFF546E7A, 0xFF43A047
    };

    /** What a tap did, kept so that it can be undone. */
    public static final class Change {
        /** The session that was running and got stopped, if any. */
        @Nullable
        public final TimeLog stopped;
        /** The session that got started, if any. */
        @Nullable
        public final TimeLog started;

        Change(@Nullable TimeLog stopped, @Nullable TimeLog started) {
            this.stopped = stopped;
            this.started = started;
        }
    }

    private final AppDatabase db;

    public TrackerRepository(AppDatabase db) {
        this.db = db;
    }

    public List<ActivityType> getActivities() {
        return db.activityTypeDao().getAll();
    }

    public static Map<Integer, ActivityType> byId(List<ActivityType> activities) {
        Map<Integer, ActivityType> map = new LinkedHashMap<>();
        for (ActivityType activity : activities) {
            map.put(activity.getId(), activity);
        }
        return map;
    }

    @Nullable
    public TimeLog getRunning() {
        return db.timeLogDao().getRunning();
    }

    /** Sessions overlapping [from, to), oldest first. */
    public List<TimeLog> getLogs(long from, long to) {
        return db.timeLogDao().getOverlapping(from, to);
    }

    /**
     * What tapping an activity does: stops whatever timer is running, then starts this
     * activity's timer, unless it was this activity's timer that was running.
     */
    public Change toggle(int activityId, long now) {
        return db.runInTransaction(() -> {
            TimeLog running = db.timeLogDao().getRunning();
            if (running != null) {
                running.setEndTime(Math.max(now, running.getStartTime()));
                db.timeLogDao().update(running);
                if (running.getActivityId() == activityId) {
                    return new Change(running, null);
                }
            }
            TimeLog started = new TimeLog(activityId, now, 0);
            started.setId((int) db.timeLogDao().insert(started));
            return new Change(running, started);
        });
    }

    /** Stops the running timer. Returns what changed, or null if no timer was running. */
    @Nullable
    public Change stopRunning(long now) {
        return db.runInTransaction(() -> {
            TimeLog running = db.timeLogDao().getRunning();
            if (running == null) {
                return null;
            }
            running.setEndTime(Math.max(now, running.getStartTime()));
            db.timeLogDao().update(running);
            return new Change(running, null);
        });
    }

    /** Takes back a {@link #toggle} or {@link #stopRunning}: the stopped timer runs on. */
    public void undo(Change change) {
        db.runInTransaction(() -> {
            if (change.started != null) {
                db.timeLogDao().delete(change.started);
            }
            if (change.stopped != null && db.timeLogDao().getRunning() == null) {
                change.stopped.setEndTime(0);
                db.timeLogDao().update(change.stopped);
            }
        });
    }

    /** Adds the session, or saves changes to it if it already exists. */
    public void saveLog(TimeLog log) {
        if (log.getId() == 0) {
            log.setId((int) db.timeLogDao().insert(log));
        } else {
            db.timeLogDao().update(log);
        }
    }

    public void deleteLog(TimeLog log) {
        db.timeLogDao().delete(log);
    }

    /** Adds the activity (with the next free colour and place) or saves changes to it. */
    public void saveActivity(ActivityType activity) {
        db.runInTransaction(() -> {
            if (activity.getId() == 0) {
                if (activity.getColor() == 0) {
                    int count = db.activityTypeDao().count();
                    activity.setColor(PALETTE[count % PALETTE.length]);
                }
                activity.setSortOrder(db.activityTypeDao().nextSortOrder());
                activity.setId((int) db.activityTypeDao().insert(activity));
            } else {
                db.activityTypeDao().update(activity);
            }
        });
    }

    public int countLogs(int activityId) {
        return db.timeLogDao().countForActivity(activityId);
    }

    /** Deletes the activity and every session logged for it. */
    public void deleteActivity(ActivityType activity) {
        db.runInTransaction(() -> {
            db.timeLogDao().deleteForActivity(activity.getId());
            db.activityTypeDao().delete(activity);
        });
    }
}
