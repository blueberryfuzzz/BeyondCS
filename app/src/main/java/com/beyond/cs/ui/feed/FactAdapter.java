package com.beyond.cs.ui.feed;
import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;
import com.beyond.cs.R;
import com.beyond.cs.databinding.ItemFactCardBinding;
import com.beyond.cs.model.Fact;
import com.beyond.cs.ui.common.AnimHelper;
import com.beyond.cs.ui.common.TopicUiHelper;
/**
 * RecyclerView ListAdapter using DiffUtil so cards animate smoothly when added/removed.
 */
public class FactAdapter extends ListAdapter<Fact, FactAdapter.FactViewHolder> {
    public interface OnFactActionListener {
        void onGotIt(Fact fact);
        void onSnooze(Fact fact);
        void onHide(Fact fact);
    }
    private final OnFactActionListener listener;
    public FactAdapter(OnFactActionListener listener) {
        super(DIFF_CALLBACK);
        this.listener = listener;
    }
    private static final DiffUtil.ItemCallback<Fact> DIFF_CALLBACK = new DiffUtil.ItemCallback<Fact>() {
        @Override
        public boolean areItemsTheSame(@NonNull Fact oldItem, @NonNull Fact newItem) {
            return oldItem.getId() != null && oldItem.getId().equals(newItem.getId());
        }
        @Override
        public boolean areContentsTheSame(@NonNull Fact oldItem, @NonNull Fact newItem) {
            return String.valueOf(oldItem.getTitle()).equals(String.valueOf(newItem.getTitle()))
                    && String.valueOf(oldItem.getBody()).equals(String.valueOf(newItem.getBody()));
        }
    };
    @NonNull
    @Override
    public FactViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemFactCardBinding binding = ItemFactCardBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new FactViewHolder(binding);
    }
    @Override
    public void onBindViewHolder(@NonNull FactViewHolder holder, int position) {
        holder.bind(getItem(position));
    }
    class FactViewHolder extends RecyclerView.ViewHolder {
        private final ItemFactCardBinding b;
        FactViewHolder(ItemFactCardBinding binding) {
            super(binding.getRoot());
            this.b = binding;
            AnimHelper.attachPressFeedback(b.btnGotIt);
            AnimHelper.attachPressFeedback(b.btnSnooze);
            AnimHelper.attachPressFeedback(b.btnHide);
        }
        void bind(Fact fact) {
            Context ctx = b.getRoot().getContext();
            // Reset transforms in case this ViewHolder was recycled after an exit animation
            b.factCard.setAlpha(1f);
            b.factCard.setScaleX(1f);
            b.factCard.setScaleY(1f);
            b.factCard.setTranslationX(0f);
            int cardColor = TopicUiHelper.getCardColor(ctx, fact.getTopic());
            int chipColor = TopicUiHelper.getChipColor(ctx, fact.getTopic());
            int tintColor = TopicUiHelper.getTintColor(ctx, fact.getTopic());
            b.factCard.setCardBackgroundColor(cardColor);
            b.tvEmoji.setText(fact.getEmoji() != null ? fact.getEmoji() : "💡");
            b.tvTopicChip.setText(TopicUiHelper.getLabel(ctx, fact.getTopic()));
            b.tvTopicChip.setBackgroundTintList(ColorStateList.valueOf(chipColor));
            b.tvTopicChip.setTextColor(tintColor);
            // Difficulty 1..3 dots
            int diff = Math.max(1, Math.min(3, fact.getDifficulty()));
            b.dot1.setBackgroundResource(R.drawable.bg_dot_active);
            b.dot2.setBackgroundResource(diff >= 2 ? R.drawable.bg_dot_active : R.drawable.bg_dot_inactive);
            b.dot3.setBackgroundResource(diff >= 3 ? R.drawable.bg_dot_active : R.drawable.bg_dot_inactive);
            int mins = Math.max(1, fact.getReadMinutes());
            b.tvReadTime.setText(ctx.getString(R.string.read_time_fmt, mins));
            b.tvTitle.setText(fact.getTitle());
            b.tvBody.setText(AnimHelper.highlightKeyTerm(fact.getBody(), fact.getTags(), chipColor));
            String source = fact.getSourceName() != null ? fact.getSourceName() : "BEYOND CS";
            b.tvSource.setText(ctx.getString(R.string.source_fmt, source));
            // TODO: Wire up AI explainer bottom sheet here in a future release (out of MVP scope)
            b.chipAskAi.setEnabled(false);
            b.btnGotIt.setOnClickListener(v -> {
                // Shrink & fade out before removing
                b.factCard.animate()
                        .scaleX(0.88f)
                        .scaleY(0.88f)
                        .alpha(0f)
                        .setDuration(220)
                        .withEndAction(() -> listener.onGotIt(fact))
                        .start();
            });
            b.btnSnooze.setOnClickListener(v -> {
                // Slide away to the side
                b.factCard.animate()
                        .translationX(-b.factCard.getWidth() * 0.55f)
                        .alpha(0f)
                        .setDuration(220)
                        .withEndAction(() -> listener.onSnooze(fact))
                        .start();
            });
            b.btnHide.setOnClickListener(v -> {
                // Gentle fade out
                b.factCard.animate()
                        .alpha(0f)
                        .setDuration(200)
                        .withEndAction(() -> listener.onHide(fact))
                        .start();
            });
        }
    }
}