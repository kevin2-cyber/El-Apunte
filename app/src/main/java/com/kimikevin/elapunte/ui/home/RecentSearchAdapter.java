package com.kimikevin.elapunte.ui.home;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.kimikevin.elapunte.R;
import com.kimikevin.elapunte.databinding.ItemRecentSearchBinding;

/** Rows under "Recent searches": tap to search again, X to remove one. */
public class RecentSearchAdapter extends ListAdapter<String, RecentSearchAdapter.ViewHolder> {

    public interface Listener {
        void onRecentSearchClick(String query);
        void onRecentSearchRemove(String query);
    }

    private static final DiffUtil.ItemCallback<String> DIFF = new DiffUtil.ItemCallback<>() {
        @Override
        public boolean areItemsTheSame(@NonNull String oldItem, @NonNull String newItem) {
            return oldItem.equals(newItem);
        }

        @Override
        public boolean areContentsTheSame(@NonNull String oldItem, @NonNull String newItem) {
            return oldItem.equals(newItem);
        }
    };

    private final Listener listener;

    public RecentSearchAdapter(@NonNull Listener listener) {
        super(DIFF);
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(ItemRecentSearchBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        String query = getItem(position);
        holder.binding.tvRecentQuery.setText(query);
        holder.binding.btnRemoveRecent.setContentDescription(
                holder.itemView.getContext().getString(R.string.remove_recent_search, query));
    }

   public class ViewHolder extends RecyclerView.ViewHolder {
        final ItemRecentSearchBinding binding;

        ViewHolder(ItemRecentSearchBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
            binding.getRoot().setOnClickListener(v -> {
                int position = getBindingAdapterPosition();
                if (position != RecyclerView.NO_POSITION) {
                    listener.onRecentSearchClick(getItem(position));
                }
            });
            binding.btnRemoveRecent.setOnClickListener(v -> {
                int position = getBindingAdapterPosition();
                if (position != RecyclerView.NO_POSITION) {
                    listener.onRecentSearchRemove(getItem(position));
                }
            });
        }
    }
}
