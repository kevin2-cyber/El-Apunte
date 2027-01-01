package com.kimikevin.elapunte.ui.trash;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;

import com.kimikevin.elapunte.model.Note;
import com.kimikevin.elapunte.repository.NoteRepository;
import com.kimikevin.elapunte.ui.common.SelectionState;

import java.util.ArrayList;
import java.util.List;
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

    /** Puts the selected notes back on the home list and ends selection mode. */
    public int restoreSelected() {
        List<UUID> ids = new ArrayList<>(selection.current());
        if (ids.isEmpty()) return 0;
        repository.restoreFromTrash(ids);
        selection.clear();
        return ids.size();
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
