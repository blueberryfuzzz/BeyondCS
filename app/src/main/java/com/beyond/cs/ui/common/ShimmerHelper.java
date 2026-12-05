package com.beyond.cs.ui.common;

import android.animation.ObjectAnimator;
import android.view.View;

/**
 * Simple alpha pulse animation for skeleton loading placeholders.
 */
public final class ShimmerHelper {

    private ShimmerHelper() {}

    public static ObjectAnimator start(View container) {
        container.setVisibility(View.VISIBLE);
        ObjectAnimator animator = ObjectAnimator.ofFloat(container, View.ALPHA, 0.45f, 1.0f);
        animator.setDuration(750);
        animator.setRepeatMode(ObjectAnimator.REVERSE);
        animator.setRepeatCount(ObjectAnimator.INFINITE);
        animator.start();
        return animator;
    }

    public static void stop(ObjectAnimator animator, View container) {
        if (animator != null) {
            animator.cancel();
        }
        container.setAlpha(1f);
        container.setVisibility(View.GONE);
    }
}