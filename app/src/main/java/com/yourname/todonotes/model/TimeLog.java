package com.yourname.todonotes.model;

import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

/**
 * One timed session of an activity, from a timer or added by hand.
 * Times are epoch milliseconds. {@link #endTime} is 0 while the timer is still running.
 */
@Entity(tableName = "time_logs")
public class TimeLog {
    @PrimaryKey(autoGenerate = true)
    private int id;

    private int activityId;

    private long startTime;

    private long endTime;

    private String note;

    public TimeLog() {
    }

    @Ignore
    public TimeLog(int activityId, long startTime, long endTime) {
        this.activityId = activityId;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    public boolean isRunning() {
        return endTime == 0;
    }

    /** The end time, or {@code now} while the timer is still running. */
    public long endOr(long now) {
        return endTime == 0 ? now : endTime;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getActivityId() {
        return activityId;
    }

    public void setActivityId(int activityId) {
        this.activityId = activityId;
    }

    public long getStartTime() {
        return startTime;
    }

    public void setStartTime(long startTime) {
        this.startTime = startTime;
    }

    public long getEndTime() {
        return endTime;
    }

    public void setEndTime(long endTime) {
        this.endTime = endTime;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }
}
