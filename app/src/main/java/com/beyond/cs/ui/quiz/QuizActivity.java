package com.beyond.cs.ui.quiz;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import com.beyond.cs.R;
import com.beyond.cs.data.FirestoreRepository;
import com.beyond.cs.databinding.ActivityQuizBinding;
import com.beyond.cs.model.Quiz;
import com.beyond.cs.ui.common.AnimHelper;
import java.util.Arrays;
import java.util.List;
public class QuizActivity extends AppCompatActivity {
    public static final String EXTRA_FACT_ID = "extra_fact_id";
    private ActivityQuizBinding binding;
    private FirestoreRepository repository;
    private Quiz currentQuiz;
    private List<TextView> optionViews;
    private boolean answered = false;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityQuizBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        repository = new FirestoreRepository();
        optionViews = Arrays.asList(
                binding.tvOption0, binding.tvOption1, binding.tvOption2, binding.tvOption3);
        binding.btnDone.setOnClickListener(v -> finish());
        AnimHelper.attachPressFeedback(binding.btnDone);
        String factId = getIntent().getStringExtra(EXTRA_FACT_ID);
        if (factId == null) {
            finish();
            return;
        }
        loadQuiz(factId);
    }
    private void loadQuiz(String factId) {
        repository.getQuizForFact(factId, new FirestoreRepository.DataCallback<Quiz>() {
            @Override
            public void onSuccess(Quiz quiz) {
                binding.progressBar.setVisibility(View.GONE);
                if (quiz == null) {
                    Toast.makeText(QuizActivity.this, R.string.quiz_not_found, Toast.LENGTH_SHORT).show();
                    finish();
                    return;
                }
                currentQuiz = quiz;
                bindQuiz(quiz);
            }
            @Override
            public void onError(String message) {
                binding.progressBar.setVisibility(View.GONE);
                Toast.makeText(QuizActivity.this, message, Toast.LENGTH_LONG).show();
                finish();
            }
        });
    }
    private void bindQuiz(Quiz quiz) {
        binding.quizContent.setVisibility(View.VISIBLE);
        binding.tvQuestion.setText(quiz.getQuestion());
        List<String> options = quiz.getOptions();
        for (int i = 0; i < optionViews.size(); i++) {
            TextView tv = optionViews.get(i);
            if (i < options.size()) {
                tv.setVisibility(View.VISIBLE);
                tv.setText(options.get(i));
                final int index = i;
                AnimHelper.attachPressFeedback(tv);
                tv.setOnClickListener(v -> onOptionSelected(index));
            } else {
                tv.setVisibility(View.GONE);
            }
        }
    }
    private void onOptionSelected(int selectedIndex) {
        if (answered || currentQuiz == null) return;
        answered = true;
        int correctIndex = currentQuiz.getCorrectIndex();
        boolean isCorrect = (selectedIndex == correctIndex);
        if (isCorrect) {
            TextView chosen = optionViews.get(selectedIndex);
            chosen.setBackgroundResource(R.drawable.bg_quiz_option_correct);
            AnimHelper.popCelebrate(chosen);
            binding.confettiView.burst();
            binding.tvResultTitle.setText(R.string.quiz_correct_title);
            binding.tvResultTitle.setTextColor(ContextCompat.getColor(this, R.color.success_color));
        } else {
            TextView wrongView = optionViews.get(selectedIndex);
            wrongView.setBackgroundResource(R.drawable.bg_quiz_option_wrong);
            AnimHelper.shakeWrong(this, wrongView);
            if (correctIndex >= 0 && correctIndex < optionViews.size()) {
                optionViews.get(correctIndex).setBackgroundResource(R.drawable.bg_quiz_option_correct);
            }
            binding.tvResultTitle.setText(R.string.quiz_wrong_title);
            binding.tvResultTitle.setTextColor(ContextCompat.getColor(this, R.color.error_color));
        }
        // Slide in explanation
        binding.tvExplanation.setText(currentQuiz.getExplanation());
        binding.explanationCard.setAlpha(0f);
        binding.explanationCard.setTranslationY(24f);
        binding.explanationCard.setVisibility(View.VISIBLE);
        binding.explanationCard.animate().alpha(1f).translationY(0f).setDuration(260).start();
        binding.btnDone.setVisibility(View.VISIBLE);
        // Save result to Firestore users/{uid}/quizResults
        repository.saveQuizResult(currentQuiz.getId(), isCorrect, new FirestoreRepository.VoidCallback() {
            @Override public void onSuccess() {}
            @Override public void onError(String message) {
                Toast.makeText(QuizActivity.this, message, Toast.LENGTH_SHORT).show();
            }
        });
    }
}
