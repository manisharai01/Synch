package com.yourname.todonotes.adapter;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.graphics.ColorUtils;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.card.MaterialCardView;
import com.yourname.todonotes.R;
import com.yourname.todonotes.model.ActivityType;
import com.yourname.todonotes.tracker.DayTotals;
import com.yourname.todonotes.tracker.DurationFormat;
import java.util.ArrayList;
import java.util.List;

/** The tracker's grid of activity tiles, with an "Add" tile at the end. */
public class ActivityTileAdapter extends RecyclerView.Adapter<ActivityTileAdapter.TileViewHolder> {

    public interface Listener {
        void onActivityTap(ActivityType activity);

        void onActivityLongPress(ActivityType activity);

        void onAddActivity();
    }

    private static final int TYPE_ACTIVITY = 0;
    private static final int TYPE_ADD = 1;

    private final Listener listener;
    private final List<ActivityType> activities = new ArrayList<>();
    @Nullable
    private DayTotals today;
    private int runningActivityId = -1;

    public ActivityTileAdapter(Listener listener) {
        this.listener = listener;
    }

    /** {@code runningActivityId} is -1 when no timer runs. */
    public void submit(List<ActivityType> activities, @Nullable DayTotals today, int runningActivityId) {
        this.activities.clear();
        this.activities.addAll(activities);
        this.today = today;
        this.runningActivityId = runningActivityId;
        notifyDataSetChanged();
    }

    @Override
    public int getItemViewType(int position) {
        return position < activities.size() ? TYPE_ACTIVITY : TYPE_ADD;
    }

    @Override
    public int getItemCount() {
        return activities.size() + 1;
    }

    @NonNull
    @Override
    public TileViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_activity_tile, parent, false);
        return new TileViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TileViewHolder holder, int position) {
        if (getItemViewType(position) == TYPE_ADD) {
            holder.bindAdd(listener);
        } else {
            ActivityType activity = activities.get(position);
            long todayMs = today == null ? 0 : today.getActivityMs(activity.getId());
            holder.bind(activity, todayMs, activity.getId() == runningActivityId, listener);
        }
    }

    static class TileViewHolder extends RecyclerView.ViewHolder {
        private final MaterialCardView card;
        private final TextView emoji;
        private final TextView name;
        private final TextView time;
        private final int defaultTextColor;
        private final int secondaryTextColor;

        TileViewHolder(@NonNull View itemView) {
            super(itemView);
            card = itemView.findViewById(R.id.card_tile);
            emoji = itemView.findViewById(R.id.text_tile_emoji);
            name = itemView.findViewById(R.id.text_tile_name);
            time = itemView.findViewById(R.id.text_tile_time);
            defaultTextColor = name.getCurrentTextColor();
            secondaryTextColor = time.getCurrentTextColor();
        }

        void bind(ActivityType activity, long todayMs, boolean running, Listener listener) {
            String icon = activity.getEmoji();
            emoji.setText(icon == null || icon.trim().isEmpty() ? "⏱️" : icon);
            name.setText(activity.getName());
            int color = activity.getColor();
            if (running) {
                card.setCardBackgroundColor(color);
                card.setStrokeColor(color);
                name.setTextColor(Color.WHITE);
                time.setTextColor(Color.WHITE);
                time.setText("● " + DurationFormat.compact(todayMs));
            } else {
                card.setCardBackgroundColor(ColorUtils.setAlphaComponent(color, 0x26));
                card.setStrokeColor(ColorUtils.setAlphaComponent(color, 0x80));
                name.setTextColor(defaultTextColor);
                time.setTextColor(secondaryTextColor);
                time.setText(todayMs > 0 ? DurationFormat.compact(todayMs) : "–");
            }
            card.setContentDescription(activity.getName() + (running ? ", running" : ""));
            card.setOnClickListener(v -> listener.onActivityTap(activity));
            card.setOnLongClickListener(v -> {
                listener.onActivityLongPress(activity);
                return true;
            });
        }

        void bindAdd(Listener listener) {
            emoji.setText("＋");
            name.setText(R.string.tracker_add_activity);
            name.setTextColor(defaultTextColor);
            time.setText("");
            card.setCardBackgroundColor(Color.TRANSPARENT);
            card.setStrokeColor(secondaryTextColor);
            card.setContentDescription(itemView.getContext().getString(R.string.tracker_add_activity));
            card.setOnClickListener(v -> listener.onAddActivity());
            card.setOnLongClickListener(null);
        }
    }
}
