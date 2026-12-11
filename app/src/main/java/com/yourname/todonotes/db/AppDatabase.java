package com.yourname.todonotes.db;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.annotation.VisibleForTesting;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;
import com.yourname.todonotes.model.ActivityType;
import com.yourname.todonotes.model.IdeaItem;
import com.yourname.todonotes.model.NoteItem;
import com.yourname.todonotes.model.TimeLog;
import com.yourname.todonotes.model.TodoItem;

@Database(
    entities = {TodoItem.class, IdeaItem.class, NoteItem.class, ActivityType.class, TimeLog.class},
    version = 2,
    exportSchema = true
)
public abstract class AppDatabase extends RoomDatabase {

    public static final String NAME = "todonotes_database";

    private static AppDatabase INSTANCE;

    public abstract TodoDao todoDao();
    public abstract IdeaDao ideaDao();
    public abstract NoteDao noteDao();
    public abstract ActivityTypeDao activityTypeDao();
    public abstract TimeLogDao timeLogDao();

    /** Version 2 adds the tracker's tables. To-dos, ideas and notes are left as they are. */
    public static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("CREATE TABLE IF NOT EXISTS `activity_types` ("
                    + "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, "
                    + "`emoji` TEXT, `kind` INTEGER NOT NULL, `color` INTEGER NOT NULL, "
                    + "`sortOrder` INTEGER NOT NULL)");
            db.execSQL("CREATE TABLE IF NOT EXISTS `time_logs` ("
                    + "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `activityId` INTEGER NOT NULL, "
                    + "`startTime` INTEGER NOT NULL, `endTime` INTEGER NOT NULL, `note` TEXT)");
            DefaultActivities.insertInto(db);
        }
    };

    /** A brand-new install gets the default activities too. */
    static final RoomDatabase.Callback SEED_NEW_DATABASE = new RoomDatabase.Callback() {
        @Override
        public void onCreate(@NonNull SupportSQLiteDatabase db) {
            DefaultActivities.insertInto(db);
        }
    };

    public static synchronized AppDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            INSTANCE = Room.databaseBuilder(
                context.getApplicationContext(),
                AppDatabase.class,
                NAME
            )
                .addMigrations(MIGRATION_1_2)
                .addCallback(SEED_NEW_DATABASE)
                .allowMainThreadQueries()
                .build();
        }
        return INSTANCE;
    }

    /**
     * Tests only: closes the database, keeping the file, so the next getInstance() reads it back
     * from storage as it would after the app was closed.
     */
    @VisibleForTesting
    public static synchronized void closeForTests() {
        if (INSTANCE != null) {
            INSTANCE.close();
            INSTANCE = null;
        }
    }

    /** Tests only: closes and deletes the database so the next getInstance() starts empty. */
    @VisibleForTesting
    public static synchronized void resetForTests(Context context) {
        closeForTests();
        context.getApplicationContext().deleteDatabase(NAME);
    }
}
