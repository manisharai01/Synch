package com.yourname.todonotes.ui;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.snackbar.Snackbar;
import com.yourname.todonotes.R;
import com.yourname.todonotes.adapter.ActivityTileAdapter;
import com.yourname.todonotes.db.AppDatabase;
import com.yourname.todonotes.model.ActivityType;
import com.yourname.todonotes.model.TimeLog;
import com.yourname.todonotes.tracker.DayTotals;
import com.yourname.todonotes.tracker.DurationFormat;
import com.yourname.todonotes.tracker.HeatLevel;
import com.yourname.todonotes.tracker.TrackerRepository;
import com.yourname.todonotes.tracker.TrackerSettings;
import com.yourname.todonotes.tracker.TrackerStats;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The tracker: one-tap timers for activities, today against the daily goal, a GitHub-style
 * year heatmap, and the log of whichever day is selected.
 */
public class TrackerFragment extends Fragment implements ActivityTileAdapter.Listener {

    private static final String STATE_SELECTED_DAY = "selected_day";
    private static final int[] GOAL_HOURS = {1, 2, 3, 4, 5, 6, 7, 8, 10, 12};

    private TrackerRepository repo;
    private TrackerSettings settings;
    private ActivityTileAdapter tileAdapter;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable ticker = new Runnable() {
        @Override
        public void run() {
            tick();
            handler.postDelayed(this, 1000);
        }
    };

    // What the last refresh() read.
    private ZoneId zone = ZoneId.systemDefault();
    private LocalDate today;
    private LocalDate selectedDay;
    private List<ActivityType> activities = Collections.emptyList();
    private Map<Integer, ActivityType> activityById = Collections.emptyMap();
    @Nullable
    private TimeLog running;
    private List<TimeLog> logs = Collections.emptyList();
    private Map<LocalDate, DayTotals> totals = Collections.emptyMap();
    private long refreshedMinute = -1;
    private boolean heatmapScrolled;

    private MaterialCardView runningCard;
    private TextView runningTitle;
    private TextView runningElapsed;
    private TextView runningSince;
    private MaterialButton stopButton;
    private TextView todayFocus;
    private MaterialButton goalButton;
    private LinearProgressIndicator goalProgress;
    private TextView todayBreakdown;
    private TextView streakText;
    private TextView motivationText;
    private TextView yearSummary;
    private HorizontalScrollView heatmapScroll;
    private HeatmapView heatmap;
    private ImageButton prevDayButton;
    private ImageButton nextDayButton;
    private TextView dayTitle;
    private TextView dayStatus;
    private LinearLayout dayTotalsContainer;
    private TextView sessionsTitle;
    private LinearLayout dayLogsContainer;
    private TextView dayEmpty;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_tracker, container, false);
        repo = new TrackerRepository(AppDatabase.getInstance(requireContext()));
        settings = new TrackerSettings(requireContext());
        if (savedInstanceState != null && savedInstanceState.getString(STATE_SELECTED_DAY) != null) {
            selectedDay = LocalDate.parse(savedInstanceState.getString(STATE_SELECTED_DAY));
        }

        runningCard = view.findViewById(R.id.card_running);
        runningTitle = view.findViewById(R.id.text_running_title);
        runningElapsed = view.findViewById(R.id.text_running_elapsed);
        runningSince = view.findViewById(R.id.text_running_since);
        stopButton = view.findViewById(R.id.button_stop);
        todayFocus = view.findViewById(R.id.text_today_focus);
        goalButton = view.findViewById(R.id.button_goal);
        goalProgress = view.findViewById(R.id.progress_goal);
        todayBreakdown = view.findViewById(R.id.text_today_breakdown);
        streakText = view.findViewById(R.id.text_streak);
        motivationText = view.findViewById(R.id.text_motivation);
        yearSummary = view.findViewById(R.id.text_year_summary);
        heatmapScroll = view.findViewById(R.id.scroll_heatmap);
        heatmap = view.findViewById(R.id.heatmap);
        prevDayButton = view.findViewById(R.id.button_prev_day);
        nextDayButton = view.findViewById(R.id.button_next_day);
        dayTitle = view.findViewById(R.id.text_day_title);
        dayStatus = view.findViewById(R.id.text_day_status);
        dayTotalsContainer = view.findViewById(R.id.container_day_totals);
        sessionsTitle = view.findViewById(R.id.text_sessions_title);
        dayLogsContainer = view.findViewById(R.id.container_day_logs);
        dayEmpty = view.findViewById(R.id.text_day_empty);

        RecyclerView tiles = view.findViewById(R.id.recycler_activities);
        tiles.setLayoutManager(new GridLayoutManager(requireContext(), 3));
        tileAdapter = new ActivityTileAdapter(this);
        tiles.setAdapter(tileAdapter);

        stopButton.setOnClickListener(v -> stopTimer());
        goalButton.setOnClickListener(v -> showGoalDialog());
        heatmap.setOnDayClickListener(day -> selectDay(day));
        // The heatmap keeps its weekday labels at the visible edge, so it redraws as it scrolls.
        heatmapScroll.setOnScrollChangeListener((v, x, y, oldX, oldY) -> heatmap.invalidate());
        prevDayButton.setOnClickListener(v -> selectDay(selectedDay.minusDays(1)));
        nextDayButton.setOnClickListener(v -> selectDay(selectedDay.plusDays(1)));
        view.findViewById(R.id.button_add_log).setOnClickListener(v -> addTimeManually());
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        refresh();
        handler.postDelayed(ticker, 1000);
    }

    @Override
    public void onPause() {
        super.onPause();
        handler.removeCallbacks(ticker);
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (selectedDay != null) {
            outState.putString(STATE_SELECTED_DAY, selectedDay.toString());
        }
    }

    /** Every second: the running clock. Every new minute: everything, so totals stay live. */
    private void tick() {
        long now = System.currentTimeMillis();
        if (now / 60_000L != refreshedMinute) {
            refresh();
        } else if (running != null) {
            runningElapsed.setText(DurationFormat.clock(now - running.getStartTime()));
        }
    }

    /** Reads everything again and redraws the whole screen. */
    void refresh() {
        if (getView() == null) {
            return;
        }
        long now = System.currentTimeMillis();
        zone = ZoneId.systemDefault();
        LocalDate previousToday = today;
        today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate();
        LocalDate start = TrackerStats.heatmapStart(today, TrackerStats.HEATMAP_WEEKS);
        // Whoever was looking at today keeps looking at today when midnight passes.
        boolean wasOnToday = selectedDay != null && selectedDay.equals(previousToday);
        if (selectedDay == null || wasOnToday || selectedDay.isAfter(today)) {
            selectedDay = today;
        } else if (selectedDay.isBefore(start)) {
            selectedDay = start;
        }

        activities = repo.getActivities();
        activityById = TrackerRepository.byId(activities);
        running = repo.getRunning();
        logs = repo.getLogs(TrackerStats.startOfDay(start, zone),
                TrackerStats.startOfDay(today.plusDays(1), zone));
        totals = TrackerStats.dailyTotals(logs, activityById, now, zone);
        long goalMs = settings.getGoalMs();

        bindRunning(now);
        tileAdapter.submit(activities, totals.get(today),
                running == null ? -1 : running.getActivityId());
        bindToday(goalMs, start);
        bindHeatmap(goalMs, start);
        bindSelectedDay(goalMs, start, now);
        refreshedMinute = now / 60_000L;
    }

    private void bindRunning(long now) {
        if (running == null) {
            runningTitle.setText(R.string.tracker_no_timer);
            runningElapsed.setText(DurationFormat.clock(0));
            runningSince.setText(R.string.tracker_no_timer_hint);
            stopButton.setVisibility(View.GONE);
            runningCard.setStrokeWidth(0);
            return;
        }
        ActivityType activity = activityById.get(running.getActivityId());
        runningTitle.setText(activity == null ? "Timer" : activity.displayName());
        runningElapsed.setText(DurationFormat.clock(now - running.getStartTime()));
        LocalDate startDay = Instant.ofEpochMilli(running.getStartTime()).atZone(zone).toLocalDate();
        runningSince.setText("since " + formatTime(running.getStartTime())
                + (startDay.equals(today) ? "" : ", " + formatShortDate(startDay)));
        stopButton.setVisibility(View.VISIBLE);
        runningCard.setStrokeWidth(dp(2));
        runningCard.setStrokeColor(activity == null
                ? ContextCompat.getColor(requireContext(), R.color.primary) : activity.getColor());
    }

    private void bindToday(long goalMs, LocalDate start) {
        DayTotals day = totals.get(today);
        long productive = day == null ? 0 : day.getProductiveMs();
        long wasted = day == null ? 0 : day.getWastedMs();
        long neutral = day == null ? 0 : day.getNeutralMs();

        todayFocus.setText("Focused today: " + DurationFormat.compact(productive)
                + " of " + DurationFormat.compact(goalMs));
        goalButton.setText("Goal " + DurationFormat.compact(goalMs));
        goalProgress.setProgress((int) Math.min(100, productive * 100 / goalMs));
        int barColor = wasted > productive ? R.color.heat_bad
                : productive >= goalMs ? R.color.heat_level_4 : R.color.heat_level_3;
        goalProgress.setIndicatorColor(ContextCompat.getColor(requireContext(), barColor));
        todayBreakdown.setText("Wasted " + DurationFormat.compact(wasted)
                + "  ·  Neutral (sleep, food…) " + DurationFormat.compact(neutral));

        int streak = TrackerStats.currentStreak(totals, today, goalMs);
        int best = TrackerStats.bestStreak(totals, start, today, goalMs);
        if (streak > 0) {
            streakText.setText("🔥 " + streak + (streak == 1 ? " day" : " days")
                    + " in a row on goal  ·  best " + best);
        } else {
            streakText.setText("No streak yet: hit your goal to start one"
                    + (best > 0 ? "  ·  best " + best : "") + ".");
        }
        motivationText.setText(TrackerStats.motivation(day, totals.get(today.minusDays(1)),
                goalMs, streak));
    }

    private void bindHeatmap(long goalMs, LocalDate start) {
        Map<LocalDate, HeatLevel> levels = new HashMap<>();
        int goalDays = 0;
        int badDays = 0;
        long productive = 0;
        for (Map.Entry<LocalDate, DayTotals> entry : totals.entrySet()) {
            LocalDate day = entry.getKey();
            if (day.isBefore(start) || day.isAfter(today)) {
                continue;
            }
            HeatLevel level = TrackerStats.level(entry.getValue(), goalMs, day.isBefore(today));
            levels.put(day, level);
            if (level == HeatLevel.LEVEL_4) {
                goalDays++;
            } else if (level == HeatLevel.BAD) {
                badDays++;
            }
            productive += entry.getValue().getProductiveMs();
        }
        heatmap.setData(today, TrackerStats.HEATMAP_WEEKS, levels);
        heatmap.setSelectedDay(selectedDay);
        yearSummary.setText(DurationFormat.compact(productive) + " focused  ·  "
                + goalDays + (goalDays == 1 ? " goal day" : " goal days") + "  ·  "
                + badDays + (badDays == 1 ? " bad day" : " bad days"));
        if (!heatmapScrolled) {
            heatmapScrolled = true;
            heatmapScroll.post(() -> heatmapScroll.scrollTo(heatmap.getWidth(), 0));
        }
    }

    private void bindSelectedDay(long goalMs, LocalDate start, long now) {
        LocalDate day = selectedDay;
        String date = formatLongDate(day);
        if (day.equals(today)) {
            date = "Today, " + date;
        } else if (day.equals(today.minusDays(1))) {
            date = "Yesterday, " + date;
        }
        dayTitle.setText(date);
        prevDayButton.setEnabled(day.isAfter(start));
        prevDayButton.setAlpha(day.isAfter(start) ? 1f : 0.3f);
        nextDayButton.setEnabled(day.isBefore(today));
        nextDayButton.setAlpha(day.isBefore(today) ? 1f : 0.3f);

        DayTotals dayTotals = totals.get(day);
        dayStatus.setText(dayStatus(dayTotals, goalMs, day.isBefore(today)));

        dayTotalsContainer.removeAllViews();
        if (dayTotals != null) {
            List<Map.Entry<Integer, Long>> entries = new ArrayList<>(dayTotals.getActivityTotals().entrySet());
            Collections.sort(entries, (a, b) -> Long.compare(b.getValue(), a.getValue()));
            long longest = entries.isEmpty() ? 1 : Math.max(1, entries.get(0).getValue());
            LayoutInflater inflater = LayoutInflater.from(requireContext());
            for (Map.Entry<Integer, Long> entry : entries) {
                ActivityType activity = activityById.get(entry.getKey());
                if (activity == null) {
                    continue;
                }
                View row = inflater.inflate(R.layout.item_day_total, dayTotalsContainer, false);
                ((TextView) row.findViewById(R.id.text_total_label)).setText(activity.displayName());
                ((TextView) row.findViewById(R.id.text_total_time))
                        .setText(DurationFormat.compact(entry.getValue()));
                LinearProgressIndicator bar = row.findViewById(R.id.progress_total);
                bar.setIndicatorColor(activity.getColor());
                // Opaque: a see-through track shows a darker seam where its rounded end overlaps it.
                int surface = MaterialColors.getColor(bar, com.google.android.material.R.attr.colorSurface);
                bar.setTrackColor(ColorUtils.compositeColors(
                        ColorUtils.setAlphaComponent(activity.getColor(), 0x30), surface));
                bar.setProgress((int) Math.max(1, entry.getValue() * 1000 / longest));
                dayTotalsContainer.addView(row);
            }
        }

        dayLogsContainer.removeAllViews();
        long dayStart = TrackerStats.startOfDay(day, zone);
        long dayEnd = TrackerStats.startOfDay(day.plusDays(1), zone);
        LayoutInflater inflater = LayoutInflater.from(requireContext());
        int shown = 0;
        for (TimeLog log : logs) {
            if (log.getStartTime() >= dayEnd || log.endOr(now) <= dayStart) {
                continue;
            }
            ActivityType activity = activityById.get(log.getActivityId());
            if (activity == null) {
                continue;
            }
            View row = inflater.inflate(R.layout.item_time_log, dayLogsContainer, false);
            row.findViewById(R.id.view_log_color).setBackgroundColor(activity.getColor());
            ((TextView) row.findViewById(R.id.text_log_title)).setText(activity.displayName()
                    + "  ·  " + DurationFormat.compact(log.endOr(now) - log.getStartTime()));
            ((TextView) row.findViewById(R.id.text_log_time)).setText(timeRange(log, day));
            TextView note = row.findViewById(R.id.text_log_note);
            if (log.getNote() != null && !log.getNote().isEmpty()) {
                note.setText(log.getNote());
                note.setVisibility(View.VISIBLE);
            }
            row.setOnClickListener(v -> TimeLogEditor.show(requireContext(), repo, activities, log,
                    day, this::refresh));
            dayLogsContainer.addView(row);
            shown++;
        }
        sessionsTitle.setVisibility(shown == 0 ? View.GONE : View.VISIBLE);
        dayEmpty.setVisibility(shown == 0 ? View.VISIBLE : View.GONE);
    }

    private String dayStatus(@Nullable DayTotals day, long goalMs, boolean dayIsOver) {
        HeatLevel level = TrackerStats.level(day, goalMs, dayIsOver);
        if (day == null || !day.hasLogs()) {
            return dayIsOver ? "Not tracked." : "Nothing logged yet today.";
        }
        long productive = day.getProductiveMs();
        switch (level) {
            case LEVEL_4:
                return "✅ Goal hit: " + DurationFormat.compact(productive) + " focused.";
            case BAD:
                if (day.getWastedMs() > productive) {
                    return "😬 Bad day: " + DurationFormat.compact(day.getWastedMs())
                            + " wasted, " + DurationFormat.compact(productive) + " focused.";
                }
                return "😴 Bad day: nothing productive.";
            case NONE:
                return "No focus yet today.";
            default:
                return "Focused " + DurationFormat.compact(productive) + " of "
                        + DurationFormat.compact(goalMs) + " ("
                        + (productive * 100 / goalMs) + "% of the goal).";
        }
    }

    private String timeRange(TimeLog log, LocalDate day) {
        LocalDate startDay = Instant.ofEpochMilli(log.getStartTime()).atZone(zone).toLocalDate();
        String start = (startDay.equals(day) ? "" : formatShortDate(startDay) + " ")
                + formatTime(log.getStartTime());
        if (log.isRunning()) {
            return start + " – now";
        }
        LocalDate endDay = Instant.ofEpochMilli(log.getEndTime()).atZone(zone).toLocalDate();
        return start + " – " + (endDay.equals(day) ? "" : formatShortDate(endDay) + " ")
                + formatTime(log.getEndTime());
    }

    private void selectDay(LocalDate day) {
        selectedDay = day;
        refresh();
    }

    @Override
    public void onActivityTap(ActivityType activity) {
        TrackerRepository.Change change = repo.toggle(activity.getId(), System.currentTimeMillis());
        refresh();
        String message;
        if (change.started != null) {
            message = "Started " + activity.displayName();
            if (change.stopped != null) {
                message += ". Stopped " + nameOf(change.stopped) + " after "
                        + DurationFormat.compact(change.stopped.getEndTime() - change.stopped.getStartTime());
            }
        } else {
            message = "Stopped " + activity.displayName() + " after " + DurationFormat.compact(
                    change.stopped.getEndTime() - change.stopped.getStartTime());
        }
        showUndo(message, change);
    }

    @Override
    public void onActivityLongPress(ActivityType activity) {
        ActivityEditor.show(requireContext(), repo, activity, this::refresh);
    }

    @Override
    public void onAddActivity() {
        ActivityEditor.show(requireContext(), repo, null, this::refresh);
    }

    private void stopTimer() {
        TrackerRepository.Change change = repo.stopRunning(System.currentTimeMillis());
        refresh();
        if (change != null && change.stopped != null) {
            showUndo("Stopped " + nameOf(change.stopped) + " after " + DurationFormat.compact(
                    change.stopped.getEndTime() - change.stopped.getStartTime()), change);
        }
    }

    private void addTimeManually() {
        if (activities.isEmpty()) {
            Toast.makeText(requireContext(), "Add an activity first", Toast.LENGTH_SHORT).show();
            return;
        }
        TimeLogEditor.show(requireContext(), repo, activities, null, selectedDay, this::refresh);
    }

    private void showGoalDialog() {
        String[] labels = new String[GOAL_HOURS.length];
        int checked = -1;
        for (int i = 0; i < GOAL_HOURS.length; i++) {
            labels[i] = GOAL_HOURS[i] + (GOAL_HOURS[i] == 1 ? " hour" : " hours");
            if (GOAL_HOURS[i] * 60 == settings.getGoalMinutes()) {
                checked = i;
            }
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Daily focus goal")
                .setSingleChoiceItems(labels, checked, (dialog, which) -> {
                    settings.setGoalMinutes(GOAL_HOURS[which] * 60);
                    dialog.dismiss();
                    refresh();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showUndo(String message, TrackerRepository.Change change) {
        View view = getView();
        if (view == null) {
            return;
        }
        Snackbar snackbar = Snackbar.make(view, message, Snackbar.LENGTH_LONG)
                .setAction("Undo", v -> {
                    repo.undo(change);
                    refresh();
                });
        View nav = requireActivity().findViewById(R.id.bottom_navigation);
        if (nav != null) {
            snackbar.setAnchorView(nav);
        }
        snackbar.show();
    }

    private String nameOf(TimeLog log) {
        ActivityType activity = activityById.get(log.getActivityId());
        return activity == null ? "timer" : activity.displayName();
    }

    private String formatTime(long millis) {
        boolean is24Hour = android.text.format.DateFormat.is24HourFormat(requireContext());
        return Instant.ofEpochMilli(millis).atZone(zone).toLocalTime()
                .format(DateTimeFormatter.ofPattern(is24Hour ? "HH:mm" : "h:mm a", Locale.getDefault()));
    }

    private static String formatShortDate(LocalDate day) {
        return day.format(DateTimeFormatter.ofPattern("EEE d MMM", Locale.getDefault()));
    }

    private static String formatLongDate(LocalDate day) {
        return day.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.getDefault()));
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
