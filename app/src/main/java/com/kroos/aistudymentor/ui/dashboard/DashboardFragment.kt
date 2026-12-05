package com.kroos.aistudymentor.ui.dashboard

import android.os.Bundle
import android.util.TypedValue
import android.view.View
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.transition.TransitionManager
import com.kroos.aistudymentor.R
import com.kroos.aistudymentor.data.AuthRepository
import com.kroos.aistudymentor.data.GamificationRepository
import com.kroos.aistudymentor.data.QuestionRepository
import com.kroos.aistudymentor.data.QuizRepository
import com.kroos.aistudymentor.databinding.FragmentDashboardBinding
import com.kroos.aistudymentor.databinding.ItemSubjectStatBinding
import com.kroos.aistudymentor.model.GamificationCalculator
import com.kroos.aistudymentor.model.Progress
import com.kroos.aistudymentor.model.ProgressCalculator
import com.kroos.aistudymentor.util.AnswerFormatter
import com.kroos.aistudymentor.util.AvatarStorageHelper
import kotlinx.coroutines.launch

class DashboardFragment : Fragment(R.layout.fragment_dashboard) {

    private var _b: FragmentDashboardBinding? = null
    private val b get() = _b!!

    private lateinit var authRepo: AuthRepository
    private lateinit var gamificationRepo: GamificationRepository

    private var availableSubjects: List<String> = emptyList()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _b = FragmentDashboardBinding.bind(view)

        authRepo = AuthRepository(requireContext())
        gamificationRepo = GamificationRepository(requireContext())

        b.layoutInsightHeader.setOnClickListener {
            _b?.layoutDashboardRoot?.let { root ->
                TransitionManager.beginDelayedTransition(root)
            }
            val isCurrentlyVisible = b.insightContainer.isVisible
            b.insightContainer.isVisible = !isCurrentlyVisible
        }
    }

    override fun onResume() {
        super.onResume()
        if (_b != null) load()
    }

    private fun load() {
        val uid = authRepo.currentUid ?: return

        viewLifecycleOwner.lifecycleScope.launch {
            val gData = gamificationRepo.getGamificationData(uid)
            renderGamification(gData)

            val avatarPath = AvatarStorageHelper.getAvatarPath(requireContext(), uid)
            b.avatarProgress.setAvatarImage(avatarPath)

            val questions = QuestionRepository(uid, requireContext()).recent()
            val quizzes = QuizRepository(uid, requireContext()).all()
            val p = ProgressCalculator.compute(questions, quizzes)

            availableSubjects = p.subjectStats.map { it.subject }.filter { !it.equals("Khác", ignoreCase = true) && !it.equals("Other", ignoreCase = true) }
            render(p)
        }
    }

    private fun renderGamification(gData: com.kroos.aistudymentor.data.UserGamificationData) {
        val lvlInfo = gData.levelInfo
        b.avatarProgress.setLevel(lvlInfo.level)
        b.txtRankName.text = "Level ${lvlInfo.level} - ${lvlInfo.title}"
        b.txtTotalXp.text = "${gData.totalXp} XP Earned"
        b.progressBarXp.progress = lvlInfo.progressPercent

        if (lvlInfo.level == 10) {
            b.txtNextLevelRemaining.text = "Max level reached!"
        } else {
            val nextTitle = GamificationCalculator.LEVEL_TITLES[lvlInfo.level]
            b.txtNextLevelRemaining.text = "${lvlInfo.xpRemainingForNext} XP remaining to reach Level ${lvlInfo.level + 1} - $nextTitle"
        }
    }

    private fun render(p: Progress) {
        renderSubjectStats(p)
        renderInsights(p)
    }

    private fun renderSubjectStats(p: Progress) {
        b.subjectStatsContainer.removeAllViews()
        if (p.subjectStats.isEmpty()) {
            b.txtEmptyStats.isVisible = true
            return
        }
        b.txtEmptyStats.isVisible = false

        p.subjectStats.forEach { stat ->
            val row = ItemSubjectStatBinding.inflate(layoutInflater, b.subjectStatsContainer, false)
            val cleanSubjectName = AnswerFormatter.sanitizeSubject(stat.subject)
            row.txtSubjectName.text = cleanSubjectName

            if (cleanSubjectName.equals("Other", ignoreCase = true) || cleanSubjectName.equals("Khác", ignoreCase = true)) {
                row.txtStatAccuracy.isVisible = false
                row.txtStatQuestions.isVisible = true
                row.txtStatQuizzes.isVisible = false
                row.txtStatCorrectIncorrect.isVisible = false

                row.txtStatQuestions.text = "Total Questions Asked: ${stat.questionsAsked}"
            } else {
                row.txtStatAccuracy.isVisible = true
                row.txtStatQuestions.isVisible = true
                row.txtStatQuizzes.isVisible = true
                row.txtStatCorrectIncorrect.isVisible = true

                // Row 1: Accuracy percentage
                if (stat.quizzesCompleted > 0) {
                    row.txtStatAccuracy.text = "Accuracy: ${stat.quizAccuracy}%"
                } else {
                    row.txtStatAccuracy.text = "Accuracy: No practice completed"
                }

                // Row 2: Total questions asked
                row.txtStatQuestions.text = "Questions Asked: ${stat.questionsAsked}"

                // Row 3: Completed practice exercises
                row.txtStatQuizzes.text = "Practice Sessions: ${stat.quizzesCompleted}"

                // Row 4: Correct and incorrect answers
                if (stat.quizzesCompleted > 0) {
                    row.txtStatCorrectIncorrect.text = "Correct / Incorrect: ${stat.quizCorrect} / ${stat.quizIncorrect}"
                } else {
                    row.txtStatCorrectIncorrect.text = "Correct / Incorrect: --"
                }
            }

            row.layoutSubjectHeader.setOnClickListener {
                _b?.subjectStatsContainer?.let { container ->
                    TransitionManager.beginDelayedTransition(container)
                }
                val isDetailsVisible = row.layoutDetails.isVisible
                row.layoutDetails.isVisible = !isDetailsVisible
            }

            b.subjectStatsContainer.addView(row.root)
        }
    }

    private fun renderInsights(p: Progress) {
        b.insightContainer.removeAllViews()

        ProgressCalculator.insights(p).forEach { line ->
            b.insightContainer.addView(TextView(requireContext()).apply {
                text = "• $line"
                setPadding(0, dp(6), 0, dp(6))
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                setLineSpacing(0f, 1.25f)
                setTextColor(resources.getColor(R.color.ink, null))
            })
        }
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    override fun onDestroyView() {
        super.onDestroyView()
        _b = null
    }
}
