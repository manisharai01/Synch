package com.yourname.todonotes;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.swipeDown;
import static androidx.test.espresso.action.ViewActions.swipeUp;
import static androidx.test.espresso.action.ViewActions.typeText;
import static androidx.test.espresso.assertion.ViewAssertions.doesNotExist;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.hasDescendant;
import static androidx.test.espresso.matcher.ViewMatchers.isChecked;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withParent;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static com.yourname.todonotes.TestData.struckThrough;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.not;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import com.yourname.todonotes.model.TodoItem;
import java.util.List;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

/** The To-Do tab, driven through the UI like a person would. */
@RunWith(AndroidJUnit4.class)
public class TodoFlowTest {
    private ActivityScenario<MainActivity> scenario;

    @Before
    public void setUp() {
        TestData.resetApp();
        scenario = ActivityScenario.launch(MainActivity.class);
    }

    @After
    public void tearDown() {
        scenario.close();
    }

    @Test
    public void addTickDeleteAndUndoATodo() {
        onView(withId(R.id.fab_add_todo)).perform(click());
        onView(withId(R.id.edit_todo_title)).perform(typeText("Buy milk"), closeSoftKeyboard());
        onView(withId(R.id.edit_todo_description)).perform(typeText("Two litres"), closeSoftKeyboard());
        onView(withId(android.R.id.button1)).perform(click());

        onView(withText("Buy milk")).check(matches(isDisplayed()));
        onView(withText("Two litres")).check(matches(isDisplayed()));

        onView(checkboxOf("Buy milk")).perform(click());
        onView(checkboxOf("Buy milk")).check(matches(isChecked()));
        onView(withText("Buy milk")).check(matches(struckThrough()));
        assertTrue(TestData.db().todoDao().getAllTodos().get(0).isCompleted());

        // Survives leaving the tab and coming back.
        onView(withId(R.id.nav_notes)).perform(click());
        onView(withId(R.id.nav_todo)).perform(click());
        onView(checkboxOf("Buy milk")).check(matches(isChecked()));

        onView(allOf(withId(R.id.button_delete_todo), withParent(hasDescendant(withText("Buy milk")))))
                .perform(click());
        onView(withText("Buy milk")).check(doesNotExist());
        assertEquals(0, TestData.db().todoDao().getAllTodos().size());

        onView(withText("Undo")).perform(click());
        onView(withText("Buy milk")).check(matches(isDisplayed()));
        onView(checkboxOf("Buy milk")).check(matches(isChecked()));
    }

    @Test
    public void emptyTitleKeepsTheDialogOpenAndSavesNothing() {
        onView(withId(R.id.fab_add_todo)).perform(click());
        onView(withId(android.R.id.button1)).perform(click());

        onView(withText("Title is required")).check(matches(isDisplayed()));
        onView(withId(R.id.edit_todo_title)).perform(typeText("Call mum"), closeSoftKeyboard());
        onView(withId(android.R.id.button1)).perform(click());

        onView(withText("Call mum")).check(matches(isDisplayed()));
        assertEquals(1, TestData.db().todoDao().getAllTodos().size());
    }

    @Test
    public void untickingMakesItOpenAgain() {
        TestData.db().todoDao().insertTodo(new TodoItem("Read a chapter", ""));
        scenario.recreate();

        onView(checkboxOf("Read a chapter")).perform(click());
        onView(withText("Read a chapter")).check(matches(struckThrough()));
        onView(checkboxOf("Read a chapter")).perform(click());

        onView(checkboxOf("Read a chapter")).check(matches(not(isChecked())));
        onView(withText("Read a chapter")).check(matches(not(struckThrough())));
        assertFalse(TestData.db().todoDao().getAllTodos().get(0).isCompleted());
    }

    /** Scrolling used to copy check marks between rows, because recycled rows kept the old listener. */
    @Test
    public void scrollingDoesNotChangeOtherTodos() {
        for (int i = 1; i <= 30; i++) {
            TodoItem todo = new TodoItem("Task " + i, "");
            todo.setCreatedAt(i);
            TestData.db().todoDao().insertTodo(todo);
        }
        scenario.recreate();

        // Newest first: "Task 30" is at the top.
        onView(checkboxOf("Task 30")).perform(click());
        for (int i = 0; i < 4; i++) {
            onView(withId(R.id.recycler_view_todos)).perform(swipeUp());
        }
        for (int i = 0; i < 4; i++) {
            onView(withId(R.id.recycler_view_todos)).perform(swipeDown());
        }

        List<TodoItem> todos = TestData.db().todoDao().getAllTodos();
        int completed = 0;
        for (TodoItem todo : todos) {
            if (todo.isCompleted()) {
                completed++;
                assertEquals("Task 30", todo.getTitle());
            }
        }
        assertEquals(1, completed);
        onView(checkboxOf("Task 30")).check(matches(isChecked()));
        onView(checkboxOf("Task 29")).check(matches(not(isChecked())));
    }

    private static org.hamcrest.Matcher<android.view.View> checkboxOf(String title) {
        return allOf(withId(R.id.checkbox_todo), withParent(hasDescendant(withText(title))));
    }
}
