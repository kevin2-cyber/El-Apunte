package com.kimikevin.elapunte.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.kimikevin.elapunte.model.Note;

import java.util.List;
import java.util.UUID;

@Dao
public interface NoteDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(Note note);

    /** Updates only the editable fields, so created_at and deleted_at are never overwritten. */
    @Query("UPDATE note_table SET title = :title, content = :content, updated_at = :updatedAt " +
            "WHERE note_id = :id")
    void updateContent(UUID id, String title, String content, long updatedAt);

    @Query("UPDATE note_table SET deleted_at = :deletedAt, updated_at = :deletedAt WHERE note_id = :id")
    void softDelete(UUID id, long deletedAt);

    /** Soft-deletes several notes at once (multi-select "Move to trash"). */
    @Query("UPDATE note_table SET deleted_at = :deletedAt, updated_at = :deletedAt WHERE note_id IN (:ids)")
    void softDeleteAll(List<UUID> ids, long deletedAt);

    /**
     * Brings back notes that were moved to the trash at {@code deletedAt} (the snackbar's Undo).
     * Matching on deleted_at leaves alone any of these notes that were trashed at another time.
     */
    @Query("UPDATE note_table SET deleted_at = NULL, updated_at = :restoredAt " +
            "WHERE note_id IN (:ids) AND deleted_at = :deletedAt")
    void restoreAll(List<UUID> ids, long deletedAt, long restoredAt);

    /** Permanently removes notes that were soft-deleted before {@code cutoff} (epoch millis). */
    @Query("DELETE FROM note_table WHERE deleted_at IS NOT NULL AND deleted_at < :cutoff")
    int purgeDeletedBefore(long cutoff);

    @Query("SELECT * FROM note_table WHERE deleted_at IS NULL ORDER BY updated_at DESC")
    LiveData<List<Note>> getAllNotes();

    @Query("SELECT * FROM note_table WHERE deleted_at IS NOT NULL ORDER BY deleted_at DESC")
    LiveData<List<Note>> getTrashedNotes();

    /** Restore from the trash screen: brings notes back whenever they were trashed. */
    @Query("UPDATE note_table SET deleted_at = NULL, updated_at = :restoredAt " +
            "WHERE note_id IN (:ids) AND deleted_at IS NOT NULL")
    void restoreFromTrash(List<UUID> ids, long restoredAt);

    /** Deletes the given notes for good, but only ones that are in the trash. */
    @Query("DELETE FROM note_table WHERE note_id IN (:ids) AND deleted_at IS NOT NULL")
    int deleteTrashed(List<UUID> ids);

    @Query("DELETE FROM note_table WHERE deleted_at IS NOT NULL")
    int deleteAllTrashed();

    /**
     * Puts a restored note back in the trash with its old trash time (the trash screen's Undo),
     * so its 30 days keep counting from when it was first trashed. Leaves it alone if it is
     * already back in the trash.
     */
    @Query("UPDATE note_table SET deleted_at = :deletedAt, updated_at = :updatedAt " +
            "WHERE note_id = :id AND deleted_at IS NULL")
    void moveBackToTrash(UUID id, long deletedAt, long updatedAt);
}