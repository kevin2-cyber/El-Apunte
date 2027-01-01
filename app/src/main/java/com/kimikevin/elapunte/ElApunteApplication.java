package com.kimikevin.elapunte;

import android.app.Application;

import androidx.appcompat.app.AppCompatDelegate;

import com.kimikevin.elapunte.repository.NoteRepository;
import com.kimikevin.elapunte.repository.ThemeRepository;

import javax.inject.Inject;

import dagger.hilt.android.HiltAndroidApp;
import timber.log.Timber;

@HiltAndroidApp
public class ElApunteApplication extends Application {
    @Inject
    ThemeRepository themeRepository;
    @Inject
    NoteRepository noteRepository;

    @Override
    public void onCreate() {
        super.onCreate();
        if (BuildConfig.DEBUG) {
            Timber.plant(new Timber.DebugTree());
        }
        // Use blockingFirst() to set the theme as early as possible on startup
        try {
            int mode = themeRepository.getThemeMode().blockingFirst();
            AppCompatDelegate.setDefaultNightMode(mode);
        } catch (Exception e) {
            Timber.e(e, "Error loading theme from DataStore");
        }
        // Delete for good the notes that have been in the trash for 30 days (on the background thread)
        noteRepository.purgeExpiredTrash();
    }
}
