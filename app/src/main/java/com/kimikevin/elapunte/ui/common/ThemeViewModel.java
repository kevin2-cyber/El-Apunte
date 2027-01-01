package com.kimikevin.elapunte.ui.common;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.LiveDataReactiveStreams;
import androidx.lifecycle.ViewModel;

import com.kimikevin.elapunte.repository.ThemeRepository;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;

/** Light, dark or system theme, for the theme bottom sheet. */
@HiltViewModel
public class ThemeViewModel extends ViewModel {
    private final ThemeRepository themeRepository;
    private final LiveData<Integer> themeMode;

    @Inject
    public ThemeViewModel(ThemeRepository themeRepository) {
        this.themeRepository = themeRepository;
        // Made once, so each observer shares one DataStore subscription
        this.themeMode = LiveDataReactiveStreams.fromPublisher(themeRepository.getThemeMode());
    }

    public LiveData<Integer> getThemeMode() {
        return themeMode;
    }

    public void setThemeMode(int mode) {
        themeRepository.setThemeMode(mode);
    }
}
