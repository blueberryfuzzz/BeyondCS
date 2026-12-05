package com.beyond.cs.ui.saved;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.beyond.cs.R;
import com.beyond.cs.data.FirestoreRepository;
import com.beyond.cs.databinding.DialogSaveLinkBinding;
import com.beyond.cs.databinding.FragmentSavedBinding;
import com.beyond.cs.model.SavedLink;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
public class SavedFragment extends Fragment {
    private static final String ARG_URL = "arg_url";
    private static final String ARG_TITLE = "arg_title";
    private FragmentSavedBinding binding;
    private FirestoreRepository repository;
    private SavedLinkAdapter adapter;
    private final List<SavedLink> links = new ArrayList<>();
    public static SavedFragment newInstance(String sharedText, @Nullable String sharedTitle) {
        SavedFragment fragment = new SavedFragment();
        Bundle args = new Bundle();
        args.putString(ARG_URL, sharedText);
        args.putString(ARG_TITLE, sharedTitle);
        fragment.setArguments(args);
        return fragment;
    }
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentSavedBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repository = new FirestoreRepository();
        adapter = new SavedLinkAdapter(this::deleteLink);
        binding.rvSaved.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvSaved.setAdapter(adapter);
        // Swipe left or right to delete saved link
        new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(0,
                ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder vh,
                                  @NonNull RecyclerView.ViewHolder target) {
                return false;
            }
            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder vh, int direction) {
                int pos = vh.getBindingAdapterPosition();
                if (pos >= 0 && pos < adapter.getCurrentList().size()) {
                    deleteLink(adapter.getCurrentList().get(pos));
                }
            }
        }).attachToRecyclerView(binding.rvSaved);
        binding.fabAddLink.setOnClickListener(v -> showSaveDialog(null, null));
        loadLinks();
        // Check if opened from an external Share Intent
        if (getArguments() != null && getArguments().containsKey(ARG_URL)) {
            String rawShared = getArguments().getString(ARG_URL);
            String title = getArguments().getString(ARG_TITLE);
            getArguments().remove(ARG_URL);
            showSaveDialog(extractFirstUrl(rawShared), title);
        }
    }
    private void loadLinks() {
        binding.progressBar.setVisibility(View.VISIBLE);
        repository.loadSavedLinks(new FirestoreRepository.DataCallback<List<SavedLink>>() {
            @Override
            public void onSuccess(List<SavedLink> data) {
                if (!isAdded()) return;
                binding.progressBar.setVisibility(View.GONE);
                links.clear();
                links.addAll(data);
                adapter.submitList(new ArrayList<>(links));
                binding.emptyState.setVisibility(links.isEmpty() ? View.VISIBLE : View.GONE);
            }
            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                binding.progressBar.setVisibility(View.GONE);
                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
            }
        });
    }
    private void showSaveDialog(@Nullable String prefillUrl, @Nullable String prefillTitle) {
        BottomSheetDialog dialog = new BottomSheetDialog(requireContext());
        DialogSaveLinkBinding db = DialogSaveLinkBinding.inflate(getLayoutInflater());
        dialog.setContentView(db.getRoot());
        if (!TextUtils.isEmpty(prefillUrl)) db.etUrl.setText(prefillUrl);
        if (!TextUtils.isEmpty(prefillTitle)) db.etTitle.setText(prefillTitle);
        db.btnCancel.setOnClickListener(v -> dialog.dismiss());
        db.btnSave.setOnClickListener(v -> {
            String url = db.etUrl.getText() != null ? db.etUrl.getText().toString().trim() : "";
            String title = db.etTitle.getText() != null ? db.etTitle.getText().toString().trim() : "";
            String note = db.etNote.getText() != null ? db.etNote.getText().toString().trim() : "";
            if (TextUtils.isEmpty(url) || !url.contains(".")) {
                Toast.makeText(requireContext(), R.string.err_invalid_url, Toast.LENGTH_SHORT).show();
                return;
            }
            if (!url.startsWith("http://") && !url.startsWith("https://")) {
                url = "https://" + url;
            }
            db.btnSave.setEnabled(false);
            repository.addSavedLink(url, title, note, new FirestoreRepository.VoidCallback() {
                @Override
                public void onSuccess() {
                    if (!isAdded()) return;
                    dialog.dismiss();
                    Toast.makeText(requireContext(), R.string.toast_link_saved, Toast.LENGTH_SHORT).show();
                    loadLinks();
                }
                @Override
                public void onError(String message) {
                    if (!isAdded()) return;
                    db.btnSave.setEnabled(true);
                    Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
                }
            });
        });
        dialog.show();
    }
    private void deleteLink(SavedLink link) {
        links.remove(link);
        adapter.submitList(new ArrayList<>(links));
        binding.emptyState.setVisibility(links.isEmpty() ? View.VISIBLE : View.GONE);
        repository.deleteSavedLink(link.getId(), new FirestoreRepository.VoidCallback() {
            @Override
            public void onSuccess() {
                if (isAdded()) {
                    Toast.makeText(requireContext(), R.string.toast_link_deleted,
                            Toast.LENGTH_SHORT).show();
                }
            }
            @Override
            public void onError(String message) {
                if (isAdded()) {
                    Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
                    loadLinks();
                }
            }
        });
    }
    private String extractFirstUrl(@Nullable String text) {
        if (text == null) return "";
        Matcher m = Pattern.compile("https?://\\S+").matcher(text);
        return m.find() ? m.group() : text;
    }
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
