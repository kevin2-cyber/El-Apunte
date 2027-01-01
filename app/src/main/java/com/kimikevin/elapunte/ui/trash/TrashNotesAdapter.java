package com.kimikevin.elapunte.ui.trash;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AnimationUtils;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.widget.ImageViewCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.kimikevin.elapunte.R;
import com.kimikevin.elapunte.databinding.ItemTrashNoteBinding;
import com.kimikevin.elapunte.model.Note;
import com.kimikevin.elapunte.util.Utils;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class TrashNotesAdapter extends ListAdapter<Note, TrashNotesAdapter.TrashNoteViewHolder> {

    private static final Object PAYLOAD_SELECTION = new Object();
    /** Days left at which "Deletes in N days" turns red. */
    private static final int SOON_DAYS = 3;

    private Context context;
    private OnItemClickListener listener;
    private Set<UUID> selectedIds = Collections.emptySet();
    private boolean selectionEnabled = true;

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

    public TrashNotesAdapter(Context context) {
        super(DIFF_CALLBACK);
        this.context = context;
    }

    @NonNull
    @Override
    public TrashNoteViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemTrashNoteBinding binding = ItemTrashNoteBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false
        );
        return new TrashNoteViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull TrashNoteViewHolder holder, int position) {
        Note note = getItem(position);
        holder.bind(note);
    }

    @Override
    public void onBindViewHolder(@NonNull TrashNoteViewHolder holder, int position, @NonNull List<Object> payloads) {
        boolean selection = payloads.contains(PAYLOAD_SELECTION);
        if (selection) {
            Note note = getItem(position);
            holder.bindSelection(note);
        } else {
            super.onBindViewHolder(holder, position, payloads);
        }
    }

    public void setSelectionEnabled(boolean enabled) {
        this.selectionEnabled = enabled;
    }

    public void setSelectedIds(@NonNull Set<UUID> ids) {
        if (ids.equals(selectedIds)) return;
        selectedIds = ids;
        notifyItemRangeChanged(0, getItemCount(), PAYLOAD_SELECTION);
    }

    public void setListener(OnItemClickListener listener) {
        this.listener = listener;
    }

    public class TrashNoteViewHolder extends RecyclerView.ViewHolder {
        private final ItemTrashNoteBinding binding;
        public TrashNoteViewHolder(@NonNull ItemTrashNoteBinding binding) {
            super(binding.getRoot());
            this.binding = binding;

            // Tap: selects or unselects in selection mode; outside it, starts selection too,
            // since a trashed note can't be opened
            binding.getRoot().setOnClickListener(v -> {
                int position = getBindingAdapterPosition();
                if (position == RecyclerView.NO_POSITION || listener == null) return;
                listener.onNoteClick(getItem(position));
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
            bindTimeLeft(note);

            bindSelection(note);

            // Add animation
            binding.cardTrash.startAnimation(
                    AnimationUtils.loadAnimation(context, R.anim.anim_four)
            );
        }

        void bindText(Note note) {
            binding.tvCardTitle.setText(note.getTitle());
            binding.tvCardContent.setText(note.getContent());
        }

        /** "Deletes in N days", in red for the last few days, and the date the note was trashed. */
        void bindTimeLeft(Note note) {
            Long deletedAt = note.getDeletedAt();
            if (deletedAt == null) {
                binding.tvTimeLeft.setText("");
                binding.tvTimeStamp.setText(note.getDisplayDate());
                return;
            }
            int days = Utils.daysLeftInTrash(deletedAt, System.currentTimeMillis());
            binding.tvTimeLeft.setText(days <= 0
                    ? context.getString(R.string.deletes_today)
                    : context.getResources().getQuantityString(R.plurals.deletes_in_days, days, days));

            // The same colours themes.xml gives colorError and colorOnSurfaceVariant (with night values)
            int colorRes = days <= SOON_DAYS
                    ? R.color.md_theme_error
                    : R.color.md_theme_onSurfaceVariant;
            int color = ContextCompat.getColor(context, colorRes);
            binding.tvTimeLeft.setTextColor(color);
            ImageViewCompat.setImageTintList(binding.ivTimeLeft, ColorStateList.valueOf(color));

            binding.tvTimeStamp.setText(Utils.formatChatTimestamp(deletedAt));
        }

        void bindSelection(Note note) {
            boolean selectionMode = !selectedIds.isEmpty();
            boolean selected = selectedIds.contains(note.getId());
            Utils.bindCardSelection(binding.cardTrash, binding.ivSelect, selectionMode, selected);
        }
    }

    public interface OnItemClickListener {
        void onNoteClick(Note note);

        void onNoteLongClick(Note note);
    }
}