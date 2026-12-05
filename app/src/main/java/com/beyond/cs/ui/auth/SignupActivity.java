package com.beyond.cs.ui.auth;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.beyond.cs.R;
import com.beyond.cs.data.FirestoreRepository;
import com.beyond.cs.databinding.ActivitySignupBinding;
import com.beyond.cs.model.Topic;
import com.beyond.cs.ui.common.AnimHelper;
import com.beyond.cs.ui.common.TopicUiHelper;
import com.beyond.cs.ui.feed.MainActivity;
import com.google.android.material.chip.Chip;
import com.google.firebase.auth.FirebaseUser;

import java.util.ArrayList;
import java.util.List;

public class SignupActivity extends AppCompatActivity {

    private ActivitySignupBinding binding;
    private FirestoreRepository repository;
    private final List<Chip> dynamicChips = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySignupBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = new FirestoreRepository();

        AnimHelper.attachPressFeedback(binding.btnSignup);
        loadDynamicTopicChips();

        binding.btnSignup.setOnClickListener(v -> attemptSignup());
        binding.btnGoToLogin.setOnClickListener(v -> finish());
    }

    private void loadDynamicTopicChips() {
        repository.loadEnabledTopics(false, new FirestoreRepository.DataCallback<List<Topic>>() {
            @Override
            public void onSuccess(List<Topic> topics) {
                binding.chipGroupInterests.removeAllViews();
                dynamicChips.clear();
                for (Topic t : topics) {
                    Chip chip = new Chip(SignupActivity.this, null,
                            com.google.android.material.R.attr.chipStyle);
                    chip.setText(TopicUiHelper.getLabel(SignupActivity.this, t.getId()));
                    chip.setTag(t.getId());
                    chip.setCheckable(true);
                    chip.setChipStrokeWidth(0f);
                    chip.setChipCornerRadius(getResources().getDimension(R.dimen.chip_corner_radius));
                    chip.setChipBackgroundColor(ColorStateList.valueOf(
                            TopicUiHelper.pastelChipFromHex(SignupActivity.this, t.getColorHex())));
                    binding.chipGroupInterests.addView(chip);
                    dynamicChips.add(chip);
                }
            }

            @Override
            public void onError(String message) {
                // Fallback already handled inside loadEnabledTopics
            }
        });
    }

    private void attemptSignup() {
        String name = binding.etName.getText() != null
                ? binding.etName.getText().toString().trim() : "";
        String email = binding.etEmail.getText() != null
                ? binding.etEmail.getText().toString().trim() : "";
        String password = binding.etPassword.getText() != null
                ? binding.etPassword.getText().toString().trim() : "";

        if (TextUtils.isEmpty(name) || TextUtils.isEmpty(email) || TextUtils.isEmpty(password)) {
            Toast.makeText(this, R.string.err_empty_fields, Toast.LENGTH_SHORT).show();
            return;
        }
        if (password.length() < 6) {
            Toast.makeText(this, R.string.err_short_password, Toast.LENGTH_SHORT).show();
            return;
        }

        List<String> selectedInterests = getSelectedInterests();
        if (selectedInterests.isEmpty()) {
            Toast.makeText(this, R.string.err_pick_one_interest, Toast.LENGTH_SHORT).show();
            return;
        }

        setLoading(true);
        repository.signUp(name, email, password, selectedInterests,
                new FirestoreRepository.DataCallback<FirebaseUser>() {
                    @Override
                    public void onSuccess(FirebaseUser data) {
                        setLoading(false);
                        Intent intent = new Intent(SignupActivity.this, MainActivity.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                    }

                    @Override
                    public void onError(String message) {
                        setLoading(false);
                        Toast.makeText(SignupActivity.this,
                                getString(R.string.err_auth_generic, message), Toast.LENGTH_LONG).show();
                    }
                });
    }

    private List<String> getSelectedInterests() {
        List<String> list = new ArrayList<>();
        for (Chip chip : dynamicChips) {
            if (chip.isChecked() && chip.getTag() != null) {
                list.add(chip.getTag().toString());
            }
        }
        return list;
    }

    private void setLoading(boolean loading) {
        binding.btnSignup.setEnabled(!loading);
        binding.progressBar.setVisibility(loading ? View.VISIBLE : View.GONE);
    }
}