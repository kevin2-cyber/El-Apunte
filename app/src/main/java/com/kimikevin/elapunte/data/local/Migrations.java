package com.kimikevin.elapunte.data.local;

import android.database.Cursor;

import androidx.annotation.NonNull;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

import com.fasterxml.uuid.Generators;
import com.fasterxml.uuid.impl.TimeBasedEpochGenerator;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class Migrations {

    private Migrations() {}

    /**
     * v1 -> v2: no schema change. Rewrites legacy random (v4) note IDs as time-ordered
     * UUIDv7 values derived from each note's stored timestamp, so every ID in the table is v7.
     */
    public static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            TimeBasedEpochGenerator generator = Generators.timeBasedEpochGenerator();

            // Collect first, then update, so we never modify the table while iterating it.
            List<String[]> updates = new ArrayList<>();
            try (Cursor cursor = db.query("SELECT note_id, timestamp FROM note_table")) {
                while (cursor.moveToNext()) {
                    String oldId = cursor.getString(0);
                    long timestamp = cursor.getLong(1);

                    if (isUuidV7(oldId)) continue;

                    long millis = timestamp > 0 ? timestamp : System.currentTimeMillis();
                    String newId = generator.construct(millis).toString();
                    updates.add(new String[]{newId, oldId});
                }
            }

            for (String[] update : updates) {
                db.execSQL("UPDATE note_table SET note_id = ? WHERE note_id = ?", update);
            }
        }
    };

    private static boolean isUuidV7(String id) {
        try {
            return UUID.fromString(id).version() == 7;
        } catch (IllegalArgumentException e) {
            return false; // Malformed ID: replace it with a valid v7.
        }
    }
}