package com.kimikevin.elapunte.repository;

import androidx.lifecycle.LiveData;

import com.kimikevin.elapunte.data.local.dao.NoteDao;
import com.kimikevin.elapunte.model.Note;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javax.inject.Inject;

import timber.log.Timber;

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
}