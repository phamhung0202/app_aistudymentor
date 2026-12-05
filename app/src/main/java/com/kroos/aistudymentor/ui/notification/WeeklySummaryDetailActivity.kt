package com.kroos.aistudymentor.ui.notification

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.kroos.aistudymentor.data.AuthRepository
import com.kroos.aistudymentor.data.NotificationRepository
import com.kroos.aistudymentor.databinding.ActivityWeeklySummaryDetailBinding
import com.kroos.aistudymentor.util.AnswerFormatter
import com.kroos.aistudymentor.util.StatusBarUtils
import kotlinx.coroutines.launch

class WeeklySummaryDetailActivity : AppCompatActivity() {

    private lateinit var b: ActivityWeeklySummaryDetailBinding
    private lateinit var authRepo: AuthRepository
    private lateinit var notificationRepo: NotificationRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        StatusBarUtils.setupStatusBar(this, isLightBackground = true)
        b = ActivityWeeklySummaryDetailBinding.inflate(layoutInflater)
        setContentView(b.root)

        androidx.core.view.ViewCompat.setOnApplyWindowInsetsListener(b.rootWeeklySummary) { _, insets ->
            val statusBarInset = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.statusBars())
            val navBarInset = insets.getInsets(androidx.core.view.WindowInsetsCompat.Type.navigationBars())
            val density = resources.displayMetrics.density
            b.rootWeeklySummary.setPadding(
                b.rootWeeklySummary.paddingLeft,
                statusBarInset.top + (16 * density).toInt(),
                b.rootWeeklySummary.paddingRight,
                navBarInset.bottom + (16 * density).toInt()
            )
            insets
        }

        title = "Weekly Learning Report"

        authRepo = AuthRepository(this)
        notificationRepo = NotificationRepository(this)

        val periodKey = intent.getStringExtra("extra_period_key").orEmpty()

        b.btnClose.setOnClickListener { finish() }

        loadSummary(periodKey)
    }

    private fun loadSummary(periodKey: String) {
        val uid = authRepo.currentUid ?: return
        lifecycleScope.launch {
            var summary = if (periodKey.isNotBlank()) {
                notificationRepo.getWeeklySummary(uid, periodKey)
            } else null

            if (summary == null) {
                summary = notificationRepo.generateWeeklySummary(uid, periodKeyOverride = if (periodKey.isBlank()) "current" else periodKey)
            }

            if (summary != null) {
                b.txtPeriodLabel.text = summary.periodLabel
                b.txtQuestionsCount.text = "AI Questions Asked: ${summary.questionsAsked}"
                val cleanTopSubject = AnswerFormatter.sanitizeSubject(summary.topSubject)
                b.txtTopSubject.text = "Top Subject: $cleanTopSubject"
                b.txtQuizzesCount.text = "Quiz Practices Completed: ${summary.quizzesCompleted}"
                b.txtAccuracy.text = "Average Accuracy: ${summary.avgAccuracy}%"
                b.txtCorrectIncorrect.text = "Correct / Incorrect: ${summary.correctCount} correct / ${summary.incorrectCount} incorrect"

                b.txtAdvice.text = when {
                    summary.avgAccuracy >= 80 -> "Excellent study results! You are maintaining a very high practice performance."
                    summary.avgAccuracy >= 50 -> "Good job! Continue asking AI questions in topics you want to strengthen."
                    else -> "Keep up daily question habits and quiz practice to boost your performance in the new week!"
                }
            } else {
                b.txtPeriodLabel.text = "Recent Week"
                b.txtQuestionsCount.text = "Not enough study data available for this week."
            }
        }
    }
}
