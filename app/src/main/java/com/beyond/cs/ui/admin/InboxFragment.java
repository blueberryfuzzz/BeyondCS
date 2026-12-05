package com.beyond.cs.ui.admin;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.beyond.cs.R;
import com.beyond.cs.data.AdminRepository;
import com.beyond.cs.data.FirestoreRepository;
import com.beyond.cs.databinding.FragmentAdminInboxBinding;
import com.beyond.cs.model.InboxItem;
import com.google.android.material.snackbar.Snackbar;
import com.google.firebase.firestore.DocumentSnapshot;
import java.util.ArrayList;
import java.util.List;
public class InboxFragment extends Fragment implements InboxAdapter.Listener {
    private static final int PAGE_SIZE = 20;
    private FragmentAdminInboxBinding binding;
    private AdminRepository adminRepository;
    private InboxAdapter adapter;
    private final List<InboxItem> items = new ArrayList<>();
    private DocumentSnapshot lastVisible = null;
    private final ActivityResultLauncher<Intent> editLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == Activity.RESULT_OK) {
                    loadInitial();
                }
            });
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentAdminInboxBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        adminRepository = new AdminRepository();
        adapter = new InboxAdapter(this);
        binding.rvInbox.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvInbox.setAdapter(adapter);
        setupSwipe();
        setupBulkButtons();
        binding.swipeRefresh.setOnRefreshListener(this::loadInitial);
        binding.btnLoadMore.setOnClickListener(v -> loadMore());
        loadInitial();
    }
    private void setupSwipe() {
        new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(
                0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(@NonNull RecyclerView rv, @NonNull RecyclerView.ViewHolder vh,
                                  @NonNull RecyclerView.ViewHolder target) {
                return false;
            }
            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder vh, int direction) {
                int pos = vh.getBindingAdapterPosition();
                if (pos < 0 || pos >= adapter.getCurrentList().size()) return;
                InboxItem item = adapter.getCurrentList().get(pos);
                if (direction == ItemTouchHelper.RIGHT) onApprove(item);
                else onSkip(item);
            }
            @Override
            public void onChildDraw(@NonNull Canvas c, @NonNull RecyclerView rv,
                                    @NonNull RecyclerView.ViewHolder vh, float dX, float dY,
                                    int actionState, boolean isCurrentlyActive) {
                drawSwipeBg(c, vh.itemView, dX);
                super.onChildDraw(c, rv, vh, dX, dY, actionState, isCurrentlyActive);
            }
        }).attachToRecyclerView(binding.rvInbox);
    }
    private void drawSwipeBg(Canvas c, View v, float dX) {
        if (Math.abs(dX) < 12f || !isAdded()) return;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        float radius = getResources().getDimension(R.dimen.card_corner_radius);
        int margin = getResources().getDimensionPixelSize(R.dimen.spacing_md);
        RectF rect = new RectF(v.getLeft(), v.getTop(), v.getRight(), v.getBottom());
        if (dX > 0) {
            p.setColor(ContextCompat.getColor(requireContext(), R.color.success_bg));
            c.drawRoundRect(rect, radius, radius, p);
            Drawable icon = ContextCompat.getDrawable(requireContext(), R.drawable.ic_check);
            if (icon != null) {
                icon.setTint(ContextCompat.getColor(requireContext(), R.color.success_color));
                int top = v.getTop() + (v.getHeight() - icon.getIntrinsicHeight()) / 2;
                int left = v.getLeft() + margin * 2;
                icon.setBounds(left, top, left + icon.getIntrinsicWidth(), top + icon.getIntrinsicHeight());
                icon.draw(c);
            }
        } else {
            p.setColor(ContextCompat.getColor(requireContext(), R.color.error_bg));
            c.drawRoundRect(rect, radius, radius, p);
            Drawable icon = ContextCompat.getDrawable(requireContext(), R.drawable.ic_skip);
            if (icon != null) {
                icon.setTint(ContextCompat.getColor(requireContext(), R.color.error_color));
                int top = v.getTop() + (v.getHeight() - icon.getIntrinsicHeight()) / 2;
                int right = v.getRight() - margin * 2;
                icon.setBounds(right - icon.getIntrinsicWidth(), top, right, top +
                        icon.getIntrinsicHeight());
                icon.draw(c);
            }
        }
    }
    private void setupBulkButtons() {
        binding.btnClearSelection.setOnClickListener(v -> adapter.clearSelection());
        binding.btnBulkApprove.setOnClickListener(v -> {
            List<InboxItem> selected = adapter.getSelectedItems();
            if (selected.isEmpty()) return;
            adminRepository.bulkApprove(selected, new FirestoreRepository.VoidCallback() {
                @Override
                public void onSuccess() {
                    if (!isAdded()) return;
                    Toast.makeText(requireContext(),
                            getString(R.string.inbox_bulk_done, selected.size()),
                            Toast.LENGTH_SHORT).show();
                    adapter.clearSelection();
                    loadInitial();
                }
                @Override
                public void onError(String message) {
                    if (isAdded()) Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
                }
            });
        });
        binding.btnBulkSkip.setOnClickListener(v -> {
            List<InboxItem> selected = adapter.getSelectedItems();
            if (selected.isEmpty()) return;
            adminRepository.bulkSkip(selected, new FirestoreRepository.VoidCallback() {
                @Override
                public void onSuccess() {
                    if (!isAdded()) return;
                    Toast.makeText(requireContext(),
                            getString(R.string.inbox_bulk_done, selected.size()),
                            Toast.LENGTH_SHORT).show();
                    adapter.clearSelection();
                    loadInitial();
                }
                @Override
                public void onError(String message) {
                    if (isAdded()) Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
                }
            });
        });
    }
    private void loadInitial() {
        binding.progressBar.setVisibility(View.VISIBLE);
        lastVisible = null;
        adminRepository.loadPendingInbox(null, PAGE_SIZE,
                new FirestoreRepository.DataCallback<AdminRepository.InboxPage>() {
                    @Override
                    public void onSuccess(AdminRepository.InboxPage page) {
                        if (!isAdded()) return;
                        binding.progressBar.setVisibility(View.GONE);
                        binding.swipeRefresh.setRefreshing(false);
                        items.clear();
                        items.addAll(page.items);
                        lastVisible = page.lastVisible;
                        binding.btnLoadMore.setVisibility(page.hasMore ? View.VISIBLE : View.GONE);
                        refreshList();
                        notifyParentBadge();
                    }
                    @Override
                    public void onError(String message) {
                        if (!isAdded()) return;
                        binding.progressBar.setVisibility(View.GONE);
                        binding.swipeRefresh.setRefreshing(false);
                        Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
                    }
                });
    }
    private void loadMore() {
        if (lastVisible == null) return;
        binding.btnLoadMore.setEnabled(false);
        adminRepository.loadPendingInbox(lastVisible, PAGE_SIZE,
                new FirestoreRepository.DataCallback<AdminRepository.InboxPage>() {
                    @Override
                    public void onSuccess(AdminRepository.InboxPage page) {
                        if (!isAdded()) return;
                        binding.btnLoadMore.setEnabled(true);
                        items.addAll(page.items);
                        lastVisible = page.lastVisible;
                        binding.btnLoadMore.setVisibility(page.hasMore ? View.VISIBLE : View.GONE);
                        refreshList();
                    }
                    @Override
                    public void onError(String message) {
                        if (!isAdded()) return;
                        binding.btnLoadMore.setEnabled(true);
                        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
                    }
                });
    }
    private void refreshList() {
        adapter.submitList(new ArrayList<>(items));
        binding.emptyState.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
    }
    private void notifyParentBadge() {
        if (getParentFragment() instanceof AdminFragment) {
            ((AdminFragment) getParentFragment()).refreshInboxBadge();
        }
    }
    @Override
    public void onApprove(InboxItem item) {
        int index = items.indexOf(item);
        items.remove(item);
        refreshList();
        adminRepository.approveInboxItem(item, new FirestoreRepository.VoidCallback() {
            @Override
            public void onSuccess() {
                if (!isAdded()) return;
                notifyParentBadge();
                Snackbar.make(binding.getRoot(), R.string.inbox_approved_snack, 5000)
                        .setAction(R.string.inbox_undo, v ->
                                adminRepository.undoApprove(item, new FirestoreRepository.VoidCallback() {
                                    @Override
                                    public void onSuccess() {
                                        if (!isAdded()) return;
                                        items.add(Math.max(0, Math.min(index, items.size())), item);
                                        refreshList();
                                        notifyParentBadge();
                                        Toast.makeText(requireContext(), R.string.inbox_undone,
                                                Toast.LENGTH_SHORT).show();
                                    }
                                    @Override public void onError(String msg) {}
                                }))
                        .show();
            }
            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                items.add(Math.max(0, Math.min(index, items.size())), item);
                refreshList();
                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
            }
        });
    }
    @Override
    public void onSkip(InboxItem item) {
        int index = items.indexOf(item);
        items.remove(item);
        refreshList();
        adminRepository.skipInboxItem(item.getId(), new FirestoreRepository.VoidCallback() {
            @Override
            public void onSuccess() {
                if (!isAdded()) return;
                notifyParentBadge();
                Snackbar.make(binding.getRoot(), R.string.inbox_skipped_snack, 5000)
                        .setAction(R.string.inbox_undo, v ->
                                adminRepository.undoSkip(item.getId(), new
                                        FirestoreRepository.VoidCallback() {
                                            @Override
                                            public void onSuccess() {
                                                if (!isAdded()) return;
                                                items.add(Math.max(0, Math.min(index, items.size())), item);
                                                refreshList();
                                                notifyParentBadge();
                                                Toast.makeText(requireContext(), R.string.inbox_undone,
                                                        Toast.LENGTH_SHORT).show();
                                            }
                                            @Override public void onError(String msg) {}
                                        }))
                        .show();
            }
            @Override
            public void onError(String message) {
                if (!isAdded()) return;
                items.add(Math.max(0, Math.min(index, items.size())), item);
                refreshList();
                Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
            }
        });
    }
    @Override
    public void onEdit(InboxItem item) {
        Intent i = new Intent(requireContext(), EditDraftActivity.class);
        InboxItem.Draft d = item.getDraft();
        i.putExtra(EditDraftActivity.EXTRA_INBOX_ID, item.getId());
        i.putExtra(EditDraftActivity.EXTRA_SOURCE_NAME, item.getSourceName());
        i.putExtra(EditDraftActivity.EXTRA_SOURCE_URL, item.getSourceUrl());
        if (d != null) {
            i.putExtra(EditDraftActivity.EXTRA_TITLE, d.getTitle());
            i.putExtra(EditDraftActivity.EXTRA_BODY, d.getBody());
            i.putExtra(EditDraftActivity.EXTRA_TOPIC, d.getTopic());
            i.putExtra(EditDraftActivity.EXTRA_DIFFICULTY, d.getDifficulty());
            i.putExtra(EditDraftActivity.EXTRA_EMOJI, d.getEmoji());
            i.putExtra(EditDraftActivity.EXTRA_READ_MINUTES, d.getReadMinutes());
            if (d.getQuiz() != null) {
                i.putExtra(EditDraftActivity.EXTRA_QUIZ, d.getQuiz());
            }
        } else {
            i.putExtra(EditDraftActivity.EXTRA_TITLE, item.getTitle());
            i.putExtra(EditDraftActivity.EXTRA_BODY, item.getSummary());
            i.putExtra(EditDraftActivity.EXTRA_TOPIC, item.getSourceTopic());
            i.putExtra(EditDraftActivity.EXTRA_DIFFICULTY, 1);
            i.putExtra(EditDraftActivity.EXTRA_EMOJI, "💡");
            i.putExtra(EditDraftActivity.EXTRA_READ_MINUTES, 1);
        }
        editLauncher.launch(i);
    }
    @Override
    public void onSelectionChanged(int selectedCount) {
        binding.bulkActionBar.setVisibility(selectedCount > 0 ? View.VISIBLE : View.GONE);
        binding.tvBulkCount.setText(getString(R.string.inbox_bulk_count, selectedCount));
    }
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}

