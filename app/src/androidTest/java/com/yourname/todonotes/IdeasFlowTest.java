package com.yourname.todonotes;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.action.ViewActions.typeText;
import static androidx.test.espresso.assertion.ViewAssertions.doesNotExist;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.hasDescendant;
import static androidx.test.espresso.matcher.ViewMatchers.isAssignableFrom;
import static androidx.test.espresso.matcher.ViewMatchers.isChecked;
import static androidx.test.espresso.matcher.ViewMatchers.isDescendantOfA;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.Matchers.allOf;
import static org.junit.Assert.assertEquals;

import android.view.View;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import com.google.android.material.chip.Chip;
import org.hamcrest.Matcher;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

/** The Ideas tab, driven through the UI. */
@RunWith(AndroidJUnit4.class)
public class IdeasFlowTest {
    private ActivityScenario<MainActivity> scenario;

    @Before
    public void setUp() {
        TestData.resetApp();
        scenario = ActivityScenario.launch(MainActivity.class);
        onView(withId(R.id.nav_ideas)).perform(click());
    }

    @After
    public void tearDown() {
        scenario.close();
    }

    @Test
    public void addFilterByLabelEditAndDelete() {
        addIdea("App idea", "A focus tracker", "work");
        addIdea("Trip", "Goa in March", "travel");

        onView(withText("App idea")).check(matches(isDisplayed()));
        onView(withText("Trip")).check(matches(isDisplayed()));
        onView(chip("work")).check(matches(isDisplayed()));
        onView(chip("travel")).check(matches(isDisplayed()));

        onView(chip("work")).perform(click());
        onView(chip("work")).check(matches(isChecked()));
        onView(withText("App idea")).check(matches(isDisplayed()));
        onView(withText("Trip")).check(doesNotExist());

        // Edit by tapping the card.
        onView(withText("App idea")).perform(click());
        onView(withId(R.id.edit_idea_title)).perform(replaceText("Better app idea"), closeSoftKeyboard());
        onView(withId(android.R.id.button1)).perform(click());
        onView(withText("Better app idea")).check(matches(isDisplayed()));

        // Deleting the last "work" idea drops the label and goes back to showing everything.
        onView(allOf(withId(R.id.button_delete_idea),
                isDescendantOfA(allOf(withId(R.id.card_view_idea), hasDescendant(withText("Better app idea"))))))
                .perform(click());
        onView(withText("Better app idea")).check(doesNotExist());
        onView(chip("work")).check(doesNotExist());
        onView(chip("All")).check(matches(isChecked()));
        onView(withText("Trip")).check(matches(isDisplayed()));
        assertEquals(1, TestData.db().ideaDao().getAllIdeas().size());

        onView(withText("Undo")).perform(click());
        onView(withText("Better app idea")).check(matches(isDisplayed()));
        onView(chip("work")).check(matches(isDisplayed()));
    }

    @Test
    public void newIdeaWhileFilteredStartsInThatLabel() {
        addIdea("Trip", "", "travel");
        onView(chip("travel")).perform(click());

        onView(withId(R.id.fab_add_idea)).perform(click());
        onView(withId(R.id.edit_idea_label)).check(matches(withText("travel")));
        onView(withId(R.id.edit_idea_title)).perform(typeText("Hostel list"), closeSoftKeyboard());
        onView(withId(android.R.id.button1)).perform(click());

        onView(withText("Hostel list")).check(matches(isDisplayed()));
        assertEquals("travel", TestData.db().ideaDao().getIdeasByLabel("travel").get(0).getLabel());
        assertEquals(2, TestData.db().ideaDao().getIdeasByLabel("travel").size());
    }

    @Test
    public void allChipShowsEverythingAgain() {
        addIdea("App idea", "", "work");
        addIdea("Trip", "", "travel");
        onView(chip("travel")).perform(click());
        onView(withText("App idea")).check(doesNotExist());

        onView(chip("All")).perform(click());

        onView(chip("All")).check(matches(isChecked()));
        onView(withText("App idea")).check(matches(isDisplayed()));
        onView(withText("Trip")).check(matches(isDisplayed()));
    }

    @Test
    public void emptyTitleKeepsTheDialogOpenAndSavesNothing() {
        onView(withId(R.id.fab_add_idea)).perform(click());
        onView(withId(R.id.edit_idea_content)).perform(typeText("Only the details"), closeSoftKeyboard());
        onView(withId(android.R.id.button1)).perform(click());

        onView(withText("Title is required")).check(matches(isDisplayed()));
        assertEquals(0, TestData.db().ideaDao().getAllIdeas().size());

        onView(withId(R.id.edit_idea_title)).perform(typeText("Now with a title"), closeSoftKeyboard());
        onView(withId(android.R.id.button1)).perform(click());
        onView(withText("Now with a title")).check(matches(isDisplayed()));
        assertEquals(1, TestData.db().ideaDao().getAllIdeas().size());
    }

    @Test
    public void deleteFromTheEditDialog() {
        addIdea("Throwaway", "", "");
        onView(withText("Throwaway")).perform(click());
        onView(withId(android.R.id.button3)).perform(click());

        onView(withText("Throwaway")).check(doesNotExist());
        assertEquals(0, TestData.db().ideaDao().getAllIdeas().size());
    }

    private static void addIdea(String title, String content, String label) {
        onView(withId(R.id.fab_add_idea)).perform(click());
        onView(withId(R.id.edit_idea_title)).perform(typeText(title), closeSoftKeyboard());
        if (!content.isEmpty()) {
            onView(withId(R.id.edit_idea_content)).perform(typeText(content), closeSoftKeyboard());
        }
        if (!label.isEmpty()) {
            onView(withId(R.id.edit_idea_label)).perform(replaceText(label), closeSoftKeyboard());
        }
        onView(withId(android.R.id.button1)).perform(click());
    }

    private static Matcher<View> chip(String text) {
        return allOf(isAssignableFrom(Chip.class), withText(text));
    }
}
