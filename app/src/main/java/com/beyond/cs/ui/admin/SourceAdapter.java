package com.beyond.cs.ui.admin;
import android.content.Context;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import com.beyond.cs.R;
import com.beyond.cs.databinding.ItemSourceBinding;
import com.beyond.cs.model.Source;
import com.beyond.cs.ui.common.TopicUiHelper;
import java.text.DateFormat;
public class SourceAdapter extends ListAdapter<Source, SourceAdapter.SourceVH> {
    public interface OnToggleListener {
        void onToggle(Source source, boolean enabled);
    }
    private final OnToggleListener listener;
    public SourceAdapter(OnToggleListener listener) {
        super(DIFF);
        this.listener = listener;
    }
    private static final DiffUtil.ItemCallback<Source> DIFF = new DiffUtil.ItemCallback<Source>() {
        @Override
        public boolean areItemsTheSame(@NonNull Source o, @NonNull Source n) {
            return o.getId() != null && o.getId().equals(n.getId());
        }
        @Override
        public boolean areContentsTheSame(@NonNull Source o, @NonNull Source n) {
            return o.isEnabled() == n.isEnabled()
                    && String.valueOf(o.getLastError()).equals(String.valueOf(n.getLastError()));
        }
    };
    @NonNull
    @Override
    public SourceVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new SourceVH(ItemSourceBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false));
    }
    @Override
    public void onBindViewHolder(@NonNull SourceVH holder, int position) {
        holder.bind(getItem(position));
    }
    class SourceVH extends RecyclerView.ViewHolder {
        private final ItemSourceBinding b;
        SourceVH(ItemSourceBinding binding) {
            super(binding.getRoot());
            this.b = binding;
        }
        void bind(Source s) {
            Context ctx = b.getRoot().getContext();
            b.tvSourceName.setText(s.getName() + " • " + TopicUiHelper.getLabel(ctx, s.getTopic()));
            b.tvFeedUrl.setText(s.getFeedUrl());
            if (s.getLastFetchedAt() != null) {
                String formatted = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
                        .format(s.getLastFetchedAt().toDate());
                b.tvLastFetched.setText(ctx.getString(R.string.sources_last_fetched, formatted));
            } else {
                b.tvLastFetched.setText(R.string.sources_never_fetched);
            }
            if (!TextUtils.isEmpty(s.getLastError())) {
                b.tvLastError.setVisibility(View.VISIBLE);
                b.tvLastError.setText(ctx.getString(R.string.sources_error_fmt, s.getLastError()));
            } else {
                b.tvLastError.setVisibility(View.GONE);
            }
            b.switchEnabled.setOnCheckedChangeListener(null);
            b.switchEnabled.setChecked(s.isEnabled());
            b.switchEnabled.setOnCheckedChangeListener((btn, checked) -> listener.onToggle(s, checked));
        }
    }
}
