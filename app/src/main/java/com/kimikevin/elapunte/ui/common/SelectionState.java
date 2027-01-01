package com.kimikevin.elapunte.ui.common;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.kimikevin.elapunte.model.Note;

import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Which notes are selected on one list. Each screen's ViewModel owns its own copy, so a
 * selection on the home list never shows up in the trash and the other way round.
 * Selection mode is on while the set is not empty.
 */
public class SelectionState {
    private final MutableLiveData<Set<UUID>> selectedIds = new MutableLiveData<>(Collections.emptySet());

    public LiveData<Set<UUID>> getSelectedIds() {
        return selectedIds;
    }

    @NonNull
    public Set<UUID> current() {
        Set<UUID> ids = selectedIds.getValue();
        return ids == null ? Collections.emptySet() : ids;
    }

    public boolean isActive() {
        return !current().isEmpty();
    }

    /** Selects or unselects one note. Unselecting the last one ends selection mode. */
    public void toggle(@NonNull UUID id) {
        Set<UUID> ids = new LinkedHashSet<>(current());
        if (!ids.remove(id)) {
            ids.add(id);
        }
        selectedIds.setValue(Collections.unmodifiableSet(ids));
    }

    /** The "All" circle: selects every shown note, or clears the selection if all are selected. */
    public void toggleAll(@NonNull List<Note> shownNotes) {
        Set<UUID> all = new LinkedHashSet<>();
        for (Note note : shownNotes) {
            all.add(note.getId());
        }
        if (current().containsAll(all)) {
            clear();
        } else {
            selectedIds.setValue(Collections.unmodifiableSet(all));
        }
    }

    public void clear() {
        if (isActive()) {
            selectedIds.setValue(Collections.emptySet());
        }
    }

    /** Drops selected ids whose notes are no longer in the shown list. */
    public void retain(@NonNull List<Note> shownNotes) {
        Set<UUID> current = current();
        if (current.isEmpty()) return;
        Set<UUID> shown = new HashSet<>();
        for (Note note : shownNotes) {
            shown.add(note.getId());
        }
        Set<UUID> kept = new LinkedHashSet<>(current);
        kept.retainAll(shown);
        if (kept.size() != current.size()) {
            selectedIds.setValue(Collections.unmodifiableSet(kept));
        }
    }
}
