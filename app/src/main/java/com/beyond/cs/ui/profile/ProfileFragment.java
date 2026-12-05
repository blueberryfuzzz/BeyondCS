package com.beyond.cs.ui.profile;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.beyond.cs.R;
import com.beyond.cs.data.FirestoreRepository;
import com.beyond.cs.data.SampleDataSeeder;
import com.beyond.cs.databinding.FragmentProfileBinding;
import com.beyond.cs.model.Topic;
import com.beyond.cs.model.UserProfile;
import com.beyond.cs.ui.auth.LoginActivity;
import com.beyond.cs.ui.common.AnimHelper;
import com.beyond.cs.ui.common.TopicUiHelper;
import com.google.android.material.chip.Chip;
import java.util.ArrayList;
import java.util.List;
public class ProfileFragment extends Fragment {
    private FragmentProfileBinding binding;
    private FirestoreRepository repository;
    private final List<Chip> interestChips = new ArrayList<>();
    private boolean bindingInitialChips = false;
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repository = new FirestoreRepository();
        AnimHelper.attachPressFeedback(binding.btnLogout);
        AnimHelper.attachPressFeedback(binding.btnSeedFromProfile);
        setupButtons();
        loadStatsAndTopics();
    }
    private void loadStatsAndTopics() {
        repository.loadEnabledTopics(false, new FirestoreRepository.DataCallback<List<Topic>>() {
            @Override
            public void onSuccess(List<Topic> topics) {
                if (!isAdded()) return;
                renderInterestChips(topics);
                loadStats();
            }
            @Override
            public void onError(String message) {
                if (isAdded()) loadStats();
            }
        });
    }
    private void renderInterestChips(List<Topic> topics) {
        binding.chipGroupProfileInterests.removeAllViews();
        interestChips.clear();
        for (Topic t : topics) {
            Chip chip = new Chip(requireContext(), null, com.google.android.material.R.attr.chipStyle);
            chip.setText(TopicUiHelper.getLabel(requireContext(), t.getId()));
            chip.setTag(t.getId());
            chip.setCheckable(true);
            chip.setChipStrokeWidth(0f);
            chip.setChipCornerRadius(getResources().getDimension(R.dimen.chip_corner_radius));
            chip.setChipBackgroundColor(ColorStateList.valueOf(
                    TopicUiHelper.pastelChipFromHex(requireContext(), t.getColorHex())));
            chip.setOnClickListener(v -> saveUpdatedInterests());
            binding.chipGroupProfileInterests.addView(chip);
            interestChips.add(chip);
        }
    }
    private void loadStats() {
        repository.loadProfileStats(new FirestoreRepository.DataCallback<FirestoreRepository.ProfileStats>()
        {
            @Override
            public void onSuccess(FirestoreRepository.ProfileStats stats) {
                if (!isAdded()) return;
                UserProfile p = stats.profile;
                String name = !TextUtils.isEmpty(p.getDisplayName())
                        ? p.getDisplayName() : getString(R.string.greeting_default_name);
                binding.tvDisplayName.setText(name);
                binding.tvEmail.setText(p.getEmail());
                binding.tvAvatarLetter.setText(name.substring(0, 1).toUpperCase());
                binding.tvStatRead.setText(String.valueOf(stats.factsReadCount));
                int pct = stats.quizTotalCount > 0
                        ? Math.round((stats.quizCorrectCount * 100f) / stats.quizTotalCount) : 0;
                binding.tvStatQuiz.setText(pct + "%");
                binding.tvStatStreak.setText(String.valueOf(p.getStreak()));
                bindingInitialChips = true;
                List<String> interests = p.getInterests();
                for (Chip chip : interestChips) {
                    String topicId = chip.getTag() != null ? chip.getTag().toString() : "";
                    chip.setChecked(interests.contains(topicId));
                }
                bindingInitialChips = false;
            }
            @Override
            public void onError(String message) {
                if (isAdded()) Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
            }
        });
    }
    private void saveUpdatedInterests() {
        if (bindingInitialChips) return;
        List<String> updated = new ArrayList<>();
        for (Chip chip : interestChips) {
            if (chip.isChecked() && chip.getTag() != null) {
                updated.add(chip.getTag().toString());
            }
        }
        repository.updateInterests(updated, new FirestoreRepository.VoidCallback() {
            @Override
            public void onSuccess() {
                if (isAdded()) {
                    Toast.makeText(requireContext(),
                            R.string.toast_interests_updated, Toast.LENGTH_SHORT).show();
                }
            }
            @Override
            public void onError(String message) {
                if (isAdded()) Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
            }
        });
    }
    private void setupButtons() {
        binding.btnSeedFromProfile.setOnClickListener(v -> {
            binding.btnSeedFromProfile.setEnabled(false);
            SampleDataSeeder.seed(repository, new FirestoreRepository.DataCallback<Boolean>() {
                @Override
                public void onSuccess(Boolean inserted) {
                    if (!isAdded()) return;
                    binding.btnSeedFromProfile.setEnabled(true);
                    Toast.makeText(requireContext(),
                            inserted ? R.string.toast_seed_success : R.string.toast_seed_already,
                            Toast.LENGTH_SHORT).show();
                }
                @Override
                public void onError(String message) {
                    if (!isAdded()) return;
                    binding.btnSeedFromProfile.setEnabled(true);
                    Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
                }
            });
        });
        binding.btnLogout.setOnClickListener(v -> {
            repository.signOut();
            Intent intent = new Intent(requireContext(), LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        });
    }
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}