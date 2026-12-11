package com.yourname.todonotes.ui;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PointF;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import com.yourname.todonotes.R;
import com.yourname.todonotes.tracker.HeatLevel;
import com.yourname.todonotes.tracker.TrackerStats;
import java.time.LocalDate;
import java.util.Collections;
import java.util.Map;

/**
 * A GitHub-style year: one column per week (Monday on top), one square per day, coloured by
 * {@link HeatLevel}. Today is outlined, the selected day more strongly. Tap a day to select it.
 */
public class HeatmapView extends View {

    public interface OnDayClickListener {
        void onDayClick(@NonNull LocalDate day);
    }

    private static final String[] MONTHS = {
            "Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    };
    private static final String[] WEEKDAYS = {"Mon", "", "Wed", "", "Fri", "", ""};

    private final Paint cellPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint outlinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final int[] levelColors = new int[HeatLevel.values().length];
    private final int todayColor;
    private final int selectedColor;
    private final float cell;
    private final float gap;
    private final float radius;
    private final float edge;
    private final float todayStroke;
    private final float selectedStroke;
    private final float labelWidth;
    private final float labelHeight;

    private LocalDate today = LocalDate.now();
    private int weeks = TrackerStats.HEATMAP_WEEKS;
    private LocalDate start = TrackerStats.heatmapStart(today, weeks);
    private Map<LocalDate, HeatLevel> levels = Collections.emptyMap();
    @Nullable
    private LocalDate selected;
    @Nullable
    private OnDayClickListener listener;

    public HeatmapView(Context context) {
        this(context, null);
    }

    public HeatmapView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        float dp = getResources().getDisplayMetrics().density;
        cell = 14 * dp;
        gap = 3 * dp;
        radius = 3 * dp;
        edge = 3 * dp;
        todayStroke = 1.5f * dp;
        selectedStroke = 2.5f * dp;

        textPaint.setTextSize(TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_SP, 10, getResources().getDisplayMetrics()));
        TypedArray a = context.obtainStyledAttributes(new int[]{android.R.attr.textColorSecondary});
        textPaint.setColor(a.getColor(0, Color.GRAY));
        a.recycle();
        labelWidth = textPaint.measureText("Wed") + 6 * dp;
        labelHeight = textPaint.getTextSize() + 6 * dp;

        levelColors[HeatLevel.NONE.ordinal()] = ContextCompat.getColor(context, R.color.heat_none);
        levelColors[HeatLevel.BAD.ordinal()] = ContextCompat.getColor(context, R.color.heat_bad);
        levelColors[HeatLevel.LEVEL_1.ordinal()] = ContextCompat.getColor(context, R.color.heat_level_1);
        levelColors[HeatLevel.LEVEL_2.ordinal()] = ContextCompat.getColor(context, R.color.heat_level_2);
        levelColors[HeatLevel.LEVEL_3.ordinal()] = ContextCompat.getColor(context, R.color.heat_level_3);
        levelColors[HeatLevel.LEVEL_4.ordinal()] = ContextCompat.getColor(context, R.color.heat_level_4);
        todayColor = ContextCompat.getColor(context, R.color.heat_today_outline);
        selectedColor = ContextCompat.getColor(context, R.color.heat_selected_outline);
        outlinePaint.setStyle(Paint.Style.STROKE);
    }

    /** Shows {@code weeks} weeks ending with the week of {@code today}. Days missing from {@code levels} are NONE. */
    public void setData(@NonNull LocalDate today, int weeks, @NonNull Map<LocalDate, HeatLevel> levels) {
        boolean resize = weeks != this.weeks;
        this.today = today;
        this.weeks = weeks;
        this.start = TrackerStats.heatmapStart(today, weeks);
        this.levels = levels;
        if (resize) {
            requestLayout();
        }
        invalidate();
    }

    public void setSelectedDay(@Nullable LocalDate day) {
        selected = day;
        invalidate();
    }

    public void setOnDayClickListener(@Nullable OnDayClickListener listener) {
        this.listener = listener;
    }

    /** The colour level drawn for {@code day}. */
    @NonNull
    public HeatLevel getLevel(@NonNull LocalDate day) {
        HeatLevel level = levels.get(day);
        return level == null ? HeatLevel.NONE : level;
    }

    /** Centre of the day's square in this view's coordinates, or null if it isn't shown. */
    @Nullable
    public PointF getDayCenter(@NonNull LocalDate day) {
        if (day.isBefore(start) || day.isAfter(today)) {
            return null;
        }
        long index = day.toEpochDay() - start.toEpochDay();
        int column = (int) (index / 7);
        int row = (int) (index % 7);
        return new PointF(cellLeft(column) + cell / 2, cellTop(row) + cell / 2);
    }

    @Nullable
    LocalDate dayAt(float x, float y) {
        float gridX = x - cellLeft(0);
        float gridY = y - cellTop(0);
        if (gridX < 0 || gridY < 0) {
            return null;
        }
        int column = (int) (gridX / (cell + gap));
        int row = (int) (gridY / (cell + gap));
        if (column >= weeks || row >= 7) {
            return null;
        }
        LocalDate day = start.plusDays(column * 7L + row);
        return day.isAfter(today) ? null : day;
    }

    private float cellLeft(int column) {
        return getPaddingLeft() + labelWidth + column * (cell + gap);
    }

    private float cellTop(int row) {
        return getPaddingTop() + labelHeight + row * (cell + gap);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = (int) Math.ceil(cellLeft(weeks) - gap + edge + getPaddingRight());
        int height = (int) Math.ceil(cellTop(7) - gap + edge + getPaddingBottom());
        setMeasuredDimension(resolveSize(width, widthMeasureSpec), resolveSize(height, heightMeasureSpec));
    }

    /**
     * Left edge of the weekday labels: the part of this view its scrolling parent shows, so the
     * labels stay put while the year scrolls sideways under them.
     */
    private float labelsLeft() {
        if (!(getParent() instanceof View)) {
            return 0;
        }
        View parent = (View) getParent();
        float visibleLeft = parent.getScrollX() + parent.getPaddingLeft() - getLeft();
        return Math.max(0, Math.min(visibleLeft, getWidth() - getPaddingLeft() - labelWidth));
    }

    /** Right edge of the weekday labels; squares left of it are hidden under them. */
    private float labelsRight() {
        return labelsLeft() + getPaddingLeft() + labelWidth - gap;
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);
        float textBaseline = getPaddingTop() + textPaint.getTextSize();
        float labelsLeft = labelsLeft();

        canvas.save();
        canvas.clipRect(labelsRight(), 0, getWidth(), getHeight());

        // A month's name sits over the first week that starts in it.
        for (int column = 0; column < weeks; column++) {
            int month = start.plusWeeks(column).getMonthValue();
            boolean firstWeekOfMonth = column == 0
                    || month != start.plusWeeks(column - 1).getMonthValue();
            boolean roomForLabel = column > 0 || start.plusWeeks(2).getMonthValue() == month;
            if (firstWeekOfMonth && roomForLabel) {
                canvas.drawText(MONTHS[month - 1], cellLeft(column), textBaseline, textPaint);
            }
        }

        for (int column = 0; column < weeks; column++) {
            for (int row = 0; row < 7; row++) {
                LocalDate day = start.plusDays(column * 7L + row);
                if (day.isAfter(today)) {
                    break;
                }
                float left = cellLeft(column);
                float top = cellTop(row);
                rect.set(left, top, left + cell, top + cell);
                cellPaint.setColor(levelColors[getLevel(day).ordinal()]);
                canvas.drawRoundRect(rect, radius, radius, cellPaint);

                if (day.equals(selected)) {
                    drawOutline(canvas, selectedColor, selectedStroke);
                } else if (day.equals(today)) {
                    drawOutline(canvas, todayColor, todayStroke);
                }
            }
        }

        canvas.restore();

        for (int row = 0; row < 7; row++) {
            if (!WEEKDAYS[row].isEmpty()) {
                float y = cellTop(row) + cell / 2 + textPaint.getTextSize() / 3;
                canvas.drawText(WEEKDAYS[row], labelsLeft + getPaddingLeft(), y, textPaint);
            }
        }
    }

    private void drawOutline(Canvas canvas, int color, float strokeWidth) {
        outlinePaint.setColor(color);
        outlinePaint.setStrokeWidth(strokeWidth);
        float inset = -strokeWidth / 2;
        rect.inset(inset, inset);
        canvas.drawRoundRect(rect, radius + strokeWidth / 2, radius + strokeWidth / 2, outlinePaint);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (event.getActionMasked() == MotionEvent.ACTION_UP && event.getX() >= labelsRight()) {
            LocalDate day = dayAt(event.getX(), event.getY());
            if (day != null) {
                performClick();
                if (listener != null) {
                    listener.onDayClick(day);
                }
            }
        }
        // Take the whole gesture; a scrolling parent still steals it once it turns into a drag.
        return true;
    }

    @Override
    public boolean performClick() {
        return super.performClick();
    }
}
