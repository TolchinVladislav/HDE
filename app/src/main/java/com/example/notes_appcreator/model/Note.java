package com.example.notes_appcreator.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "notes")
public class Note {
    @PrimaryKey(autoGenerate = true)
    public int id;
    public String title;
    public String content;
    public long createdAt;
    public int color;
    public boolean pinned;
    public long lastupdated;
    public String level;

    public Note( String title,  String content,  long createdAt,  int color, boolean pinned, long lastupdated){
        this.title = title;
        this.content = content;
        this.createdAt = createdAt;
        this.color = color;
        this.pinned = pinned;
        this.lastupdated = lastupdated;
        this.level = "A1";
    }
}
