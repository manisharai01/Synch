package com.yourname.todonotes.db;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;
import com.yourname.todonotes.model.NoteItem;
import java.util.List;

@Dao
public interface NoteDao {
    /** How many notes sit directly under {@code parentId}. */
    class ChildCount {
        public int parentId;
        public int count;
    }

    @Query("SELECT * FROM note_items WHERE parentId = -1 ORDER BY orderIndex ASC, id ASC")
    List<NoteItem> getRootNotes();

    @Query("SELECT * FROM note_items WHERE parentId = :parentId ORDER BY orderIndex ASC, id ASC")
    List<NoteItem> getChildNotes(int parentId);

    @Query("SELECT * FROM note_items ORDER BY modifiedAt DESC")
    List<NoteItem> getAllNotes();

    @Query("SELECT * FROM note_items WHERE id = :id")
    NoteItem getNoteById(int id);

    @Query("SELECT COUNT(*) FROM note_items WHERE parentId = :parentId")
    int countChildren(int parentId);

    @Query("SELECT parentId, COUNT(*) AS count FROM note_items GROUP BY parentId")
    List<ChildCount> getChildCounts();

    @Insert
    long insertNote(NoteItem noteItem);

    @Update
    void updateNote(NoteItem noteItem);

    @Delete
    void deleteNote(NoteItem noteItem);

    @Query("DELETE FROM note_items WHERE id = :id")
    void deleteNoteById(int id);

    @Query("UPDATE note_items SET orderIndex = :newIndex WHERE id = :id")
    void updateNoteOrder(int id, int newIndex);
}
