package com.yourname.todonotes;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.action.ViewActions.typeText;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.hasDescendant;
import static androidx.test.espresso.matcher.ViewMatchers.isAssignableFrom;
import static androidx.test.espresso.matcher.ViewMatchers.isChecked;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withParent;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.Matchers.allOf;

import android.view.View;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import com.google.android.material.chip.Chip;
import com.yourname.todonotes.db.AppDatabase;
import org.hamcrest.Matcher;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

/** What you put into each tab is still there after the app is closed and opened again. */
@RunWith(AndroidJUnit4.class)
public class AppRestartTest {

    @Before
    public void setUp() {
        TestData.resetApp();
    }

    @Test
    public void everyTabKeepsItsDataAndTheTimerKeepsRunning() {
        ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class);

        onView(withId(R.id.fab_add_todo)).perform(click());
        onView(withId(R.id.edit_todo_title)).perform(typeText("Pay rent"), closeSoftKeyboard());
        onView(withId(android.R.id.button1)).perform(click());
        onView(checkboxOf("Pay rent")).perform(click());

        onView(withId(R.id.nav_ideas)).perform(click());
        onView(withId(R.id.fab_add_idea)).perform(click());
        onView(withId(R.id.edit_idea_title)).perform(typeText("Side project"), closeSoftKeyboard());
        onView(withId(R.id.edit_idea_label)).perform(replaceText("work"), closeSoftKeyboard());
        onView(withId(android.R.id.button1)).perform(click());

        onView(withId(R.id.nav_notes)).perform(click());
        onView(withId(R.id.fab_add_note)).perform(click());
        onView(withId(R.id.edit_note_title)).perform(typeText("Journal"), closeSoftKeyboard());
        onView(withId(android.R.id.button1)).perform(click());

        onView(withId(R.id.nav_tracker)).perform(click());
        onView(allOf(withId(R.id.text_tile_name), withText("Study"))).perform(click());
        onView(withId(R.id.button_goal)).perform(click());
        onView(withText("6 hours")).perform(click());

        // Close the app: the screen goes, and the open database with it, so the next launch
        // has to read everything back from storage.
        scenario.close();
        AppDatabase.closeForTests();
        scenario = ActivityScenario.launch(MainActivity.class);

        onView(withText("Pay rent")).check(matches(isDisplayed()));
        onView(checkboxOf("Pay rent")).check(matches(isChecked()));

        onView(withId(R.id.nav_ideas)).perform(click());
        onView(withText("Side project")).check(matches(isDisplayed()));
        onView(chip("work")).check(matches(isDisplayed()));

        onView(withId(R.id.nav_notes)).perform(click());
        onView(withText("Journal")).check(matches(isDisplayed()));

        onView(withId(R.id.nav_tracker)).perform(click());
        onView(withId(R.id.text_running_title)).check(matches(withText("📚 Study")));
        onView(withId(R.id.button_goal)).check(matches(withText("Goal 6h")));
        scenario.close();
    }

    private static Matcher<View> checkboxOf(String title) {
        return allOf(withId(R.id.checkbox_todo), withParent(hasDescendant(withText(title))));
    }

    private static Matcher<View> chip(String text) {
        return allOf(isAssignableFrom(Chip.class), withText(text));
    }
}
