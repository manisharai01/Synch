package com.yourname.todonotes.db;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import com.yourname.todonotes.model.ActivityType;
import java.util.List;

@Dao
public interface ActivityTypeDao {
    @Query("SELECT * FROM activity_types ORDER BY sortOrder ASC, id ASC")
    List<ActivityType> getAll();

    @Query("SELECT * FROM activity_types WHERE id = :id")
    ActivityType getById(int id);

    @Query("SELECT COUNT(*) FROM activity_types")
    int count();

    @Query("SELECT COALESCE(MAX(sortOrder), -1) + 1 FROM activity_types")
    int nextSortOrder();

    @Insert
    long insert(ActivityType activityType);

    @Update
    void update(ActivityType activityType);

    @Delete
    void delete(ActivityType activityType);
}
