package com.yourname.todonotes;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.Espresso.pressBack;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.action.ViewActions.typeText;
import static androidx.test.espresso.assertion.ViewAssertions.doesNotExist;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.hasDescendant;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withEffectiveVisibility;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withParent;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.hamcrest.Matchers.allOf;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import androidx.lifecycle.Lifecycle;
import androidx.test.core.app.ActivityScenario;
import androidx.test.espresso.matcher.ViewMatchers.Visibility;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import com.yourname.todonotes.model.NoteItem;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

/** The Notes tab with its chapters and sub-notes, driven through the UI. */
@RunWith(AndroidJUnit4.class)
public class NotesFlowTest {
    private ActivityScenario<MainActivity> scenario;

    @Before
    public void setUp() {
        TestData.resetApp();
        scenario = ActivityScenario.launch(MainActivity.class);
        onView(withId(R.id.nav_notes)).perform(click());
    }

    @After
    public void tearDown() {
        scenario.close();
    }

    @Test
    public void chapterWithSubNotesBackGoesUpAndDeleteTakesTheSubNotes() {
        addNoteWithFab("Chapter 1", "Intro");
        onView(withText("Intro")).check(matches(isDisplayed()));

        // "+" on the chapter's card adds a sub-note, and the card says so.
        onView(allOf(withId(R.id.button_add_sub_note), withParent(hasDescendant(withText("Chapter 1")))))
                .perform(click());
        onView(withText("Add New Sub-Note")).check(matches(isDisplayed()));
        onView(withId(R.id.edit_note_title)).perform(typeText("Section 1.1"), closeSoftKeyboard());
        onView(withId(android.R.id.button1)).perform(click());
        onView(withText("1 sub-note ›")).check(matches(isDisplayed()));
        onView(withText("Section 1.1")).check(doesNotExist());

        // Opening the chapter shows its sub-notes and where you are.
        onView(withText("Chapter 1")).perform(click());
        onView(withText("Section 1.1")).check(matches(isDisplayed()));
        onView(withId(R.id.text_notes_path)).check(matches(withText("Notes › Chapter 1")));
        addNoteWithFab("Section 1.2", "");
        onView(withText("Section 1.2")).check(matches(isDisplayed()));

        // Back goes up a level instead of closing the app.
        pressBack();
        assertFalse(scenario.getState() == Lifecycle.State.DESTROYED);
        onView(withText("Chapter 1")).check(matches(isDisplayed()));
        onView(withText("2 sub-notes ›")).check(matches(isDisplayed()));
        onView(withText("Section 1.1")).check(doesNotExist());
        onView(withId(R.id.bar_notes_path)).check(matches(withEffectiveVisibility(Visibility.GONE)));

        // Deleting the chapter asks first, then removes its sub-notes as well.
        onView(allOf(withId(R.id.button_delete_note), withParent(hasDescendant(withText("Chapter 1")))))
                .perform(click());
        onView(withText("Its 2 sub-notes will be deleted too.")).check(matches(isDisplayed()));
        onView(withId(android.R.id.button1)).perform(click());
        onView(withText("Chapter 1")).check(doesNotExist());
        assertEquals(0, TestData.db().noteDao().getAllNotes().size());
    }

    @Test
    public void upButtonEditAndNestedLevels() {
        NoteItem chapter = new NoteItem("Chapter", "");
        chapter.setId((int) TestData.db().noteDao().insertNote(chapter));
        NoteItem section = new NoteItem("Section", "", chapter.getId());
        section.setId((int) TestData.db().noteDao().insertNote(section));
        TestData.db().noteDao().insertNote(new NoteItem("Paragraph", "Deep text", section.getId()));
        scenario.recreate();

        onView(withText("Chapter")).perform(click());
        onView(withText("Section")).perform(click());
        onView(withText("Paragraph")).check(matches(isDisplayed()));
        onView(withId(R.id.text_notes_path)).check(matches(withText("Notes › Chapter › Section")));

        // A note without sub-notes opens for editing.
        onView(withText("Paragraph")).perform(click());
        onView(withText("Edit Note")).check(matches(isDisplayed()));
        onView(withId(R.id.edit_note_content)).perform(replaceText("Edited text"), closeSoftKeyboard());
        onView(withId(android.R.id.button1)).perform(click());
        onView(withText("Edited text")).check(matches(isDisplayed()));

        onView(withId(R.id.button_notes_up)).perform(click());
        onView(withText("Section")).check(matches(isDisplayed()));
        onView(withId(R.id.button_notes_up)).perform(click());
        onView(withText("Chapter")).check(matches(isDisplayed()));
        onView(withId(R.id.bar_notes_path)).check(matches(withEffectiveVisibility(Visibility.GONE)));
    }

    @Test
    public void deletingASingleNoteCanBeUndone() {
        addNoteWithFab("Lonely note", "");
        onView(allOf(withId(R.id.button_delete_note), withParent(hasDescendant(withText("Lonely note")))))
                .perform(click());
        onView(withText("Lonely note")).check(doesNotExist());

        onView(withText("Undo")).perform(click());
        onView(withText("Lonely note")).check(matches(isDisplayed()));
        assertEquals(1, TestData.db().noteDao().getAllNotes().size());
    }

    @Test
    public void pencilEditsCancelKeepsAndEditDialogDeletes() {
        NoteItem chapter = new NoteItem("Chapter", "");
        chapter.setId((int) TestData.db().noteDao().insertNote(chapter));
        TestData.db().noteDao().insertNote(new NoteItem("Section", "", chapter.getId()));
        scenario.recreate();

        // Tapping this card would open its sub-notes; the pencil edits the card itself.
        onView(allOf(withId(R.id.button_edit_note), withParent(hasDescendant(withText("Chapter")))))
                .perform(click());
        onView(withText("Edit Note")).check(matches(isDisplayed()));
        onView(withId(R.id.edit_note_title)).perform(replaceText("Part one"), closeSoftKeyboard());
        onView(withId(android.R.id.button1)).perform(click());
        onView(withText("Part one")).check(matches(isDisplayed()));

        // Cancel on the warning keeps the note and its sub-note.
        onView(allOf(withId(R.id.button_delete_note), withParent(hasDescendant(withText("Part one")))))
                .perform(click());
        onView(withText("Its 1 sub-note will be deleted too.")).check(matches(isDisplayed()));
        onView(withId(android.R.id.button2)).perform(click());
        onView(withText("Part one")).check(matches(isDisplayed()));
        assertEquals(2, TestData.db().noteDao().getAllNotes().size());

        // Delete inside the edit dialog gives the same warning, then deletes both.
        onView(allOf(withId(R.id.button_edit_note), withParent(hasDescendant(withText("Part one")))))
                .perform(click());
        onView(withId(android.R.id.button3)).perform(click());
        onView(withText("Its 1 sub-note will be deleted too.")).check(matches(isDisplayed()));
        onView(withId(android.R.id.button1)).perform(click());
        onView(withText("Part one")).check(doesNotExist());
        assertEquals(0, TestData.db().noteDao().getAllNotes().size());
    }

    @Test
    public void emptyTitleKeepsTheDialogOpenAndSavesNothing() {
        onView(withId(R.id.fab_add_note)).perform(click());
        onView(withId(R.id.edit_note_content)).perform(typeText("No title yet"), closeSoftKeyboard());
        onView(withId(android.R.id.button1)).perform(click());

        onView(withText("Title is required")).check(matches(isDisplayed()));
        assertEquals(0, TestData.db().noteDao().getAllNotes().size());

        onView(withId(R.id.edit_note_title)).perform(typeText("Ideas for the weekend"), closeSoftKeyboard());
        onView(withId(android.R.id.button1)).perform(click());
        onView(withText("Ideas for the weekend")).check(matches(isDisplayed()));
        assertEquals(1, TestData.db().noteDao().getAllNotes().size());
    }

    private static void addNoteWithFab(String title, String content) {
        onView(withId(R.id.fab_add_note)).perform(click());
        onView(withId(R.id.edit_note_title)).perform(typeText(title), closeSoftKeyboard());
        if (!content.isEmpty()) {
            onView(withId(R.id.edit_note_content)).perform(typeText(content), closeSoftKeyboard());
        }
        onView(withId(android.R.id.button1)).perform(click());
    }
}
