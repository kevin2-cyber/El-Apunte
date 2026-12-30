package com.kimikevin.elapunte.ui.home;

import static com.kimikevin.elapunte.util.Utils.BOTTOM_SHEET_TAG;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.kimikevin.elapunte.R;
import com.kimikevin.elapunte.databinding.FragmentHomeBinding;
import com.kimikevin.elapunte.model.Note;
import com.kimikevin.elapunte.ui.common.ThemeBottomSheet;
import com.kimikevin.elapunte.ui.common.NoteAdapter;
import com.kimikevin.elapunte.ui.common.NoteViewModel;

import java.util.ArrayList;
import java.util.List;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class HomeFragment extends Fragment {
    private FragmentHomeBinding binding;
    private NoteViewModel noteViewModel;
    private NoteAdapter noteAdapter;
    private NoteAdapter searchAdapter;
    private RecentSearchAdapter recentSearchAdapter;
    private OnBackPressedCallback searchBackCallback;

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
        noteViewModel = new ViewModelProvider(requireActivity()).get(NoteViewModel.class);

        // The view model outlives this view, so put a kept query back on the bar
        String savedQuery = noteViewModel.getCurrentSearchQuery();
        if (!savedQuery.isEmpty()) {
            binding.etSearch.setText(savedQuery);
            binding.searchBarNotes.setText(savedQuery);
        }
        noteViewModel.getFilteredNotes().observe(getViewLifecycleOwner(), notes -> {
            noteAdapter.submitList(new ArrayList<>(notes));
            String query = noteViewModel.getCurrentSearchQuery();
            searchAdapter.setHighlightQuery(query);
            searchAdapter.submitList(query.isEmpty() ? new ArrayList<>() : new ArrayList<>(notes));
            binding.emptyState.setVisibility(notes.isEmpty() ? View.VISIBLE : View.GONE);
            renderSearchContent(query, notes);
        });

        noteViewModel.getRecentSearches().observe(getViewLifecycleOwner(), recent -> {
            recentSearchAdapter.submitList(recent);
            renderSearchContent(noteViewModel.getCurrentSearchQuery(),
                    noteViewModel.getFilteredNotes().getValue());
        });

        noteViewModel.getIsReverseLayout().observe(getViewLifecycleOwner(), isReverse -> {
            LinearLayoutManager manager = (LinearLayoutManager) binding.rvNotes.getLayoutManager();
            if (manager != null) {
                manager.setReverseLayout(isReverse);
                manager.setStackFromEnd(isReverse);
            }
        });
    }

    private void setupUI() {
        binding.toolbarNotes.setOnMenuItemClickListener(item -> {
            int id = item.getItemId();
            if (id == R.id.action_filter) {
                noteViewModel.toggleLayoutOrder();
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
                noteViewModel.setSearchQuery(s.toString());
            }
        });

        // Keyboard search key: remember the query and drop the keyboard; results stay on screen
        binding.etSearch.setOnEditorActionListener((v, actionId, event) -> {
            noteViewModel.saveCurrentSearch();
            hideKeyboard();
            return true;
        });

        recentSearchAdapter = new RecentSearchAdapter(new RecentSearchAdapter.Listener() {
            @Override
            public void onRecentSearchClick(String query) {
                binding.etSearch.setText(query);
                binding.etSearch.setSelection(query.length());
                noteViewModel.saveCurrentSearch();
            }

            @Override
            public void onRecentSearchRemove(String query) {
                noteViewModel.removeRecentSearch(query);
            }
        });
        binding.rvRecentSearches.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvRecentSearches.setAdapter(recentSearchAdapter);
        binding.btnClearRecent.setOnClickListener(v -> noteViewModel.clearRecentSearches());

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
        binding.etSearch.requestFocus();
        WindowCompat.getInsetsController(requireActivity().getWindow(), binding.etSearch)
                .show(WindowInsetsCompat.Type.ime());
    }

    private void closeSearch() {
        hideKeyboard();
        binding.searchScreen.setVisibility(View.GONE);
        searchBackCallback.setEnabled(false);
        // Show the active query on the bar so a filtered list never looks empty
        binding.searchBarNotes.setText(noteViewModel.getCurrentSearchQuery());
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
        List<String> recent = noteViewModel.getRecentSearches().getValue();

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
                // Opening a result from the search screen counts as a finished search
                if (binding.searchScreen.getVisibility() == View.VISIBLE) {
                    noteViewModel.saveCurrentSearch();
                }
                HomeFragmentDirections.ActionNoteListFragmentToEditNoteFragment action =
                        HomeFragmentDirections.actionNoteListFragmentToEditNoteFragment();
                action.setNoteId(note.getId().toString());
                action.setNoteTitle(note.getTitle());
                action.setNoteContent(note.getContent());
                Navigation.findNavController(requireView()).navigate(action);
            }

            @Override
            public void onNoteDelete(Note note) {
                noteViewModel.deleteNote(note);
                Toast.makeText(requireContext(), "Note deleted", Toast.LENGTH_SHORT).show();
            }
        };
        noteAdapter.setListener(listener);
        searchAdapter.setListener(listener);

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