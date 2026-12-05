package com.beyond.cs.ui.admin;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import com.beyond.cs.R;
import com.beyond.cs.data.AdminRepository;
import com.beyond.cs.data.FirestoreRepository;
import com.beyond.cs.databinding.DialogEditTopicBinding;
import com.beyond.cs.databinding.FragmentAdminTopicsBinding;
import com.beyond.cs.model.Topic;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
public class TopicsFragment extends Fragment implements TopicAdminAdapter.Listener {
    private static final String[] PASTEL_HEXES = {
            "#6C5CE7", "#1F9D70", "#DF6338", "#2B7FD9", "#D94B8C", "#D49A1A"
    };
    private FragmentAdminTopicsBinding binding;
    private AdminRepository adminRepository;
    private TopicAdminAdapter adapter;
    private final List<Topic> topics = new ArrayList<>();
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentAdminTopicsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        adminRepository = new AdminRepository();
        adapter = new TopicAdminAdapter(this);
        binding.rvTopics.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvTopics.setAdapter(adapter);
        binding.btnAddTopic.setOnClickListener(v -> showTopicDialog(null));
        binding.btnSeedTopics.setOnClickListener(v -> seedDefaultTopics());
        loadTopics();
    }
    private void loadTopics() {
        binding.progressBar.setVisibility(View.VISIBLE);
        adminRepository.loadAllTopics(new FirestoreRepository.DataCallback<List<Topic>>() {
            @Override
            public void onSuccess(List<Topic> data) {
                if (!isAdded()) return;
                binding.progressBar.setVisibility(View.GONE);
                topics.clear();
                topics.addAll(data);
                adapter.submitList(new ArrayList<>(topics));
            }
            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                binding.progressBar.setVisibility(View.GONE);
                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
            }
        });
    }
    private void seedDefaultTopics() {
        binding.btnSeedTopics.setEnabled(false);
        adminRepository.seedDefaultTopics(new FirestoreRepository.VoidCallback() {
            @Override
            public void onSuccess() {
                if (!isAdded()) return;
                binding.btnSeedTopics.setEnabled(true);
                Toast.makeText(requireContext(), R.string.toast_topics_seeded, Toast.LENGTH_SHORT).show();
                loadTopics();
            }
            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                binding.btnSeedTopics.setEnabled(true);
                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
            }
        });
    }
    private void showTopicDialog(@Nullable Topic existing) {
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        DialogEditTopicBinding db = DialogEditTopicBinding.inflate(getLayoutInflater());
        dialog.setContentView(db.getRoot());
        final String[] selectedHex = {
                existing != null && existing.getColorHex() != null ? existing.getColorHex() :
                        PASTEL_HEXES[0]
        };
        if (existing != null) {
            db.etTopicName.setText(existing.getName());
            db.etTopicEmoji.setText(existing.getEmoji());
            db.etTopicOrder.setText(String.valueOf(existing.getOrder()));
        } else {
            db.etTopicEmoji.setText("💡");
            db.etTopicOrder.setText(String.valueOf(topics.size() + 1));
        }
        List<View> swatches = Arrays.asList(
                db.swatch0, db.swatch1, db.swatch2, db.swatch3, db.swatch4, db.swatch5);
        for (int i = 0; i < swatches.size(); i++) {
            final int idx = i;
            View s = swatches.get(i);
            s.setScaleX(PASTEL_HEXES[idx].equalsIgnoreCase(selectedHex[0]) ? 1.2f : 1f);
            s.setScaleY(PASTEL_HEXES[idx].equalsIgnoreCase(selectedHex[0]) ? 1.2f : 1f);
            s.setOnClickListener(v -> {
                selectedHex[0] = PASTEL_HEXES[idx];
                for (int j = 0; j < swatches.size(); j++) {
                    float sc = (j == idx) ? 1.2f : 1f;
                    swatches.get(j).setScaleX(sc);
                    swatches.get(j).setScaleY(sc);
                }
            });
        }
        db.btnCancel.setOnClickListener(v -> dialog.dismiss());
        db.btnSave.setOnClickListener(v -> {
            String name = db.etTopicName.getText() != null ? db.etTopicName.getText().toString().trim() :
                    "";
            String emoji = db.etTopicEmoji.getText() != null ? db.etTopicEmoji.getText().toString().trim() :
                    "💡";
            String orderStr = db.etTopicOrder.getText() != null ?
                    db.etTopicOrder.getText().toString().trim() : "1";
            if (TextUtils.isEmpty(name)) {
                Toast.makeText(requireContext(), R.string.err_empty_fields, Toast.LENGTH_SHORT).show();
                return;
            }
            int order = 1;
            try { order = Integer.parseInt(orderStr); } catch (Exception ignored) {}
            Topic t = existing != null ? existing : new Topic();
            t.setName(name);
            t.setEmoji(TextUtils.isEmpty(emoji) ? "💡" : emoji);
            t.setColorHex(selectedHex[0]);
            t.setOrder(order);
            if (existing == null) t.setEnabled(true);
            adminRepository.saveTopic(t, new FirestoreRepository.VoidCallback() {
                @Override
                public void onSuccess() {
                    if (!isAdded()) return;
                    dialog.dismiss();
                    Toast.makeText(requireContext(), R.string.toast_topic_saved, Toast.LENGTH_SHORT).show();
                    loadTopics();
                }
                @Override
                public void onError(String message) {
                    if (isAdded()) Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
                }
            });
        });
        dialog.show();
    }
    @Override
    public void onEdit(Topic topic) {
        showTopicDialog(topic);
    }
    @Override
    public void onToggle(Topic topic, boolean enabled) {
        topic.setEnabled(enabled);
        adminRepository.toggleTopic(topic.getId(), enabled, new FirestoreRepository.VoidCallback() {
            @Override public void onSuccess() {}
            @Override public void onError(String message) {
                if (isAdded()) Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
            }
        });
    }
    @Override
    public void onMove(Topic topic, int delta) {
        int newOrder = Math.max(1, topic.getOrder() + delta);
        topic.setOrder(newOrder);
        adminRepository.saveTopic(topic, new FirestoreRepository.VoidCallback() {
            @Override
            public void onSuccess() {
                if (isAdded()) loadTopics();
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
