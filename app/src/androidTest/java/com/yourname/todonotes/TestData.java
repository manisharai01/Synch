package com.yourname.todonotes;

import static androidx.test.espresso.matcher.ViewMatchers.isAssignableFrom;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static org.hamcrest.Matchers.allOf;

import android.content.Context;
import android.graphics.Paint;
import android.graphics.PointF;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.View;
import android.widget.DatePicker;
import android.widget.TextView;
import android.widget.TimePicker;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.espresso.UiController;
import androidx.test.espresso.ViewAction;
import androidx.test.espresso.action.Tap;
import androidx.test.espresso.matcher.BoundedMatcher;
import com.yourname.todonotes.db.AppDatabase;
import com.yourname.todonotes.tracker.TrackerSettings;
import com.yourname.todonotes.ui.HeatmapView;
import java.time.LocalDate;
import org.hamcrest.Description;
import org.hamcrest.Matcher;

/** Shared setup and Espresso helpers for the app's end-to-end tests. */
public final class TestData {
    private TestData() {
    }

    /** Wipes the database (back to a fresh install with the default activities) and the settings. */
    public static void resetApp() {
        Context context = ApplicationProvider.getApplicationContext();
        AppDatabase.resetForTests(context);
        new TrackerSettings(context).clear();
    }

    public static AppDatabase db() {
        return AppDatabase.getInstance(ApplicationProvider.getApplicationContext());
    }

    public static Matcher<View> struckThrough() {
        return new BoundedMatcher<View, TextView>(TextView.class) {
            @Override
            public void describeTo(Description description) {
                description.appendText("is struck through");
            }

            @Override
            protected boolean matchesSafely(TextView view) {
                return (view.getPaintFlags() & Paint.STRIKE_THRU_TEXT_FLAG) != 0;
            }
        };
    }

    /** Sets the clock of a time picker dialog; tap its OK (android.R.id.button1) afterwards. */
    public static ViewAction setTime(int hour, int minute) {
        return new ViewAction() {
            @Override
            public Matcher<View> getConstraints() {
                return isAssignableFrom(TimePicker.class);
            }

            @Override
            public String getDescription() {
                return "set the time picker to " + hour + ":" + minute;
            }

            @Override
            public void perform(UiController uiController, View view) {
                TimePicker picker = (TimePicker) view;
                picker.setHour(hour);
                picker.setMinute(minute);
                uiController.loopMainThreadUntilIdle();
            }
        };
    }

    /** Sets the calendar of a date picker dialog; tap its OK (android.R.id.button1) afterwards. */
    public static ViewAction setDate(LocalDate date) {
        return new ViewAction() {
            @Override
            public Matcher<View> getConstraints() {
                return isAssignableFrom(DatePicker.class);
            }

            @Override
            public String getDescription() {
                return "set the date picker to " + date;
            }

            @Override
            public void perform(UiController uiController, View view) {
                ((DatePicker) view).updateDate(date.getYear(), date.getMonthValue() - 1, date.getDayOfMonth());
                uiController.loopMainThreadUntilIdle();
            }
        };
    }

    /** Taps the square of {@code day} on the heatmap, the way a finger would. */
    public static ViewAction tapDay(LocalDate day) {
        return new ViewAction() {
            @Override
            public Matcher<View> getConstraints() {
                return allOf(isAssignableFrom(HeatmapView.class), isDisplayed());
            }

            @Override
            public String getDescription() {
                return "tap " + day + " on the heatmap";
            }

            @Override
            public void perform(UiController uiController, View view) {
                PointF center = ((HeatmapView) view).getDayCenter(day);
                if (center == null) {
                    throw new AssertionError(day + " is not on the heatmap");
                }
                int[] onScreen = new int[2];
                view.getLocationOnScreen(onScreen);
                float[] coordinates = {onScreen[0] + center.x, onScreen[1] + center.y};
                Tap.SINGLE.sendTap(uiController, coordinates, new float[]{1f, 1f},
                        InputDevice.SOURCE_UNKNOWN, MotionEvent.BUTTON_PRIMARY);
                uiController.loopMainThreadUntilIdle();
            }
        };
    }
}
