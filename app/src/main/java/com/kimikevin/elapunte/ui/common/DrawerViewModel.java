package com.kimikevin.elapunte.ui.common;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.ViewModel;

import com.kimikevin.elapunte.model.Note;
import com.kimikevin.elapunte.repository.NoteRepository;

import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;

/** The navigation drawer: how many notes are in All notes and in Trash. */
@HiltViewModel
public class DrawerViewModel extends ViewModel {
    private final MediatorLiveData<Integer> noteCount = new MediatorLiveData<>();
    private final MediatorLiveData<Integer> trashCount = new MediatorLiveData<>();

    @Inject
    public DrawerViewModel(NoteRepository repository) {
        noteCount.addSource(repository.getAllNotes(),
                notes -> noteCount.setValue(sizeOf(notes)));
        trashCount.addSource(repository.getTrashedNotes(),
                notes -> trashCount.setValue(sizeOf(notes)));
    }

    public LiveData<Integer> getNoteCount() {
        return noteCount;
    }

    public LiveData<Integer> getTrashCount() {
        return trashCount;
    }

    private static int sizeOf(List<Note> notes) {
        return notes == null ? 0 : notes.size();
    }
}
