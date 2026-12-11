package com.yourname.todonotes.db;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import com.yourname.todonotes.model.IdeaItem;
import java.util.List;

@Dao
public interface IdeaDao {
    @Query("SELECT * FROM idea_items ORDER BY createdAt DESC")
    List<IdeaItem> getAllIdeas();

    @Query("SELECT * FROM idea_items WHERE label = :label ORDER BY createdAt DESC")
    List<IdeaItem> getIdeasByLabel(String label);

    @Query("SELECT DISTINCT label FROM idea_items WHERE label IS NOT NULL AND label != '' "
            + "ORDER BY label COLLATE NOCASE")
    List<String> getAllLabels();

    @Insert
    long insertIdea(IdeaItem ideaItem);

    @Update
    void updateIdea(IdeaItem ideaItem);

    @Delete
    void deleteIdea(IdeaItem ideaItem);

    @Query("DELETE FROM idea_items WHERE id = :id")
    void deleteIdeaById(int id);
}