package com.beyond.cs.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.Exclude;

import java.util.ArrayList;
import java.util.List;

/**
 * Firestore document: facts/{factId}
 * Includes status ("published"|"unpublished"), origin ("seed"|"manual"|"auto"), publishedAt.
 */
public class Fact {
    public static final String STATUS_PUBLISHED = "published";
    public static final String STATUS_UNPUBLISHED = "unpublished";

    public static final String ORIGIN_SEED = "seed";
    public static final String ORIGIN_MANUAL = "manual";
    public static final String ORIGIN_AUTO = "auto";

    private String id;
    private String title;
    private String body;
    private String topic;
    private List<String> tags = new ArrayList<>();
    private int difficulty = 1;
    private int readMinutes = 1;
    private String emoji = "💡";
    private String sourceName;
    private String sourceUrl;
    private String status = STATUS_PUBLISHED;
    private String origin = ORIGIN_SEED;
    private Timestamp publishedAt;
    private Timestamp createdAt;

    public Fact() {}

    public Fact(String id, String title, String body, String topic, List<String> tags,
                int difficulty, int readMinutes, String emoji, String sourceName,
                String sourceUrl, Timestamp createdAt) {
        this.id = id;
        this.title = title;
        this.body = body;
        this.topic = topic;
        this.tags = tags != null ? tags : new ArrayList<>();
        this.difficulty = difficulty;
        this.readMinutes = readMinutes;
        this.emoji = emoji;
        this.sourceName = sourceName;
        this.sourceUrl = sourceUrl;
        this.status = STATUS_PUBLISHED;
        this.origin = ORIGIN_SEED;
        this.publishedAt = createdAt;
        this.createdAt = createdAt;
    }

    @Exclude
    public String getId() { return id; }
    @Exclude
    public void setId(String id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; }

    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }

    public List<String> getTags() { return tags; }
    public void setTags(List<String> tags) { this.tags = tags != null ? tags : new ArrayList<>(); }

    public int getDifficulty() { return difficulty; }
    public void setDifficulty(int difficulty) { this.difficulty = difficulty; }

    public int getReadMinutes() { return readMinutes; }
    public void setReadMinutes(int readMinutes) { this.readMinutes = readMinutes; }

    public String getEmoji() { return emoji; }
    public void setEmoji(String emoji) { this.emoji = emoji; }

    public String getSourceName() { return sourceName; }
    public void setSourceName(String sourceName) { this.sourceName = sourceName; }

    public String getSourceUrl() { return sourceUrl; }
    public void setSourceUrl(String sourceUrl) { this.sourceUrl = sourceUrl; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getOrigin() { return origin; }
    public void setOrigin(String origin) { this.origin = origin; }

    public Timestamp getPublishedAt() { return publishedAt; }
    public void setPublishedAt(Timestamp publishedAt) { this.publishedAt = publishedAt; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }
}