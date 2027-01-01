package com.kimikevin.elapunte.ui.trash;

import android.content.DialogInterface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.color.MaterialColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.kimikevin.elapunte.R;
import com.kimikevin.elapunte.databinding.FragmentTrashBinding;
import com.kimikevin.elapunte.model.Note;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import dagger.hilt.android.AndroidEntryPoint;

/**
 * The trash: notes moved to the trash, with restore, delete forever and empty trash.
 * Drawn to match the Figma "Phase 2 · Recycle bin" frames.
 */
@AndroidEntryPoint
public class TrashFragment extends Fragment {
    private FragmentTrashBinding binding;
    private TrashViewModel trashViewModel;
    private TrashNotesAdapter adapter;
    private OnBackPressedCallback selectionBackCallback;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        binding = FragmentTrashBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        trashViewModel = new ViewModelProvider(this).get(TrashViewModel.class);

        // Back arrow returns to the notes list
        binding.toolbar.setNavigationOnClickListener(v ->
                Navigation.findNavController(v).navigateUp());

        initRecyclerView();
        setupSelectionMode();
        observeViewModel();
    }

    private void initRecyclerView() {
        adapter = new TrashNotesAdapter(requireContext());
        adapter.setListener(new TrashNotesAdapter.OnItemClickListener() {
            @Override
            public void onNoteClick(Note note) {
                trashViewModel.toggleSelection(note.getId());
            }

            @Override
            public void onNoteLongClick(Note note) {
                trashViewModel.toggleSelection(note.getId());
            }
        });
        binding.rvTrashNotes.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvTrashNotes.setAdapter(adapter);
    }

    private void observeViewModel() {
        trashViewModel.getTrashedNotes().observe(getViewLifecycleOwner(), notes -> {
            List<Note> shown = notes == null ? new ArrayList<>() : new ArrayList<>(notes);
            adapter.submitList(shown);

            boolean empty = shown.isEmpty();
            binding.emptyState.setVisibility(empty ? View.VISIBLE : View.GONE);
            binding.cardTrashInfo.setVisibility(empty ? View.GONE : View.VISIBLE);
            binding.rvTrashNotes.setVisibility(empty ? View.GONE : View.VISIBLE);

            // A selected note may have gone (restored, deleted, or purged); keep only what's shown
            trashViewModel.retainSelection(shown);
            updateSelectAllIcon(trashViewModel.getSelectedIds().getValue(), shown);
        });

        trashViewModel.getSelectedIds().observe(getViewLifecycleOwner(), this::renderSelection);
    }

    private void setupSelectionMode() {
        // Back leaves selection mode. Enabled only while notes are selected, so the
        // system back gesture returns to the notes list otherwise.
        selectionBackCallback = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                trashViewModel.clearSelection();
            }
        };
        requireActivity().getOnBackPressedDispatcher()
                .addCallback(getViewLifecycleOwner(), selectionBackCallback);

        binding.btnSelectAll.setOnClickListener(v ->
                trashViewModel.toggleSelectAll(adapter.getCurrentList()));

        binding.btnRestore.setOnClickListener(v -> {
            int count = trashViewModel.restoreSelected();
            if (count > 0) {
                showRestoredSnackbar(count);
            }
        });

        binding.btnDeleteForever.setOnClickListener(v -> {
            if (trashViewModel.isEverythingSelected()) {
                confirmEmptyTrash();
            } else {
                confirmDeleteForever();
            }
        });
    }

    /** Swaps the toolbar for the selection header, and shows the restore / delete forever toolbar. */
    private void renderSelection(Set<UUID> selectedIds) {
        boolean selectionMode = selectedIds != null && !selectedIds.isEmpty();

        adapter.setSelectedIds(selectionMode ? selectedIds : Set.of());
        selectionBackCallback.setEnabled(selectionMode);

        binding.toolbar.setVisibility(selectionMode ? View.GONE : View.VISIBLE);
        binding.selectionHeader.setVisibility(selectionMode ? View.VISIBLE : View.GONE);
        binding.trashSelectionToolbar.setVisibility(selectionMode ? View.VISIBLE : View.GONE);

        if (selectionMode) {
            int count = selectedIds.size();
            binding.tvSelectedCount.setText(
                    getResources().getQuantityString(R.plurals.selected_count, count, count));
        }
        updateSelectAllIcon(selectedIds, adapter.getCurrentList());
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

    private void confirmDeleteForever() {
        int count = trashViewModel.getSelectedCount();
        if (count == 0) return;
        showDestructiveDialog(
                getResources().getQuantityString(R.plurals.delete_forever_title, count, count),
                getResources().getQuantityString(R.plurals.delete_forever_message, count, count),
                R.string.delete_forever,
                () -> trashViewModel.deleteSelectedForever());
    }

    private void confirmEmptyTrash() {
        int count = adapter.getCurrentList().size();
        if (count == 0) return;
        showDestructiveDialog(
                getString(R.string.empty_trash_title),
                getResources().getQuantityString(R.plurals.empty_trash_message, count, count),
                R.string.empty_trash,
                () -> trashViewModel.emptyTrash());
    }

    /** A confirm dialog whose confirm button is drawn in the error colour, as in the design. */
    private void showDestructiveDialog(String title, String message, int confirmLabel, Runnable onConfirm) {
        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext(), R.style.ThemeOverlay_App_EditorDialog)
                .setTitle(title)
                .setMessage(message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(confirmLabel, (d, which) -> onConfirm.run())
                .show();
        dialog.getButton(DialogInterface.BUTTON_POSITIVE).setTextColor(
                MaterialColors.getColor(binding.getRoot(), com.google.android.material.R.attr.colorError));
    }

    private void showRestoredSnackbar(int count) {
        Snackbar.make(binding.getRoot(),
                        getResources().getQuantityString(R.plurals.notes_restored, count, count),
                        Snackbar.LENGTH_LONG)
                .setAction(R.string.undo, v -> trashViewModel.undoRestore())
                .show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
