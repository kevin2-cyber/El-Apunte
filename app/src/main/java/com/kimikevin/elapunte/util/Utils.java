package com.kimikevin.elapunte.util;

import android.content.Context;
import android.view.View;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;

import com.google.android.material.card.MaterialCardView;
import com.kimikevin.elapunte.R;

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

    /**
     * Selection look for a note card (home and trash lists): the circle shows in selection
     * mode, and a selected card gets a check, a tinted fill and a thicker outline.
     */
    public static void bindCardSelection(@NonNull MaterialCardView card, @NonNull ImageView selectIcon,
                                         boolean selectionMode, boolean selected) {
        Context context = card.getContext();
        float density = context.getResources().getDisplayMetrics().density;

        selectIcon.setVisibility(selectionMode ? View.VISIBLE : View.GONE);
        selectIcon.setImageResource(selected ? R.drawable.ic_check_circle : R.drawable.ic_circle_outline);

        if (selected) {
            card.setCardBackgroundColor(ContextCompat.getColor(context, R.color.md_theme_primaryContainer));
            card.setStrokeColor(ContextCompat.getColor(context, R.color.md_theme_primary));
            card.setStrokeWidth(Math.round(2 * density));
        } else {
            card.setCardBackgroundColor(ContextCompat.getColor(context, R.color.md_theme_background));
            card.setStrokeColor(ContextCompat.getColor(context, R.color.md_theme_outlineVariant));
            card.setStrokeWidth(Math.round(density));
        }

        card.setActivated(selected);
        ViewCompat.setStateDescription(card, selectionMode
                ? context.getString(selected ? R.string.selected : R.string.not_selected)
                : null);
    }
}
