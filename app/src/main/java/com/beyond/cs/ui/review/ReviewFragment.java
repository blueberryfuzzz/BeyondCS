package com.beyond.cs.ui.review;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.beyond.cs.R;
import com.beyond.cs.data.FirestoreRepository;
import com.beyond.cs.databinding.FragmentReviewBinding;
import com.beyond.cs.model.Fact;
import com.beyond.cs.ui.common.AnimHelper;
import com.beyond.cs.ui.common.TopicUiHelper;
import java.util.ArrayList;
import java.util.List;
public class ReviewFragment extends Fragment {
    private FragmentReviewBinding binding;
    private FirestoreRepository repository;
    private final List<FirestoreRepository.ReviewItem> dueQueue = new ArrayList<>();
    private boolean isBackVisible = false;
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentReviewBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repository = new FirestoreRepository();
        AnimHelper.attachPressFeedback(binding.btnRemember);
        AnimHelper.attachPressFeedback(binding.btnForgot);
        binding.flashcardContainer.setOnClickListener(v -> {
            isBackVisible = !isBackVisible;
            AnimHelper.flipCard(binding.cardFront, binding.cardBack, isBackVisible);
        });
        binding.btnRemember.setOnClickListener(v -> handleRemember());
        binding.btnForgot.setOnClickListener(v -> handleForgot());
        loadReviews();
    }
    private void loadReviews() {
        binding.progressBar.setVisibility(View.VISIBLE);
        binding.reviewContent.setVisibility(View.GONE);
        binding.emptyState.setVisibility(View.GONE);
        repository.loadDueReviews(new
                                          FirestoreRepository.DataCallback<List<FirestoreRepository.ReviewItem>>() {
                                              @Override
                                              public void onSuccess(List<FirestoreRepository.ReviewItem> items) {
                                                  if (!isAdded()) return;
                                                  binding.progressBar.setVisibility(View.GONE);
                                                  dueQueue.clear();
                                                  dueQueue.addAll(items);
                                                  showCurrentCard();
                                              }
                                              @Override
                                              public void onError(String message) {
                                                  if (!isAdded()) return;
                                                  binding.progressBar.setVisibility(View.GONE);
                                                  binding.emptyState.setVisibility(View.VISIBLE);
                                                  Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
                                              }
                                          });
    }
    private void showCurrentCard() {
        binding.tvDueCount.setText(getString(R.string.review_due_count, dueQueue.size()));
        if (dueQueue.isEmpty()) {
            binding.reviewContent.setVisibility(View.GONE);
            binding.emptyState.setVisibility(View.VISIBLE);
            return;
        }
        binding.emptyState.setVisibility(View.GONE);
        binding.reviewContent.setVisibility(View.VISIBLE);
        // Reset card to front side
        isBackVisible = false;
        binding.cardFront.setVisibility(View.VISIBLE);
        binding.cardBack.setVisibility(View.GONE);
        binding.cardFront.setRotationY(0f);
        binding.cardBack.setRotationY(0f);
        Fact fact = dueQueue.get(0).fact;
        int cardColor = TopicUiHelper.getCardColor(requireContext(), fact.getTopic());
        int chipColor = TopicUiHelper.getChipColor(requireContext(), fact.getTopic());
        int tintColor = TopicUiHelper.getTintColor(requireContext(), fact.getTopic());
        binding.cardFront.setCardBackgroundColor(cardColor);
        binding.tvFrontEmoji.setText(fact.getEmoji() != null ? fact.getEmoji() : "💡");
        binding.tvFrontTopic.setText(TopicUiHelper.getLabel(requireContext(), fact.getTopic()));
        binding.tvFrontTopic.setBackgroundTintList(ColorStateList.valueOf(chipColor));
        binding.tvFrontTopic.setTextColor(tintColor);
        binding.tvFrontTitle.setText(fact.getTitle());
        binding.tvBackTitle.setText(fact.getTitle());
        binding.tvBackBody.setText(AnimHelper.highlightKeyTerm(fact.getBody(), fact.getTags(), chipColor));
        String source = fact.getSourceName() != null ? fact.getSourceName() : "BEYOND CS";
        binding.tvBackSource.setText(getString(R.string.source_fmt, source));
    }
    private void handleRemember() {
        if (dueQueue.isEmpty()) return;
        FirestoreRepository.ReviewItem item = dueQueue.remove(0);
        showCurrentCard();
        repository.markReviewRemembered(item.state, new FirestoreRepository.DataCallback<Integer>() {
            @Override
            public void onSuccess(Integer days) {
                if (isAdded()) {
                    Toast.makeText(requireContext(),
                            getString(R.string.toast_remembered, days), Toast.LENGTH_SHORT).show();
                }
            }
            @Override
            public void onError(String message) {
                if (isAdded()) Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
            }
        });
    }
    private void handleForgot() {
        if (dueQueue.isEmpty()) return;
        FirestoreRepository.ReviewItem item = dueQueue.remove(0);
        showCurrentCard();
        repository.markReviewForgot(item.state, new FirestoreRepository.VoidCallback() {
            @Override
            public void onSuccess() {
                if (isAdded()) {
                    Toast.makeText(requireContext(), R.string.toast_forgot, Toast.LENGTH_SHORT).show();
                }
            }
            @Override
            public void onError(String message) {
                if (isAdded()) Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
            }
        });
    }
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

