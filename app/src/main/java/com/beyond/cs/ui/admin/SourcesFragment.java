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
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.beyond.cs.R;
import com.beyond.cs.data.AdminRepository;
import com.beyond.cs.data.FirestoreRepository;
import com.beyond.cs.databinding.DialogAddSourceBinding;
import com.beyond.cs.databinding.FragmentAdminSourcesBinding;
import com.beyond.cs.model.Source;
import com.beyond.cs.model.Topic;
import com.beyond.cs.ui.common.TopicUiHelper;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import java.util.ArrayList;
import java.util.List;
public class SourcesFragment extends Fragment {
    private FragmentAdminSourcesBinding binding;
    private AdminRepository adminRepository;
    private SourceAdapter adapter;
    private final List<Source> sources = new ArrayList<>();
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentAdminSourcesBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        adminRepository = new AdminRepository();
        adapter = new SourceAdapter((source, enabled) ->
                adminRepository.toggleSource(source.getId(), enabled, new FirestoreRepository.VoidCallback()
                {
                    @Override public void onSuccess() { source.setEnabled(enabled); }
                    @Override public void onError(String message) {
                        if (isAdded()) Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
                    }
                }));
        binding.rvSources.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvSources.setAdapter(adapter);
        // Swipe to delete
        new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(0,
                ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder vh,
                                  @NonNull RecyclerView.ViewHolder t) { return false; }
            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder vh, int dir) {
                int pos = vh.getBindingAdapterPosition();
                if (pos < 0 || pos >= adapter.getCurrentList().size()) return;
                Source s = adapter.getCurrentList().get(pos);
                sources.remove(s);
                adapter.submitList(new ArrayList<>(sources));
                adminRepository.deleteSource(s.getId(), new FirestoreRepository.VoidCallback() {
                    @Override public void onSuccess() {
                        if (isAdded()) Toast.makeText(requireContext(), R.string.toast_source_deleted,
                                Toast.LENGTH_SHORT).show();
                    }
                    @Override public void onError(String message) {
                        if (isAdded()) loadSources();
                    }
                });
            }
        }).attachToRecyclerView(binding.rvSources);
        binding.btnAddSource.setOnClickListener(v -> showAddSourceDialog());
        binding.btnImportStarter.setOnClickListener(v -> importStarters());
        binding.btnMigrateFacts.setOnClickListener(v -> migrateFacts());
        loadSources();
    }
    private void loadSources() {
        binding.progressBar.setVisibility(View.VISIBLE);
        adminRepository.loadSources(new FirestoreRepository.DataCallback<List<Source>>() {
            @Override
            public void onSuccess(List<Source> data) {
                if (!isAdded()) return;
                binding.progressBar.setVisibility(View.GONE);
                sources.clear();
                sources.addAll(data);
                adapter.submitList(new ArrayList<>(sources));
            }
            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                binding.progressBar.setVisibility(View.GONE);
                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
            }
        });
    }
    private void showAddSourceDialog() {
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        DialogAddSourceBinding db = DialogAddSourceBinding.inflate(getLayoutInflater());
        dialog.setContentView(db.getRoot());
        List<Topic> topics = TopicUiHelper.getCachedTopics();
        List<String> labels = new ArrayList<>();
        for (Topic t : topics) labels.add(TopicUiHelper.getLabel(requireContext(), t.getId()));
        db.spinnerTopic.setAdapter(new ArrayAdapter<>(
                requireContext(), android.R.layout.simple_dropdown_item_1line, labels));
        final String[] selectedTopic = {topics.isEmpty() ? Topic.PROGRAMMING : topics.get(0).getId()};
        if (!labels.isEmpty()) db.spinnerTopic.setText(labels.get(0), false);
        db.spinnerTopic.setOnItemClickListener((p, v, pos, id) -> selectedTopic[0] =
                topics.get(pos).getId());
        db.btnCancel.setOnClickListener(v -> dialog.dismiss());
        db.btnSave.setOnClickListener(v -> {
            String name = db.etSourceName.getText() != null ? db.etSourceName.getText().toString().trim() :
                    "";
            String url = db.etFeedUrl.getText() != null ? db.etFeedUrl.getText().toString().trim() : "";
            if (TextUtils.isEmpty(name) || TextUtils.isEmpty(url)) {
                Toast.makeText(requireContext(), R.string.err_empty_fields, Toast.LENGTH_SHORT).show();
                return;
            }
            adminRepository.addSource(new Source(name, url, selectedTopic[0], true),
                    new FirestoreRepository.VoidCallback() {
                        @Override
                        public void onSuccess() {
                            if (!isAdded()) return;
                            dialog.dismiss();
                            Toast.makeText(requireContext(), R.string.toast_source_saved,
                                    Toast.LENGTH_SHORT).show();
                            loadSources();
                        }
                        @Override
                        public void onError(String message) {
                            if (isAdded()) Toast.makeText(requireContext(), message,
                                    Toast.LENGTH_LONG).show();
                        }
                    });
        });
        dialog.show();
    }
    private void importStarters() {
        binding.btnImportStarter.setEnabled(false);
        adminRepository.importStarterSources(new FirestoreRepository.VoidCallback() {
            @Override
            public void onSuccess() {
                if (!isAdded()) return;
                binding.btnImportStarter.setEnabled(true);
                Toast.makeText(requireContext(), R.string.toast_sources_seeded, Toast.LENGTH_SHORT).show();
                loadSources();
            }
            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                binding.btnImportStarter.setEnabled(true);
                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
            }
        });
    }
    private void migrateFacts() {
        binding.btnMigrateFacts.setEnabled(false);
        adminRepository.migrateExistingFactsToPublished(new FirestoreRepository.DataCallback<Integer>() {
            @Override
            public void onSuccess(Integer count) {
                if (!isAdded()) return;
                binding.btnMigrateFacts.setEnabled(true);
                Toast.makeText(requireContext(),
                        getString(R.string.toast_migration_done, count), Toast.LENGTH_SHORT).show();
            }
            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                binding.btnMigrateFacts.setEnabled(true);
                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
            }
        });
    }
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
