package com.kimikevin.elapunte.ui.editnote;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.kimikevin.elapunte.model.Note;
import com.kimikevin.elapunte.repository.NoteRepository;

import java.util.Collections;
import java.util.UUID;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;

/** The editor: saving a new or edited note, and moving it to the trash. */
@HiltViewModel
public class EditNoteViewModel extends ViewModel {
    public enum SaveStatus { EMPTY, NO_CHANGES, SUCCESS }

    private final NoteRepository repository;
    private final MutableLiveData<SaveStatus> _saveStatus = new MutableLiveData<>();

    @Inject
    public EditNoteViewModel(NoteRepository repository) {
        this.repository = repository;
    }

    public LiveData<SaveStatus> getSaveStatus() {
        return _saveStatus;
    }

    /**
     * @param noteId id of the note being edited, or {@code null} when creating a new note.
     */
    public void saveNote(@NonNull String rawTitle, @NonNull String rawContent,
                         @NonNull String originalTitle, @NonNull String originalContent,
                         @Nullable UUID noteId) {
        String title = rawTitle.trim();
        String content = rawContent.trim();

        if (title.isEmpty() && content.isEmpty()) {
            _saveStatus.setValue(SaveStatus.EMPTY);
            return;
        }

        boolean hasChanges = !title.equals(originalTitle) || !content.equals(originalContent);
        if (!hasChanges) {
            _saveStatus.setValue(SaveStatus.NO_CHANGES);
            return;
        }

        Note note = new Note(rawTitle, rawContent);
        if (noteId != null) {
            note.setId(noteId);
            repository.updateNote(note);
        } else {
            repository.insertNote(note);
        }

        _saveStatus.setValue(SaveStatus.SUCCESS);
    }

    public void resetSaveStatus() {
        _saveStatus.setValue(null);
    }

    /**
     * Moves the open note to the trash.
     *
     * @return the time it was trashed, which the notes list needs for the snackbar's Undo.
     */
    public long moveNoteToTrash(@NonNull UUID noteId) {
        return repository.deleteNotes(Collections.singletonList(noteId));
    }
}