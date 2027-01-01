package com.kimikevin.elapunte.ui.trash;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;

import com.kimikevin.elapunte.model.Note;
import com.kimikevin.elapunte.repository.NoteRepository;
import com.kimikevin.elapunte.ui.common.SelectionState;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;

/** The trash screen: notes moved to the trash, restoring them, and deleting them for good. */
@HiltViewModel
public class TrashViewModel extends ViewModel {
    private final NoteRepository repository;
    private final LiveData<List<Note>> trashedNotes;
    private final SelectionState selection = new SelectionState();
    // Last batch restored, with each note's old trash time, so the snackbar's Undo can put it back
    private Map<UUID, Long> lastRestored = Collections.emptyMap();

    @Inject
    public TrashViewModel(NoteRepository repository) {
        this.repository = repository;
        this.trashedNotes = repository.getTrashedNotes();
    }

    /** Trashed notes, most recently trashed first. */
    public LiveData<List<Note>> getTrashedNotes() {
        return trashedNotes;
    }

    // ---- Multi-select ----

    public LiveData<Set<UUID>> getSelectedIds() {
        return selection.getSelectedIds();
    }

    public boolean isSelectionMode() {
        return selection.isActive();
    }

    public int getSelectedCount() {
        return selection.current().size();
    }

    /** True when every note in the trash is selected, so deleting them empties the trash. */
    public boolean isEverythingSelected() {
        List<Note> notes = trashedNotes.getValue();
        if (notes == null || notes.isEmpty()) return false;
        Set<UUID> selected = selection.current();
        for (Note note : notes) {
            if (!selected.contains(note.getId())) return false;
        }
        return true;
    }

    public void toggleSelection(@NonNull UUID id) {
        selection.toggle(id);
    }

    public void toggleSelectAll(@NonNull List<Note> shownNotes) {
        selection.toggleAll(shownNotes);
    }

    public void clearSelection() {
        selection.clear();
    }

    public void retainSelection(@NonNull List<Note> shownNotes) {
        selection.retain(shownNotes);
    }

    // ---- Actions ----

    /**
     * Puts the selected notes back on the home list and ends selection mode.
     *
     * @return how many notes were restored.
     */
    public int restoreSelected() {
        Set<UUID> selected = selection.current();
        if (selected.isEmpty()) return 0;

        // Remember when each note was trashed, for Undo
        Map<UUID, Long> restored = new LinkedHashMap<>();
        List<Note> notes = trashedNotes.getValue();
        if (notes != null) {
            for (Note note : notes) {
                Long deletedAt = note.getDeletedAt();
                if (deletedAt != null && selected.contains(note.getId())) {
                    restored.put(note.getId(), deletedAt);
                }
            }
        }

        repository.restoreFromTrash(new ArrayList<>(selected));
        lastRestored = restored;
        selection.clear();
        return selected.size();
    }

    /** Puts the last restored batch back in the trash, keeping each note's old trash time. */
    public void undoRestore() {
        if (lastRestored.isEmpty()) return;
        repository.moveBackToTrash(lastRestored);
        lastRestored = Collections.emptyMap();
    }

    /** Deletes the selected notes for good. Ask the user first: this can't be undone. */
    public int deleteSelectedForever() {
        List<UUID> ids = new ArrayList<>(selection.current());
        if (ids.isEmpty()) return 0;
        repository.deleteForever(ids);
        selection.clear();
        return ids.size();
    }

    /** Deletes every trashed note for good. Ask the user first: this can't be undone. */
    public void emptyTrash() {
        repository.emptyTrash();
        selection.clear();
    }
}
