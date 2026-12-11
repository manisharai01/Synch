package com.yourname.todonotes;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import com.yourname.todonotes.db.AppDatabase;
import com.yourname.todonotes.model.ActivityType;
import com.yourname.todonotes.model.TimeLog;
import com.yourname.todonotes.tracker.ActivityKind;
import com.yourname.todonotes.tracker.TrackerRepository;
import java.util.List;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

/** The timer rules against a real (in-memory) database. */
@RunWith(AndroidJUnit4.class)
public class TrackerRepositoryTest {
    private AppDatabase db;
    private TrackerRepository repo;
    private int study;
    private int gossip;

    @Before
    public void setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), AppDatabase.class)
                .allowMainThreadQueries()
                .build();
        repo = new TrackerRepository(db);
        study = add("Study", ActivityKind.PRODUCTIVE);
        gossip = add("Gossip", ActivityKind.WASTED);
    }

    @After
    public void tearDown() {
        db.close();
    }

    @Test
    public void toggleStartsSwitchesAndStops() {
        TrackerRepository.Change start = repo.toggle(study, 1_000);
        assertNull(start.stopped);
        assertNotNull(start.started);
        assertEquals(study, repo.getRunning().getActivityId());

        TrackerRepository.Change change = repo.toggle(gossip, 5_000);
        assertEquals(study, change.stopped.getActivityId());
        assertEquals(5_000, change.stopped.getEndTime());
        assertEquals(gossip, repo.getRunning().getActivityId());

        TrackerRepository.Change stop = repo.toggle(gossip, 9_000);
        assertNull(stop.started);
        assertNull(repo.getRunning());

        List<TimeLog> logs = repo.getLogs(0, Long.MAX_VALUE);
        assertEquals(2, logs.size());
        assertEquals(1_000, logs.get(0).getStartTime());
        assertEquals(5_000, logs.get(0).getEndTime());
        assertEquals(5_000, logs.get(1).getStartTime());
        assertEquals(9_000, logs.get(1).getEndTime());
    }

    @Test
    public void undoOfASwitchResumesTheOldTimer() {
        repo.toggle(study, 1_000);
        TrackerRepository.Change change = repo.toggle(gossip, 5_000);

        repo.undo(change);

        TimeLog running = repo.getRunning();
        assertEquals(study, running.getActivityId());
        assertEquals(1_000, running.getStartTime());
        assertEquals(1, repo.getLogs(0, Long.MAX_VALUE).size());
    }

    @Test
    public void undoNeverLeavesTwoTimersRunning() {
        repo.toggle(study, 1_000);
        TrackerRepository.Change stop = repo.stopRunning(2_000);
        repo.toggle(gossip, 3_000);

        repo.undo(stop);

        List<TimeLog> logs = repo.getLogs(0, Long.MAX_VALUE);
        int running = 0;
        for (TimeLog log : logs) {
            if (log.isRunning()) {
                running++;
            }
        }
        assertEquals(1, running);
        assertEquals(gossip, repo.getRunning().getActivityId());
    }

    @Test
    public void stopWithNothingRunningDoesNothing() {
        assertNull(repo.stopRunning(1_000));
    }

    @Test
    public void overlappingQueryFindsSessionsTouchingTheRange() {
        db.timeLogDao().insert(new TimeLog(study, 100, 200));
        db.timeLogDao().insert(new TimeLog(study, 300, 400));
        db.timeLogDao().insert(new TimeLog(study, 350, 0));

        List<TimeLog> logs = repo.getLogs(150, 320);

        assertEquals(2, logs.size());
        assertEquals(100, logs.get(0).getStartTime());
        assertEquals(300, logs.get(1).getStartTime());
        // The running one counts as reaching into any later range.
        assertEquals(2, repo.getLogs(390, 1_000).size());
    }

    @Test
    public void deletingAnActivityDeletesItsSessions() {
        repo.toggle(study, 1_000);
        repo.toggle(gossip, 2_000);
        repo.stopRunning(3_000);
        ActivityType studyType = db.activityTypeDao().getById(study);
        assertEquals(1, repo.countLogs(study));

        repo.deleteActivity(studyType);

        assertNull(db.activityTypeDao().getById(study));
        List<TimeLog> logs = repo.getLogs(0, Long.MAX_VALUE);
        assertEquals(1, logs.size());
        assertEquals(gossip, logs.get(0).getActivityId());
    }

    @Test
    public void newActivitiesGoLastWithAColour() {
        ActivityType exercise = new ActivityType("Exercise", "🏃", ActivityKind.PRODUCTIVE, 0, 0);
        repo.saveActivity(exercise);

        assertTrue(exercise.getId() > 0);
        assertTrue(exercise.getColor() != 0);
        List<ActivityType> all = repo.getActivities();
        assertEquals("Exercise", all.get(all.size() - 1).getName());
        assertEquals(2, all.get(all.size() - 1).getSortOrder());
    }

    private int add(String name, int kind) {
        int sortOrder = db.activityTypeDao().nextSortOrder();
        return (int) db.activityTypeDao().insert(new ActivityType(name, null, kind, 0xFF000000, sortOrder));
    }
}
