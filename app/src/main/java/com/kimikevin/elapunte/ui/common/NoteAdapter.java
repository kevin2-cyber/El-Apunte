package com.kimikevin.elapunte.ui.common;

import android.content.Context;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.view.animation.AnimationUtils;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.kimikevin.elapunte.R;
import com.kimikevin.elapunte.databinding.NoteItemBinding;
import com.kimikevin.elapunte.model.Note;

import java.util.List;

public class NoteAdapter extends ListAdapter<Note, NoteAdapter.NoteViewHolder> {
    /** Rebind payload: only the highlighted search text changed, so skip the full bind and its animation. */
    private static final Object PAYLOAD_HIGHLIGHT = new Object();

    private final Context context;
    private OnItemClickListener listener;
    private String highlightQuery = "";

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
        NoteItemBinding binding = NoteItemBinding.inflate(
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
        if (payloads.contains(PAYLOAD_HIGHLIGHT)) {
            holder.bindText(getItem(position));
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

    public class NoteViewHolder extends RecyclerView.ViewHolder {
        private final NoteItemBinding binding;

        NoteViewHolder(NoteItemBinding binding) {
            super(binding.getRoot());
            this.binding = binding;

            binding.getRoot().setOnClickListener(v -> {
                int position = getBindingAdapterPosition();
                if (position != RecyclerView.NO_POSITION && listener != null) {
                    listener.onNoteClick(getItem(position));
                }
            });

            binding.getRoot().setOnLongClickListener(v -> {
                int position = getBindingAdapterPosition();
                if (position != RecyclerView.NO_POSITION && listener != null) {
                    showDeleteConfirmationDialog(getItem(position));
                }
                return true;
            });
        }

        void bind(Note note) {
            bindText(note);
            binding.tvTimeStamp.setText(note.getDisplayDate());

            binding.card.setCardBackgroundColor(ContextCompat.getColor(context, R.color.md_theme_background));

            // Add animation
            binding.card.startAnimation(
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

        private void showDeleteConfirmationDialog(Note note) {
            new MaterialAlertDialogBuilder(context, R.style.ThemeOverlay_App_MaterialAlertDialog)
                    .setTitle(R.string.delete_note_title)
                    .setMessage(R.string.delete_note_message)
                    .setPositiveButton(R.string.yes, (dialog, which) -> {
                        if (listener != null) {
                            listener.onNoteDelete(note);
                        }
                    })
                    .setNegativeButton(R.string.no, (dialog, which) -> dialog.dismiss())
                    .create()
                    .show();
        }
    }

    public interface OnItemClickListener {
        void onNoteClick(Note note);
        void onNoteDelete(Note note);
    }
}