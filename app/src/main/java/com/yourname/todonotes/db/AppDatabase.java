package com.yourname.todonotes.db;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import android.content.Context;
import com.yourname.todonotes.model.TodoItem;
import com.yourname.todonotes.model.IdeaItem;
import com.yourname.todonotes.model.NoteItem;

@Database(
    entities = {TodoItem.class, IdeaItem.class, NoteItem.class},
    version = 1,
    exportSchema = false
)
public abstract class AppDatabase extends RoomDatabase {
    
    private static AppDatabase INSTANCE;
    
    public abstract TodoDao todoDao();
    public abstract IdeaDao ideaDao();
    public abstract NoteDao noteDao();
    
    public static synchronized AppDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            INSTANCE = Room.databaseBuilder(
                context.getApplicationContext(),
                AppDatabase.class,
                "todonotes_database"
            ).allowMainThreadQueries().build();
        }
        return INSTANCE;
    }
}