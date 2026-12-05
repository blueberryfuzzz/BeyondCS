package com.beyond.cs.data;

import com.beyond.cs.model.Fact;
import com.beyond.cs.model.Quiz;
import com.beyond.cs.model.Topic;
import com.google.firebase.Timestamp;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * One-time starter pack: 30 bite-sized CS facts + 15 quizzes.
 */
public final class SampleDataSeeder {

    private SampleDataSeeder() {}

    public static void seed(FirestoreRepository repo, FirestoreRepository.DataCallback<Boolean> cb) {
        Timestamp now = Timestamp.now();
        List<Fact> facts = new ArrayList<>();

        // --- PROGRAMMING (8 facts) ---
        facts.add(new Fact("fact_01", "Why HashMaps run in O(1)",
                "A hash function maps any key directly to a bucket index in memory, skipping linear scanning completely.",
                Topic.PROGRAMMING, Arrays.asList("hash function", "O(1)"), 1, 1, "⚡", "CS50", "https://cs50.harvard.edu", now));
        facts.add(new Fact("fact_02", "Stack vs Heap Memory",
                "The call stack stores local variables fast in LIFO order, while the heap holds dynamically allocated objects.",
                Topic.PROGRAMMING, Arrays.asList("call stack", "heap"), 2, 1, "🧱", "GeeksforGeeks", "https://geeksforgeeks.org", now));
        facts.add(new Fact("fact_03", "Why Immutability Prevents Bugs",
                "An immutable object cannot change after creation, making concurrent code thread-safe without heavy locks.",
                Topic.PROGRAMMING, Arrays.asList("immutable", "thread-safe"), 2, 1, "🔒", "Effective Java", "https://oracle.com", now));
        facts.add(new Fact("fact_04", "Git Commits Are Snapshots",
                "Unlike older tools that store file diffs, Git stores a compressed snapshot of your project tree on every commit.",
                Topic.PROGRAMMING, Arrays.asList("snapshot", "Git"), 1, 1, "🌿", "Pro Git", "https://git-scm.com", now));
        facts.add(new Fact("fact_05", "Big-O Ignores Constants",
                "Big-O notation measures how runtime scales as input grows toward infinity, so O(2n) simplifies cleanly to O(n).",
                Topic.PROGRAMMING, Arrays.asList("Big-O notation", "scales"), 1, 1, "📈", "MIT OCW", "https://ocw.mit.edu", now));
        facts.add(new Fact("fact_06", "How Garbage Collection Works",
                "A tracing garbage collector marks objects reachable from active roots and sweeps away unreachable memory.",
                Topic.PROGRAMMING, Arrays.asList("garbage collector", "roots"), 2, 2, "🧹", "JVM Spec", "https://openjdk.org", now));
        facts.add(new Fact("fact_07", "Dependency Injection Explained",
                "Instead of building dependencies inside a class, dependency injection passes them in from outside for easier testing.",
                Topic.PROGRAMMING, Arrays.asList("dependency injection", "testing"), 2, 1, "🔌", "Android Docs", "https://developer.android.com", now));
        facts.add(new Fact("fact_08", "Event Loops Handle Concurrency",
                "Node.js and browser JS use a single-threaded event loop that delegates slow I/O to OS callbacks without blocking.",
                Topic.PROGRAMMING, Arrays.asList("event loop", "callbacks"), 3, 2, "🔄", "MDN Web Docs", "https://developer.mozilla.org", now));

        // --- CYBERSECURITY & NETWORKS (7 facts) ---
        facts.add(new Fact("fact_09", "Why Passwords Need Salting",
                "Adding a random salt before hashing ensures two identical passwords produce completely different hashes against rainbow tables.",
                Topic.CYBERSECURITY, Arrays.asList("salt", "rainbow tables"), 2, 1, "🧂", "OWASP", "https://owasp.org", now));
        facts.add(new Fact("fact_10", "The TCP 3-Way Handshake",
                "Before sending data, TCP exchanges SYN, SYN-ACK, and ACK packets so both sides agree on sequence numbers.",
                Topic.CYBERSECURITY, Arrays.asList("SYN-ACK", "TCP"), 1, 1, "🤝", "Cloudflare Learning", "https://cloudflare.com", now));
        facts.add(new Fact("fact_11", "HTTPS Uses Asymmetric + Symmetric Crypto",
                "TLS uses slow asymmetric keys only during the handshake to agree on a fast symmetric session key for actual traffic.",
                Topic.CYBERSECURITY, Arrays.asList("session key", "TLS"), 3, 2, "🔐", "Mozilla Security", "https://infosec.mozilla.org", now));
        facts.add(new Fact("fact_12", "DNS Is the Internet's Phonebook",
                "DNS translates human domains like beyondcs.dev into numeric IP addresses through cached recursive resolvers.",
                Topic.CYBERSECURITY, Arrays.asList("DNS", "IP addresses"), 1, 1, "📖", "Cloudflare", "https://cloudflare.com", now));
        facts.add(new Fact("fact_13", "Parameterized Queries Stop SQLi",
                "Prepared statements separate SQL code from user input so injected quotes are treated strictly as plain text.",
                Topic.CYBERSECURITY, Arrays.asList("Prepared statements", "SQL"), 2, 1, "🛡️", "OWASP Top 10", "https://owasp.org", now));
        facts.add(new Fact("fact_14", "What a Zero-Day Vulnerability Is",
                "A zero-day is a flaw unknown to the software vendor, leaving defenders zero days to patch before exploitation.",
                Topic.CYBERSECURITY, Arrays.asList("zero-day", "patch"), 1, 1, "⏳", "NIST", "https://nist.gov", now));
        facts.add(new Fact("fact_15", "CORS Is a Browser Guardrail",
                "Same-origin policy and CORS stop malicious websites from silently reading responses from your authenticated banking tabs.",
                Topic.CYBERSECURITY, Arrays.asList("CORS", "Same-origin"), 2, 2, "🚧", "MDN", "https://developer.mozilla.org", now));

        // --- AI & ML (8 facts) ---
        facts.add(new Fact("fact_16", "How Gradient Descent Learns",
                "Gradient descent nudges neural network weights step by step in the opposite direction of the loss slope.",
                Topic.AI_ML, Arrays.asList("Gradient descent", "loss"), 2, 1, "⛰️", "3Blue1Brown", "https://3blue1brown.com", now));
        facts.add(new Fact("fact_17", "Why LLMs Predict Tokens, Not Words",
                "LLMs split text into subword tokens so rare words and code symbols can still be represented cleanly.",
                Topic.AI_ML, Arrays.asList("tokens", "LLMs"), 1, 1, "🧩", "Hugging Face", "https://huggingface.co", now));
        facts.add(new Fact("fact_18", "Self-Attention Connects Context",
                "In Transformers, self-attention lets every token weigh its relevance to every other token simultaneously.",
                Topic.AI_ML, Arrays.asList("self-attention", "Transformers"), 3, 2, "✨", "Attention Paper", "https://arxiv.org", now));
        facts.add(new Fact("fact_19", "Overfitting vs Generalization",
                "Overfitting happens when a model memorizes training noise instead of learning patterns that work on unseen test data.",
                Topic.AI_ML, Arrays.asList("Overfitting", "test data"), 1, 1, "🎯", "Coursera ML", "https://coursera.org", now));
        facts.add(new Fact("fact_20", "Embeddings Turn Meaning Into Math",
                "Vector embeddings map words into high-dimensional coordinates where similar concepts sit physically close together.",
                Topic.AI_ML, Arrays.asList("Vector embeddings", "coordinates"), 2, 1, "🧭", "Google AI", "https://ai.google", now));
        facts.add(new Fact("fact_21", "Why ReLU Beats Sigmoid in Deep Nets",
                "ReLU outputs zero for negatives and identity for positives, preventing gradients from vanishing in deep layers.",
                Topic.AI_ML, Arrays.asList("ReLU", "vanishing"), 2, 2, "⚡", "Stanford CS231n", "https://cs231n.stanford.edu", now));
        facts.add(new Fact("fact_22", "RAG Grounds Models in Real Docs",
                "Retrieval-Augmented Generation searches your fresh database first and pastes relevant snippets into the prompt.",
                Topic.AI_ML, Arrays.asList("Retrieval-Augmented Generation", "prompt"), 2, 1, "📚", "Pinecone Learn", "https://pinecone.io", now));
        facts.add(new Fact("fact_23", "Temperature Controls Creativity",
                "Raising softmax temperature flattens token probabilities, making model outputs more diverse and less predictable.",
                Topic.AI_ML, Arrays.asList("temperature", "probabilities"), 1, 1, "🌡️", "OpenAI Docs", "https://platform.openai.com", now));

        // --- DATABASES & CLOUD (7 facts) ---
        facts.add(new Fact("fact_24", "B-Trees Power SQL Indexes",
                "Database indexes use balanced B-Trees to locate a row among millions in just 3 to 4 disk hops.",
                Topic.DATABASES_CLOUD, Arrays.asList("B-Trees", "indexes"), 2, 1, "🌳", "Use The Index Luke", "https://use-the-index-luke.com", now));
        facts.add(new Fact("fact_25", "CAP Theorem Trade-Off",
                "During a network partition, a distributed database must choose between strict consistency or staying always available.",
                Topic.DATABASES_CLOUD, Arrays.asList("partition", "consistency"), 3, 2, "⚖️", "DDIA", "https://dataintensive.net", now));
        facts.add(new Fact("fact_26", "Containers vs Virtual Machines",
                "Containers share the host OS kernel via namespaces, booting in milliseconds instead of minutes like full VMs.",
                Topic.DATABASES_CLOUD, Arrays.asList("host OS kernel", "Containers"), 1, 1, "📦", "Docker Docs", "https://docs.docker.com", now));
        facts.add(new Fact("fact_27", "Why NoSQL Has No Joins",
                "Document stores like Firestore avoid cross-table joins so reads scale horizontally across global shards in predictable time.",
                Topic.DATABASES_CLOUD, Arrays.asList("Firestore", "shards"), 2, 1, "🔥", "Firebase Docs", "https://firebase.google.com", now));
        facts.add(new Fact("fact_28", "What ACID Guarantees",
                "ACID ensures database transactions are Atomic, Consistent, Isolated, and Durable even if the server loses power mid-write.",
                Topic.DATABASES_CLOUD, Arrays.asList("ACID", "transactions"), 2, 1, "💎", "PostgreSQL Docs", "https://postgresql.org", now));
        facts.add(new Fact("fact_29", "CDNs Cache Static Assets Close to Users",
                "A Content Delivery Network places edge servers worldwide so images and scripts load in milliseconds.",
                Topic.DATABASES_CLOUD, Arrays.asList("edge servers", "Content Delivery Network"), 1, 1, "🌍", "AWS Cloud", "https://aws.amazon.com", now));
        facts.add(new Fact("fact_30", "Serverless Cold Starts",
                "Serverless functions spin down when idle, causing a brief cold start delay on the very first request after rest.",
                Topic.DATABASES_CLOUD, Arrays.asList("cold start", "Serverless"), 2, 1, "❄️", "Google Cloud", "https://cloud.google.com", now));

        // --- 15 QUIZZES ACROSS ALL 4 TOPICS ---
        List<Quiz> quizzes = new ArrayList<>();
        quizzes.add(new Quiz("quiz_01", "fact_01", "What gives a HashMap average O(1) lookup speed?",
                Arrays.asList("Binary search on sorted keys", "Hash function mapping directly to an index", "Caching every item in CPU L1", "Doubly linked lists"),
                1, "A hash function computes the bucket index directly from the key."));
        quizzes.add(new Quiz("quiz_02", "fact_02", "Which memory region follows LIFO order for local variables?",
                Arrays.asList("Heap", "Call stack", "Virtual ROM", "Garbage pool"),
                1, "Each function call pushes a frame onto the call stack and pops it on return."));
        quizzes.add(new Quiz("quiz_03", "fact_04", "What does Git store on each commit?",
                Arrays.asList("Only line-by-line text diffs", "A compressed project snapshot", "Compiled bytecode", "Remote server logs"),
                1, "Git records a snapshot (tree) of your tracked files on each commit."));
        quizzes.add(new Quiz("quiz_04", "fact_05", "How does O(3n + 10) simplify in Big-O notation?",
                Arrays.asList("O(n^2)", "O(3n)", "O(n)", "O(10)"),
                2, "Big-O drops constant multipliers and lower-order terms, leaving O(n)."));
        quizzes.add(new Quiz("quiz_05", "fact_09", "Why do we add a random salt before hashing passwords?",
                Arrays.asList("To make passwords shorter", "To defeat precomputed rainbow tables", "To encrypt emails", "To speed up login queries"),
                1, "Salting ensures identical passwords get unique hashes."));
        quizzes.add(new Quiz("quiz_06", "fact_10", "Which packet sequence opens a TCP connection?",
                Arrays.asList("GET -> 200 OK", "SYN -> SYN-ACK -> ACK", "PING -> PONG", "DNS -> TLS -> FIN"),
                1, "TCP uses the 3-way SYN, SYN-ACK, ACK handshake."));
        quizzes.add(new Quiz("quiz_07", "fact_11", "Why does TLS switch to a symmetric key after the handshake?",
                Arrays.asList("Symmetric encryption is much faster for bulk data", "Asymmetric keys expire in 1 second", "Browsers don't support public keys", "TCP forbids asymmetric packets"),
                0, "Asymmetric crypto safely exchanges the key, then symmetric crypto encrypts traffic fast."));
        quizzes.add(new Quiz("quiz_08", "fact_13", "What is the best defense against SQL injection?",
                Arrays.asList("Hiding the database port", "Parameterized / prepared statements", "Using base64 on inputs", "Disabling HTTPS"),
                1, "Prepared statements keep SQL structure strictly separate from user parameters."));
        quizzes.add(new Quiz("quiz_09", "fact_16", "Which direction does Gradient Descent step?",
                Arrays.asList("Upward along the loss slope", "Opposite the loss gradient", "Randomly across layers", "Always toward zero weights"),
                1, "Stepping opposite the gradient minimizes the loss function."));
        quizzes.add(new Quiz("quiz_10", "fact_17", "What basic text units do modern LLMs predict?",
                Arrays.asList("Whole paragraphs", "Subword tokens", "ASCII bits only", "SQL rows"),
                1, "Tokenizers split text into subword tokens."));
        quizzes.add(new Quiz("quiz_11", "fact_19", "What happens when a model overfits?",
                Arrays.asList("It memorizes training noise and fails on new data", "It finishes training too fast", "It shrinks its parameter count", "It deletes validation sets"),
                0, "Overfit models score great on training data but generalize poorly."));
        quizzes.add(new Quiz("quiz_12", "fact_22", "What does RAG stand for in AI apps?",
                Arrays.asList("Random Array Generation", "Retrieval-Augmented Generation", "Recursive Attention Graph", "Rapid API Gateway"),
                1, "RAG retrieves relevant documents first to ground the LLM's answer."));
        quizzes.add(new Quiz("quiz_13", "fact_24", "Which data structure powers most SQL indexes?",
                Arrays.asList("B-Tree", "Queue", "Trie of booleans", "Adjacency matrix"),
                0, "Balanced B-Trees keep disk reads minimal even across millions of rows."));
        quizzes.add(new Quiz("quiz_14", "fact_25", "Under CAP theorem, during a partition you choose between Consistency and...",
                Arrays.asList("Compression", "Availability", "Authentication", "Caching"),
                1, "Distributed systems trade off Consistency vs Availability during partitions."));
        quizzes.add(new Quiz("quiz_15", "fact_26", "Why do Docker containers boot faster than VMs?",
                Arrays.asList("They share the host OS kernel", "They run without RAM", "They skip CPU scheduling", "They compress network packets"),
                0, "Containers isolate processes while sharing the host kernel."));

        repo.seedData(facts, quizzes, cb);
    }
}