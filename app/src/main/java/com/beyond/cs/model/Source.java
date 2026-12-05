package com.beyond.cs.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.Exclude;

/**
 * Firestore document: sources/{sourceId}
 */
public class Source {
    private String id;
    private String name;
    private String feedUrl;
    private String topic;
    private boolean enabled = true;
    private Timestamp lastFetchedAt;
    private String lastError;

    public Source() {}

    public Source(String name, String feedUrl, String topic, boolean enabled) {
        this.name = name;
        this.feedUrl = feedUrl;
        this.topic = topic;
        this.enabled = enabled;
    }

    @Exclude
    public String getId() { return id; }
    @Exclude
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getFeedUrl() { return feedUrl; }
    public void setFeedUrl(String feedUrl) { this.feedUrl = feedUrl; }

    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public Timestamp getLastFetchedAt() { return lastFetchedAt; }
    public void setLastFetchedAt(Timestamp lastFetchedAt) { this.lastFetchedAt = lastFetchedAt; }

    public String getLastError() { return lastError; }
    public void setLastError(String lastError) { this.lastError = lastError; }
}
