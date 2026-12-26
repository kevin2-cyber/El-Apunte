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

    /** Epoch millis when the note was first created. Never changes. */
    @ColumnInfo(name = "created_at")
    private long createdAt;

    /** Epoch millis of the last change (edit or delete). Used for ordering and, later, sync. */
    @ColumnInfo(name = "updated_at")
    private long updatedAt;

    /** Epoch millis when the note was soft-deleted, or {@code null} if the note is active. */
    @Nullable
    @ColumnInfo(name = "deleted_at")
    private Long deletedAt;

    public Note(String title, String content) {
        this.title = title;
        this.content = content;
        long now = System.currentTimeMillis();
        this.createdAt = now;
        this.updatedAt = now;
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

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    public long getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(long updatedAt) {
        this.updatedAt = updatedAt;
    }

    @Nullable
    public Long getDeletedAt() {
        return deletedAt;
    }

    public void setDeletedAt(@Nullable Long deletedAt) {
        this.deletedAt = deletedAt;
    }

    public boolean isDeleted() {
        return deletedAt != null;
    }

    public String getDisplayDate() {
        return Utils.formatChatTimestamp(updatedAt);
    }

    @NonNull
    @Override
    public String toString() {
        return "Note{" +
                "id=" + id +
                ", title='" + title + '\'' +
                ", content='" + content + '\'' +
                ", createdAt=" + createdAt +
                ", updatedAt=" + updatedAt +
                ", deletedAt=" + deletedAt +
                '}';
    }

    @Override
    public boolean equals(@Nullable Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        Note note = (Note) obj;
        return createdAt == note.createdAt
                && updatedAt == note.updatedAt
                && Objects.equals(id, note.id)
                && Objects.equals(title, note.title)
                && Objects.equals(content, note.content)
                && Objects.equals(deletedAt, note.deletedAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, title, content, createdAt, updatedAt, deletedAt);
    }
}
