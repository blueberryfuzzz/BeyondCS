package com.beyond.cs.ui.feed;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Menu;
import android.view.MenuItem;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import com.beyond.cs.R;
import com.beyond.cs.data.FirestoreRepository;
import com.beyond.cs.databinding.ActivityMainBinding;
import com.beyond.cs.ui.admin.AdminFragment;
import com.beyond.cs.ui.auth.LoginActivity;
import com.beyond.cs.ui.profile.ProfileFragment;
import com.beyond.cs.ui.review.ReviewFragment;
import com.beyond.cs.ui.saved.SavedFragment;
public class MainActivity extends AppCompatActivity {
    private static final int ID_NAV_ADMIN = 9001;
    private ActivityMainBinding binding;
    private FirestoreRepository repository;
    private int currentTabId = R.id.nav_feed;
    private boolean isAdminUser = false;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        repository = new FirestoreRepository();
        if (repository.getCurrentUser() == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        setupBottomNav();
        checkAdminAccess();
        if (!handleIncomingShareIntent(getIntent())) {
            if (savedInstanceState == null) {
                switchFragment(new FeedFragment(), false);
            }
        }
    }
    @Override
    protected void onNewIntent(@NonNull Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIncomingShareIntent(intent);
    }
    private void checkAdminAccess() {
        repository.checkIsAdmin(new FirestoreRepository.DataCallback<Boolean>() {
            @Override
            public void onSuccess(Boolean isAdmin) {
                isAdminUser = Boolean.TRUE.equals(isAdmin);
                if (isAdminUser && binding.bottomNav.getMenu().findItem(ID_NAV_ADMIN) == null) {
                    // Add owner-only Admin item programmatically so non-admins never have it in the menu
                    MenuItem adminItem = binding.bottomNav.getMenu().add(
                            Menu.NONE, ID_NAV_ADMIN, 4, R.string.nav_admin);
                    adminItem.setIcon(R.drawable.ic_admin);
                }
            }
            @Override
            public void onError(String message) {
                isAdminUser = false;
            }
        });
    }
    private void setupBottomNav() {
        binding.bottomNav.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == currentTabId) return true;
            if (itemId == R.id.nav_feed) {
                currentTabId = itemId;
                switchFragment(new FeedFragment(), true);
                return true;
            } else if (itemId == R.id.nav_review) {
                currentTabId = itemId;
                switchFragment(new ReviewFragment(), true);
                return true;
            } else if (itemId == R.id.nav_saved) {
                currentTabId = itemId;
                switchFragment(new SavedFragment(), true);
                return true;
            } else if (itemId == R.id.nav_profile) {
                currentTabId = itemId;
                switchFragment(new ProfileFragment(), true);
                return true;
            } else if (itemId == ID_NAV_ADMIN && isAdminUser) {
                currentTabId = itemId;
                switchFragment(new AdminFragment(), true);
                return true;
            }
            return false;
        });
    }
    private void switchFragment(Fragment fragment, boolean animate) {
        var tx = getSupportFragmentManager().beginTransaction();
        if (animate) {
            tx.setCustomAnimations(R.anim.fragment_enter, R.anim.fragment_exit);
        }
        tx.replace(R.id.fragmentContainer, fragment).commit();
    }
    private boolean handleIncomingShareIntent(Intent intent) {
        if (intent == null || !Intent.ACTION_SEND.equals(intent.getAction())) {
            return false;
        }
        String sharedText = intent.getStringExtra(Intent.EXTRA_TEXT);
        String sharedSubject = intent.getStringExtra(Intent.EXTRA_SUBJECT);
        if (TextUtils.isEmpty(sharedText)) {
            return false;
        }
        intent.setAction(null);
        currentTabId = R.id.nav_saved;
        binding.bottomNav.setSelectedItemId(R.id.nav_saved);
        switchFragment(SavedFragment.newInstance(sharedText, sharedSubject), false);
        return true;
    }
}
