package com.kimikevin.elapunte.ui.editnote;

import android.os.Bundle;
import android.text.Editable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavBackStackEntry;
import androidx.navigation.NavController;
import androidx.navigation.Navigation;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.kimikevin.elapunte.R;
import com.kimikevin.elapunte.databinding.FragmentEditNoteBinding;
import com.kimikevin.elapunte.util.Utils;

import java.util.UUID;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class EditNoteFragment extends Fragment {
    private FragmentEditNoteBinding binding;
    private EditNoteViewModel editNoteViewModel;
    private UUID noteId;
    private String originalTitle;
    private String originalContent;
    private long updatedAt;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            EditNoteFragmentArgs args = EditNoteFragmentArgs.fromBundle(getArguments());
            String idStr = args.getNoteId();
            if (idStr != null) {
                noteId = UUID.fromString(idStr);
            }
            originalTitle = args.getNoteTitle() != null ? args.getNoteTitle() : "";
            originalContent = args.getNoteContent() != null ? args.getNoteContent() : "";
            updatedAt = args.getNoteUpdatedAt();
        } else {
            originalTitle = "";
            originalContent = "";
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentEditNoteBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        editNoteViewModel = new ViewModelProvider(this).get(EditNoteViewModel.class);

        // Only pre-fill on first creation; EditTexts restore their own text after config changes.
        if (savedInstanceState == null) {
            binding.etTitle.setText(originalTitle);
            binding.etContent.setText(originalContent);
        }

        binding.toolbar.setNavigationOnClickListener(v -> saveNote());

        // Last edited date under the title ("Today", "Yesterday", "24 Dec", "12 Nov 2025").
        // A new note has no date yet, so the line stays hidden.
        String editedDate = noteId != null ? Utils.formatChatTimestamp(updatedAt) : "";
        binding.tvEditedDate.setText(editedDate);
        binding.tvEditedDate.setVisibility(editedDate.isEmpty() ? View.GONE : View.VISIBLE);

        // Only a saved note can go to the trash.
        binding.floatingToolbar.setVisibility(noteId != null ? View.VISIBLE : View.GONE);
        binding.floatingToolbarDelete.setOnClickListener(v -> confirmMoveToTrash());

        editNoteViewModel.getSaveStatus().observe(getViewLifecycleOwner(), status -> {
            if (status == null) return;

            switch (status) {
                case EMPTY -> Toast.makeText(requireContext(), R.string.empty_note_error, Toast.LENGTH_LONG).show();
                case NO_CHANGES -> Toast.makeText(requireContext(), R.string.no_changes_detected, Toast.LENGTH_LONG).show();
                case SUCCESS -> Navigation.findNavController(requireView()).popBackStack();
            }

            editNoteViewModel.resetSaveStatus();
        });
    }

    private void saveNote() {
        editNoteViewModel.saveNote(
                textOf(binding.etTitle),
                textOf(binding.etContent),
                originalTitle,
                originalContent,
                noteId
        );
    }

    private void confirmMoveToTrash() {
        if (noteId == null) return;
        new MaterialAlertDialogBuilder(requireContext(), R.style.ThemeOverlay_App_EditorDialog)
                .setTitle(R.string.move_to_trash_title)
                .setMessage(R.string.move_to_trash_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.move_to_trash, (dialog, which) -> {
                    long trashedAt = editNoteViewModel.moveNoteToTrash(noteId);
                    NavController navController = Navigation.findNavController(requireView());
                    // Tell the notes list, so it can show "Moved to trash" with Undo
                    NavBackStackEntry previous = navController.getPreviousBackStackEntry();
                    if (previous != null) {
                        previous.getSavedStateHandle().set(Utils.KEY_TRASHED_AT, trashedAt);
                        previous.getSavedStateHandle().set(Utils.KEY_TRASHED_NOTE_ID, noteId.toString());
                    }
                    navController.popBackStack();
                })
                .show();
    }

    @NonNull
    private static String textOf(@NonNull EditText editText) {
        Editable text = editText.getText();
        return text != null ? text.toString() : "";
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}