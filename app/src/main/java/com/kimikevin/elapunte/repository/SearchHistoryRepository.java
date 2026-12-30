package com.kimikevin.elapunte.repository;

import static com.kimikevin.elapunte.util.Utils.RECENT_SEARCHES_KEY;

import androidx.annotation.NonNull;
import androidx.datastore.preferences.core.MutablePreferences;
import androidx.datastore.preferences.core.Preferences;
import androidx.datastore.preferences.core.PreferencesKeys;
import androidx.datastore.rxjava3.RxDataStore;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.UnaryOperator;

import javax.inject.Inject;
import javax.inject.Singleton;

import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.core.Single;

/**
 * Recent searches shown on the search screen, newest first. Kept in the app's
 * DataStore as one string, one query per line (queries are single-line).
 */
@Singleton
public class SearchHistoryRepository {
    private static final int MAX_RECENT = 10;
    private static final String SEPARATOR = "\n";

    private final RxDataStore<Preferences> dataStore;
    private final Preferences.Key<String> recentKey = PreferencesKeys.stringKey(RECENT_SEARCHES_KEY);

    @Inject
    public SearchHistoryRepository(RxDataStore<Preferences> dataStore) {
        this.dataStore = dataStore;
    }

    public Flowable<List<String>> getRecentSearches() {
        return dataStore.data().map(prefs -> decode(prefs.get(recentKey)));
    }

    /** Puts {@code query} at the top, dropping an older copy of it (case ignored). */
    public void add(@NonNull String query) {
        String trimmed = query.trim().replace(SEPARATOR, " ");
        if (trimmed.isEmpty()) return;
        update(list -> {
            list.removeIf(q -> q.equalsIgnoreCase(trimmed));
            list.add(0, trimmed);
            while (list.size() > MAX_RECENT) list.remove(list.size() - 1);
            return list;
        });
    }

    public void remove(@NonNull String query) {
        update(list -> {
            list.remove(query);
            return list;
        });
    }

    public void clear() {
        update(list -> new ArrayList<>());
    }

    private void update(UnaryOperator<List<String>> change) {
        dataStore.updateDataAsync(prefsIn -> {
            MutablePreferences prefs = prefsIn.toMutablePreferences();
            List<String> list = change.apply(new ArrayList<>(decode(prefsIn.get(recentKey))));
            if (list.isEmpty()) {
                prefs.remove(recentKey);
            } else {
                prefs.set(recentKey, String.join(SEPARATOR, list));
            }
            return Single.just(prefs);
        }).subscribe();
    }

    private static List<String> decode(String stored) {
        if (stored == null || stored.isEmpty()) return Collections.emptyList();
        return Arrays.asList(stored.split(SEPARATOR));
    }
}
