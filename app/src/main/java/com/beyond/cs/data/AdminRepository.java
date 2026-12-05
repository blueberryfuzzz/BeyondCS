package com.beyond.cs.data;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.beyond.cs.model.Fact;
import com.beyond.cs.model.InboxItem;
import com.beyond.cs.model.Quiz;
import com.beyond.cs.model.Source;
import com.beyond.cs.model.Topic;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.WriteBatch;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Encapsulates all owner-only Firestore operations (Inbox, Manual Add, Sources, Topics, Migration).
 */
public class AdminRepository {

    public static class InboxPage {
        public final List<InboxItem> items;
        @Nullable public final DocumentSnapshot lastVisible;
        public final boolean hasMore;
        public InboxPage(List<InboxItem> items, @Nullable DocumentSnapshot lastVisible, boolean hasMore) {
            this.items = items;
            this.lastVisible = lastVisible;
            this.hasMore = hasMore;
        }
    }

    private final FirebaseFirestore db;

    public AdminRepository() {
        this.db = FirebaseFirestore.getInstance();
    }

    // ---------------- INBOX ----------------

    public void loadPendingInbox(@Nullable DocumentSnapshot startAfter, int pageSize,
                                 FirestoreRepository.DataCallback<InboxPage> callback) {
        // Requires composite index: inbox (status ASC, fetchedAt DESC)
        Query query = db.collection("inbox")
                .whereEqualTo("status", InboxItem.STATUS_PENDING)
                .orderBy("fetchedAt", Query.Direction.DESCENDING)
                .limit(pageSize);

        if (startAfter != null) {
            query = query.startAfter(startAfter);
        }

        query.get()
                .addOnSuccessListener(snap -> {
                    List<InboxItem> list = new ArrayList<>();
                    for (DocumentSnapshot doc : snap.getDocuments()) {
                        InboxItem item = doc.toObject(InboxItem.class);
                        if (item != null) {
                            item.setId(doc.getId());
                            list.add(item);
                        }
                    }
                    DocumentSnapshot last = snap.isEmpty() ? null
                            : snap.getDocuments().get(snap.size() - 1);
                    boolean hasMore = snap.size() == pageSize;
                    callback.onSuccess(new InboxPage(list, last, hasMore));
                })
                .addOnFailureListener(e -> callback.onError(safeError(e)));
    }

    public void getPendingCount(FirestoreRepository.DataCallback<Integer> callback) {
        db.collection("inbox")
                .whereEqualTo("status", InboxItem.STATUS_PENDING)
                .get()
                .addOnSuccessListener(snap -> callback.onSuccess(snap.size()))
                .addOnFailureListener(e -> callback.onSuccess(0));
    }

    /**
     * Approves an InboxItem in one atomic Firestore batch:
     * 1) Creates facts/{itemId} with status="published", origin="auto"
     * 2) Creates quizzes/{itemId} if draft quiz exists
     * 3) Updates inbox/{itemId}.status = "approved"
     */
    public void approveInboxItem(InboxItem item, FirestoreRepository.VoidCallback callback) {
        WriteBatch batch = db.batch();
        addApproveOpsToBatch(batch, item);
        batch.commit()
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onError(safeError(e)));
    }

    public void bulkApprove(List<InboxItem> items, FirestoreRepository.VoidCallback callback) {
        WriteBatch batch = db.batch();
        for (InboxItem item : items) {
            addApproveOpsToBatch(batch, item);
        }
        batch.commit()
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onError(safeError(e)));
    }

    private void addApproveOpsToBatch(WriteBatch batch, InboxItem item) {
        Timestamp now = Timestamp.now();
        InboxItem.Draft draft = item.getDraft();

        String title = draft != null && draft.getTitle() != null ? draft.getTitle() : item.getTitle();
        String body = draft != null && draft.getBody() != null ? draft.getBody() : item.getSummary();
        String topic = draft != null && draft.getTopic() != null ? draft.getTopic() : item.getSourceTopic();
        int diff = draft != null ? Math.max(1, Math.min(3, draft.getDifficulty())) : 1;
        int mins = draft != null ? Math.max(1, draft.getReadMinutes()) : 1;
        String emoji = draft != null && draft.getEmoji() != null ? draft.getEmoji() : "💡";

        Fact fact = new Fact();
        fact.setTitle(title);
        fact.setBody(body != null ? body : "");
        fact.setTopic(topic != null ? topic : Topic.PROGRAMMING);
        fact.setDifficulty(diff);
        fact.setReadMinutes(mins);
        fact.setEmoji(emoji);
        fact.setSourceName(item.getSourceName());
        fact.setSourceUrl(item.getSourceUrl());
        fact.setStatus(Fact.STATUS_PUBLISHED);
        fact.setOrigin(Fact.ORIGIN_AUTO);
        fact.setPublishedAt(now);
        fact.setCreatedAt(now);

        DocumentReference factRef = db.collection("facts").document(item.getId());
        batch.set(factRef, fact);

        if (draft != null && draft.getQuiz() != null && draft.getQuiz().getQuestion() != null) {
            InboxItem.DraftQuiz dq = draft.getQuiz();
            Quiz quiz = new Quiz(item.getId(), item.getId(), dq.getQuestion(),
                    dq.getOptions(), dq.getCorrectIndex(), dq.getExplanation());
            batch.set(db.collection("quizzes").document(item.getId()), quiz);
        }

        batch.update(db.collection("inbox").document(item.getId()),
                "status", InboxItem.STATUS_APPROVED);
    }

    public void undoApprove(InboxItem item, FirestoreRepository.VoidCallback callback) {
        WriteBatch batch = db.batch();
        batch.delete(db.collection("facts").document(item.getId()));
        batch.delete(db.collection("quizzes").document(item.getId()));
        batch.update(db.collection("inbox").document(item.getId()),
                "status", InboxItem.STATUS_PENDING);
        batch.commit()
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onError(safeError(e)));
    }

    public void skipInboxItem(String itemId, FirestoreRepository.VoidCallback callback) {
        db.collection("inbox").document(itemId)
                .update("status", InboxItem.STATUS_SKIPPED)
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onError(safeError(e)));
    }

    public void undoSkip(String itemId, FirestoreRepository.VoidCallback callback) {
        db.collection("inbox").document(itemId)
                .update("status", InboxItem.STATUS_PENDING)
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onError(safeError(e)));
    }

    public void bulkSkip(List<InboxItem> items, FirestoreRepository.VoidCallback callback) {
        WriteBatch batch = db.batch();
        for (InboxItem item : items) {
            batch.update(db.collection("inbox").document(item.getId()),
                    "status", InboxItem.STATUS_SKIPPED);
        }
        batch.commit()
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onError(safeError(e)));
    }

    /**
     * Publishes an edited InboxItem (from EditDraftActivity) in one batch.
     */
    public void publishEditedDraft(@Nullable String inboxId, Fact fact, @Nullable Quiz quiz,
                                   FirestoreRepository.VoidCallback callback) {
        WriteBatch batch = db.batch();
        Timestamp now = Timestamp.now();
        String docId = (inboxId != null && !inboxId.isEmpty())
                ? inboxId : db.collection("facts").document().getId();

        fact.setStatus(Fact.STATUS_PUBLISHED);
        if (fact.getOrigin() == null) fact.setOrigin(Fact.ORIGIN_AUTO);
        fact.setPublishedAt(now);
        fact.setCreatedAt(now);

        batch.set(db.collection("facts").document(docId), fact);

        if (quiz != null && quiz.getQuestion() != null && !quiz.getQuestion().trim().isEmpty()) {
            quiz.setFactId(docId);
            batch.set(db.collection("quizzes").document(docId), quiz);
        }

        if (inboxId != null && !inboxId.isEmpty()) {
            batch.update(db.collection("inbox").document(inboxId),
                    "status", InboxItem.STATUS_APPROVED);
        }

        batch.commit()
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onError(safeError(e)));
    }

    // ---------------- MANUAL ADD & PASTE LINK QUEUE ----------------

    public void queueUrlForAiDraft(String url, String topicId, FirestoreRepository.VoidCallback callback) {
        String id = sha1(url);
        InboxItem item = new InboxItem();
        item.setTitle(url);
        item.setSummary("");
        item.setSourceName(extractDomain(url));
        item.setSourceUrl(url);
        item.setSourceTopic(topicId);
        item.setFetchedAt(Timestamp.now());
        item.setStatus(InboxItem.STATUS_PENDING);
        item.setRequestedDraft(true);
        item.setDraft(null);

        db.collection("inbox").document(id)
                .set(item)
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onError(safeError(e)));
    }

    // ---------------- SOURCES ----------------

    public void loadSources(FirestoreRepository.DataCallback<List<Source>> callback) {
        db.collection("sources")
                .orderBy("name", Query.Direction.ASCENDING)
                .get()
                .addOnSuccessListener(snap -> {
                    List<Source> list = new ArrayList<>();
                    for (DocumentSnapshot doc : snap.getDocuments()) {
                        Source s = doc.toObject(Source.class);
                        if (s != null) {
                            s.setId(doc.getId());
                            list.add(s);
                        }
                    }
                    callback.onSuccess(list);
                })
                .addOnFailureListener(e -> callback.onError(safeError(e)));
    }

    public void addSource(Source source, FirestoreRepository.VoidCallback callback) {
        String id = sha1(source.getFeedUrl());
        db.collection("sources").document(id)
                .set(source)
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onError(safeError(e)));
    }

    public void toggleSource(String sourceId, boolean enabled, FirestoreRepository.VoidCallback callback) {
        db.collection("sources").document(sourceId)
                .update("enabled", enabled)
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onError(safeError(e)));
    }

    public void deleteSource(String sourceId, FirestoreRepository.VoidCallback callback) {
        db.collection("sources").document(sourceId)
                .delete()
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onError(safeError(e)));
    }

    public void importStarterSources(FirestoreRepository.VoidCallback callback) {
        List<Source> starters = Arrays.asList(
                new Source("The Go Blog", "https://go.dev/blog/feed.atom", Topic.PROGRAMMING, true),
                new Source("The Rust Blog", "https://blog.rust-lang.org/feed.xml", Topic.PROGRAMMING, true),
                new Source("Django Weblog", "https://www.djangoproject.com/rss/weblog/", Topic.PROGRAMMING, true),
                new Source("Google Online Security", "https://security.googleblog.com/feeds/posts/default", Topic.CYBERSECURITY, true),
                new Source("Krebs on Security", "https://krebsonsecurity.com/feed/", Topic.CYBERSECURITY, true),
                new Source("Cloudflare Blog", "https://blog.cloudflare.com/rss/", Topic.CYBERSECURITY, true),
                new Source("Hugging Face Blog", "https://huggingface.co/blog/feed.xml", Topic.AI_ML, true),
                new Source("Google DeepMind", "https://deepmind.google/blog/rss.xml", Topic.AI_ML, true),
                new Source("OpenAI News", "https://openai.com/news/rss.xml", Topic.AI_ML, true),
                new Source("Kubernetes Blog", "https://kubernetes.io/feed.xml", Topic.DATABASES_CLOUD, true),
                new Source("AWS News Blog", "https://aws.amazon.com/blogs/aws/feed/", Topic.DATABASES_CLOUD, true),
                new Source("Google Cloud Blog", "https://cloud.google.com/blog/products/gcp/rss.xml", Topic.DATABASES_CLOUD, true)
        );

        WriteBatch batch = db.batch();
        for (Source s : starters) {
            batch.set(db.collection("sources").document(sha1(s.getFeedUrl())), s);
        }
        batch.commit()
                .addOnSuccessListener(unused -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onError(safeError(e)));
    }

    // ---------------- TOPICS ----------------

    public void loadAllTopics(FirestoreRepository.DataCallback<List<Topic>> callback) {
        db.collection("topics")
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
                    callback.onSuccess(list);
                })
                .addOnFailureListener(e -> callback.onError(safeError(e)));
    }

    public void saveTopic(Topic topic, FirestoreRepository.VoidCallback callback) {
        String id = topic.getId();
        if (id == null || id.trim().isEmpty()) {
            id = topic.getName().toLowerCase().replaceAll("[^a-z0-9]+", "_")
                    .replaceAll("^_|_$", "");
            if (id.isEmpty()) id = db.collection("topics").document().getId();
        }
        db.collection("topics").document(id)
                .set(topic)
                .addOnSuccessListener(unused -> {
                    FirestoreRepository.invalidateTopicCache();
                    callback.onSuccess();
                })
                .addOnFailureListener(e -> callback.onError(safeError(e)));
    }

    public void toggleTopic(String topicId, boolean enabled, FirestoreRepository.VoidCallback callback) {
        db.collection("topics").document(topicId)
                .update("enabled", enabled)
                .addOnSuccessListener(unused -> {
                    FirestoreRepository.invalidateTopicCache();
                    callback.onSuccess();
                })
                .addOnFailureListener(e -> callback.onError(safeError(e)));
    }

    public void seedDefaultTopics(FirestoreRepository.VoidCallback callback) {
        WriteBatch batch = db.batch();
        for (Topic t : Topic.defaultTopics()) {
            batch.set(db.collection("topics").document(t.getId()), t);
        }
        batch.commit()
                .addOnSuccessListener(unused -> {
                    FirestoreRepository.invalidateTopicCache();
                    callback.onSuccess();
                })
                .addOnFailureListener(e -> callback.onError(safeError(e)));
    }

    // ---------------- ONE-TIME MIGRATION ----------------

    /**
     * Sets status="published", origin="seed", publishedAt=now on any existing fact missing status.
     */
    public void migrateExistingFactsToPublished(FirestoreRepository.DataCallback<Integer> callback) {
        db.collection("facts").get()
                .addOnSuccessListener(snap -> {
                    WriteBatch batch = db.batch();
                    int updated = 0;
                    Timestamp now = Timestamp.now();
                    for (DocumentSnapshot doc : snap.getDocuments()) {
                        if (doc.getString("status") == null) {
                            Map<String, Object> fields = new HashMap<>();
                            fields.put("status", Fact.STATUS_PUBLISHED);
                            fields.put("origin", Fact.ORIGIN_SEED);
                            if (doc.getTimestamp("publishedAt") == null) {
                                fields.put("publishedAt", doc.getTimestamp("createdAt") != null
                                        ? doc.getTimestamp("createdAt") : now);
                            }
                            batch.update(doc.getReference(), fields);
                            updated++;
                        }
                    }
                    if (updated == 0) {
                        callback.onSuccess(0);
                        return;
                    }
                    final int count = updated;
                    batch.commit()
                            .addOnSuccessListener(unused -> callback.onSuccess(count))
                            .addOnFailureListener(e -> callback.onError(safeError(e)));
                })
                .addOnFailureListener(e -> callback.onError(safeError(e)));
    }

    // ---------------- UTILS ----------------

    public static String sha1(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-1");
            byte[] bytes = md.digest(input.trim().getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return String.valueOf(Math.abs(input.hashCode()));
        }
    }

    private String extractDomain(String url) {
        try {
            String host = android.net.Uri.parse(url).getHost();
            if (host == null) return "Web";
            return host.startsWith("www.") ? host.substring(4) : host;
        } catch (Exception e) {
            return "Web";
        }
    }

    @NonNull
    private String safeError(@Nullable Exception e) {
        return (e != null && e.getMessage() != null) ? e.getMessage() : "Unknown error.";
    }
}