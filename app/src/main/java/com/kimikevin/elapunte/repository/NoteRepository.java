package com.kimikevin.elapunte.repository;

import androidx.lifecycle.LiveData;

import com.kimikevin.elapunte.data.local.dao.NoteDao;
import com.kimikevin.elapunte.model.Note;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javax.inject.Inject;
import javax.inject.Singleton;

import com.kimikevin.elapunte.util.Utils;

import timber.log.Timber;

/**
 * One shared copy for the whole app, so every screen's writes go through the same
 * background thread and run in the order they were made.
 */
@Singleton
public class NoteRepository {
    private final NoteDao noteDao;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    @Inject
    public NoteRepository(NoteDao noteDao) {
        this.noteDao = noteDao;
    }

    public LiveData<List<Note>> getAllNotes() {
        return noteDao.getAllNotes();
    }

    /** Notes in the trash, most recently trashed first. */
    public LiveData<List<Note>> getTrashedNotes() {
        return noteDao.getTrashedNotes();
    }

    public void insertNote(Note note) {
        executor.execute(() -> {
            long now = System.currentTimeMillis();
            note.setCreatedAt(now);
            note.setUpdatedAt(now);
            note.setDeletedAt(null);
            Timber.tag("NoteRepository").d("Inserting note: %s", note);
            noteDao.insert(note);
        });
    }

    public void updateNote(Note note) {
        executor.execute(() -> {
            long now = System.currentTimeMillis();
            Timber.tag("NoteRepository").d("Updating note %s at %s", note.getId(), now);
            noteDao.updateContent(note.getId(), note.getTitle(), note.getContent(), now);
        });
    }

    /** Soft delete: the note is hidden from the list but kept in the database. */
    public void deleteNote(Note note) {
        executor.execute(() -> {
            long now = System.currentTimeMillis();
            Timber.tag("NoteRepository").d("Soft-deleting note %s at %s", note.getId(), now);
            noteDao.softDelete(note.getId(), now);
        });
    }

    /**
     * Soft-deletes the given notes in one write.
     *
     * @return the deleted_at time given to them, needed to undo this batch.
     */
    public long deleteNotes(List<UUID> ids) {
        long now = System.currentTimeMillis();
        executor.execute(() -> {
            Timber.tag("NoteRepository").d("Soft-deleting %d notes at %s", ids.size(), now);
            noteDao.softDeleteAll(ids, now);
        });
        return now;
    }

    /** Undoes {@link #deleteNotes(List)} for the batch trashed at {@code deletedAt}. */
    public void restoreNotes(List<UUID> ids, long deletedAt) {
        executor.execute(() -> {
            long now = System.currentTimeMillis();
            Timber.tag("NoteRepository").d("Restoring %d notes at %s", ids.size(), now);
            noteDao.restoreAll(ids, deletedAt, now);
        });
    }

    /** Puts notes from the trash screen back on the home list, whenever they were trashed. */
    public void restoreFromTrash(List<UUID> ids) {
        executor.execute(() -> {
            long now = System.currentTimeMillis();
            Timber.tag("NoteRepository").d("Restoring %d notes from the trash at %s", ids.size(), now);
            noteDao.restoreFromTrash(ids, now);
        });
    }

    /**
     * Undoes {@link #restoreFromTrash(List)}: each note goes back in the trash with the
     * trash time it had before, given as note id to deleted_at.
     */
    public void moveBackToTrash(Map<UUID, Long> deletedAtById) {
        executor.execute(() -> {
            long now = System.currentTimeMillis();
            Timber.tag("NoteRepository").d("Moving %d restored notes back to the trash", deletedAtById.size());
            for (Map.Entry<UUID, Long> entry : deletedAtById.entrySet()) {
                noteDao.moveBackToTrash(entry.getKey(), entry.getValue(), now);
            }
        });
    }

    /**
     * Deletes for good every note that has been in the trash for {@link Utils#TRASH_RETENTION_DAYS}
     * days or more. Runs once each time the app starts.
     */
    public void purgeExpiredTrash() {
        executor.execute(() -> {
            long cutoff = System.currentTimeMillis() - Utils.TRASH_RETENTION_MILLIS;
            int count = noteDao.purgeDeletedBefore(cutoff);
            Timber.tag("NoteRepository").d("Purged %d notes older than %d days from the trash",
                    count, Utils.TRASH_RETENTION_DAYS);
        });
    }

    /** Deletes trashed notes for good. Notes that aren't in the trash are left alone. */
    public void deleteForever(List<UUID> ids) {
        executor.execute(() -> {
            Timber.tag("NoteRepository").d("Deleting %d notes for good", ids.size());
            noteDao.deleteTrashed(ids);
        });
    }

    /** Deletes every note in the trash for good. */
    public void emptyTrash() {
        executor.execute(() -> {
            int count = noteDao.deleteAllTrashed();
            Timber.tag("NoteRepository").d("Emptied the trash: %d notes", count);
        });
    }
}