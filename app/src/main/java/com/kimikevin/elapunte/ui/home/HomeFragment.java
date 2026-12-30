package com.kimikevin.elapunte.ui.home;

import static com.kimikevin.elapunte.util.Utils.BOTTOM_SHEET_TAG;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.KeyEvent;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.Toolbar;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.search.SearchView;
import com.kimikevin.elapunte.R;
import com.kimikevin.elapunte.databinding.FragmentHomeBinding;
import com.kimikevin.elapunte.model.Note;
import com.kimikevin.elapunte.ui.common.ThemeBottomSheet;
import com.kimikevin.elapunte.ui.common.NoteAdapter;
import com.kimikevin.elapunte.ui.common.NoteViewModel;

import java.util.ArrayList;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class HomeFragment extends Fragment {
    private FragmentHomeBinding binding;
    private NoteViewModel noteViewModel;
    private NoteAdapter noteAdapter;
    private NoteAdapter searchAdapter;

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
            binding.searchViewNotes.setText(savedQuery);
            binding.searchBarNotes.setText(savedQuery);
        }
        noteViewModel.getFilteredNotes().observe(getViewLifecycleOwner(), notes -> {
            noteAdapter.submitList(new ArrayList<>(notes));
            String query = binding.searchViewNotes.getText().toString();
            searchAdapter.submitList(query.isEmpty() ? new ArrayList<>() : new ArrayList<>(notes));
            binding.emptyState.setVisibility(notes.isEmpty() ? View.VISIBLE : View.GONE);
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

//    private void setupSearchView() {
//        binding.searchView.clearFocus();
//        binding.searchView.setOnQueryTextListener(new androidx.appcompat.widget.SearchView.OnQueryTextListener() {
//            @Override
//            public boolean onQueryTextSubmit(String query) {
//                return false;
//            }
//
//            @Override
//            public boolean onQueryTextChange(String newText) {
//                noteViewModel.setSearchQuery(newText);
//                return true;
//            }
//        });
//    }

    private void setupSearch() {
        binding.searchViewNotes.setupWithSearchBar(binding.searchBarNotes);

        EditText searchInput = binding.searchViewNotes.getEditText();
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void afterTextChanged(Editable s) {

            }

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {

            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                noteViewModel.setSearchQuery(s.toString());
            }
        });

        // Keyboard search key: close the search screen, the bar keeps the query
        searchInput.setOnEditorActionListener((v, actionId, event) -> {
            binding.searchViewNotes.hide();
            return true;
        });

        // Whenever the search screen closes (back, arrow or search key),
        // show the active query on the bar so a filtered list never looks empty
        binding.searchViewNotes.addTransitionListener((searchView, previousState, newState) -> {
            if (newState == SearchView.TransitionState.HIDDEN) {
                binding.searchBarNotes.setText(searchView.getText());
            }
        });
    }

    private void initRecyclerView() {
        noteAdapter = new NoteAdapter(requireContext());
        searchAdapter = new NoteAdapter(requireContext());
        NoteAdapter.OnItemClickListener listener = new NoteAdapter.OnItemClickListener() {
            @Override
            public void onNoteClick(Note note) {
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