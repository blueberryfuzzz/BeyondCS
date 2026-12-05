package com.beyond.cs.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.Exclude;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Firestore document: inbox/{sha1OfUrl}
 * Holds raw article metadata plus optional AI-generated Draft & DraftQuiz.
 */
public class InboxItem {
    public static final String STATUS_PENDING = "pending";
    public static final String STATUS_APPROVED = "approved";
    public static final String STATUS_SKIPPED = "skipped";

    private String id;
    private String title;
    private String summary;
    private String sourceName;
    private String sourceUrl;
    private String sourceTopic;
    private Timestamp fetchedAt;
    private String status = STATUS_PENDING;
    private boolean requestedDraft = false;
    private Draft draft;

    public InboxItem() {}

    @Exclude
    public String getId() { return id; }
    @Exclude
    public void setId(String id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }

    public String getSourceName() { return sourceName; }
    public void setSourceName(String sourceName) { this.sourceName = sourceName; }

    public String getSourceUrl() { return sourceUrl; }
    public void setSourceUrl(String sourceUrl) { this.sourceUrl = sourceUrl; }

    public String getSourceTopic() { return sourceTopic; }
    public void setSourceTopic(String sourceTopic) { this.sourceTopic = sourceTopic; }

    public Timestamp getFetchedAt() { return fetchedAt; }
    public void setFetchedAt(Timestamp fetchedAt) { this.fetchedAt = fetchedAt; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public boolean isRequestedDraft() { return requestedDraft; }
    public void setRequestedDraft(boolean requestedDraft) { this.requestedDraft = requestedDraft; }

    public Draft getDraft() { return draft; }
    public void setDraft(Draft draft) { this.draft = draft; }

    public boolean needsReview() {
        return draft == null || "low".equalsIgnoreCase(draft.getAiConfidence());
    }

    public static class Draft implements Serializable {
        private String title;
        private String body;
        private String topic;
        private String suggestedNewTopic;
        private int difficulty = 1;
        private String emoji = "💡";
        private int readMinutes = 1;
        private String aiConfidence = "medium";
        private DraftQuiz quiz;

        public Draft() {}

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }

        public String getBody() { return body; }
        public void setBody(String body) { this.body = body; }

        public String getTopic() { return topic; }
        public void setTopic(String topic) { this.topic = topic; }

        public String getSuggestedNewTopic() { return suggestedNewTopic; }
        public void setSuggestedNewTopic(String suggestedNewTopic) { this.suggestedNewTopic = suggestedNewTopic; }

        public int getDifficulty() { return difficulty; }
        public void setDifficulty(int difficulty) { this.difficulty = difficulty; }

        public String getEmoji() { return emoji; }
        public void setEmoji(String emoji) { this.emoji = emoji; }

        public int getReadMinutes() { return readMinutes; }
        public void setReadMinutes(int readMinutes) { this.readMinutes = readMinutes; }

        public String getAiConfidence() { return aiConfidence; }
        public void setAiConfidence(String aiConfidence) { this.aiConfidence = aiConfidence; }

        public DraftQuiz getQuiz() { return quiz; }
        public void setQuiz(DraftQuiz quiz) { this.quiz = quiz; }
    }

    public static class DraftQuiz implements Serializable {
        private String question;
        private List<String> options = new ArrayList<>();
        private int correctIndex;
        private String explanation;

        public DraftQuiz() {}

        public String getQuestion() { return question; }
        public void setQuestion(String question) { this.question = question; }

        public List<String> getOptions() { return options; }
        public void setOptions(List<String> options) {
            this.options = options != null ? options : new ArrayList<>();
        }

        public int getCorrectIndex() { return correctIndex; }
        public void setCorrectIndex(int correctIndex) { this.correctIndex = correctIndex; }

        public String getExplanation() { return explanation; }
        public void setExplanation(String explanation) { this.explanation = explanation; }
    }
}