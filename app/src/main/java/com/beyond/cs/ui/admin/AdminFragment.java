package com.beyond.cs.ui.admin;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.adapter.FragmentStateAdapter;
import com.beyond.cs.R;
import com.beyond.cs.data.AdminRepository;
import com.beyond.cs.data.FirestoreRepository;
import com.beyond.cs.databinding.FragmentAdminBinding;
import com.google.android.material.badge.BadgeDrawable;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
public class AdminFragment extends Fragment {
    private FragmentAdminBinding binding;
    private AdminRepository adminRepository;
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentAdminBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        adminRepository = new AdminRepository();
        binding.viewPager.setAdapter(new FragmentStateAdapter(this) {
            @NonNull
            @Override
            public Fragment createFragment(int position) {
                switch (position) {
                    case 1: return new AddFragment();
                    case 2: return new SourcesFragment();
                    case 3: return new TopicsFragment();
                    default: return new InboxFragment();
                }
            }
            @Override
            public int getItemCount() {
                return 4;
            }
        });
        // Prevent ViewPager2 horizontal swipe from fighting Inbox card swipe gestures
        binding.viewPager.setUserInputEnabled(false);
        new TabLayoutMediator(binding.tabLayout, binding.viewPager, (tab, pos) -> {
            switch (pos) {
                case 0: tab.setText(R.string.admin_tab_inbox); break;
                case 1: tab.setText(R.string.admin_tab_add); break;
                case 2: tab.setText(R.string.admin_tab_sources); break;
                case 3: tab.setText(R.string.admin_tab_topics); break;
            }
        }).attach();
        refreshInboxBadge();
    }
    public void refreshInboxBadge() {
        if (adminRepository == null || binding == null) return;
        adminRepository.getPendingCount(new FirestoreRepository.DataCallback<Integer>() {
            @Override
            public void onSuccess(Integer count) {
                if (!isAdded() || binding == null) return;
                TabLayout.Tab inboxTab = binding.tabLayout.getTabAt(0);
                if (inboxTab == null) return;
                if (count != null && count > 0) {
                    BadgeDrawable badge = inboxTab.getOrCreateBadge();
                    badge.setVisible(true);
                    badge.setNumber(count);
                } else {
                    inboxTab.removeBadge();
                }
            }
            @Override
            public void onError(String message) {}
        });
    }
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
