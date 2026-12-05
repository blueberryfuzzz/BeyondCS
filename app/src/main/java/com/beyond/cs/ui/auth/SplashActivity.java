package com.beyond.cs.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.animation.OvershootInterpolator;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.splashscreen.SplashScreen;

import com.beyond.cs.data.FirestoreRepository;
import com.beyond.cs.databinding.ActivitySplashBinding;
import com.beyond.cs.ui.feed.MainActivity;

public class SplashActivity extends AppCompatActivity {

    private ActivitySplashBinding binding;
    private FirestoreRepository repository;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // Must be called BEFORE super.onCreate() for AndroidX SplashScreen API
        SplashScreen.installSplashScreen(this);
        super.onCreate(savedInstanceState);

        binding = ActivitySplashBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        repository = new FirestoreRepository();

        // Fade + bounce scale-in animation for BEYOND CS branding
        binding.logoContainer.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(600)
                .setInterpolator(new OvershootInterpolator(1.2f))
                .start();

        // Auto-login check after brief showcase
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            Class<?> target = (repository.getCurrentUser() != null)
                    ? MainActivity.class
                    : LoginActivity.class;
            startActivity(new Intent(SplashActivity.this, target));
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
            finish();
        }, 950);
    }
}