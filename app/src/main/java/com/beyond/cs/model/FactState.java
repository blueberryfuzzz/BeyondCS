package com.beyond.cs.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.Exclude;

/**
 * Firestore document: users/{uid}/factStates/{factId}
 * Tracks whether the user read, snoozed, or hid a fact.
 */
public class FactState {
    public static final String STATUS_READ = "read";
    public static final String STATUS_SNOOZED = "snoozed";
    public static final String STATUS_HIDDEN = "hidden";

    private String factId;
    private String status;
    private Timestamp snoozeUntil;
    private Timestamp readAt;
    private Timestamp nextReviewAt;
    private int reviewCount;

    public FactState() {
        // Required empty constructor for Firestore
    }

    @Exclude
    public String getFactId() { return factId; }
    @Exclude
    public void setFactId(String factId) { this.factId = factId; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Timestamp getSnoozeUntil() { return snoozeUntil; }
    public void setSnoozeUntil(Timestamp snoozeUntil) { this.snoozeUntil = snoozeUntil; }

    public Timestamp getReadAt() { return readAt; }
    public void setReadAt(Timestamp readAt) { this.readAt = readAt; }

    public Timestamp getNextReviewAt() { return nextReviewAt; }
    public void setNextReviewAt(Timestamp nextReviewAt) { this.nextReviewAt = nextReviewAt; }

    public int getReviewCount() { return reviewCount; }
    public void setReviewCount(int reviewCount) { this.reviewCount = reviewCount; }
}