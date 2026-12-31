package com.kimikevin.elapunte.util;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public final class Utils {

    public static final String PREF_KEY = "pref";
    public static final String BOTTOM_SHEET_TAG = "ModalBottomSheet";
    public static final String THEME_KEY = "theme_key";
    public static final String RECENT_SEARCHES_KEY = "recent_searches";

    private static final DateTimeFormatter DAY_MONTH      = DateTimeFormatter.ofPattern("d MMM");
    private static final DateTimeFormatter DAY_MONTH_YEAR = DateTimeFormatter.ofPattern("d MMM yyyy");
//    private static final DateTimeFormatter BACKEND     = DateTimeFormatter.ofPattern("dd-MM-yyyy-HH-mm");

    private Utils() {}

    /**
     * Note card date, as drawn in the Figma design.
     *   today          -> "Today"
     *   yesterday      -> "Yesterday"
     *   this year      -> "24 Dec"
     *   earlier years  -> "12 Nov 2025"
     */
    public static String formatChatTimestamp(long timestamp) {
        if (timestamp <= 0L) return "";

        ZoneId zone = ZoneId.systemDefault();
        LocalDate noteDate = Instant.ofEpochMilli(timestamp).atZone(zone).toLocalDate();
        LocalDate today = LocalDate.now(zone);

        if (noteDate.equals(today)) {
            return "Today";
        }
        if (noteDate.equals(today.minusDays(1))) {
            return "Yesterday";
        }
        if (noteDate.getYear() == today.getYear()) {
            return DAY_MONTH.format(noteDate);
        }
        return DAY_MONTH_YEAR.format(noteDate);
    }

//    public static String getBackendDate(long timestamp) {
//        return BACKEND.format(Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()));
//    }
}