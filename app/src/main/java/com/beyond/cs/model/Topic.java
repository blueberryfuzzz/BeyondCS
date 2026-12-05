package com.beyond.cs.model;

import androidx.annotation.NonNull;

import com.google.firebase.firestore.Exclude;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Firestore document: topics/{topicId}
 * Dynamic topic configuration with built-in fallback defaults.
 */
public class Topic {

    public static final String ALL = "all";
    public static final String PROGRAMMING = "programming";
    public static final String CYBERSECURITY = "cybersecurity";
    public static final String AI_ML = "ai_ml";
    public static final String DATABASES_CLOUD = "databases_cloud";

    private String id;
    private String name;
    private String emoji = "💡";
    private String colorHex = "#6C5CE7";
    private int order = 1;
    private boolean enabled = true;

    public Topic() {}

    public Topic(String id, String name, String emoji, String colorHex, int order, boolean enabled) {
        this.id = id;
        this.name = name;
        this.emoji = emoji;
        this.colorHex = colorHex;
        this.order = order;
        this.enabled = enabled;
    }

    @Exclude
    public String getId() { return id; }
    @Exclude
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmoji() { return emoji; }
    public void setEmoji(String emoji) { this.emoji = emoji; }

    public String getColorHex() { return colorHex; }
    public void setColorHex(String colorHex) { this.colorHex = colorHex; }

    public int getOrder() { return order; }
    public void setOrder(int order) { this.order = order; }

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    @NonNull
    public static List<Topic> defaultTopics() {
        return new ArrayList<>(Arrays.asList(
                new Topic(PROGRAMMING, "Programming", "⚡", "#6C5CE7", 1, true),
                new Topic(CYBERSECURITY, "Cyber & Nets", "🔐", "#1F9D70", 2, true),
                new Topic(AI_ML, "AI & ML", "✨", "#DF6338", 3, true),
                new Topic(DATABASES_CLOUD, "DB & Cloud", "☁️", "#2B7FD9", 4, true)
        ));
    }
}