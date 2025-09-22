package com.yourname.todonotes.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "idea_items")
public class IdeaItem {
    @PrimaryKey(autoGenerate = true)
    private int id;
    
    private String title;
    private String content;
    private String label;
    private int colorCode;
    private long createdAt;

    public IdeaItem() {
        this.createdAt = System.currentTimeMillis();
        this.colorCode = 0xFFFFFFFF; // Default white color
    }

    public IdeaItem(String title, String content, String label) {
        this();
        this.title = title;
        this.content = content;
        this.label = label;
    }

    // Getters and setters
    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public int getColorCode() {
        return colorCode;
    }

    public void setColorCode(int colorCode) {
        this.colorCode = colorCode;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }
}