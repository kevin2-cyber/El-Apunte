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
     * v1 -> v2:
     * <ol>
     *   <li>Rewrites legacy random (v4) note IDs as time-ordered UUIDv7 values derived from
     *       each note's stored timestamp.</li>
     *   <li>Replaces {@code timestamp} / {@code formatted_date} with {@code created_at},
     *       {@code updated_at} and a nullable {@code deleted_at} (soft delete).</li>
     * </ol>
     */
    public static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            rewriteIdsAsUuidV7(db);
            rebuildNoteTableWithSoftDelete(db);
        }
    };

    private static void rewriteIdsAsUuidV7(SupportSQLiteDatabase db) {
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

    /**
     * SQLite only supports DROP COLUMN from 3.35 (API 34+), and minSdk is 30, so we use the
     * create-copy-drop-rename approach to remove timestamp/formatted_date.
     */
    private static void rebuildNoteTableWithSoftDelete(SupportSQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `note_table_new` (" +
                "`note_id` TEXT NOT NULL, " +
                "`title` TEXT, " +
                "`content` TEXT, " +
                "`created_at` INTEGER NOT NULL, " +
                "`updated_at` INTEGER NOT NULL, " +
                "`deleted_at` INTEGER, " +
                "PRIMARY KEY(`note_id`))");

        // The old timestamp was "last edited", which is the best available value for both
        // created_at and updated_at. No note was soft-deleted before this version.
        db.execSQL("INSERT INTO `note_table_new` " +
                "(`note_id`, `title`, `content`, `created_at`, `updated_at`, `deleted_at`) " +
                "SELECT `note_id`, `title`, `content`, `timestamp`, `timestamp`, NULL " +
                "FROM `note_table`");

        db.execSQL("DROP TABLE `note_table`");
        db.execSQL("ALTER TABLE `note_table_new` RENAME TO `note_table`");
    }

    private static boolean isUuidV7(String id) {
        try {
            return UUID.fromString(id).version() == 7;
        } catch (IllegalArgumentException e) {
            return false; // Malformed ID: replace it with a valid v7.
        }
    }
}
