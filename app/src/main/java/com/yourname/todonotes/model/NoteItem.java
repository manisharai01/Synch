package com.yourname.todonotes.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "note_items")
public class NoteItem {
    @PrimaryKey(autoGenerate = true)
    private int id;
    
    private String title;
    private String content;
    private int parentId; // For hierarchical notes (chapters/sub-notes)
    private int orderIndex; // For ordering within same level
    private long createdAt;
    private long modifiedAt;

    public NoteItem() {
        this.createdAt = System.currentTimeMillis();
        this.modifiedAt = System.currentTimeMillis();
        this.parentId = -1; // Root level
        this.orderIndex = 0;
    }

    public NoteItem(String title, String content) {
        this();
        this.title = title;
        this.content = content;
    }

    public NoteItem(String title, String content, int parentId) {
        this(title, content);
        this.parentId = parentId;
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
        this.modifiedAt = System.currentTimeMillis();
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
        this.modifiedAt = System.currentTimeMillis();
    }

    public int getParentId() {
        return parentId;
    }

    public void setParentId(int parentId) {
        this.parentId = parentId;
    }

    public int getOrderIndex() {
        return orderIndex;
    }

    public void setOrderIndex(int orderIndex) {
        this.orderIndex = orderIndex;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    public long getModifiedAt() {
        return modifiedAt;
    }

    public void setModifiedAt(long modifiedAt) {
        this.modifiedAt = modifiedAt;
    }
}