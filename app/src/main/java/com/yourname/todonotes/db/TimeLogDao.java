package com.yourname.todonotes.db;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import com.yourname.todonotes.model.TimeLog;
import java.util.List;

@Dao
public interface TimeLogDao {
    /** The session whose timer is running, if any (there is at most one). */
    @Query("SELECT * FROM time_logs WHERE endTime = 0 ORDER BY startTime DESC LIMIT 1")
    TimeLog getRunning();

    /** Sessions that overlap [from, to), running ones included, oldest first. */
    @Query("SELECT * FROM time_logs WHERE startTime < :to AND (endTime = 0 OR endTime > :from) "
            + "ORDER BY startTime ASC, id ASC")
    List<TimeLog> getOverlapping(long from, long to);

    @Query("SELECT * FROM time_logs WHERE id = :id")
    TimeLog getById(int id);

    @Query("SELECT COUNT(*) FROM time_logs WHERE activityId = :activityId")
    int countForActivity(int activityId);

    @Query("DELETE FROM time_logs WHERE activityId = :activityId")
    void deleteForActivity(int activityId);

    @Insert
    long insert(TimeLog timeLog);

    @Update
    void update(TimeLog timeLog);

    @Delete
    void delete(TimeLog timeLog);
}
