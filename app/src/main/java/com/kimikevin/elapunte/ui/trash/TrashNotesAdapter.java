package com.kimikevin.elapunte.ui.trash;

import android.content.Context;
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
import com.kimikevin.elapunte.databinding.ItemTrashNoteBinding;
import com.kimikevin.elapunte.model.Note;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class TrashNotesAdapter extends ListAdapter<Note, TrashNotesAdapter.TrashNoteViewHolder> {

    private static final Object PAYLOAD_SELECTION = new Object();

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

    protected TrashNotesAdapter(Context context) {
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
            binding.cardTrash.startAnimation(
                    AnimationUtils.loadAnimation(context, R.anim.anim_four)
            );
        }

        void bindText(Note note) {
            binding.tvCardTitle.setText(note.getTitle());
            binding.tvCardContent.setText(note.getContent());
        }

        void bindSelection(Note note) {
            boolean selectionMode = !selectedIds.isEmpty();
            boolean selected = selectedIds.contains(note.getId());
            float density = context.getResources().getDisplayMetrics().density;

            binding.ivSelect.setVisibility(selectionMode ? View.VISIBLE : View.GONE);
            binding.ivSelect.setImageResource(selected ? R.drawable.ic_check_circle : R.drawable.ic_circle_outline);

            if (selected) {
                binding.cardTrash.setCardBackgroundColor(ContextCompat.getColor(context, R.color.md_theme_primaryContainer));
                binding.cardTrash.setStrokeColor(ContextCompat.getColor(context, R.color.md_theme_primary));
                binding.cardTrash.setStrokeWidth(Math.round(2 * density));
            } else {
                binding.cardTrash.setCardBackgroundColor(ContextCompat.getColor(context, R.color.md_theme_background));
                binding.cardTrash.setStrokeColor(ContextCompat.getColor(context, R.color.md_theme_outlineVariant));
                binding.cardTrash.setStrokeWidth(Math.round(density));
            }

            binding.getRoot().setActivated(selected);
            ViewCompat.setStateDescription(binding.getRoot(), selectionMode
                    ? context.getString(selected ? R.string.selected : R.string.not_selected)
                    : null);
        }
    }

    public interface OnItemClickListener {
        void onNoteLongClick(Note note);
    }
}