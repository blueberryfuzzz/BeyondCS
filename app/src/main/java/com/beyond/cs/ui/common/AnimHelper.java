package com.beyond.cs.ui.common;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Typeface;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.BackgroundColorSpan;
import android.text.style.StyleSpan;
import android.view.MotionEvent;
import android.view.View;
import android.view.animation.AnimationUtils;
import android.view.animation.OvershootInterpolator;

import com.beyond.cs.R;

import java.util.List;

/**
 * Reusable micro-interaction animations using Android's ViewPropertyAnimator & ObjectAnimator.
 */
public final class AnimHelper {

    private AnimHelper() {}

    /**
     * Gives any button/card a tactile scale-down on finger press and bounce back on release.
     */
    @SuppressLint("ClickableViewAccessibility")
    public static void attachPressFeedback(View view) {
        view.setOnTouchListener((v, event) -> {
            if (event.getAction() == MotionEvent.ACTION_DOWN) {
                v.animate().scaleX(0.96f).scaleY(0.96f).setDuration(90).start();
            } else if (event.getAction() == MotionEvent.ACTION_UP
                    || event.getAction() == MotionEvent.ACTION_CANCEL) {
                v.animate().scaleX(1f).scaleY(1f).setDuration(140)
                        .setInterpolator(new OvershootInterpolator()).start();
            }
            return false; // Let click listener still fire!
        });
    }

    /**
     * Gentle breathing pulse for the streak flame badge.
     */
    public static ObjectAnimator startGentlePulse(View view) {
        PropertyValuesHolder sx = PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.09f);
        PropertyValuesHolder sy = PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.09f);
        ObjectAnimator anim = ObjectAnimator.ofPropertyValuesHolder(view, sx, sy);
        anim.setDuration(1100);
        anim.setRepeatMode(ObjectAnimator.REVERSE);
        anim.setRepeatCount(ObjectAnimator.INFINITE);
        anim.start();
        return anim;
    }

    /**
     * Pop celebration bounce (e.g., when streak increases or quiz answer is right).
     */
    public static void popCelebrate(View view) {
        view.animate()
                .scaleX(1.22f)
                .scaleY(1.22f)
                .setDuration(160)
                .withEndAction(() -> view.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(220)
                        .setInterpolator(new OvershootInterpolator())
                        .start())
                .start();
    }

    public static void shakeWrong(Context context, View view) {
        view.startAnimation(AnimationUtils.loadAnimation(context, R.anim.shake_wrong));
    }

    /**
     * Smooth 3D card flip between front and back views on the Review screen.
     */
    public static void flipCard(View front, View back, boolean showBack) {
        View hiding = showBack ? front : back;
        View showing = showBack ? back : front;

        float scale = hiding.getContext().getResources().getDisplayMetrics().density;
        hiding.setCameraDistance(8000 * scale);
        showing.setCameraDistance(8000 * scale);

        hiding.animate()
                .rotationY(90f)
                .setDuration(150)
                .setListener(new AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(Animator animation) {
                        hiding.setVisibility(View.GONE);
                        hiding.setRotationY(0f);
                        showing.setRotationY(-90f);
                        showing.setVisibility(View.VISIBLE);
                        showing.animate()
                                .rotationY(0f)
                                .setDuration(180)
                                .setListener(null)
                                .start();
                    }
                })
                .start();
    }

    /**
     * Highlights the first matching tag inside a fact's body with bold + pastel highlight!
     */
    public static CharSequence highlightKeyTerm(String body, List<String> tags, int highlightColor) {
        if (body == null) return "";
        SpannableString spannable = new SpannableString(body);
        if (tags == null || tags.isEmpty()) return spannable;

        String lowerBody = body.toLowerCase();
        for (String tag : tags) {
            if (tag == null || tag.trim().isEmpty()) continue;
            int idx = lowerBody.indexOf(tag.toLowerCase());
            if (idx >= 0) {
                int end = idx + tag.length();
                spannable.setSpan(new StyleSpan(Typeface.BOLD), idx, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                spannable.setSpan(new BackgroundColorSpan(highlightColor), idx, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                break; // Highlight one key term cleanly so the card stays uncluttered
            }
        }
        return spannable;
    }
}