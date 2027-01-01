package com.kimikevin.elapunte.ui.home;

import static com.kimikevin.elapunte.util.Utils.BOTTOM_SHEET_TAG;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.snackbar.Snackbar;
import com.kimikevin.elapunte.R;
import com.kimikevin.elapunte.databinding.FragmentHomeBinding;
import com.kimikevin.elapunte.model.Note;
import com.kimikevin.elapunte.ui.common.DrawerHost;
import com.kimikevin.elapunte.ui.common.ThemeBottomSheet;
import com.kimikevin.elapunte.util.Utils;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class HomeFragment extends Fragment {
    private FragmentHomeBinding binding;
    private HomeViewModel homeViewModel;
    private NoteAdapter noteAdapter;
    private NoteAdapter searchAdapter;
    private RecentSearchAdapter recentSearchAdapter;
    private OnBackPressedCallback searchBackCallback;
    private OnBackPressedCallback selectionBackCallback;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        setupUI();
        setupViewModel();
    }

    private void setupViewModel() {
        homeViewModel = new ViewModelProvider(this).get(HomeViewModel.class);

        // The view model outlives this view (the fragment stays on the back stack while a
        // note is open), so put a kept query back on the bar
        String savedQuery = homeViewModel.getCurrentSearchQuery();
        if (!savedQuery.isEmpty()) {
            binding.etSearch.setText(savedQuery);
            binding.searchBarNotes.setText(savedQuery);
        }
        homeViewModel.getFilteredNotes().observe(getViewLifecycleOwner(), notes -> {
            noteAdapter.submitList(new ArrayList<>(notes));
            String query = homeViewModel.getCurrentSearchQuery();
            searchAdapter.setHighlightQuery(query);
            searchAdapter.submitList(query.isEmpty() ? new ArrayList<>() : new ArrayList<>(notes));
            binding.emptyState.setVisibility(notes.isEmpty() ? View.VISIBLE : View.GONE);
            renderSearchContent(query, notes);
            // A selected note may have been removed elsewhere; keep only what is still shown
            homeViewModel.retainSelection(notes);
            updateSelectAllIcon(homeViewModel.getSelectedIds().getValue(), notes);
        });

        homeViewModel.getRecentSearches().observe(getViewLifecycleOwner(), recent -> {
            recentSearchAdapter.submitList(recent);
            renderSearchContent(homeViewModel.getCurrentSearchQuery(),
                    homeViewModel.getFilteredNotes().getValue());
        });

        homeViewModel.getSelectedIds().observe(getViewLifecycleOwner(), this::renderSelection);

        observeNoteTrashedInEditor();

        homeViewModel.getIsReverseLayout().observe(getViewLifecycleOwner(), isReverse -> {
            LinearLayoutManager manager = (LinearLayoutManager) binding.rvNotes.getLayoutManager();
            if (manager != null) {
                manager.setReverseLayout(isReverse);
                manager.setStackFromEnd(isReverse);
            }
        });
    }

    /** The editor leaves the trashed note's id here when it moves the open note to the trash. */
    private void observeNoteTrashedInEditor() {
        SavedStateHandle handle = NavHostFragment.findNavController(this)
                .getBackStackEntry(R.id.homeFragment).getSavedStateHandle();
        handle.<String>getLiveData(Utils.KEY_TRASHED_NOTE_ID).observe(getViewLifecycleOwner(), id -> {
            if (id == null) return;
            Long trashedAt = handle.get(Utils.KEY_TRASHED_AT);
            // Clear rather than remove, so this LiveData keeps working for the next note
            handle.set(Utils.KEY_TRASHED_NOTE_ID, null);
            handle.set(Utils.KEY_TRASHED_AT, null);
            if (trashedAt == null) return;
            homeViewModel.rememberTrashedFromEditor(UUID.fromString(id), trashedAt);
            showMovedToTrashSnackbar(getString(R.string.moved_to_trash));
        });
    }

    private void setupUI() {
        binding.toolbarNotes.setNavigationOnClickListener(v -> {
            DrawerHost host = drawerHost();
            if (host != null) host.openDrawer();
        });
        binding.toolbarNotes.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.action_filter) {
                homeViewModel.toggleLayoutOrder();
            } else if (id == R.id.action_theme) {
                ThemeBottomSheet themeBottomSheet = new ThemeBottomSheet();
                themeBottomSheet.show(getParentFragmentManager(), BOTTOM_SHEET_TAG);
            }
            return false;
        });

        binding.floatingActionButton.setOnClickListener(v ->
                Navigation.findNavController(v).navigate(
                        HomeFragmentDirections.actionNoteListFragmentToEditNoteFragment()));

        setupSearch();
        initRecyclerView();
        setupSelectionMode();
    }

    private void setupSelectionMode() {
        // Back leaves selection mode. Enabled only while notes are selected, so it
        // doesn't get in the way of predictive back or the search screen otherwise.
        selectionBackCallback = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                homeViewModel.clearSelection();
            }
        };
        requireActivity().getOnBackPressedDispatcher()
                .addCallback(getViewLifecycleOwner(), selectionBackCallback);

        binding.btnSelectAll.setOnClickListener(v ->
                homeViewModel.toggleSelectAll(noteAdapter.getCurrentList()));

        binding.fabMoveToTrash.setOnClickListener(v -> {
            int count = homeViewModel.moveSelectedToTrash();
            if (count > 0) {
                showMovedToTrashSnackbar(
                        getResources().getQuantityString(R.plurals.notes_moved_to_trash, count, count));
            }
        });
    }

    /** Swaps the toolbar, search bar and + button for the selection header and trash button. */
    private void renderSelection(Set<UUID> selectedIds) {
        boolean selectionMode = selectedIds != null && !selectedIds.isEmpty();

        noteAdapter.setSelectedIds(selectionMode ? selectedIds : Set.of());
        selectionBackCallback.setEnabled(selectionMode);

        binding.toolbarNotes.setVisibility(selectionMode ? View.GONE : View.VISIBLE);
        binding.searchBarNotes.setVisibility(selectionMode ? View.GONE : View.VISIBLE);
        binding.selectionHeader.setVisibility(selectionMode ? View.VISIBLE : View.GONE);
        updateDrawerSwipe();

        if (selectionMode) {
            binding.floatingActionButton.hide();
            binding.fabMoveToTrash.show();
            int count = selectedIds.size();
            binding.tvSelectedCount.setText(
                    getResources().getQuantityString(R.plurals.selected_count, count, count));
        } else {
            binding.fabMoveToTrash.hide();
            binding.floatingActionButton.show();
        }
        updateSelectAllIcon(selectedIds, noteAdapter.getCurrentList());
    }

    private void updateSelectAllIcon(@Nullable Set<UUID> selectedIds, List<Note> shownNotes) {
        boolean allSelected = selectedIds != null && !shownNotes.isEmpty()
                && selectedIds.size() >= shownNotes.size();
        if (allSelected) {
            for (Note note : shownNotes) {
                if (!selectedIds.contains(note.getId())) {
                    allSelected = false;
                    break;
                }
            }
        }
        binding.ivSelectAll.setImageResource(
                allSelected ? R.drawable.ic_check_circle : R.drawable.ic_circle_outline);
    }

    private void showMovedToTrashSnackbar(@NonNull String message) {
        Snackbar snackbar = Snackbar.make(binding.getRoot(), message, Snackbar.LENGTH_LONG)
                .setAction(R.string.undo, v -> homeViewModel.undoMoveToTrash());

        // The root isn't a CoordinatorLayout, so lift the + button above the snackbar by hand
        snackbar.addCallback(new Snackbar.Callback() {
            @Override
            public void onShown(Snackbar sb) {
                if (binding == null) return;
                View bar = sb.getView();
                float lift = bar.getHeight()
                        + getResources().getDisplayMetrics().density * 8;
                binding.floatingActionButton.animate().translationY(-lift).start();
            }

            @Override
            public void onDismissed(Snackbar sb, int event) {
                if (binding == null) return;
                binding.floatingActionButton.animate().translationY(0f).start();
            }
        });
        snackbar.show();
    }

    private void setupSearch() {
        binding.searchBarNotes.setOnClickListener(v -> openSearch());
        binding.searchBarNotes.setNavigationOnClickListener(v -> openSearch());
        binding.btnSearchBack.setOnClickListener(v -> closeSearch());
        binding.btnClearSearch.setOnClickListener(v -> binding.etSearch.setText(""));

        binding.etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void afterTextChanged(Editable s) {

            }

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {

            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                binding.btnClearSearch.setVisibility(s.length() > 0 ? View.VISIBLE : View.GONE);
                homeViewModel.setSearchQuery(s.toString());
            }
        });

        // Keyboard search key: remember the query and drop the keyboard; results stay on screen
        binding.etSearch.setOnEditorActionListener((v, actionId, event) -> {
            homeViewModel.saveCurrentSearch();
            hideKeyboard();
            return true;
        });

        recentSearchAdapter = new RecentSearchAdapter(new RecentSearchAdapter.Listener() {
            @Override
            public void onRecentSearchClick(String query) {
                binding.etSearch.setText(query);
                binding.etSearch.setSelection(query.length());
                homeViewModel.saveCurrentSearch();
            }

            @Override
            public void onRecentSearchRemove(String query) {
                homeViewModel.removeRecentSearch(query);
            }
        });
        binding.rvRecentSearches.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvRecentSearches.setAdapter(recentSearchAdapter);
        binding.btnClearRecent.setOnClickListener(v -> homeViewModel.clearRecentSearches());

        // Back closes the search screen. Enabled only while it is open.
        searchBackCallback = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                closeSearch();
            }
        };
        requireActivity().getOnBackPressedDispatcher()
                .addCallback(getViewLifecycleOwner(), searchBackCallback);
    }

    private void openSearch() {
        binding.searchScreen.setVisibility(View.VISIBLE);
        searchBackCallback.setEnabled(true);
        updateDrawerSwipe();
        binding.etSearch.requestFocus();
        WindowCompat.getInsetsController(requireActivity().getWindow(), binding.etSearch)
                .show(WindowInsetsCompat.Type.ime());
    }

    private void closeSearch() {
        hideKeyboard();
        binding.searchScreen.setVisibility(View.GONE);
        searchBackCallback.setEnabled(false);
        updateDrawerSwipe();
        // Show the active query on the bar so a filtered list never looks empty
        binding.searchBarNotes.setText(homeViewModel.getCurrentSearchQuery());
    }

    /** The drawer can be swiped open only on the plain notes list, not over search or selection. */
    private void updateDrawerSwipe() {
        DrawerHost host = drawerHost();
        if (host == null || binding == null) return;
        boolean searchOpen = binding.searchScreen.getVisibility() == View.VISIBLE;
        boolean selecting = binding.selectionHeader.getVisibility() == View.VISIBLE;
        host.setDrawerSwipeEnabled(!searchOpen && !selecting);
    }

    @Nullable
    private DrawerHost drawerHost() {
        return getActivity() instanceof DrawerHost ? (DrawerHost) getActivity() : null;
    }

    private void hideKeyboard() {
        WindowCompat.getInsetsController(requireActivity().getWindow(), binding.etSearch)
                .hide(WindowInsetsCompat.Type.ime());
    }

    /**
     * What the search screen shows below the query field:
     * empty query -> recent searches, matches -> count and cards, none -> the no-results message.
     */
    private void renderSearchContent(String query, @Nullable List<Note> matches) {
        if (binding == null) return;
        boolean hasQuery = !query.isEmpty();
        int count = matches == null ? 0 : matches.size();
        List<String> recent = homeViewModel.getRecentSearches().getValue();

        binding.recentSearches.setVisibility(
                !hasQuery && recent != null && !recent.isEmpty() ? View.VISIBLE : View.GONE);
        binding.searchResults.setVisibility(hasQuery && count > 0 ? View.VISIBLE : View.GONE);
        binding.noResults.setVisibility(hasQuery && count == 0 ? View.VISIBLE : View.GONE);

        if (hasQuery) {
            binding.tvResultCount.setText(
                    getResources().getQuantityString(R.plurals.search_result_count, count, count));
            binding.tvNoResults.setText(getString(R.string.no_search_results, query));
        }
    }

    private void initRecyclerView() {
        noteAdapter = new NoteAdapter(requireContext());
        searchAdapter = new NoteAdapter(requireContext());
        NoteAdapter.OnItemClickListener listener = new NoteAdapter.OnItemClickListener() {
            @Override
            public void onNoteClick(Note note) {
                // In selection mode a tap selects or unselects instead of opening the note
                if (homeViewModel.isSelectionMode()) {
                    homeViewModel.toggleSelection(note.getId());
                    return;
                }
                // Opening a result from the search screen counts as a finished search
                if (binding.searchScreen.getVisibility() == View.VISIBLE) {
                    homeViewModel.saveCurrentSearch();
                }
                HomeFragmentDirections.ActionNoteListFragmentToEditNoteFragment action =
                        HomeFragmentDirections.actionNoteListFragmentToEditNoteFragment();
                action.setNoteId(note.getId().toString());
                action.setNoteTitle(note.getTitle());
                action.setNoteContent(note.getContent());
                action.setNoteUpdatedAt(note.getUpdatedAt());
                Navigation.findNavController(requireView()).navigate(action);
            }

            @Override
            public void onNoteLongClick(Note note) {
                homeViewModel.toggleSelection(note.getId());
            }
        };
        noteAdapter.setListener(listener);
        searchAdapter.setListener(listener);
        // Selection happens on the main list only, not inside the search screen
        searchAdapter.setSelectionEnabled(false);

        LinearLayoutManager layoutManager = new LinearLayoutManager(requireContext());
        binding.rvNotes.setLayoutManager(layoutManager);
        binding.rvNotes.setItemAnimator(new DefaultItemAnimator());
        binding.rvNotes.setAdapter(noteAdapter);

        binding.rvSearchResults.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvSearchResults.setAdapter(searchAdapter);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}