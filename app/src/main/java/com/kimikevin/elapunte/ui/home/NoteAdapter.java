package com.kimikevin.elapunte.ui.home;

import android.content.Context;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AnimationUtils;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.kimikevin.elapunte.R;
import com.kimikevin.elapunte.databinding.ItemNoteBinding;
import com.kimikevin.elapunte.model.Note;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class NoteAdapter extends ListAdapter<Note, NoteAdapter.NoteViewHolder> {
    /** Rebind payloads: only the highlighted search text or the selection look changed,
     *  so skip the full bind and its animation. */
    private static final Object PAYLOAD_HIGHLIGHT = new Object();
    private static final Object PAYLOAD_SELECTION = new Object();

    private final Context context;
    private OnItemClickListener listener;
    private String highlightQuery = "";
    private Set<UUID> selectedIds = Collections.emptySet();
    private boolean selectionEnabled = true;

    // Step 1: Implement DiffUtil properly
    private static final DiffUtil.ItemCallback<Note> DIFF_CALLBACK =
            new DiffUtil.ItemCallback<>() {
                @Override
                public boolean areItemsTheSame(@NonNull Note oldItem, @NonNull Note newItem) {
                    return oldItem.getId().equals(newItem.getId());
                }

                @Override
                public boolean areContentsTheSame(@NonNull Note oldItem, @NonNull Note newItem) {
                    return oldItem.equals(newItem);
                }

                @Nullable
                @Override
                public Object getChangePayload(@NonNull Note oldItem, @NonNull Note newItem) {
                    return super.getChangePayload(oldItem, newItem);
                }
            };

    public NoteAdapter(Context context) {
        super(DIFF_CALLBACK);
        this.context = context;
    }

    @NonNull
    @Override
    public NoteViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemNoteBinding binding = ItemNoteBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        return new NoteViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull NoteViewHolder holder, int position) {
        Note note = getItem(position);
        holder.bind(note);
    }

    @Override
    public void onBindViewHolder(@NonNull NoteViewHolder holder, int position, @NonNull List<Object> payloads) {
        boolean highlight = payloads.contains(PAYLOAD_HIGHLIGHT);
        boolean selection = payloads.contains(PAYLOAD_SELECTION);
        if (highlight || selection) {
            Note note = getItem(position);
            if (highlight) holder.bindText(note);
            if (selection) holder.bindSelection(note);
        } else {
            super.onBindViewHolder(holder, position, payloads);
        }
    }

    public void setListener(OnItemClickListener listener) {
        this.listener = listener;
    }

    /** Tints every match of {@code query} in titles and content (search results only). */
    public void setHighlightQuery(@NonNull String query) {
        if (query.equals(highlightQuery)) return;
        highlightQuery = query;
        notifyItemRangeChanged(0, getItemCount(), PAYLOAD_HIGHLIGHT);
    }

    /** Whether a long press may start selection mode (off for the search results list). */
    public void setSelectionEnabled(boolean enabled) {
        this.selectionEnabled = enabled;
    }

    /** Shows which notes are selected. An empty set means selection mode is off. */
    public void setSelectedIds(@NonNull Set<UUID> ids) {
        if (ids.equals(selectedIds)) return;
        selectedIds = ids;
        notifyItemRangeChanged(0, getItemCount(), PAYLOAD_SELECTION);
    }

    public class NoteViewHolder extends RecyclerView.ViewHolder {
        private final ItemNoteBinding binding;

        NoteViewHolder(ItemNoteBinding binding) {
            super(binding.getRoot());
            this.binding = binding;

            binding.getRoot().setOnClickListener(v -> {
                int position = getBindingAdapterPosition();
                if (position != RecyclerView.NO_POSITION && listener != null) {
                    listener.onNoteClick(getItem(position));
                }
            });

            // Long press starts selection mode with this note selected
            binding.getRoot().setOnLongClickListener(v -> {
                int position = getBindingAdapterPosition();
                if (!selectionEnabled || position == RecyclerView.NO_POSITION || listener == null) {
                    return false;
                }
                listener.onNoteLongClick(getItem(position));
                return true;
            });
        }

        void bind(Note note) {
            bindText(note);
            binding.tvTimeStamp.setText(note.getDisplayDate());

            bindSelection(note);

            // Add animation
            binding.cardHome.startAnimation(
                    AnimationUtils.loadAnimation(context, R.anim.anim_four)
            );
        }

        void bindText(Note note) {
            binding.tvCardTitle.setText(highlight(note.getTitle()));
            binding.tvCardContent.setText(highlight(note.getContent()));
        }

        private CharSequence highlight(String text) {
            if (text == null || highlightQuery.isEmpty()) return text;
            SpannableString spannable = null;
            int length = highlightQuery.length();
            int color = ContextCompat.getColor(context, R.color.md_theme_primary);
            for (int i = 0; i + length <= text.length(); i++) {
                if (text.regionMatches(true, i, highlightQuery, 0, length)) {
                    if (spannable == null) spannable = new SpannableString(text);
                    spannable.setSpan(new ForegroundColorSpan(color), i, i + length,
                            Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    i += length - 1;
                }
            }
            return spannable == null ? text : spannable;
        }

        /** Selection look from the Figma note card: circle in selection mode, check plus tinted card when selected. */
        void bindSelection(Note note) {
            boolean selectionMode = !selectedIds.isEmpty();
            boolean selected = selectedIds.contains(note.getId());
            float density = context.getResources().getDisplayMetrics().density;

            binding.ivSelect.setVisibility(selectionMode ? View.VISIBLE : View.GONE);
            binding.ivSelect.setImageResource(selected ? R.drawable.ic_check_circle : R.drawable.ic_circle_outline);

            if (selected) {
                binding.cardHome.setCardBackgroundColor(ContextCompat.getColor(context, R.color.md_theme_primaryContainer));
                binding.cardHome.setStrokeColor(ContextCompat.getColor(context, R.color.md_theme_primary));
                binding.cardHome.setStrokeWidth(Math.round(2 * density));
            } else {
                binding.cardHome.setCardBackgroundColor(ContextCompat.getColor(context, R.color.md_theme_background));
                binding.cardHome.setStrokeColor(ContextCompat.getColor(context, R.color.md_theme_outlineVariant));
                binding.cardHome.setStrokeWidth(Math.round(density));
            }

            binding.getRoot().setActivated(selected);
            ViewCompat.setStateDescription(binding.getRoot(), selectionMode
                    ? context.getString(selected ? R.string.selected : R.string.not_selected)
                    : null);
        }
    }

    public interface OnItemClickListener {
        void onNoteClick(Note note);
        void onNoteLongClick(Note note);
    }
}