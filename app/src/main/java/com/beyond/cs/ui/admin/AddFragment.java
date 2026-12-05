package com.beyond.cs.ui.admin;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.beyond.cs.R;
import com.beyond.cs.data.AdminRepository;
import com.beyond.cs.data.FirestoreRepository;
import com.beyond.cs.databinding.FragmentAdminAddBinding;
import com.beyond.cs.model.Fact;
import com.beyond.cs.model.Quiz;
import com.beyond.cs.model.Topic;
import com.beyond.cs.ui.common.TopicUiHelper;
import com.google.android.material.textfield.TextInputEditText;
import java.util.ArrayList;
import java.util.List;
public class AddFragment extends Fragment {
    private FragmentAdminAddBinding binding;
    private AdminRepository adminRepository;
    private List<Topic> topicList = new ArrayList<>();
    private String selectedTopicId = Topic.PROGRAMMING;
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentAdminAddBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        adminRepository = new AdminRepository();
        setupTopicDropdown();
        binding.btnQueueLink.setOnClickListener(v -> queueLinkForAi());
        binding.btnPublishManual.setOnClickListener(v -> publishManual());
    }
    private void setupTopicDropdown() {
        topicList = TopicUiHelper.getCachedTopics();
        List<String> labels = new ArrayList<>();
        for (Topic t : topicList) {
            labels.add(TopicUiHelper.getLabel(requireContext(), t.getId()));
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                requireContext(), android.R.layout.simple_dropdown_item_1line, labels);
        binding.spinnerTopic.setAdapter(adapter);
        if (!labels.isEmpty()) {
            binding.spinnerTopic.setText(labels.get(0), false);
            selectedTopicId = topicList.get(0).getId();
        }
        binding.spinnerTopic.setOnItemClickListener((p, v, pos, id) ->
                selectedTopicId = topicList.get(pos).getId());
    }
    private void queueLinkForAi() {
        String url = str(binding.etPasteUrl);
        if (TextUtils.isEmpty(url) || !url.contains(".")) {
            Toast.makeText(requireContext(), R.string.err_invalid_url, Toast.LENGTH_SHORT).show();
            return;
        }
        if (!url.startsWith("http")) url = "https://" + url;
        binding.btnQueueLink.setEnabled(false);
        adminRepository.queueUrlForAiDraft(url, selectedTopicId, new FirestoreRepository.VoidCallback() {
            @Override
            public void onSuccess() {
                if (!isAdded()) return;
                binding.btnQueueLink.setEnabled(true);
                binding.etPasteUrl.setText("");
                Toast.makeText(requireContext(), R.string.toast_link_queued, Toast.LENGTH_SHORT).show();
                if (getParentFragment() instanceof AdminFragment) {
                    ((AdminFragment) getParentFragment()).refreshInboxBadge();
                }
            }
            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                binding.btnQueueLink.setEnabled(true);
                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
            }
        });
    }
    private void publishManual() {
        String title = str(binding.etTitle);
        String body = str(binding.etBody);
        String srcName = str(binding.etSourceName);
        String srcUrl = str(binding.etSourceUrl);
        if (TextUtils.isEmpty(title) || TextUtils.isEmpty(body) || TextUtils.isEmpty(srcName)) {
            Toast.makeText(requireContext(), R.string.err_empty_fields, Toast.LENGTH_SHORT).show();
            return;
        }
        Quiz quiz = null;
        String qText = str(binding.etQuizQuestion);
        if (!TextUtils.isEmpty(qText)) {
            List<String> opts = new ArrayList<>();
            if (!TextUtils.isEmpty(str(binding.etOpt0))) opts.add(str(binding.etOpt0));
            if (!TextUtils.isEmpty(str(binding.etOpt1))) opts.add(str(binding.etOpt1));
            if (!TextUtils.isEmpty(str(binding.etOpt2))) opts.add(str(binding.etOpt2));
            if (!TextUtils.isEmpty(str(binding.etOpt3))) opts.add(str(binding.etOpt3));
            if (opts.size() < 3) {
                Toast.makeText(requireContext(), R.string.err_quiz_incomplete, Toast.LENGTH_SHORT).show();
                return;
            }
            int correct = parseClamped(str(binding.etCorrectIndex), 0, opts.size() - 1, 0);
            quiz = new Quiz(null, null, qText, opts, correct, str(binding.etExplanation));
        }
        Fact fact = new Fact();
        fact.setTitle(title);
        fact.setBody(body);
        fact.setTopic(selectedTopicId);
        fact.setEmoji(!TextUtils.isEmpty(str(binding.etEmoji)) ? str(binding.etEmoji) : "💡");
        fact.setDifficulty(parseClamped(str(binding.etDifficulty), 1, 3, 1));
        fact.setReadMinutes(parseClamped(str(binding.etReadMinutes), 1, 10, 1));
        fact.setSourceName(srcName);
        fact.setSourceUrl(srcUrl);
        fact.setOrigin(Fact.ORIGIN_MANUAL);
        binding.btnPublishManual.setEnabled(false);
        adminRepository.publishEditedDraft(null, fact, quiz, new FirestoreRepository.VoidCallback() {
            @Override
            public void onSuccess() {
                if (!isAdded()) return;
                binding.btnPublishManual.setEnabled(true);
                clearForm();
                Toast.makeText(requireContext(), R.string.toast_published, Toast.LENGTH_SHORT).show();
            }
            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                binding.btnPublishManual.setEnabled(true);
                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
            }
        });
    }
    private void clearForm() {
        binding.etTitle.setText("");
        binding.etBody.setText("");
        binding.etSourceName.setText("");
        binding.etSourceUrl.setText("");
        binding.etQuizQuestion.setText("");
        binding.etOpt0.setText("");
        binding.etOpt1.setText("");
        binding.etOpt2.setText("");
        binding.etOpt3.setText("");
        binding.etExplanation.setText("");
    }
    private String str(TextInputEditText et) {
        return et.getText() != null ? et.getText().toString().trim() : "";
    }
    private int parseClamped(String s, int min, int max, int fallback) {
        try {
            return Math.max(min, Math.min(max, Integer.parseInt(s)));
        } catch (Exception e) {
            return fallback;
        }
    }
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
