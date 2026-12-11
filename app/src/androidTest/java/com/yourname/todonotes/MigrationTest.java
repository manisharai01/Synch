package com.yourname.todonotes;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.database.Cursor;
import androidx.room.Room;
import androidx.room.testing.MigrationTestHelper;
import androidx.sqlite.db.SupportSQLiteDatabase;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import com.yourname.todonotes.db.AppDatabase;
import com.yourname.todonotes.model.ActivityType;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/** People who already use the app must keep their to-dos, ideas and notes when it updates. */
@RunWith(AndroidJUnit4.class)
public class MigrationTest {
    private static final String DB_NAME = "migration-test";

    @Rule
    public MigrationTestHelper helper = new MigrationTestHelper(
            InstrumentationRegistry.getInstrumentation(), AppDatabase.class);

    @Before
    public void deleteOldTestDatabase() {
        ApplicationProvider.getApplicationContext().deleteDatabase(DB_NAME);
    }

    @Test
    public void upgradeFromVersion1KeepsDataAndAddsTheTracker() throws IOException {
        SupportSQLiteDatabase v1 = helper.createDatabase(DB_NAME, 1);
        v1.execSQL("INSERT INTO todo_items (title, description, isCompleted, createdAt) "
                + "VALUES ('Buy milk', 'Two litres', 1, 1000)");
        v1.execSQL("INSERT INTO idea_items (title, content, label, colorCode, createdAt) "
                + "VALUES ('App idea', 'A tracker', 'work', -1, 2000)");
        v1.execSQL("INSERT INTO note_items (title, content, parentId, orderIndex, createdAt, modifiedAt) "
                + "VALUES ('Chapter 1', 'Intro', -1, 0, 3000, 3000)");
        v1.close();

        // Checks the migrated tables against Room's exported version 2 schema.
        SupportSQLiteDatabase v2 = helper.runMigrationsAndValidate(DB_NAME, 2, true, AppDatabase.MIGRATION_1_2);
        try (Cursor cursor = v2.query("SELECT name FROM activity_types ORDER BY sortOrder")) {
            List<String> names = new ArrayList<>();
            while (cursor.moveToNext()) {
                names.add(cursor.getString(0));
            }
            assertEquals(Arrays.asList("Study", "Work", "Sleep", "Eat", "Gossip"), names);
        }
        v2.close();

        Context context = ApplicationProvider.getApplicationContext();
        AppDatabase db = Room.databaseBuilder(context, AppDatabase.class, DB_NAME)
                .addMigrations(AppDatabase.MIGRATION_1_2)
                .allowMainThreadQueries()
                .build();
        try {
            assertEquals("Buy milk", db.todoDao().getAllTodos().get(0).getTitle());
            assertTrue(db.todoDao().getAllTodos().get(0).isCompleted());
            assertEquals("work", db.ideaDao().getAllIdeas().get(0).getLabel());
            assertEquals("Intro", db.noteDao().getRootNotes().get(0).getContent());
            List<ActivityType> activities = db.activityTypeDao().getAll();
            assertEquals(5, activities.size());
            assertEquals("📚", activities.get(0).getEmoji());
            assertEquals(0, db.timeLogDao().getOverlapping(0, Long.MAX_VALUE).size());
        } finally {
            db.close();
        }
    }

    @Test
    public void freshInstallStartsWithTheDefaultActivities() {
        TestData.resetApp();
        List<String> names = new ArrayList<>();
        for (ActivityType activity : TestData.db().activityTypeDao().getAll()) {
            names.add(activity.getName());
        }
        assertEquals(Arrays.asList("Study", "Work", "Sleep", "Eat", "Gossip"), names);
    }
}
