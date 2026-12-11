package com.yourname.todonotes;

import static androidx.test.espresso.Espresso.onData;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.longClick;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.action.ViewActions.typeText;
import static androidx.test.espresso.assertion.ViewAssertions.doesNotExist;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.RootMatchers.isPlatformPopup;
import static androidx.test.espresso.matcher.ViewMatchers.isAssignableFrom;
import static androidx.test.espresso.matcher.ViewMatchers.isChecked;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.isEnabled;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.instanceOf;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;

import android.view.View;
import android.widget.DatePicker;
import android.widget.TimePicker;
import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import com.yourname.todonotes.model.ActivityType;
import com.yourname.todonotes.model.TimeLog;
import com.yourname.todonotes.tracker.ActivityKind;
import com.yourname.todonotes.tracker.HeatLevel;
import com.yourname.todonotes.tracker.TrackerSettings;
import com.yourname.todonotes.ui.HeatmapView;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import org.hamcrest.Matcher;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

/** The Tracker tab: timers, the day log, the heatmap and the goal, driven through the UI. */
@RunWith(AndroidJUnit4.class)
public class TrackerFlowTest {
    private static final String STUDY = "📚 Study";
    private static final String GOSSIP = "🗣️ Gossip";
    private static final String WORK = "💼 Work";
    private static final String NO_TIMER = "No timer running";

    private final ZoneId zone = ZoneId.systemDefault();
    private ActivityScenario<MainActivity> scenario;

    @Before
    public void setUp() {
        TestData.resetApp();
        scenario = ActivityScenario.launch(MainActivity.class);
        onView(withId(R.id.nav_tracker)).perform(click());
    }

    @After
    public void tearDown() {
        scenario.close();
    }

    @Test
    public void freshInstallHasTheDefaultActivities() {
        for (String name : new String[]{"Study", "Work", "Sleep", "Eat", "Gossip", "Add"}) {
            onView(tile(name)).check(matches(isDisplayed()));
        }
        onView(withId(R.id.text_running_title)).check(matches(withText(NO_TIMER)));
        onView(withId(R.id.text_today_focus)).check(matches(withText("Focused today: 0m of 4h")));
    }

    @Test
    public void startSwitchAndStopTimers() {
        onView(tile("Study")).perform(click());
        onView(withId(R.id.text_running_title)).check(matches(withText(STUDY)));
        onView(withId(R.id.button_stop)).check(matches(isDisplayed()));
        assertEquals(activityId("Study"), TestData.db().timeLogDao().getRunning().getActivityId());

        // Tapping another activity switches: one timer at a time.
        onView(tile("Gossip")).perform(click());
        onView(withId(R.id.text_running_title)).check(matches(withText(GOSSIP)));
        List<TimeLog> logs = allLogs();
        assertEquals(2, logs.size());
        assertTrue(logs.get(0).getEndTime() > 0);
        assertEquals(activityId("Gossip"), TestData.db().timeLogDao().getRunning().getActivityId());

        onView(withId(R.id.button_stop)).perform(click());
        onView(withId(R.id.text_running_title)).check(matches(withText(NO_TIMER)));
        assertNull(TestData.db().timeLogDao().getRunning());

        onView(allOf(withId(R.id.text_log_title), withText(startsWith(STUDY))))
                .perform(scrollTo()).check(matches(isDisplayed()));
        onView(allOf(withId(R.id.text_log_title), withText(startsWith(GOSSIP))))
                .perform(scrollTo()).check(matches(isDisplayed()));
    }

    @Test
    public void tappingTheRunningActivityStopsIt() {
        onView(tile("Work")).perform(click());
        onView(tile("Work")).perform(click());

        onView(withId(R.id.text_running_title)).check(matches(withText(NO_TIMER)));
        assertEquals(1, allLogs().size());
        assertNull(TestData.db().timeLogDao().getRunning());
    }

    @Test
    public void undoTakesBackAnAccidentalSwitch() {
        onView(tile("Study")).perform(click());
        onView(tile("Gossip")).perform(click());

        onView(withText("Undo")).perform(click());

        onView(withId(R.id.text_running_title)).check(matches(withText(STUDY)));
        List<TimeLog> logs = allLogs();
        assertEquals(1, logs.size());
        assertTrue(logs.get(0).isRunning());
    }

    @Test
    public void runningTimerSurvivesLeavingTheTabAndRecreation() {
        onView(tile("Sleep")).perform(click());

        onView(withId(R.id.nav_todo)).perform(click());
        onView(withId(R.id.nav_tracker)).perform(click());
        onView(withId(R.id.text_running_title)).check(matches(withText("😴 Sleep")));

        scenario.recreate();
        onView(withId(R.id.text_running_title)).check(matches(withText("😴 Sleep")));
    }

    @Test
    public void addTimeByHandEditItAndDeleteIt() {
        LocalDate yesterday = LocalDate.now(zone).minusDays(1);
        onView(withId(R.id.button_prev_day)).perform(scrollTo(), click());
        onView(withId(R.id.text_day_title)).check(matches(withText(startsWith("Yesterday"))));
        onView(withId(R.id.text_day_status)).check(matches(withText("Not tracked.")));

        // For a past day the dialog suggests 09:00 to 10:00 with the first activity.
        onView(withId(R.id.button_add_log)).perform(scrollTo(), click());
        onView(withText("Add time")).check(matches(isDisplayed()));
        onView(withId(R.id.text_log_duration)).check(matches(withText("Duration: 1h")));
        onView(withId(android.R.id.button1)).perform(click());

        onView(withId(R.id.text_day_status))
                .check(matches(withText("Focused 1h of 4h (25% of the goal).")));
        onView(allOf(withId(R.id.text_log_title), withText(STUDY + "  ·  1h")))
                .perform(scrollTo()).check(matches(isDisplayed()));
        TimeLog log = allLogs().get(0);
        assertEquals(at(yesterday, 9, 0), log.getStartTime());
        assertEquals(at(yesterday, 10, 0), log.getEndTime());
        assertEquals(HeatLevel.LEVEL_2, levelOn(yesterday));

        // Tap the session to add a note.
        onView(allOf(withId(R.id.text_log_title), withText(STUDY + "  ·  1h"))).perform(click());
        onView(withText("Edit session")).check(matches(isDisplayed()));
        onView(withId(R.id.edit_log_note)).perform(typeText("Chapter 3"), closeSoftKeyboard());
        onView(withId(android.R.id.button1)).perform(click());
        onView(withText("Chapter 3")).perform(scrollTo()).check(matches(isDisplayed()));
        assertEquals(at(yesterday, 9, 0), allLogs().get(0).getStartTime());

        // And delete it.
        onView(withText("Chapter 3")).perform(click());
        onView(withId(android.R.id.button3)).perform(click());
        onView(withText("Chapter 3")).check(doesNotExist());
        onView(withId(R.id.text_day_status)).check(matches(withText("Not tracked.")));
        assertEquals(0, allLogs().size());
    }

    @Test
    public void editASessionsActivityAndEndTime() {
        LocalDate yesterday = LocalDate.now(zone).minusDays(1);
        addLog("Study", at(yesterday, 9, 0), at(yesterday, 10, 0));
        scenario.recreate();
        onView(withId(R.id.button_prev_day)).perform(scrollTo(), click());
        onView(allOf(withId(R.id.text_log_title), withText(STUDY + "  ·  1h"))).perform(scrollTo(), click());

        // It was really gossip, and it went on until 12:30.
        onView(withId(R.id.spinner_log_activity)).perform(click());
        onData(allOf(is(instanceOf(String.class)), is(GOSSIP))).inRoot(isPlatformPopup()).perform(click());
        onView(withId(R.id.button_log_to)).perform(click());
        onView(isAssignableFrom(TimePicker.class)).perform(TestData.setTime(12, 30));
        onView(withId(android.R.id.button1)).perform(click());
        onView(withId(R.id.text_log_duration)).check(matches(withText("Duration: 3h 30m")));
        onView(withId(android.R.id.button1)).perform(click());

        onView(allOf(withId(R.id.text_log_title), withText(GOSSIP + "  ·  3h 30m")))
                .perform(scrollTo()).check(matches(isDisplayed()));
        onView(withId(R.id.text_day_status)).check(matches(withText("😬 Bad day: 3h 30m wasted, 0m focused.")));
        TimeLog log = allLogs().get(0);
        assertEquals(activityId("Gossip"), log.getActivityId());
        assertEquals(at(yesterday, 9, 0), log.getStartTime());
        assertEquals(at(yesterday, 12, 30), log.getEndTime());
        assertEquals(HeatLevel.BAD, levelOn(yesterday));
    }

    @Test
    public void moveASessionToAnotherDay() {
        LocalDate yesterday = LocalDate.now(zone).minusDays(1);
        LocalDate threeDaysAgo = yesterday.minusDays(2);
        addLog("Study", at(yesterday, 9, 0), at(yesterday, 10, 0));
        scenario.recreate();
        onView(withId(R.id.button_prev_day)).perform(scrollTo(), click());
        onView(allOf(withId(R.id.text_log_title), withText(STUDY + "  ·  1h"))).perform(scrollTo(), click());

        onView(withId(R.id.button_log_date)).perform(click());
        onView(isAssignableFrom(DatePicker.class)).perform(TestData.setDate(threeDaysAgo));
        onView(withId(android.R.id.button1)).perform(click());
        onView(withId(android.R.id.button1)).perform(click());

        // Gone from yesterday, there on the day it really happened, at the same times.
        onView(withId(R.id.text_day_status)).perform(scrollTo()).check(matches(withText("Not tracked.")));
        onView(withId(R.id.button_prev_day)).perform(scrollTo(), click());
        onView(withId(R.id.button_prev_day)).perform(click());
        onView(withId(R.id.text_day_status)).check(matches(withText("Focused 1h of 4h (25% of the goal).")));
        TimeLog log = allLogs().get(0);
        assertEquals(at(threeDaysAgo, 9, 0), log.getStartTime());
        assertEquals(at(threeDaysAgo, 10, 0), log.getEndTime());
    }

    @Test
    public void sessionEditorRefusesTimesThatCannotBe() {
        // Yesterday 09:00 to 09:00 is no time at all.
        onView(withId(R.id.button_prev_day)).perform(scrollTo(), click());
        onView(withId(R.id.button_add_log)).perform(scrollTo(), click());
        onView(withId(R.id.button_log_to)).perform(click());
        onView(isAssignableFrom(TimePicker.class)).perform(TestData.setTime(9, 0));
        onView(withId(android.R.id.button1)).perform(click());
        onView(withId(android.R.id.button1)).perform(click());
        onView(withId(R.id.text_log_error))
                .check(matches(withText("Pick an end time different from the start time.")));
        onView(withId(android.R.id.button2)).perform(click());
        assertEquals(0, allLogs().size());

        // Today, a session can't start later than now. (Skipped in the last minutes of a day.)
        assumeTrue(LocalTime.now(zone).isBefore(LocalTime.of(23, 58)));
        onView(withId(R.id.button_next_day)).perform(scrollTo(), click());
        onView(withId(R.id.button_add_log)).perform(scrollTo(), click());
        onView(withId(R.id.button_log_from)).perform(click());
        onView(isAssignableFrom(TimePicker.class)).perform(TestData.setTime(23, 59));
        onView(withId(android.R.id.button1)).perform(click());
        onView(withId(android.R.id.button1)).perform(click());
        onView(withId(R.id.text_log_error)).check(matches(withText("That starts in the future.")));
        onView(withId(android.R.id.button2)).perform(click());
        assertEquals(0, allLogs().size());
    }

    @Test
    public void stoppingCanBeUndone() {
        onView(tile("Study")).perform(click());
        onView(withId(R.id.button_stop)).perform(click());
        onView(withId(R.id.text_running_title)).check(matches(withText(NO_TIMER)));

        onView(withText("Undo")).perform(click());

        onView(withId(R.id.text_running_title)).check(matches(withText(STUDY)));
        List<TimeLog> logs = allLogs();
        assertEquals(1, logs.size());
        assertTrue(logs.get(0).isRunning());
    }

    @Test
    public void editingARunningTimerKeepsItRunning() {
        // Started 20 minutes ago. (Started from its tile, the "Started" snackbar would sit over the row.)
        addLog("Work", System.currentTimeMillis() - 20 * 60_000L, 0);
        scenario.recreate();
        onView(allOf(withId(R.id.text_log_title), withText(startsWith(WORK)))).perform(scrollTo(), click());

        // A running session has no end time to pick yet.
        onView(withId(R.id.button_log_to)).check(matches(allOf(withText("now"), not(isEnabled()))));
        onView(withId(R.id.edit_log_note)).perform(typeText("Quarterly report"), closeSoftKeyboard());
        onView(withId(android.R.id.button1)).perform(click());

        onView(withId(R.id.text_running_title)).check(matches(withText(WORK)));
        TimeLog running = TestData.db().timeLogDao().getRunning();
        assertEquals("Quarterly report", running.getNote());
        onView(withText("Quarterly report")).perform(scrollTo()).check(matches(isDisplayed()));
    }

    @Test
    public void badDayIsRedAndTappingItOnTheHeatmapShowsItsLog() {
        LocalDate day = LocalDate.now(zone).minusDays(2);
        addLog("Gossip", at(day, 10, 0), at(day, 13, 0));
        addLog("Study", at(day, 14, 0), at(day, 15, 0));
        scenario.recreate();

        assertEquals(HeatLevel.BAD, levelOn(day));
        onView(withId(R.id.text_year_summary)).check(matches(withText(containsString("1 bad day"))));

        onView(withId(R.id.scroll_heatmap)).perform(scrollTo());
        onView(withId(R.id.heatmap)).perform(TestData.tapDay(day));

        onView(withId(R.id.text_day_status)).perform(scrollTo())
                .check(matches(withText("😬 Bad day: 3h wasted, 1h focused.")));
        onView(allOf(withId(R.id.text_total_label), withText(GOSSIP)))
                .perform(scrollTo()).check(matches(isDisplayed()));
        onView(allOf(withId(R.id.text_log_title), withText(GOSSIP + "  ·  3h")))
                .perform(scrollTo()).check(matches(isDisplayed()));
    }

    @Test
    public void sleepAcrossMidnightCountsOnBothDays() {
        LocalDate yesterday = LocalDate.now(zone).minusDays(1);
        LocalDate dayBefore = yesterday.minusDays(1);
        addLog("Sleep", at(dayBefore, 23, 0), at(yesterday, 7, 0));
        scenario.recreate();

        onView(withId(R.id.button_prev_day)).perform(scrollTo(), click());
        onView(allOf(withId(R.id.text_total_time), withText("7h"))).perform(scrollTo())
                .check(matches(isDisplayed()));
        onView(withId(R.id.button_prev_day)).perform(scrollTo(), click());
        onView(allOf(withId(R.id.text_total_time), withText("1h"))).perform(scrollTo())
                .check(matches(isDisplayed()));
        // Only sleep and no focus: a finished day like that counts as a bad day.
        onView(withId(R.id.text_day_status))
                .check(matches(withText("😴 Bad day: nothing productive.")));
    }

    @Test
    public void reachingTheGoalStartsAStreak() {
        LocalDate yesterday = LocalDate.now(zone).minusDays(1);
        addLog("Work", at(yesterday, 8, 0), at(yesterday, 12, 30));
        scenario.recreate();

        assertEquals(HeatLevel.LEVEL_4, levelOn(yesterday));
        onView(withId(R.id.text_streak)).check(matches(withText(startsWith("🔥 1 day in a row"))));
        onView(withId(R.id.text_motivation)).check(matches(withText(containsString("don't break the chain"))));
    }

    @Test
    public void changingTheDailyGoal() {
        onView(withId(R.id.button_goal)).check(matches(withText("Goal 4h")));
        onView(withId(R.id.button_goal)).perform(click());
        onView(withText("2 hours")).perform(click());

        onView(withId(R.id.text_today_focus)).check(matches(withText("Focused today: 0m of 2h")));
        assertEquals(120, new TrackerSettings(ApplicationProvider.getApplicationContext()).getGoalMinutes());
    }

    @Test
    public void addRenameAndDeleteAnActivity() {
        onView(tile("Add")).perform(click());
        onView(withText("New activity")).check(matches(isDisplayed()));
        onView(withId(R.id.radio_productive)).check(matches(isChecked()));
        onView(withId(R.id.edit_activity_name)).perform(typeText("Exercise"), closeSoftKeyboard());
        onView(withId(R.id.edit_activity_emoji)).perform(replaceText("🏃"), closeSoftKeyboard());
        onView(withId(android.R.id.button1)).perform(click());

        onView(tile("Exercise")).check(matches(isDisplayed()));
        ActivityType added = activity("Exercise");
        assertEquals(ActivityKind.PRODUCTIVE, added.getKind());
        assertEquals(5, added.getSortOrder());

        onView(tile("Exercise")).perform(click());
        onView(withId(R.id.text_running_title)).check(matches(withText("🏃 Exercise")));

        onView(tile("Exercise")).perform(longClick());
        onView(withText("Edit activity")).check(matches(isDisplayed()));
        onView(withId(R.id.edit_activity_name)).perform(replaceText("Gym"), closeSoftKeyboard());
        onView(withId(R.id.radio_wasted)).perform(click());
        onView(withId(android.R.id.button1)).perform(click());
        onView(tile("Gym")).check(matches(isDisplayed()));
        onView(withId(R.id.text_running_title)).check(matches(withText("🏃 Gym")));
        assertEquals(ActivityKind.WASTED, activity("Gym").getKind());

        onView(tile("Gym")).perform(longClick());
        onView(withId(android.R.id.button3)).perform(click());
        onView(withText("Its 1 logged session will be deleted too, and the heatmap will forget that time."))
                .check(matches(isDisplayed()));
        onView(withId(android.R.id.button1)).perform(click());

        onView(tile("Gym")).check(doesNotExist());
        onView(withId(R.id.text_running_title)).check(matches(withText(NO_TIMER)));
        assertEquals(0, allLogs().size());
    }

    @Test
    public void activityNeedsAName() {
        onView(tile("Add")).perform(click());
        onView(withId(android.R.id.button1)).perform(click());
        onView(withText("Give it a name")).check(matches(isDisplayed()));
        assertEquals(5, TestData.db().activityTypeDao().count());
    }

    @Test
    public void dayArrowsStopAtToday() {
        onView(withId(R.id.button_next_day)).perform(scrollTo()).check(matches(not(isEnabled())));
        onView(withId(R.id.text_day_title)).check(matches(withText(startsWith("Today"))));
        onView(withId(R.id.button_prev_day)).perform(click());
        onView(withId(R.id.text_day_title)).check(matches(withText(startsWith("Yesterday"))));
        onView(withId(R.id.button_next_day)).check(matches(isEnabled())).perform(click());
        onView(withId(R.id.text_day_title)).check(matches(withText(startsWith("Today"))));
    }

    // ---- helpers ----

    private static Matcher<View> tile(String name) {
        return allOf(withId(R.id.text_tile_name), withText(name));
    }

    private long at(LocalDate day, int hour, int minute) {
        return day.atTime(hour, minute).atZone(zone).toInstant().toEpochMilli();
    }

    private static ActivityType activity(String name) {
        for (ActivityType activity : TestData.db().activityTypeDao().getAll()) {
            if (activity.getName().equals(name)) {
                return activity;
            }
        }
        throw new AssertionError("No activity called " + name);
    }

    private static int activityId(String name) {
        return activity(name).getId();
    }

    private static void addLog(String activity, long start, long end) {
        TestData.db().timeLogDao().insert(new TimeLog(activityId(activity), start, end));
    }

    private static List<TimeLog> allLogs() {
        return TestData.db().timeLogDao().getOverlapping(0, Long.MAX_VALUE);
    }

    private HeatLevel levelOn(LocalDate day) {
        HeatLevel[] level = new HeatLevel[1];
        scenario.onActivity(activity ->
                level[0] = ((HeatmapView) activity.findViewById(R.id.heatmap)).getLevel(day));
        return level[0];
    }
}
