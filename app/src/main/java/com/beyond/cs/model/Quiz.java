package com.beyond.cs.model;

import com.google.firebase.firestore.Exclude;

import java.util.ArrayList;
import java.util.List;

/**
 * Firestore document: quizzes/{quizId}
 */
public class Quiz {
    private String id;
    private String factId;
    private String question;
    private List<String> options = new ArrayList<>();
    private int correctIndex;
    private String explanation;

    public Quiz() {
        // Required empty constructor for Firestore
    }

    public Quiz(String id, String factId, String question, List<String> options,
                int correctIndex, String explanation) {
        this.id = id;
        this.factId = factId;
        this.question = question;
        this.options = options != null ? options : new ArrayList<>();
        this.correctIndex = correctIndex;
        this.explanation = explanation;
    }

    @Exclude
    public String getId() { return id; }
    @Exclude
    public void setId(String id) { this.id = id; }

    public String getFactId() { return factId; }
    public void setFactId(String factId) { this.factId = factId; }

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