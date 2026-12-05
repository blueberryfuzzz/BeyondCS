package com.beyond.cs.ui.admin;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.ArrayAdapter;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.beyond.cs.R;
import com.beyond.cs.data.AdminRepository;
import com.beyond.cs.data.FirestoreRepository;
import com.beyond.cs.databinding.ActivityEditDraftBinding;
import com.beyond.cs.model.Fact;
import com.beyond.cs.model.InboxItem;
import com.beyond.cs.model.Quiz;
import com.beyond.cs.model.Topic;
import com.beyond.cs.ui.common.TopicUiHelper;
import java.util.ArrayList;
import java.util.List;
public class EditDraftActivity extends AppCompatActivity {
    public static final String EXTRA_INBOX_ID = "extra_inbox_id";
    public static final String EXTRA_TITLE = "extra_title";
    public static final String EXTRA_BODY = "extra_body";
    public static final String EXTRA_TOPIC = "extra_topic";
    public static final String EXTRA_DIFFICULTY = "extra_difficulty";
    public static final String EXTRA_EMOJI = "extra_emoji";
    public static final String EXTRA_READ_MINUTES = "extra_read_minutes";
    public static final String EXTRA_SOURCE_NAME = "extra_source_name";
    public static final String EXTRA_SOURCE_URL = "extra_source_url";
    public static final String EXTRA_QUIZ = "extra_quiz";
    private ActivityEditDraftBinding binding;
    private AdminRepository adminRepository;
    private List<Topic> topicList = new ArrayList<>();
    private String selectedTopicId = Topic.PROGRAMMING;
    private String inboxId;
    private String sourceName;
    private String sourceUrl;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityEditDraftBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        adminRepository = new AdminRepository();
        inboxId = getIntent().getStringExtra(EXTRA_INBOX_ID);
        sourceName = getIntent().getStringExtra(EXTRA_SOURCE_NAME);
        sourceUrl = getIntent().getStringExtra(EXTRA_SOURCE_URL);
        prefillFields();
        setupTopicDropdown();
        binding.btnPublish.setOnClickListener(v -> publish());
    }
    private void prefillFields() {
        binding.etTitle.setText(getIntent().getStringExtra(EXTRA_TITLE));
        binding.etBody.setText(getIntent().getStringExtra(EXTRA_BODY));
        binding.etEmoji.setText(getIntent().getStringExtra(EXTRA_EMOJI));
        binding.etDifficulty.setText(String.valueOf(getIntent().getIntExtra(EXTRA_DIFFICULTY, 1)));
        binding.etReadMinutes.setText(String.valueOf(getIntent().getIntExtra(EXTRA_READ_MINUTES, 1)));
        String incomingTopic = getIntent().getStringExtra(EXTRA_TOPIC);
        if (!TextUtils.isEmpty(incomingTopic)) selectedTopicId = incomingTopic;
        InboxItem.DraftQuiz q = (InboxItem.DraftQuiz) getIntent().getSerializableExtra(EXTRA_QUIZ);
        if (q != null) {
            binding.etQuizQuestion.setText(q.getQuestion());
            List<String> opts = q.getOptions();
            if (opts.size() > 0) binding.etOpt0.setText(opts.get(0));
            if (opts.size() > 1) binding.etOpt1.setText(opts.get(1));
            if (opts.size() > 2) binding.etOpt2.setText(opts.get(2));
            if (opts.size() > 3) binding.etOpt3.setText(opts.get(3));
            binding.etCorrectIndex.setText(String.valueOf(q.getCorrectIndex()));
            binding.etExplanation.setText(q.getExplanation());
        }
    }
    private void setupTopicDropdown() {
        topicList = TopicUiHelper.getCachedTopics();
        List<String> labels = new ArrayList<>();
        String initialLabel = "";
        for (Topic t : topicList) {
            String lbl = TopicUiHelper.getLabel(this, t.getId());
            labels.add(lbl);
            if (t.getId().equalsIgnoreCase(selectedTopicId)) {
                initialLabel = lbl;
            }
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_dropdown_item_1line, labels);
        binding.spinnerTopic.setAdapter(adapter);
        if (!initialLabel.isEmpty()) {
            binding.spinnerTopic.setText(initialLabel, false);
        } else if (!labels.isEmpty()) {
            binding.spinnerTopic.setText(labels.get(0), false);
            selectedTopicId = topicList.get(0).getId();
        }
        binding.spinnerTopic.setOnItemClickListener((parent, view, position, id) ->
                selectedTopicId = topicList.get(position).getId());
    }
    private void publish() {
        String title = str(binding.etTitle);
        String body = str(binding.etBody);
        if (TextUtils.isEmpty(title) || TextUtils.isEmpty(body)) {
            Toast.makeText(this, R.string.err_empty_fields, Toast.LENGTH_SHORT).show();
            return;
        }
        Fact fact = new Fact();
        fact.setTitle(title);
        fact.setBody(body);
        fact.setTopic(selectedTopicId);
        fact.setEmoji(!TextUtils.isEmpty(str(binding.etEmoji)) ? str(binding.etEmoji) : "💡");
        fact.setDifficulty(parseClampedInt(str(binding.etDifficulty), 1, 3, 1));
        fact.setReadMinutes(parseClampedInt(str(binding.etReadMinutes), 1, 10, 1));
        fact.setSourceName(sourceName);
        fact.setSourceUrl(sourceUrl);
        fact.setOrigin(Fact.ORIGIN_AUTO);
        Quiz quiz = buildOptionalQuiz();
        if (quiz == null && !TextUtils.isEmpty(str(binding.etQuizQuestion))) {
            Toast.makeText(this, R.string.err_quiz_incomplete, Toast.LENGTH_SHORT).show();
            return;
        }
        binding.btnPublish.setEnabled(false);
        adminRepository.publishEditedDraft(inboxId, fact, quiz, new FirestoreRepository.VoidCallback() {
            @Override
            public void onSuccess() {
                Toast.makeText(EditDraftActivity.this, R.string.toast_published, Toast.LENGTH_SHORT).show();
                setResult(RESULT_OK);
                finish();
            }
            @Override
            public void onError(String message) {
                binding.btnPublish.setEnabled(true);
                Toast.makeText(EditDraftActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }
    private Quiz buildOptionalQuiz() {
        String qText = str(binding.etQuizQuestion);
        if (TextUtils.isEmpty(qText)) return null;
        List<String> opts = new ArrayList<>();
        if (!TextUtils.isEmpty(str(binding.etOpt0))) opts.add(str(binding.etOpt0));
        if (!TextUtils.isEmpty(str(binding.etOpt1))) opts.add(str(binding.etOpt1));
        if (!TextUtils.isEmpty(str(binding.etOpt2))) opts.add(str(binding.etOpt2));
        if (!TextUtils.isEmpty(str(binding.etOpt3))) opts.add(str(binding.etOpt3));
        if (opts.size() < 3) return null;
        int correct = parseClampedInt(str(binding.etCorrectIndex), 0, opts.size() - 1, 0);
        return new Quiz(null, null, qText, opts, correct, str(binding.etExplanation));
    }
    private String str(com.google.android.material.textfield.TextInputEditText et) {
        return et.getText() != null ? et.getText().toString().trim() : "";
    }
    private int parseClampedInt(String val, int min, int max, int fallback) {
        try {
            int n = Integer.parseInt(val);
            return Math.max(min, Math.min(max, n));
        } catch (Exception e) {
            return fallback;
        }
    }
}