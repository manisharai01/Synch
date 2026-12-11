package com.yourname.todonotes.ui;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.text.format.DateFormat;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.yourname.todonotes.R;
import com.yourname.todonotes.model.ActivityType;
import com.yourname.todonotes.model.TimeLog;
import com.yourname.todonotes.tracker.DurationFormat;
import com.yourname.todonotes.tracker.TrackerRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The dialog that adds a session by hand ("I slept 23:00 to 07:00") or edits or deletes one.
 * An end time earlier than the start time means the session ended the next day.
 */
final class TimeLogEditor {
    private final Context context;
    private final TrackerRepository repo;
    private final List<ActivityType> activities;
    @Nullable
    private final TimeLog existing;
    private final Runnable onChanged;
    private final ZoneId zone = ZoneId.systemDefault();
    private final DateTimeFormatter dateFormat =
            DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.getDefault());
    private final DateTimeFormatter timeFormat;

    private LocalDate date;
    private LocalTime from;
    /** Null while the session is still running. */
    @Nullable
    private LocalTime to;
    /** Until the date or a time is changed, an existing session keeps its exact times. */
    private boolean timesChanged;

    private MaterialButton dateButton;
    private MaterialButton fromButton;
    private MaterialButton toButton;
    private TextView durationText;
    private TextView errorText;

    static void show(Context context, TrackerRepository repo, List<ActivityType> activities,
            @Nullable TimeLog existing, LocalDate day, Runnable onChanged) {
        new TimeLogEditor(context, repo, activities, existing, day, onChanged).show();
    }

    private TimeLogEditor(Context context, TrackerRepository repo, List<ActivityType> activities,
            @Nullable TimeLog existing, LocalDate day, Runnable onChanged) {
        this.context = context;
        this.repo = repo;
        this.activities = activities;
        this.existing = existing;
        this.onChanged = onChanged;
        timeFormat = DateTimeFormatter.ofPattern(
                DateFormat.is24HourFormat(context) ? "HH:mm" : "h:mm a", Locale.getDefault());

        if (existing != null) {
            ZonedDateTime start = Instant.ofEpochMilli(existing.getStartTime()).atZone(zone);
            date = start.toLocalDate();
            from = start.toLocalTime().truncatedTo(ChronoUnit.MINUTES);
            to = existing.isRunning() ? null : Instant.ofEpochMilli(existing.getEndTime())
                    .atZone(zone).toLocalTime().truncatedTo(ChronoUnit.MINUTES);
        } else {
            date = day;
            if (day.equals(LocalDate.now(zone))) {
                to = LocalTime.now(zone).truncatedTo(ChronoUnit.MINUTES);
                from = to.getHour() >= 1 ? to.minusHours(1) : LocalTime.MIDNIGHT;
            } else {
                from = LocalTime.of(9, 0);
                to = LocalTime.of(10, 0);
            }
            timesChanged = true;
        }
    }

    private boolean isRunning() {
        return existing != null && existing.isRunning();
    }

    private void show() {
        View view = LayoutInflater.from(context).inflate(R.layout.dialog_time_log, null);
        Spinner spinner = view.findViewById(R.id.spinner_log_activity);
        dateButton = view.findViewById(R.id.button_log_date);
        fromButton = view.findViewById(R.id.button_log_from);
        toButton = view.findViewById(R.id.button_log_to);
        durationText = view.findViewById(R.id.text_log_duration);
        errorText = view.findViewById(R.id.text_log_error);
        EditText noteEdit = view.findViewById(R.id.edit_log_note);

        List<String> names = new ArrayList<>();
        int selection = 0;
        for (int i = 0; i < activities.size(); i++) {
            names.add(activities.get(i).displayName());
            if (existing != null && activities.get(i).getId() == existing.getActivityId()) {
                selection = i;
            }
        }
        ArrayAdapter<String> adapter =
                new ArrayAdapter<>(context, android.R.layout.simple_spinner_item, names);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        spinner.setSelection(selection);

        if (existing != null) {
            noteEdit.setText(existing.getNote());
        }
        dateButton.setOnClickListener(v -> pickDate());
        fromButton.setOnClickListener(v -> pickTime(true));
        if (isRunning()) {
            toButton.setEnabled(false);
        } else {
            toButton.setOnClickListener(v -> pickTime(false));
        }
        updateViews();

        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(context)
                .setTitle(existing == null ? "Add time" : "Edit session")
                .setView(view)
                .setPositiveButton(existing == null ? "Add" : "Save", null)
                .setNegativeButton("Cancel", null);
        if (existing != null) {
            builder.setNeutralButton("Delete", (d, which) -> {
                repo.deleteLog(existing);
                onChanged.run();
            });
        }
        AlertDialog dialog = builder.create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String error = validate();
            if (error != null) {
                errorText.setText(error);
                errorText.setVisibility(View.VISIBLE);
                return;
            }
            TimeLog log = existing != null ? existing : new TimeLog();
            log.setActivityId(activities.get(spinner.getSelectedItemPosition()).getId());
            if (timesChanged) {
                log.setStartTime(startMillis());
                log.setEndTime(isRunning() ? 0 : endMillis());
            }
            String note = noteEdit.getText().toString().trim();
            log.setNote(note.isEmpty() ? null : note);
            repo.saveLog(log);
            dialog.dismiss();
            onChanged.run();
        }));
        dialog.show();
    }

    private long startMillis() {
        return date.atTime(from).atZone(zone).toInstant().toEpochMilli();
    }

    private long endMillis() {
        LocalDate endDate = to.isAfter(from) ? date : date.plusDays(1);
        return endDate.atTime(to).atZone(zone).toInstant().toEpochMilli();
    }

    /** What is wrong with the times, or null if they can be saved. */
    @Nullable
    private String validate() {
        if (!timesChanged) {
            return null;
        }
        long now = System.currentTimeMillis();
        if (startMillis() > now) {
            return "That starts in the future.";
        }
        if (isRunning()) {
            return null;
        }
        if (to.equals(from)) {
            return "Pick an end time different from the start time.";
        }
        if (endMillis() > now + 60_000L) {
            return "That ends in the future.";
        }
        return null;
    }

    private void updateViews() {
        dateButton.setText(date.format(dateFormat));
        fromButton.setText(from.format(timeFormat));
        errorText.setVisibility(View.GONE);
        if (isRunning()) {
            toButton.setText("now");
            long start = timesChanged ? startMillis() : existing.getStartTime();
            durationText.setText("Running for "
                    + DurationFormat.compact(System.currentTimeMillis() - start));
            return;
        }
        toButton.setText(to.format(timeFormat));
        long ms = !timesChanged ? existing.getEndTime() - existing.getStartTime()
                : to.equals(from) ? 0 : endMillis() - startMillis();
        boolean nextDay = timesChanged ? !to.isAfter(from) && !to.equals(from)
                : !Instant.ofEpochMilli(existing.getEndTime()).atZone(zone).toLocalDate().equals(date);
        durationText.setText("Duration: " + DurationFormat.compact(ms)
                + (nextDay ? " (ends the next day)" : ""));
    }

    private void pickDate() {
        DatePickerDialog picker = new DatePickerDialog(context, (datePicker, year, month, dayOfMonth) -> {
            date = LocalDate.of(year, month + 1, dayOfMonth);
            timesChanged = true;
            updateViews();
        }, date.getYear(), date.getMonthValue() - 1, date.getDayOfMonth());
        picker.getDatePicker().setMaxDate(System.currentTimeMillis());
        picker.show();
    }

    private void pickTime(boolean start) {
        LocalTime current = start ? from : to;
        new TimePickerDialog(context, (timePicker, hour, minute) -> {
            if (start) {
                from = LocalTime.of(hour, minute);
            } else {
                to = LocalTime.of(hour, minute);
            }
            timesChanged = true;
            updateViews();
        }, current.getHour(), current.getMinute(), DateFormat.is24HourFormat(context)).show();
    }
}
