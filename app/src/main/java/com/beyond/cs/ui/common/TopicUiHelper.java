package com.beyond.cs.ui.common;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;

import com.beyond.cs.R;
import com.beyond.cs.model.Topic;

import java.util.ArrayList;
import java.util.List;

/**
 * Dynamic topic palette helper.
 * Reads from the cached topics/ list and converts any colorHex into soft pastel card & chip tints.
 * Unknown topics fall back gracefully to a neutral pastel.
 */
public final class TopicUiHelper {

    private static List<Topic> cachedTopics = new ArrayList<>();

    private TopicUiHelper() {}

    public static void setCachedTopics(@Nullable List<Topic> topics) {
        if (topics != null && !topics.isEmpty()) {
            cachedTopics = new ArrayList<>(topics);
        } else if (cachedTopics.isEmpty()) {
            cachedTopics = Topic.defaultTopics();
        }
    }

    @NonNull
    public static List<Topic> getCachedTopics() {
        if (cachedTopics.isEmpty()) {
            cachedTopics = Topic.defaultTopics();
        }
        return cachedTopics;
    }

    @Nullable
    public static Topic findTopic(@Nullable String keyOrName) {
        if (keyOrName == null) return null;
        String needle = keyOrName.trim().toLowerCase();
        for (Topic t : getCachedTopics()) {
            if ((t.getId() != null && t.getId().equalsIgnoreCase(needle))
                    || (t.getName() != null && t.getName().equalsIgnoreCase(needle))) {
                return t;
            }
        }
        return null;
    }

    /**
     * Turns a hex accent color into a soft pastel card background (light or dark mode).
     */
    @ColorInt
    public static int pastelCardFromHex(Context context, @Nullable String colorHex) {
        int base = parseHexOrNeutral(context, colorHex);
        boolean dark = isDarkMode(context);
        int surface = ContextCompat.getColor(context, R.color.bg_surface);
        return ColorUtils.blendARGB(surface, base, dark ? 0.18f : 0.12f);
    }

    /**
     * Turns a hex accent color into a slightly richer pastel chip background.
     */
    @ColorInt
    public static int pastelChipFromHex(Context context, @Nullable String colorHex) {
        int base = parseHexOrNeutral(context, colorHex);
        boolean dark = isDarkMode(context);
        int surface = ContextCompat.getColor(context, R.color.bg_surface);
        return ColorUtils.blendARGB(surface, base, dark ? 0.30f : 0.22f);
    }

    @ColorInt
    public static int getCardColor(Context context, @Nullable String topicKey) {
        Topic t = findTopic(topicKey);
        if (t != null && t.getColorHex() != null) {
            return pastelCardFromHex(context, t.getColorHex());
        }
        return ContextCompat.getColor(context, R.color.topic_neutral_card);
    }

    @ColorInt
    public static int getChipColor(Context context, @Nullable String topicKey) {
        Topic t = findTopic(topicKey);
        if (t != null && t.getColorHex() != null) {
            return pastelChipFromHex(context, t.getColorHex());
        }
        return ContextCompat.getColor(context, R.color.topic_neutral_chip);
    }

    @ColorInt
    public static int getTintColor(Context context, @Nullable String topicKey) {
        Topic t = findTopic(topicKey);
        if (t != null && t.getColorHex() != null) {
            int parsed = parseHexOrNeutral(context, t.getColorHex());
            if (isDarkMode(context)) {
                return ColorUtils.blendARGB(parsed, Color.WHITE, 0.35f);
            }
            return parsed;
        }
        return ContextCompat.getColor(context, R.color.topic_neutral_tint);
    }

    @NonNull
    public static String getLabel(Context context, @Nullable String topicKey) {
        if (Topic.ALL.equalsIgnoreCase(topicKey)) {
            return context.getString(R.string.topic_all);
        }
        Topic t = findTopic(topicKey);
        if (t != null && t.getName() != null) {
            return (t.getEmoji() != null ? t.getEmoji() + " " : "") + t.getName();
        }
        return topicKey != null && !topicKey.isEmpty() ? topicKey : "General";
    }

    private static int parseHexOrNeutral(Context context, @Nullable String hex) {
        try {
            if (hex != null && !hex.trim().isEmpty()) {
                return Color.parseColor(hex.trim());
            }
        } catch (IllegalArgumentException ignored) {}
        return ContextCompat.getColor(context, R.color.topic_neutral_tint);
    }

    private static boolean isDarkMode(Context context) {
        int mode = context.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return mode == Configuration.UI_MODE_NIGHT_YES;
    }
}