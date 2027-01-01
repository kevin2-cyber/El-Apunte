package com.kimikevin.elapunte.ui.home;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.LiveDataReactiveStreams;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.ViewModel;

import com.kimikevin.elapunte.model.Note;
import com.kimikevin.elapunte.repository.NoteRepository;
import com.kimikevin.elapunte.repository.SearchHistoryRepository;
import com.kimikevin.elapunte.ui.common.SelectionState;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;

/** The home screen: the note list, search and recent searches, list order, and multi-select. */
@HiltViewModel
public class HomeViewModel extends ViewModel {
    private final NoteRepository repository;
    private final SearchHistoryRepository searchHistoryRepository;
    private final LiveData<List<Note>> allNotes;
    private final LiveData<List<String>> recentSearches;

    private final MutableLiveData<String> _searchQuery;
    private final MutableLiveData<Boolean> _isReverseLayout;
    private final MediatorLiveData<List<Note>> _filteredNotes = new MediatorLiveData<>();

    private final SelectionState selection = new SelectionState();
    // Last batch moved to the trash, kept so the snackbar's Undo can bring it back
    private List<UUID> lastTrashedIds = Collections.emptyList();
    private long lastTrashedAt;

    @Inject
    public HomeViewModel(NoteRepository repository, SearchHistoryRepository searchHistoryRepository,
                         SavedStateHandle savedStateHandle) {
        this.repository = repository;
        this.searchHistoryRepository = searchHistoryRepository;
        allNotes = repository.getAllNotes();
        recentSearches = LiveDataReactiveStreams.fromPublisher(searchHistoryRepository.getRecentSearches());

        this._searchQuery = savedStateHandle.getLiveData("search_query", "");
        this._isReverseLayout = savedStateHandle.getLiveData("is_reverse", false);

        _filteredNotes.addSource(allNotes, notes -> performFilter(notes, _searchQuery.getValue()));
        _filteredNotes.addSource(_searchQuery, query -> performFilter(allNotes.getValue(), query));
    }

    // ---- Note list and search ----

    private void performFilter(List<Note> notes, String query) {
        if (notes == null) return;
        if (query == null || query.isEmpty()) {
            _filteredNotes.setValue(notes);
            return;
        }

        String needle = query.toLowerCase(Locale.ROOT);
        List<Note> filtered = notes.stream()
                .filter(n -> n.getTitle().toLowerCase(Locale.ROOT).contains(needle) ||
                        n.getContent().toLowerCase(Locale.ROOT).contains(needle))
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

    // ---- List order ----

    public void toggleLayoutOrder() {
        Boolean current = _isReverseLayout.getValue();
        _isReverseLayout.setValue(current == null ? false : !current);
    }

    public LiveData<Boolean> getIsReverseLayout() {
        return _isReverseLayout;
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

    /**
     * Moves the selected notes to the trash and ends selection mode.
     *
     * @return how many notes were moved.
     */
    public int moveSelectedToTrash() {
        List<UUID> ids = new ArrayList<>(selection.current());
        if (ids.isEmpty()) return 0;
        lastTrashedAt = repository.deleteNotes(ids);
        lastTrashedIds = ids;
        selection.clear();
        return ids.size();
    }

    /** Remembers a note the editor just moved to the trash, so the snackbar's Undo can bring it back. */
    public void rememberTrashedFromEditor(@NonNull UUID id, long trashedAt) {
        lastTrashedIds = Collections.singletonList(id);
        lastTrashedAt = trashedAt;
    }

    /** Brings back the last batch moved to the trash. */
    public void undoMoveToTrash() {
        if (lastTrashedIds.isEmpty()) return;
        repository.restoreNotes(lastTrashedIds, lastTrashedAt);
        lastTrashedIds = Collections.emptyList();
    }
}