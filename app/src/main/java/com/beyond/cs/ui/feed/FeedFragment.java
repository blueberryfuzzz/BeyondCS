package com.beyond.cs.ui.feed;
import android.animation.ObjectAnimator;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.beyond.cs.R;
import com.beyond.cs.data.FirestoreRepository;
import com.beyond.cs.data.SampleDataSeeder;
import com.beyond.cs.databinding.FragmentFeedBinding;
import com.beyond.cs.model.Fact;
import com.beyond.cs.model.Quiz;
import com.beyond.cs.model.Topic;
import com.beyond.cs.model.UserProfile;
import com.beyond.cs.ui.common.AnimHelper;
import com.beyond.cs.ui.common.ShimmerHelper;
import com.beyond.cs.ui.common.TopicUiHelper;
import com.beyond.cs.ui.quiz.QuizActivity;
import com.google.android.material.chip.Chip;
import com.google.android.material.snackbar.Snackbar;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
public class FeedFragment extends Fragment implements FactAdapter.OnFactActionListener {
    private FragmentFeedBinding binding;
    private FirestoreRepository repository;
    private FactAdapter adapter;
    private final List<Fact> allLoadedFacts = new ArrayList<>();
    private String activeTopic = Topic.ALL;
    private UserProfile currentProfile;
    private ObjectAnimator shimmerAnim;
    private ObjectAnimator flamePulseAnim;
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentFeedBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repository = new FirestoreRepository();
        setupRecyclerView();
        setupTopicFilters();
        setupSwipeRefresh();
        setupButtons();
        flamePulseAnim = AnimHelper.startGentlePulse(binding.streakContainer);
        loadFeedData(true);
    }
    private void setupRecyclerView() {
        adapter = new FactAdapter(this);
        binding.rvFacts.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvFacts.setAdapter(adapter);
        ItemTouchHelper.SimpleCallback swipeCallback = new ItemTouchHelper.SimpleCallback(
                0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder vh,
                                  @NonNull RecyclerView.ViewHolder target) {
                return false;
            }
            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                int pos = viewHolder.getBindingAdapterPosition();
                if (pos == RecyclerView.NO_POSITION || pos >= adapter.getCurrentList().size()) return;
                Fact fact = adapter.getCurrentList().get(pos);
                if (direction == ItemTouchHelper.RIGHT) {
                    onGotIt(fact);
                } else {
                    onSnooze(fact);
                }
            }
            @Override
            public void onChildDraw(@NonNull Canvas c, @NonNull RecyclerView rv,
                                    @NonNull RecyclerView.ViewHolder vh, float dX, float dY,
                                    int actionState, boolean isCurrentlyActive) {
                drawSwipeBackground(c, vh.itemView, dX);
                super.onChildDraw(c, rv, vh, dX, dY, actionState, isCurrentlyActive);
            }
        };
        new ItemTouchHelper(swipeCallback).attachToRecyclerView(binding.rvFacts);
    }
    private void drawSwipeBackground(Canvas c, View itemView, float dX) {
        if (Math.abs(dX) < 12f || !isAdded()) return;
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        float radius = getResources().getDimension(R.dimen.card_corner_radius);
        int margin = getResources().getDimensionPixelSize(R.dimen.spacing_md);
        if (dX > 0) {
            paint.setColor(ContextCompat.getColor(requireContext(), R.color.success_bg));
            RectF rect = new RectF(itemView.getLeft(), itemView.getTop(),
                    itemView.getRight(), itemView.getBottom());
            c.drawRoundRect(rect, radius, radius, paint);
            Drawable icon = ContextCompat.getDrawable(requireContext(), R.drawable.ic_check);
            if (icon != null) {
                icon.setTint(ContextCompat.getColor(requireContext(), R.color.success_color));
                int top = itemView.getTop() + (itemView.getHeight() - icon.getIntrinsicHeight()) / 2;
                int left = itemView.getLeft() + margin * 2;
                icon.setBounds(left, top, left + icon.getIntrinsicWidth(), top + icon.getIntrinsicHeight());
                icon.draw(c);
            }
        } else {
            paint.setColor(ContextCompat.getColor(requireContext(), R.color.accent_primary_soft));
            RectF rect = new RectF(itemView.getLeft(), itemView.getTop(),
                    itemView.getRight(), itemView.getBottom());
            c.drawRoundRect(rect, radius, radius, paint);
            Drawable icon = ContextCompat.getDrawable(requireContext(), R.drawable.ic_snooze);
            if (icon != null) {
                icon.setTint(ContextCompat.getColor(requireContext(), R.color.accent_primary));
                int top = itemView.getTop() + (itemView.getHeight() - icon.getIntrinsicHeight()) / 2;
                int right = itemView.getRight() - margin * 2;
                icon.setBounds(right - icon.getIntrinsicWidth(), top, right, top +
                        icon.getIntrinsicHeight());
                icon.draw(c);
            }
        }
    }
    private void setupTopicFilters() {
        repository.loadEnabledTopics(false, new FirestoreRepository.DataCallback<List<Topic>>() {
            @Override
            public void onSuccess(List<Topic> topics) {
                if (!isAdded()) return;
                renderTopicChips(topics);
            }
            @Override
            public void onError(String message) {}
        });
    }
    private void renderTopicChips(List<Topic> topics) {
        binding.chipGroupTopics.removeAllViews();
        Chip allChip = buildTopicChip(getString(R.string.topic_all), Topic.ALL,
                ContextCompat.getColor(requireContext(), R.color.bg_surface), true);
        binding.chipGroupTopics.addView(allChip);
        for (Topic t : topics) {
            int chipBg = TopicUiHelper.pastelChipFromHex(requireContext(), t.getColorHex());
            Chip chip = buildTopicChip(TopicUiHelper.getLabel(requireContext(), t.getId()),
                    t.getId(), chipBg, t.getId().equals(activeTopic));
            binding.chipGroupTopics.addView(chip);
        }
        binding.chipGroupTopics.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            View selected = group.findViewById(checkedIds.get(0));
            if (selected != null && selected.getTag() != null) {
                activeTopic = selected.getTag().toString();
                applyTopicFilter();
            }
        });
    }
    private Chip buildTopicChip(String label, String topicId, int bgColor, boolean checked) {
        Chip chip = new Chip(requireContext(), null, com.google.android.material.R.attr.chipStyle);
        chip.setId(View.generateViewId());
        chip.setText(label);
        chip.setTag(topicId);
        chip.setCheckable(true);
        chip.setChecked(checked);
        chip.setChipStrokeWidth(0f);
        chip.setChipCornerRadius(getResources().getDimension(R.dimen.chip_corner_radius));
        chip.setChipBackgroundColor(ColorStateList.valueOf(bgColor));
        return chip;
    }
    private void setupSwipeRefresh() {
        binding.swipeRefresh.setColorSchemeResources(R.color.accent_primary, R.color.streak_flame);
        binding.swipeRefresh.setOnRefreshListener(() -> {
            repository.loadEnabledTopics(true, new FirestoreRepository.DataCallback<List<Topic>>() {
                @Override public void onSuccess(List<Topic> topics) {
                    if (isAdded()) renderTopicChips(topics);
                }
                @Override public void onError(String message) {}
            });
            loadFeedData(false);
        });
    }
    private void setupButtons() {
        binding.btnRetry.setOnClickListener(v -> loadFeedData(true));
        binding.btnSeedFacts.setOnClickListener(v -> {
            binding.btnSeedFacts.setEnabled(false);
            SampleDataSeeder.seed(repository, new FirestoreRepository.DataCallback<Boolean>() {
                @Override
                public void onSuccess(Boolean inserted) {
                    if (!isAdded()) return;
                    binding.btnSeedFacts.setEnabled(true);
                    Toast.makeText(requireContext(),
                            inserted ? R.string.toast_seed_success : R.string.toast_seed_already,
                            Toast.LENGTH_SHORT).show();
                    loadFeedData(true);
                }
                @Override
                public void onError(String message) {
                    if (!isAdded()) return;
                    binding.btnSeedFacts.setEnabled(true);
                    Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
                }
            });
        });
    }
    private void loadFeedData(boolean showShimmer) {
        if (showShimmer) {
            binding.emptyState.setVisibility(View.GONE);
            binding.errorState.setVisibility(View.GONE);
            shimmerAnim = ShimmerHelper.start(binding.shimmerLayout.getRoot());
        }
        repository.loadFeed(new FirestoreRepository.DataCallback<FirestoreRepository.FeedLoadResult>() {
            @Override
            public void onSuccess(FirestoreRepository.FeedLoadResult data) {
                if (!isAdded()) return;
                ShimmerHelper.stop(shimmerAnim, binding.shimmerLayout.getRoot());
                binding.swipeRefresh.setRefreshing(false);
                binding.errorState.setVisibility(View.GONE);
                currentProfile = data.profile;
                updateHeader(data.profile);
                allLoadedFacts.clear();
                allLoadedFacts.addAll(data.facts);
                applyTopicFilter();
                binding.rvFacts.scheduleLayoutAnimation();
            }
            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                ShimmerHelper.stop(shimmerAnim, binding.shimmerLayout.getRoot());
                binding.swipeRefresh.setRefreshing(false);
                binding.emptyState.setVisibility(View.GONE);
                binding.errorState.setVisibility(View.VISIBLE);
                binding.tvErrorMessage.setText(message);
            }
        });
    }
    private void updateHeader(UserProfile profile) {
        String name = (profile != null && profile.getDisplayName() != null
                && !profile.getDisplayName().isEmpty())
                ? profile.getDisplayName()
                : getString(R.string.greeting_default_name);
        int hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY);
        int resId = (hour < 12) ? R.string.greeting_morning
                : (hour < 18) ? R.string.greeting_afternoon : R.string.greeting_evening;
        binding.tvGreeting.setText(getString(resId, name));
        int streak = profile != null ? profile.getStreak() : 0;
        binding.tvStreak.setText(getString(R.string.streak_badge, streak));
    }
    private void applyTopicFilter() {
        List<Fact> filtered = new ArrayList<>();
        for (Fact f : allLoadedFacts) {
            if (Topic.ALL.equals(activeTopic) || activeTopic.equalsIgnoreCase(f.getTopic())) {
                filtered.add(f);
            }
        }
        adapter.submitList(filtered);
        binding.emptyState.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
    }
    private void removeFactLocally(Fact fact) {
        allLoadedFacts.remove(fact);
        applyTopicFilter();
    }
    @Override
    public void onGotIt(Fact fact) {
        removeFactLocally(fact);
        binding.confettiView.burst();
        repository.markFactRead(fact.getId(), currentProfile,
                new FirestoreRepository.DataCallback<FirestoreRepository.ReadUpdateResult>() {
                    @Override
                    public void onSuccess(FirestoreRepository.ReadUpdateResult res) {
                        if (!isAdded()) return;
                        binding.tvStreak.setText(getString(R.string.streak_badge, res.newStreak));
                        if (res.streakIncreased) {
                            AnimHelper.popCelebrate(binding.streakContainer);
                            Toast.makeText(requireContext(),
                                    getString(R.string.toast_streak_up, res.newStreak),
                                    Toast.LENGTH_SHORT).show();
                        }
                        offerOptionalQuiz(fact);
                    }
                    @Override
                    public void onError(String message) {
                        if (isAdded()) Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
                    }
                });
    }
    private void offerOptionalQuiz(Fact fact) {
        repository.getQuizForFact(fact.getId(), new FirestoreRepository.DataCallback<Quiz>() {
            @Override
            public void onSuccess(Quiz quiz) {
                if (!isAdded() || quiz == null) return;
                Snackbar.make(binding.getRoot(), R.string.snackbar_quiz_ready, Snackbar.LENGTH_LONG)
                        .setAction(R.string.snackbar_take_quiz, v -> {
                            Intent intent = new Intent(requireContext(), QuizActivity.class);
                            intent.putExtra(QuizActivity.EXTRA_FACT_ID, fact.getId());
                            startActivity(intent);
                        })
                        .show();
            }
            @Override
            public void onError(String message) {}
        });
    }
    @Override
    public void onSnooze(Fact fact) {
        removeFactLocally(fact);
        Toast.makeText(requireContext(), R.string.toast_snoozed, Toast.LENGTH_SHORT).show();
        repository.snoozeFact(fact.getId(), new FirestoreRepository.VoidCallback() {
            @Override public void onSuccess() {}
            @Override public void onError(String message) {
                if (isAdded()) Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
            }
        });
    }
    @Override
    public void onHide(Fact fact) {
        removeFactLocally(fact);
        Toast.makeText(requireContext(), R.string.toast_hidden, Toast.LENGTH_SHORT).show();
        repository.hideFact(fact.getId(), new FirestoreRepository.VoidCallback() {
            @Override public void onSuccess() {}
            @Override public void onError(String message) {
                if (isAdded()) Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
            }
        });
    }
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (shimmerAnim != null) shimmerAnim.cancel();
        if (flamePulseAnim != null) flamePulseAnim.cancel();
        binding = null;
    }
}