package com.yourname.todonotes.model;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

/**
 * Something you can time in the tracker: Study, Work, Sleep, Gossip...
 * {@link #kind} says whether its time counts for you, against you, or neither
 * (see {@link com.yourname.todonotes.tracker.ActivityKind}).
 */
@Entity(tableName = "activity_types")
public class ActivityType {
    @PrimaryKey(autoGenerate = true)
    private int id;

    @NonNull
    private String name = "";

    private String emoji;

    private int kind;

    /** ARGB colour of its tile and bars. */
    private int color;

    private int sortOrder;

    public ActivityType() {
    }

    @Ignore
    public ActivityType(@NonNull String name, String emoji, int kind, int color, int sortOrder) {
        this.name = name;
        this.emoji = emoji;
        this.kind = kind;
        this.color = color;
        this.sortOrder = sortOrder;
    }

    /** "📚 Study", or just the name when there is no emoji. */
    @NonNull
    public String displayName() {
        return emoji == null || emoji.trim().isEmpty() ? name : emoji + " " + name;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    @NonNull
    public String getName() {
        return name;
    }

    public void setName(@NonNull String name) {
        this.name = name;
    }

    public String getEmoji() {
        return emoji;
    }

    public void setEmoji(String emoji) {
        this.emoji = emoji;
    }

    public int getKind() {
        return kind;
    }

    public void setKind(int kind) {
        this.kind = kind;
    }

    public int getColor() {
        return color;
    }

    public void setColor(int color) {
        this.color = color;
    }

    public int getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(int sortOrder) {
        this.sortOrder = sortOrder;
    }
}
