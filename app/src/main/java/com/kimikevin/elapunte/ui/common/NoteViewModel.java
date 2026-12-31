package com.kimikevin.elapunte.ui.common;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.LiveDataReactiveStreams;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.ViewModel;

import com.kimikevin.elapunte.model.Note;
import com.kimikevin.elapunte.repository.NoteRepository;
import com.kimikevin.elapunte.repository.SearchHistoryRepository;
import com.kimikevin.elapunte.repository.ThemeRepository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;

@HiltViewModel
public class NoteViewModel extends ViewModel {
    private final NoteRepository repository;
    private final ThemeRepository themeRepository;
    private final SearchHistoryRepository searchHistoryRepository;
    private final LiveData<List<Note>> allNotes;
    private final LiveData<List<String>> recentSearches;

    private final MutableLiveData<String> _searchQuery;
    private final MutableLiveData<Boolean> _isReverseLayout;
    public enum SaveStatus { EMPTY, NO_CHANGES, SUCCESS}
    private final MutableLiveData<SaveStatus> _saveStatus = new MutableLiveData<>();
    private final MediatorLiveData<List<Note>> _filteredNotes = new MediatorLiveData<>();

    // Multi-select: ids of the selected notes. Selection mode is on while this is not empty.
    private final MutableLiveData<Set<UUID>> _selectedIds = new MutableLiveData<>(Collections.emptySet());
    // Last batch moved to the trash, kept so the snackbar's Undo can bring it back
    private List<UUID> lastTrashedIds = Collections.emptyList();
    private long lastTrashedAt;

    @Inject
    public NoteViewModel(NoteRepository repository, ThemeRepository themeRepository,
                         SearchHistoryRepository searchHistoryRepository, SavedStateHandle savedStateHandle) {
        this.repository = repository;
        this.themeRepository = themeRepository;
        this.searchHistoryRepository = searchHistoryRepository;
        allNotes = repository.getAllNotes();
        recentSearches = LiveDataReactiveStreams.fromPublisher(searchHistoryRepository.getRecentSearches());

        this._searchQuery = savedStateHandle.getLiveData("search_query", "");
        this._isReverseLayout = savedStateHandle.getLiveData("is_reverse", false);


        _filteredNotes.addSource(allNotes, notes -> performFilter(notes, _searchQuery.getValue()));
        _filteredNotes.addSource(_searchQuery, query -> performFilter(allNotes.getValue(), query));
    }

    private void performFilter(List<Note> notes, String query) {
        if (notes == null) return;
        if (query == null || query.isEmpty()) {
            _filteredNotes.setValue(notes);
            return;
        }

        List<Note> filtered = notes.stream()
                .filter(n -> n.getTitle().toLowerCase().contains(query.toLowerCase()) ||
                        n.getContent().toLowerCase().contains(query.toLowerCase()))
                .collect(Collectors.toList());

        _filteredNotes.setValue(filtered);
    }

    public void setSearchQuery(String query) {
        _searchQuery.setValue(query);
    }

    public String getCurrentSearchQuery() {
        String query = _searchQuery.getValue();
        return query == null ? "" : query;
    }

    public LiveData<List<Note>> getFilteredNotes() {
        return _filteredNotes;
    }

    // ---- Recent searches ----

    public LiveData<List<String>> getRecentSearches() {
        return recentSearches;
    }

    /** Remembers the current query as a recent search (keyboard search key, or opening a result). */
    public void saveCurrentSearch() {
        searchHistoryRepository.add(getCurrentSearchQuery());
    }

    public void removeRecentSearch(String query) {
        searchHistoryRepository.remove(query);
    }

    public void clearRecentSearches() {
        searchHistoryRepository.clear();
    }

    public void toggleLayoutOrder() {
        Boolean current = _isReverseLayout.getValue();
        _isReverseLayout.setValue(current == null ? false : !current);
    }

    public LiveData<Boolean> getIsReverseLayout() {
        return _isReverseLayout;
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

    public void deleteNote(Note note) {
      repository.deleteNote(note);
    }

    /** Moves one note to the trash from the editor. */
    public void moveNoteToTrash(@NonNull UUID noteId) {
        repository.deleteNotes(Collections.singletonList(noteId));
    }

    // ---- Multi-select ----

    public LiveData<Set<UUID>> getSelectedIds() {
        return _selectedIds;
    }

    private Set<UUID> currentSelection() {
        Set<UUID> ids = _selectedIds.getValue();
        return ids == null ? Collections.emptySet() : ids;
    }

    public boolean isSelectionMode() {
        return !currentSelection().isEmpty();
    }

    /** Selects or unselects one note. Unselecting the last one ends selection mode. */
    public void toggleSelection(@NonNull UUID id) {
        Set<UUID> ids = new LinkedHashSet<>(currentSelection());
        if (!ids.remove(id)) {
            ids.add(id);
        }
        _selectedIds.setValue(Collections.unmodifiableSet(ids));
    }

    /** The "All" circle: selects every shown note, or clears the selection if all are selected. */
    public void toggleSelectAll(@NonNull List<Note> shownNotes) {
        Set<UUID> all = new LinkedHashSet<>();
        for (Note note : shownNotes) {
            all.add(note.getId());
        }
        if (currentSelection().containsAll(all)) {
            clearSelection();
        } else {
            _selectedIds.setValue(Collections.unmodifiableSet(all));
        }
    }

    public void clearSelection() {
        if (isSelectionMode()) {
            _selectedIds.setValue(Collections.emptySet());
        }
    }

    /** Drops selected ids whose notes are no longer in the shown list. */
    public void retainSelection(@NonNull List<Note> shownNotes) {
        Set<UUID> current = currentSelection();
        if (current.isEmpty()) return;
        Set<UUID> shown = new HashSet<>();
        for (Note note : shownNotes) {
            shown.add(note.getId());
        }
        Set<UUID> kept = new LinkedHashSet<>(current);
        kept.retainAll(shown);
        if (kept.size() != current.size()) {
            _selectedIds.setValue(Collections.unmodifiableSet(kept));
        }
    }

    /**
     * Moves the selected notes to the trash and ends selection mode.
     *
     * @return how many notes were moved.
     */
    public int moveSelectedToTrash() {
        List<UUID> ids = new ArrayList<>(currentSelection());
        if (ids.isEmpty()) return 0;
        lastTrashedAt = repository.deleteNotes(ids);
        lastTrashedIds = ids;
        _selectedIds.setValue(Collections.emptySet());
        return ids.size();
    }

    /** Brings back the last batch moved to the trash. */
    public void undoMoveToTrash() {
        if (lastTrashedIds.isEmpty()) return;
        repository.restoreNotes(lastTrashedIds, lastTrashedAt);
        lastTrashedIds = Collections.emptyList();
    }

    public LiveData<Integer> getThemeMode() {
        return LiveDataReactiveStreams.fromPublisher(themeRepository.getThemeMode());
    }

    public void setThemeMode(int mode) {
        themeRepository.setThemeMode(mode);
    }
}