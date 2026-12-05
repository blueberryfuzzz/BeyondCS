package com.beyond.cs.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.beyond.cs.model.Fact;
import com.beyond.cs.model.FactState;
import com.beyond.cs.model.Quiz;
import com.beyond.cs.model.QuizResult;
import com.beyond.cs.model.SavedLink;
import com.beyond.cs.model.Topic;
import com.beyond.cs.model.UserProfile;
import com.beyond.cs.ui.common.TopicUiHelper;
import com.google.firebase.Timestamp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.WriteBatch;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * Central repository for Firebase Auth & user-facing Cloud Firestore queries.
 */
public class FirestoreRepository {

    public interface DataCallback<T> {
        void onSuccess(T data);
        void onError(String message);
    }

    public interface VoidCallback {
        void onSuccess();
        void onError(String message);
    }

    public static class FeedLoadResult {
        public final UserProfile profile;
        public final List<Fact> facts;
        public FeedLoadResult(UserProfile profile, List<Fact> facts) {
            this.profile = profile;
            this.facts = facts;
        }
    }

    public static class ReviewItem {
        public final Fact fact;
        public final FactState state;
        public ReviewItem(Fact fact, FactState state) {
            this.fact = fact;
            this.state = state;
        }
    }

    public static class ReadUpdateResult {
        public final int newStreak;
        public final boolean streakIncreased;
        public ReadUpdateResult(int newStreak, boolean streakIncreased) {
            this.newStreak = newStreak;
            this.streakIncreased = streakIncreased;
        }
    }

    public static class ProfileStats {
        public final UserProfile profile;
        public final int factsReadCount;
        public final int quizCorrectCount;
        public final int quizTotalCount;
        public ProfileStats(UserProfile profile, int factsReadCount, int quizCorrectCount, int quizTotalCount) {
            this.profile = profile;
            this.factsReadCount = factsReadCount;
            this.quizCorrectCount = quizCorrectCount;
            this.quizTotalCount = quizTotalCount;
        }
    }

    // In-memory session caches
    private static Boolean cachedIsAdmin = null;
    private static String cachedAdminUid = null;
    private static List<Topic> cachedEnabledTopics = null;

    private final FirebaseAuth auth;
    private final FirebaseFirestore db;

    public FirestoreRepository() {
        this.auth = FirebaseAuth.getInstance();
        this.db = FirebaseFirestore.getInstance();
    }

    @Nullable
    public FirebaseUser getCurrentUser() {
        return auth.getCurrentUser();
    }

    @Nullable
    public String getCurrentUid() {
        FirebaseUser user = auth.getCurrentUser();
        return user != null ? user.getUid() : null;
    }

    public static void invalidateTopicCache() {
        cachedEnabledTopics = null;
    }

    // ---------------- ADMIN CHECK ----------------

    public void checkIsAdmin(DataCallback<Boolean> callback) {
        String uid = getCurrentUid();
        if (uid == null) {
            callback.onSuccess(false);
            return;
        }
        if (cachedIsAdmin != null && uid.equals(cachedAdminUid)) {
            callback.onSuccess(cachedIsAdmin);
            return;
        }
        db.collection("admins").document(uid).get()
                .addOnSuccessListener(doc -> {
                    boolean admin = doc.exists();
                    cachedIsAdmin = admin;
                    cachedAdminUid = uid;
                    callback.onSuccess(admin);
                })
                .addOnFailureListener(e -> {
                    // Fail closed if denied or offline
                    callback.onSuccess(false);
                });
    }

    // ---------------- DYNAMIC TOPICS ----------------

    public void loadEnabledTopics(boolean forceRefresh, DataCallback<List<Topic>> callback) {
        if (!forceRefresh && cachedEnabledTopics != null && !cachedEnabledTopics.isEmpty()) {
            TopicUiHelper.setCachedTopics(cachedEnabledTopics);
            callback.onSuccess(cachedEnabledTopics);
            return;
        }
        db.collection("topics")
                .whereEqualTo("enabled", true)
                .orderBy("order", Query.Direction.ASCENDING)
                .get()
                .addOnSuccessListener(snap -> {
                    List<Topic> list = new ArrayList<>();
                    for (DocumentSnapshot doc : snap.getDocuments()) {
                        Topic t = doc.toObject(Topic.class);
                        if (t != null) {
                            t.setId(doc.getId());
                            list.add(t);
                        }
                    }
                    if (list.isEmpty()) {
                        list = Topic.defaultTopics();
                    }
                    cachedEnabledTopics = list;
                    TopicUiHelper.setCachedTopics(list);
                    callback.onSuccess(list);
                })
                .addOnFailureListener(e -> {
                    List<Topic> fallback = Topic.defaultTopics();
                    cachedEnabledTopics = fallback;
                    TopicUiHelper.setCachedTopics(fallback);
                    callback.onSuccess(fallback);
                });
    }

    // ---------------- AUTH ----------------

    public void signIn(String email, String password, DataCallback<FirebaseUser> callback) {
        auth.signInWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> {
                    cachedIsAdmin = null;
                    cachedAdminUid = null;
                    callback.onSuccess(result.getUser());
                })
                .addOnFailureListener(e -> callback.onError(safeError(e)));
    }

    public void signUp(String displayName, String email, String password,
                       List<String> interests, DataCallback<FirebaseUser> callback) {
        auth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener(result -> {
                    FirebaseUser user = result.getUser();
                    if (user == null) {
                        callback.onError("User creation returned null.");
                        return;
                    }
                    UserProfile profile = new UserProfile();
                    profile.setDisplayName(displayName);
                    profile.setEmail(email);
                    profile.setInterests(interests != null ? interests : new ArrayList<>());
                    profile.setStreak(0);
                    profile.setLastReadDate("");
                    profile.setCreatedAt(Timestamp.now());

                    db.collection("users").document(user.getUid())
                            .set(profile)
                            .addOnSuccessListener(unused -> callback.onSuccess(user))
                            .addOnFailureListener(e -> callback.onError(safeError(e)));
                })
                .addOnFailureListener(e -> callback.onError(safeError(e)));
    }

    public void signOut() {
        cachedIsAdmin = null;
        cachedAdminUid = null;
        auth.signOut();
    }

    // ---------------- USER PROFILE ----------------

    public void getUserProfile(DataCallback<UserProfile> callback) {
        String uid = getCurrentUid();
        if (uid == null) {
            callback.onError("Not signed in.");
            return;
        }
        db.collection("users").document(uid).get()
                .addOnSuccessListener(doc -> {
                    UserProfile profile = doc.toObject(UserProfile.class);
                    if (profile == null) {
                        profile = new UserProfile();
                        FirebaseUser u = getCurrentUser();
                        profile.setEmail(u != null ? u.getEmail() : "");
                        profile.setDisplayName("Explorer");
                    }
                    profile.setUid(uid);
                    callback.onSuccess(profile);
                })
                .addOnFailureListener(e -> callback.onError(safeError(e)));
    }

    public void updateInterests(List<String> interests, VoidCallback callback) {
        String uid = getCurrentUid();
        if (uid == null) {
            callback.onError("Not signed in.");
            return;
        }
        db.collection("users").document(uid)
                .update("interests", interests)
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onError(safeError(e)));
    }

    // ---------------- FEED (Only published facts!) ----------------

    public void loadFeed(DataCallback<FeedLoadResult> callback) {
        String uid = getCurrentUid();
        if (uid == null) {
            callback.onError("Not signed in.");
            return;
        }

        // Ensure dynamic topic cache is warm first
        loadEnabledTopics(false, new DataCallback<List<Topic>>() {
            @Override
            public void onSuccess(List<Topic> topics) {
                fetchPublishedFeed(uid, callback);
            }

            @Override
            public void onError(String message) {
                fetchPublishedFeed(uid, callback);
            }
        });
    }

    private void fetchPublishedFeed(String uid, DataCallback<FeedLoadResult> callback) {
        getUserProfile(new DataCallback<UserProfile>() {
            @Override
            public void onSuccess(UserProfile profile) {
                // Requires composite index: facts (status ASC, createdAt DESC)
                db.collection("facts")
                        .whereEqualTo("status", Fact.STATUS_PUBLISHED)
                        .orderBy("createdAt", Query.Direction.DESCENDING)
                        .get()
                        .addOnSuccessListener(factSnap -> {
                            List<Fact> allFacts = new ArrayList<>();
                            for (DocumentSnapshot doc : factSnap.getDocuments()) {
                                Fact fact = doc.toObject(Fact.class);
                                if (fact != null) {
                                    fact.setId(doc.getId());
                                    allFacts.add(fact);
                                }
                            }

                            db.collection("users").document(uid)
                                    .collection("factStates")
                                    .get()
                                    .addOnSuccessListener(stateSnap -> {
                                        Map<String, FactState> stateMap = new HashMap<>();
                                        for (DocumentSnapshot doc : stateSnap.getDocuments()) {
                                            FactState st = doc.toObject(FactState.class);
                                            if (st != null) {
                                                st.setFactId(doc.getId());
                                                stateMap.put(doc.getId(), st);
                                            }
                                        }

                                        long nowMs = System.currentTimeMillis();
                                        Set<String> interests = new HashSet<>(profile.getInterests());
                                        List<Fact> preferred = new ArrayList<>();
                                        List<Fact> others = new ArrayList<>();

                                        for (Fact fact : allFacts) {
                                            FactState st = stateMap.get(fact.getId());
                                            if (shouldHideFromFeed(st, nowMs)) continue;
                                            if (interests.contains(fact.getTopic())) {
                                                preferred.add(fact);
                                            } else {
                                                others.add(fact);
                                            }
                                        }

                                        List<Fact> merged = new ArrayList<>(preferred.size() + others.size());
                                        merged.addAll(preferred);
                                        merged.addAll(others);
                                        callback.onSuccess(new FeedLoadResult(profile, merged));
                                    })
                                    .addOnFailureListener(e -> callback.onError(safeError(e)));
                        })
                        .addOnFailureListener(e -> callback.onError(safeError(e)));
            }

            @Override
            public void onError(String message) {
                callback.onError(message);
            }
        });
    }

    private boolean shouldHideFromFeed(@Nullable FactState st, long nowMs) {
        if (st == null || st.getStatus() == null) return false;
        if (FactState.STATUS_READ.equals(st.getStatus())) return true;
        if (FactState.STATUS_HIDDEN.equals(st.getStatus())) return true;
        if (FactState.STATUS_SNOOZED.equals(st.getStatus())) {
            return st.getSnoozeUntil() != null && st.getSnoozeUntil().toDate().getTime() > nowMs;
        }
        return false;
    }

    // ---------------- FACT ACTIONS ----------------

    public void markFactRead(String factId, @Nullable UserProfile currentProfile,
                             DataCallback<ReadUpdateResult> callback) {
        String uid = getCurrentUid();
        if (uid == null) {
            callback.onError("Not signed in.");
            return;
        }

        Date now = new Date();
        Date reviewDate = new Date(now.getTime() + TimeUnit.DAYS.toMillis(3));

        FactState state = new FactState();
        state.setStatus(FactState.STATUS_READ);
        state.setReadAt(new Timestamp(now));
        state.setNextReviewAt(new Timestamp(reviewDate));
        state.setReviewCount(1);

        db.collection("users").document(uid)
                .collection("factStates").document(factId)
                .set(state)
                .addOnSuccessListener(unused -> updateStreakOnRead(uid, currentProfile, callback))
                .addOnFailureListener(e -> callback.onError(safeError(e)));
    }

    private void updateStreakOnRead(String uid, @Nullable UserProfile cachedProfile,
                                    DataCallback<ReadUpdateResult> callback) {
        if (cachedProfile == null) {
            getUserProfile(new DataCallback<UserProfile>() {
                @Override public void onSuccess(UserProfile profile) {
                    applyStreakTransaction(uid, profile, callback);
                }
                @Override public void onError(String message) { callback.onError(message); }
            });
        } else {
            applyStreakTransaction(uid, cachedProfile, callback);
        }
    }

    private void applyStreakTransaction(String uid, UserProfile profile,
                                        DataCallback<ReadUpdateResult> callback) {
        String today = formatDate(new Date());
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_YEAR, -1);
        String yesterday = formatDate(cal.getTime());

        String lastRead = profile.getLastReadDate();
        int currentStreak = profile.getStreak();

        if (today.equals(lastRead)) {
            callback.onSuccess(new ReadUpdateResult(Math.max(currentStreak, 1), false));
            return;
        }

        int newStreak = yesterday.equals(lastRead) ? (currentStreak + 1) : 1;
        Map<String, Object> updates = new HashMap<>();
        updates.put("streak", newStreak);
        updates.put("lastReadDate", today);

        db.collection("users").document(uid)
                .update(updates)
                .addOnSuccessListener(unused -> {
                    profile.setStreak(newStreak);
                    profile.setLastReadDate(today);
                    callback.onSuccess(new ReadUpdateResult(newStreak, true));
                })
                .addOnFailureListener(e -> callback.onError(safeError(e)));
    }

    public void snoozeFact(String factId, VoidCallback callback) {
        String uid = getCurrentUid();
        if (uid == null) { callback.onError("Not signed in."); return; }
        Date tomorrow = new Date(System.currentTimeMillis() + TimeUnit.DAYS.toMillis(1));
        FactState state = new FactState();
        state.setStatus(FactState.STATUS_SNOOZED);
        state.setSnoozeUntil(new Timestamp(tomorrow));

        db.collection("users").document(uid)
                .collection("factStates").document(factId)
                .set(state)
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onError(safeError(e)));
    }

    public void hideFact(String factId, VoidCallback callback) {
        String uid = getCurrentUid();
        if (uid == null) { callback.onError("Not signed in."); return; }
        FactState state = new FactState();
        state.setStatus(FactState.STATUS_HIDDEN);

        db.collection("users").document(uid)
                .collection("factStates").document(factId)
                .set(state)
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onError(safeError(e)));
    }

    // ---------------- QUIZZES (Only for published facts) ----------------

    public void getQuizForFact(String factId, DataCallback<Quiz> callback) {
        db.collection("facts").document(factId).get()
                .addOnSuccessListener(factDoc -> {
                    if (!factDoc.exists() || !Fact.STATUS_PUBLISHED.equals(factDoc.getString("status"))) {
                        callback.onSuccess(null);
                        return;
                    }
                    db.collection("quizzes")
                            .whereEqualTo("factId", factId)
                            .limit(1)
                            .get()
                            .addOnSuccessListener(snap -> {
                                if (snap.isEmpty()) {
                                    callback.onSuccess(null);
                                    return;
                                }
                                DocumentSnapshot doc = snap.getDocuments().get(0);
                                Quiz quiz = doc.toObject(Quiz.class);
                                if (quiz != null) quiz.setId(doc.getId());
                                callback.onSuccess(quiz);
                            })
                            .addOnFailureListener(e -> callback.onError(safeError(e)));
                })
                .addOnFailureListener(e -> callback.onError(safeError(e)));
    }

    public void saveQuizResult(String quizId, boolean correct, VoidCallback callback) {
        String uid = getCurrentUid();
        if (uid == null) { callback.onError("Not signed in."); return; }
        QuizResult result = new QuizResult();
        result.setQuizId(quizId);
        result.setCorrect(correct);
        result.setAnsweredAt(Timestamp.now());

        db.collection("users").document(uid)
                .collection("quizResults")
                .add(result)
                .addOnSuccessListener(ref -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onError(safeError(e)));
    }

    // ---------------- LOOK-BACKS (Only published facts) ----------------

    public void loadDueReviews(DataCallback<List<ReviewItem>> callback) {
        String uid = getCurrentUid();
        if (uid == null) { callback.onError("Not signed in."); return; }
        long nowMs = System.currentTimeMillis();

        db.collection("users").document(uid)
                .collection("factStates")
                .whereEqualTo("status", FactState.STATUS_READ)
                .get()
                .addOnSuccessListener(stateSnap -> {
                    Map<String, FactState> dueStates = new HashMap<>();
                    for (DocumentSnapshot doc : stateSnap.getDocuments()) {
                        FactState st = doc.toObject(FactState.class);
                        if (st != null && st.getNextReviewAt() != null
                                && st.getNextReviewAt().toDate().getTime() <= nowMs) {
                            st.setFactId(doc.getId());
                            dueStates.put(doc.getId(), st);
                        }
                    }
                    if (dueStates.isEmpty()) {
                        callback.onSuccess(Collections.emptyList());
                        return;
                    }
                    db.collection("facts")
                            .whereEqualTo("status", Fact.STATUS_PUBLISHED)
                            .get()
                            .addOnSuccessListener(factSnap -> {
                                List<ReviewItem> items = new ArrayList<>();
                                for (DocumentSnapshot doc : factSnap.getDocuments()) {
                                    FactState st = dueStates.get(doc.getId());
                                    if (st != null) {
                                        Fact fact = doc.toObject(Fact.class);
                                        if (fact != null) {
                                            fact.setId(doc.getId());
                                            items.add(new ReviewItem(fact, st));
                                        }
                                    }
                                }
                                callback.onSuccess(items);
                            })
                            .addOnFailureListener(e -> callback.onError(safeError(e)));
                })
                .addOnFailureListener(e -> callback.onError(safeError(e)));
    }

    public void markReviewRemembered(FactState state, DataCallback<Integer> nextDaysCallback) {
        String uid = getCurrentUid();
        if (uid == null) { nextDaysCallback.onError("Not signed in."); return; }
        int newCount = state.getReviewCount() + 1;
        long days = (long) Math.min(Math.pow(2, newCount), 365);
        Date nextDate = new Date(System.currentTimeMillis() + TimeUnit.DAYS.toMillis(days));

        Map<String, Object> updates = new HashMap<>();
        updates.put("reviewCount", newCount);
        updates.put("nextReviewAt", new Timestamp(nextDate));

        db.collection("users").document(uid)
                .collection("factStates").document(state.getFactId())
                .update(updates)
                .addOnSuccessListener(unused -> nextDaysCallback.onSuccess((int) days))
                .addOnFailureListener(e -> nextDaysCallback.onError(safeError(e)));
    }

    public void markReviewForgot(FactState state, VoidCallback callback) {
        String uid = getCurrentUid();
        if (uid == null) { callback.onError("Not signed in."); return; }
        Date tomorrow = new Date(System.currentTimeMillis() + TimeUnit.DAYS.toMillis(1));
        Map<String, Object> updates = new HashMap<>();
        updates.put("reviewCount", 1);
        updates.put("nextReviewAt", new Timestamp(tomorrow));

        db.collection("users").document(uid)
                .collection("factStates").document(state.getFactId())
                .update(updates)
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onError(safeError(e)));
    }

    // ---------------- SAVED LINKS ----------------

    public void loadSavedLinks(DataCallback<List<SavedLink>> callback) {
        String uid = getCurrentUid();
        if (uid == null) { callback.onError("Not signed in."); return; }
        db.collection("users").document(uid)
                .collection("savedLinks")
                .orderBy("savedAt", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(snap -> {
                    List<SavedLink> list = new ArrayList<>();
                    for (DocumentSnapshot doc : snap.getDocuments()) {
                        SavedLink link = doc.toObject(SavedLink.class);
                        if (link != null) {
                            link.setId(doc.getId());
                            list.add(link);
                        }
                    }
                    callback.onSuccess(list);
                })
                .addOnFailureListener(e -> callback.onError(safeError(e)));
    }

    public void addSavedLink(String url, String title, String note, VoidCallback callback) {
        String uid = getCurrentUid();
        if (uid == null) { callback.onError("Not signed in."); return; }
        SavedLink link = new SavedLink(url, title, note, Timestamp.now());
        db.collection("users").document(uid)
                .collection("savedLinks")
                .add(link)
                .addOnSuccessListener(ref -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onError(safeError(e)));
    }

    public void deleteSavedLink(String linkId, VoidCallback callback) {
        String uid = getCurrentUid();
        if (uid == null) { callback.onError("Not signed in."); return; }
        db.collection("users").document(uid)
                .collection("savedLinks").document(linkId)
                .delete()
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onError(safeError(e)));
    }

    // ---------------- PROFILE STATS ----------------

    public void loadProfileStats(DataCallback<ProfileStats> callback) {
        String uid = getCurrentUid();
        if (uid == null) { callback.onError("Not signed in."); return; }
        getUserProfile(new DataCallback<UserProfile>() {
            @Override
            public void onSuccess(UserProfile profile) {
                db.collection("users").document(uid)
                        .collection("factStates")
                        .whereEqualTo("status", FactState.STATUS_READ)
                        .get()
                        .addOnSuccessListener(readSnap -> {
                            int readCount = readSnap.size();
                            db.collection("users").document(uid)
                                    .collection("quizResults")
                                    .get()
                                    .addOnSuccessListener(quizSnap -> {
                                        int total = quizSnap.size();
                                        int correct = 0;
                                        for (DocumentSnapshot doc : quizSnap.getDocuments()) {
                                            if (Boolean.TRUE.equals(doc.getBoolean("correct"))) correct++;
                                        }
                                        callback.onSuccess(new ProfileStats(profile, readCount, correct, total));
                                    })
                                    .addOnFailureListener(e -> callback.onError(safeError(e)));
                        })
                        .addOnFailureListener(e -> callback.onError(safeError(e)));
            }

            @Override
            public void onError(String message) { callback.onError(message); }
        });
    }

    // ---------------- STARTER SEEDER ----------------

    public void seedData(List<Fact> facts, List<Quiz> quizzes, DataCallback<Boolean> callback) {
        db.collection("facts").limit(1).get()
                .addOnSuccessListener(existing -> {
                    if (!existing.isEmpty()) {
                        callback.onSuccess(false);
                        return;
                    }
                    WriteBatch batch = db.batch();
                    for (Fact f : facts) {
                        DocumentReference ref = db.collection("facts").document(f.getId());
                        batch.set(ref, f);
                    }
                    for (Quiz q : quizzes) {
                        DocumentReference ref = db.collection("quizzes").document(q.getId());
                        batch.set(ref, q);
                    }
                    batch.commit()
                            .addOnSuccessListener(unused -> callback.onSuccess(true))
                            .addOnFailureListener(e -> callback.onError(safeError(e)));
                })
                .addOnFailureListener(e -> callback.onError(safeError(e)));
    }

    private String formatDate(Date date) {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(date);
    }

    @NonNull
    private String safeError(@Nullable Exception e) {
        return (e != null && e.getMessage() != null) ? e.getMessage() : "Unknown network error.";
    }
}