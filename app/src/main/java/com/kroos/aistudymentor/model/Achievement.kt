package com.kroos.aistudymentor.model

import com.kroos.aistudymentor.R

data class Achievement(
    val id: String,
    val title: String,
    val description: String,
    val iconResId: Int,
    val isUnlocked: Boolean = false,
    val unlockedAt: Long? = null,
    val currentProgress: Int = 0,
    val maxProgress: Int = 1
)

object AchievementDefinitions {

    const val FIRST_QUESTION = "FIRST_QUESTION"
    const val CURIOUS_LEARNER = "CURIOUS_LEARNER"
    const val ACTIVE_REVIEWER = "ACTIVE_REVIEWER"
    const val FIRST_QUIZ = "FIRST_QUIZ"
    const val QUIZ_ENTHUSIAST = "QUIZ_ENTHUSIAST"
    const val PERFECT_SCORE = "PERFECT_SCORE"
    const val CONSISTENT_LEARNER = "CONSISTENT_LEARNER"
    const val SUBJECT_EXPLORER = "SUBJECT_EXPLORER"

    fun getAllDefinitions(): List<Achievement> = listOf(
        Achievement(
            id = FIRST_QUESTION,
            title = "First Step",
            description = "Successfully sent your first question to AI tutor",
            iconResId = R.drawable.ic_badge_question,
            maxProgress = 1
        ),
        Achievement(
            id = CURIOUS_LEARNER,
            title = "Curious Learner",
            description = "Asked 10 questions to AI tutor",
            iconResId = R.drawable.ic_badge_question,
            maxProgress = 10
        ),
        Achievement(
            id = ACTIVE_REVIEWER,
            title = "Active Reviewer",
            description = "Reviewed 10 different AI answers in History",
            iconResId = R.drawable.ic_badge_reviewer,
            maxProgress = 10
        ),
        Achievement(
            id = FIRST_QUIZ,
            title = "First Practice",
            description = "Completed 1 Quiz practice session",
            iconResId = R.drawable.ic_badge_quiz,
            maxProgress = 1
        ),
        Achievement(
            id = QUIZ_ENTHUSIAST,
            title = "Quiz Enthusiast",
            description = "Completed 5 Quiz practice sessions",
            iconResId = R.drawable.ic_badge_quiz,
            maxProgress = 5
        ),
        Achievement(
            id = PERFECT_SCORE,
            title = "Perfect Score",
            description = "Completed a Quiz session with 100% accuracy",
            iconResId = R.drawable.ic_badge_perfect,
            maxProgress = 1
        ),
        Achievement(
            id = CONSISTENT_LEARNER,
            title = "Consistent Learner",
            description = "Studied on 7 different days",
            iconResId = R.drawable.ic_badge_calendar,
            maxProgress = 7
        ),
        Achievement(
            id = SUBJECT_EXPLORER,
            title = "Subject Explorer",
            description = "Studied across 5 different subjects",
            iconResId = R.drawable.ic_badge_subject,
            maxProgress = 5
        )
    )
}
