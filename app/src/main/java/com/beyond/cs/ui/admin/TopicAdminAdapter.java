package com.beyond.cs.ui.admin;
import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import com.beyond.cs.databinding.ItemTopicAdminBinding;
import com.beyond.cs.model.Topic;
import com.beyond.cs.ui.common.TopicUiHelper;
public class TopicAdminAdapter extends ListAdapter<Topic, TopicAdminAdapter.TopicVH> {
    public interface Listener {
        void onEdit(Topic topic);
        void onToggle(Topic topic, boolean enabled);
        void onMove(Topic topic, int delta);
    }
    private final Listener listener;
    public TopicAdminAdapter(Listener listener) {
        super(DIFF);
        this.listener = listener;
    }
    private static final DiffUtil.ItemCallback<Topic> DIFF = new DiffUtil.ItemCallback<Topic>() {
        @Override
        public boolean areItemsTheSame(@NonNull Topic o, @NonNull Topic n) {
            return o.getId() != null && o.getId().equals(n.getId());
        }
        @Override
        public boolean areContentsTheSame(@NonNull Topic o, @NonNull Topic n) {
            return String.valueOf(o.getName()).equals(String.valueOf(n.getName()))
                    && o.getOrder() == n.getOrder()
                    && o.isEnabled() == n.isEnabled()
                    && String.valueOf(o.getColorHex()).equals(String.valueOf(n.getColorHex()));
        }
    };
    @NonNull
    @Override
    public TopicVH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new TopicVH(ItemTopicAdminBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false));
    }
    @Override
    public void onBindViewHolder(@NonNull TopicVH holder, int position) {
        holder.bind(getItem(position));
    }
    class TopicVH extends RecyclerView.ViewHolder {
        private final ItemTopicAdminBinding b;
        TopicVH(ItemTopicAdminBinding binding) {
            super(binding.getRoot());
            this.b = binding;
        }
        void bind(Topic t) {
            Context ctx = b.getRoot().getContext();
            b.tvEmoji.setText(t.getEmoji() != null ? t.getEmoji() : "💡");
            b.tvEmoji.setBackgroundTintList(ColorStateList.valueOf(
                    TopicUiHelper.pastelChipFromHex(ctx, t.getColorHex())));
            b.tvName.setText(t.getName());
            b.tvOrder.setText("Order: " + t.getOrder() + " • " + t.getId());
            b.switchEnabled.setOnCheckedChangeListener(null);
            b.switchEnabled.setChecked(t.isEnabled());
            b.switchEnabled.setOnCheckedChangeListener((btn, checked) -> listener.onToggle(t, checked));
            b.btnMoveUp.setOnClickListener(v -> listener.onMove(t, -1));
            b.btnMoveDown.setOnClickListener(v -> listener.onMove(t, 1));
            b.topicCard.setOnClickListener(v -> listener.onEdit(t));
        }
    }
}

