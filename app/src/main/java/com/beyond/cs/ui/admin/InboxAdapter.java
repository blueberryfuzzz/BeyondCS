package com.beyond.cs.ui.admin;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.net.Uri;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import com.beyond.cs.R;
import com.beyond.cs.databinding.ItemInboxCardBinding;
import com.beyond.cs.model.InboxItem;
import com.beyond.cs.ui.common.AnimHelper;
import com.beyond.cs.ui.common.TopicUiHelper;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
public class InboxAdapter extends ListAdapter<InboxItem, InboxAdapter.InboxViewHolder> {
    public interface Listener {
        void onApprove(InboxItem item);
        void onSkip(InboxItem item);
        void onEdit(InboxItem item);
        void onSelectionChanged(int selectedCount);
    }
    private final Listener listener;
    private final Set<String> selectedIds = new HashSet<>();
    public InboxAdapter(Listener listener) {
        super(DIFF);
        this.listener = listener;
    }
    private static final DiffUtil.ItemCallback<InboxItem> DIFF = new DiffUtil.ItemCallback<InboxItem>() {
        @Override
        public boolean areItemsTheSame(@NonNull InboxItem o, @NonNull InboxItem n) {
            return o.getId() != null && o.getId().equals(n.getId());
        }
        @Override
        public boolean areContentsTheSame(@NonNull InboxItem o, @NonNull InboxItem n) {
            return String.valueOf(o.getTitle()).equals(String.valueOf(n.getTitle()))
                    && String.valueOf(o.getStatus()).equals(String.valueOf(n.getStatus()));
        }
    };
    public List<InboxItem> getSelectedItems() {
        List<InboxItem> out = new ArrayList<>();
        for (InboxItem item : getCurrentList()) {
            if (selectedIds.contains(item.getId())) out.add(item);
        }
        return out;
    }
    public void clearSelection() {
        selectedIds.clear();
        notifyDataSetChanged();
        listener.onSelectionChanged(0);
    }
    @NonNull
    @Override
    public InboxViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new InboxViewHolder(ItemInboxCardBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false));
    }
    @Override
    public void onBindViewHolder(@NonNull InboxViewHolder holder, int position) {
        holder.bind(getItem(position));
    }
    class InboxViewHolder extends RecyclerView.ViewHolder {
        private final ItemInboxCardBinding b;
        InboxViewHolder(ItemInboxCardBinding binding) {
            super(binding.getRoot());
            this.b = binding;
            AnimHelper.attachPressFeedback(b.btnApprove);
            AnimHelper.attachPressFeedback(b.btnSkip);
        }
        void bind(InboxItem item) {
            Context ctx = b.getRoot().getContext();
            InboxItem.Draft draft = item.getDraft();
            String topicKey = (draft != null && !TextUtils.isEmpty(draft.getTopic()))
                    ? draft.getTopic() : item.getSourceTopic();
            b.inboxCard.setCardBackgroundColor(TopicUiHelper.getCardColor(ctx, topicKey));
            b.tvTopicChip.setText(TopicUiHelper.getLabel(ctx, topicKey));
            b.tvTopicChip.setBackgroundTintList(
                    ColorStateList.valueOf(TopicUiHelper.getChipColor(ctx, topicKey)));
            b.tvTopicChip.setTextColor(TopicUiHelper.getTintColor(ctx, topicKey));
            boolean isSelected = selectedIds.contains(item.getId());
            b.inboxCard.setStrokeWidth(isSelected ? 6 : 0);
            if (draft != null) {
                b.tvEmoji.setText(!TextUtils.isEmpty(draft.getEmoji()) ? draft.getEmoji() : "💡");
                b.tvTitle.setText(draft.getTitle());
                b.tvBody.setText(draft.getBody());
                int diff = Math.max(1, Math.min(3, draft.getDifficulty()));
                b.dot1.setBackgroundResource(R.drawable.bg_dot_active);
                b.dot2.setBackgroundResource(diff >= 2 ? R.drawable.bg_dot_active :
                        R.drawable.bg_dot_inactive);
                b.dot3.setBackgroundResource(diff >= 3 ? R.drawable.bg_dot_active :
                        R.drawable.bg_dot_inactive);
                int mins = Math.max(1, draft.getReadMinutes());
                b.tvReadTime.setText(mins == 1
                        ? ctx.getString(R.string.read_time_sec)
                        : ctx.getString(R.string.read_time_fmt, mins));
                if (!TextUtils.isEmpty(draft.getSuggestedNewTopic())) {
                    b.tvSuggestedNewTopic.setVisibility(View.VISIBLE);
                    b.tvSuggestedNewTopic.setText(ctx.getString(
                            R.string.inbox_suggested_new_topic, draft.getSuggestedNewTopic()));
                } else {
                    b.tvSuggestedNewTopic.setVisibility(View.GONE);
                }
                // Draft Quiz Preview
                InboxItem.DraftQuiz q = draft.getQuiz();
                if (q != null && !TextUtils.isEmpty(q.getQuestion()) && q.getOptions() != null) {
                    b.quizPreviewBox.setVisibility(View.VISIBLE);
                    b.tvQuizQuestion.setText("Quiz: " + q.getQuestion());
                    StringBuilder sb = new StringBuilder();
                    for (int i = 0; i < q.getOptions().size(); i++) {
                        if (i > 0) sb.append("\n");
                        sb.append(i == q.getCorrectIndex() ? "✓ " : "• ");
                        sb.append(q.getOptions().get(i));
                    }
                    b.tvQuizOptions.setText(sb.toString());
                } else {
                    b.quizPreviewBox.setVisibility(View.GONE);
                }
            } else {
                // Fallback when AI draft is missing
                b.tvEmoji.setText("💡");
                b.tvTitle.setText(!TextUtils.isEmpty(item.getTitle())
                        ? item.getTitle() : ctx.getString(R.string.inbox_no_draft));
                b.tvBody.setText(!TextUtils.isEmpty(item.getSummary())
                        ? item.getSummary() : ctx.getString(R.string.inbox_no_draft));
                b.quizPreviewBox.setVisibility(View.GONE);
                b.tvSuggestedNewTopic.setVisibility(View.GONE);
            }
            b.chipNeedsReview.setVisibility(item.needsReview() ? View.VISIBLE : View.GONE);
            String src = !TextUtils.isEmpty(item.getSourceName()) ? item.getSourceName() : "Web";
            b.tvSource.setText(ctx.getString(R.string.source_fmt, src));
            b.btnViewSource.setOnClickListener(v -> {
                if (TextUtils.isEmpty(item.getSourceUrl())) return;
                try {
                    ctx.startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(item.getSourceUrl())));
                } catch (Exception e) {
                    Toast.makeText(ctx, R.string.err_invalid_url, Toast.LENGTH_SHORT).show();
                }
            });
            b.btnApprove.setOnClickListener(v -> listener.onApprove(item));
            b.btnSkip.setOnClickListener(v -> listener.onSkip(item));
            b.inboxCard.setOnClickListener(v -> {
                if (!selectedIds.isEmpty()) {
                    toggleSelect(item.getId());
                } else {
                    listener.onEdit(item);
                }
            });
            b.inboxCard.setOnLongClickListener(v -> {
                toggleSelect(item.getId());
                return true;
            });
        }
        private void toggleSelect(String id) {
            if (selectedIds.contains(id)) selectedIds.remove(id);
            else selectedIds.add(id);
            notifyItemChanged(getBindingAdapterPosition());
            listener.onSelectionChanged(selectedIds.size());
        }
    }
}
