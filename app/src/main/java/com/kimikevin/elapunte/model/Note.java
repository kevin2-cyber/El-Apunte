package com.kimikevin.elapunte.model;


import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;


import com.fasterxml.uuid.Generators;
import com.kimikevin.elapunte.util.Utils;

import java.util.Objects;
import java.util.UUID;

@Entity(tableName = "note_table")
public class Note {
    @PrimaryKey()
    @NonNull
    @ColumnInfo(name = "note_id")
    private UUID id = Generators.timeBasedEpochGenerator().generate();

    @ColumnInfo(name = "title")
    private String title;
    @ColumnInfo(name = "content")
    private String content;
    @ColumnInfo(name = "formatted_date")
    private String formattedDate;
    @ColumnInfo(name = "timestamp")
    private long timestamp;

    public Note(String title, String content) {
        this.title = title;
        this.content = content;
        this.timestamp = System.currentTimeMillis();
    }

    @Ignore
    public Note() {}


    @NonNull
    public UUID getId() {
        return id;
    }

    public void setId(@NonNull UUID id) {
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

    public String getFormattedDate() {
        return formattedDate;
    }

    public String getDisplayDate() {
        return Utils.formatChatTimestamp(timestamp);
    }

    public void setFormattedDate(String formattedDate) {
        this.formattedDate = formattedDate;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }

    @NonNull
    @Override
    public String toString() {
        return "Note{" +
                "id=" + id +
                ", title='" + title + '\'' +
                ", content='" + content + '\'' +
                ", formattedDate=" + formattedDate +
                '}';
    }

    @Override
    public boolean equals(@Nullable Object obj) {
     if (this == obj) return true;
     if (obj == null || getClass() != obj.getClass()) return false;
     Note note = (Note) obj;
     return Objects.equals(id, note.id)
             && title.equals(note.title)
             && content.equals(note.content)
             && Objects.equals(formattedDate, note.formattedDate)
             && timestamp == note.timestamp;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id,title,content,formattedDate,timestamp);
    }
}