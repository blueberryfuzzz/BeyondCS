package com.beyond.cs.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.Exclude;

/**
 * Firestore document: users/{uid}/savedLinks/{linkId}
 */
public class SavedLink {
    private String id;
    private String url;
    private String title;
    private String note;
    private Timestamp savedAt;

    public SavedLink() {}

    public SavedLink(String url, String title, String note, Timestamp savedAt) {
        this.url = url;
        this.title = title;
        this.note = note;
        this.savedAt = savedAt;
    }

    @Exclude
    public String getId() { return id; }
    @Exclude
    public void setId(String id) { this.id = id; }

    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }

    public Timestamp getSavedAt() { return savedAt; }
    public void setSavedAt(Timestamp savedAt) { this.savedAt = savedAt; }
}