package com.kroos.aistudymentor.ui.quiz

import android.os.Bundle
import android.util.TypedValue
import android.widget.RadioButton
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.kroos.aistudymentor.R
import com.kroos.aistudymentor.ai.AiRepository
import com.kroos.aistudymentor.data.AuthRepository
import com.kroos.aistudymentor.data.QuestionRepository
import com.kroos.aistudymentor.data.QuizRepository
import com.kroos.aistudymentor.databinding.ActivityQuizBinding
import com.kroos.aistudymentor.model.QuizItem
import com.kroos.aistudymentor.model.QuizResult
import com.kroos.aistudymentor.model.QuizSet
import com.kroos.aistudymentor.model.UserProfile
import kotlinx.coroutines.launch

class QuizActivity : AppCompatActivity() {

    private lateinit var b: ActivityQuizBinding
    private lateinit var authRepo: AuthRepository
    private val aiRepo   = AiRepository()

    private var quiz: QuizSet = QuizSet()
    private var subject  = "Math"
    private var requestedTypes: ArrayList<String> = arrayListOf("MULTIPLE_CHOICE")
    private var requestedCount: Int = 5
    private var requestedDifficulty: String = "MODERATE"

    private var index    = 0
    private var correct  = 0
    private var answered = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.kroos.aistudymentor.util.StatusBarUtils.setupStatusBar(this, isLightBackground = true)
        b = ActivityQuizBinding.inflate(layoutInflater)
        setContentView(b.root)

        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(b.rootQuiz) { _, insets ->
            val statusBarInset = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.statusBars())
            val navBarInset = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.navigationBars())
            val extraPadding = (16 * resources.displayMetrics.density).toInt()
            b.rootQuiz.setPadding(
                b.rootQuiz.paddingLeft,
                statusBarInset.top + extraPadding,
                b.rootQuiz.paddingRight,
                navBarInset.bottom + extraPadding
            )
            insets
        }

        authRepo = AuthRepository(this)

        subject = intent.getStringExtra("subject") ?: "Math"
        requestedDifficulty = intent.getStringExtra("difficulty") ?: "MODERATE"
        requestedTypes = intent.getStringArrayListExtra("types") ?: arrayListOf("MULTIPLE_CHOICE")
        requestedCount = intent.getIntExtra("count", 5)

        title = "Practice $subject"

        b.btnNext.setOnClickListener { next() }

        loadQuiz()
    }

    private fun loadQuiz() {
        val uid = authRepo.currentUid ?: return

        b.progress.isVisible = true
        lifecycleScope.launch {
            val profile = authRepo.profile() ?: UserProfile()
            val customSourceQuestions = intent.getStringArrayListExtra("sourceQuestions")
            val recent = if (!customSourceQuestions.isNullOrEmpty()) {
                customSourceQuestions
            } else {
                QuestionRepository(uid, this@QuizActivity).recent(20)
                    .filter { it.subject == subject }
                    .take(10)
                    .map { it.text }
            }

            aiRepo.generatePracticeQuiz(
                profile = profile,
                subject = subject,
                recent = recent,
                types = requestedTypes,
                count = requestedCount,
                difficulty = requestedDifficulty
            ).onSuccess {
                quiz = it
                b.progress.isVisible = false
                showQuestion()
            }.onFailure {
                b.progress.isVisible = false
                Toast.makeText(this@QuizActivity, "Error generating practice quiz: " + (it.message ?: ""), Toast.LENGTH_LONG).show()
                finish()
            }
        }
    }

    private fun showQuestion() {
        if (quiz.questions.isEmpty()) {
            finish()
            return
        }

        val item = quiz.questions[index]
        answered = false

        b.txtProgress.text = "Question " + (index + 1) + " / " + quiz.questions.size
        b.txtTypeTag.text = when (item.type) {
            QuizItem.TYPE_MULTIPLE_CHOICE -> "Multiple Choice"
            QuizItem.TYPE_SHORT_ANSWER -> "Short Answer"
            QuizItem.TYPE_FILL_BLANK -> "Fill in Blank"
            else -> "Practice"
        }

        b.txtQuestion.text = item.question
        b.txtFeedback.isVisible = false
        b.btnNext.isVisible = false

        when (item.type) {
            QuizItem.TYPE_MULTIPLE_CHOICE -> setupMultipleChoice(item)
            QuizItem.TYPE_SHORT_ANSWER -> setupTextInput(item, "Enter your answer...")
            QuizItem.TYPE_FILL_BLANK -> setupTextInput(item, "Enter the missing phrase...")
            else -> setupMultipleChoice(item)
        }
    }

    private fun setupMultipleChoice(item: QuizItem) {
        b.radioGroup.isVisible = true
        b.layoutTextInput.isVisible = false

        b.radioGroup.setOnCheckedChangeListener(null)
        b.radioGroup.removeAllViews()

        item.options.forEachIndexed { i, option ->
            b.radioGroup.addView(RadioButton(this).apply {
                text = option
                id   = i
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                setTextColor(ContextCompat.getColor(this@QuizActivity, R.color.ink))
                setPadding(8, 12, 8, 12)
            })
        }

        b.radioGroup.setOnCheckedChangeListener { _, checkedId ->
            if (answered) return@setOnCheckedChangeListener
            answered = true

            for (i in 0 until b.radioGroup.childCount) {
                b.radioGroup.getChildAt(i).isEnabled = false
            }

            val isRight = checkedId == item.answerIndex
            if (isRight) correct++

            val expectedStr = if (item.answerIndex in item.options.indices) item.options[item.answerIndex] else ""
            showFeedback(isRight, expectedStr, item.explanation)
        }
    }

    private fun setupTextInput(item: QuizItem, hintText: String) {
        b.radioGroup.isVisible = false
        b.layoutTextInput.isVisible = true

        b.tilAnswerInput.hint = hintText
        b.edtAnswerInput.setText("")
        b.edtAnswerInput.isEnabled = true
        b.btnSubmitAnswer.isEnabled = true

        b.btnSubmitAnswer.setOnClickListener {
            val userText = b.edtAnswerInput.text.toString().trim()
            if (userText.isBlank()) {
                b.tilAnswerInput.error = "Please enter your answer"
                return@setOnClickListener
            } else {
                b.tilAnswerInput.error = null
            }

            answered = true
            b.edtAnswerInput.isEnabled = false
            b.btnSubmitAnswer.isEnabled = false

            val isRight = isAnswerCorrect(userText, item.correctAnswer)
            if (isRight) correct++

            showFeedback(isRight, item.correctAnswer, item.explanation)
        }
    }

    private fun showFeedback(isRight: Boolean, correctAnswerStr: String, explanationStr: String) {
        b.txtFeedback.isVisible = true
        b.txtFeedback.text = if (isRight) {
            "Correct! " + explanationStr
        } else {
            "Incorrect. The correct answer is: " + correctAnswerStr + "\n\n" + explanationStr
        }

        b.txtFeedback.setBackgroundColor(
            ContextCompat.getColor(this, if (isRight) R.color.right_bg else R.color.wrong_bg)
        )
        b.btnNext.isVisible = true
        b.btnNext.text = if (index == quiz.questions.size - 1) "View Results" else "Next Question"
    }

    private fun isAnswerCorrect(userAnswer: String, expectedAnswer: String): Boolean {
        val cleanUser = normalizeString(userAnswer)
        val cleanExpected = normalizeString(expectedAnswer)

        if (cleanUser.isEmpty() || cleanExpected.isEmpty()) return false
        if (cleanUser == cleanExpected) return true

        val expectedOptions = cleanExpected.split(",", "/", " hoặc ", " or ")
            .map { normalizeString(it) }
            .filter { it.isNotEmpty() }

        if (expectedOptions.any { cleanUser == it }) return true

        if (cleanUser.length >= 3 && cleanExpected.contains(cleanUser)) return true
        if (cleanExpected.length >= 3 && cleanUser.contains(cleanExpected)) return true

        return false
    }

    private fun normalizeString(str: String): String {
        return str.lowercase()
            .replace(Regex("[.,?!:\\-\"']"), "")
            .replace("\\s+".toRegex(), " ")
            .trim()
    }

    private fun next() {
        if (index < quiz.questions.size - 1) {
            index++
            showQuestion()
        } else {
            finishQuiz()
        }
    }

    private fun finishQuiz() {
        val uid = authRepo.currentUid ?: return
        val total = quiz.questions.size
        val accuracy = if (total > 0) (correct * 100 / total) else 0

        lifecycleScope.launch {
            val quizId = QuizRepository(uid, this@QuizActivity).saveResult(
                QuizResult(subject = subject, total = total, correct = correct)
            )

            val gamificationRepo = com.kroos.aistudymentor.data.GamificationRepository(this@QuizActivity)
            val awardResult = gamificationRepo.recordQuizCompleted(uid, quizId, correct, total)

            val feedbackMsg = when {
                accuracy >= 80 -> "Excellent! You have a great grasp of $subject."
                accuracy >= 50 -> "Good job! Keep practicing to achieve a perfect score."
                else -> "You should review $subject and try again."
            }

            val xpMsg = if (awardResult.xpAdded > 0) "\n\n🌟 XP Reward: +${awardResult.xpAdded} XP!" else ""

            AlertDialog.Builder(this@QuizActivity)
                .setTitle("Practice Results - $subject")
                .setMessage("Correct: " + correct + " / " + total + " questions (" + accuracy + "%)\n\n" + feedbackMsg + xpMsg)
                .setPositiveButton("OK") { _, _ ->
                    setResult(RESULT_OK)
                    if (awardResult.levelUpOccurred) {
                        com.kroos.aistudymentor.ui.widget.LevelUpDialog.show(this@QuizActivity, awardResult.newLevel) {
                            finish()
                        }
                    } else {
                        finish()
                    }
                }
                .setCancelable(false)
                .show()
        }
    }
}
