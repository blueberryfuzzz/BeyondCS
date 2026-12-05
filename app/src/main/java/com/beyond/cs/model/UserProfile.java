package com.beyond.cs.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.Exclude;

import java.util.ArrayList;
import java.util.List;

/**
 * Firestore document: users/{uid}
 */
public class UserProfile {
    private String uid;
    private String displayName;
    private String email;
    private List<String> interests = new ArrayList<>();
    private int streak;
    private String lastReadDate; // Format: yyyy-MM-dd
    private Timestamp createdAt;

    public UserProfile() {}

    @Exclude
    public String getUid() { return uid; }
    @Exclude
    public void setUid(String uid) { this.uid = uid; }

    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public List<String> getInterests() { return interests; }
    public void setInterests(List<String> interests) {
        this.interests = interests != null ? interests : new ArrayList<>();
    }

    public int getStreak() { return streak; }
    public void setStreak(int streak) { this.streak = streak; }

    public String getLastReadDate() { return lastReadDate; }
    public void setLastReadDate(String lastReadDate) { this.lastReadDate = lastReadDate; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }
}