package com.kroos.aistudymentor.data

import android.content.Context
import com.kroos.aistudymentor.db.AppDatabase
import com.kroos.aistudymentor.db.NotificationEntity
import com.kroos.aistudymentor.db.WeeklySummaryEntity
import com.kroos.aistudymentor.model.GamificationCalculator
import com.kroos.aistudymentor.util.AnswerFormatter
import com.kroos.aistudymentor.util.SystemNotificationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class NotificationModel(
    val id: String,
    val uid: String,
    val category: String,
    val categoryLabel: String,
    val title: String,
    val description: String,
    val createdAt: Long,
    val isRead: Boolean,
    val targetId: String,
    val extraDataJson: String
)

class NotificationRepository(
    private val context: Context
) {
    private val db = AppDatabase.getInstance(context)
    private val dao = db.notificationDao()
    private val questionDao = db.questionDao()
    private val quizDao = db.quizDao()
    private val gamificationDao = db.gamificationDao()

    suspend fun getNotifications(uid: String): List<NotificationModel> = withContext(Dispatchers.IO) {

        checkStudyReviewReminders(uid)
        checkMotivationalMessages(uid)

        val entities = dao.getNotificationsByUid(uid)
        return@withContext entities.map { it.toModel() }
    }

    suspend fun getUnreadCount(uid: String): Int = withContext(Dispatchers.IO) {
        return@withContext dao.getUnreadCount(uid)
    }

    suspend fun markAsRead(uid: String, id: String) = withContext(Dispatchers.IO) {
        dao.markAsRead(uid, id)
    }

    suspend fun markAllAsRead(uid: String) = withContext(Dispatchers.IO) {
        dao.markAllAsRead(uid)
    }

    suspend fun deleteNotification(uid: String, id: String) = withContext(Dispatchers.IO) {
        dao.deleteNotification(uid, id)
    }

    suspend fun createNotification(
        uid: String,
        id: String,
        category: String,
        title: String,
        description: String,
        targetId: String = "",
        extraDataJson: String = ""
    ): Boolean = withContext(Dispatchers.IO) {
        if (dao.hasNotification(uid, id)) return@withContext false

        if (!NotificationPrefs.isCategoryEnabled(context, category)) return@withContext false

        val entity = NotificationEntity(
            id = id,
            uid = uid,
            category = category,
            title = title,
            description = description,
            createdAt = System.currentTimeMillis(),
            isRead = false,
            targetId = targetId,
            extraDataJson = extraDataJson
        )
        dao.upsertNotification(entity)

        SystemNotificationHelper.sendSystemNotification(
            context = context,
            notificationIdStr = id,
            category = category,
            title = title,
            description = description,
            targetId = targetId
        )

        return@withContext true
    }

    // Category 1: Study Review Reminders (3 days after bookmarking)
    suspend fun checkStudyReviewReminders(uid: String) = withContext(Dispatchers.IO) {
        val questions = questionDao.getRecentByUid(uid, 100)
        val bookmarkedQuestions = questions.filter { it.bookmarked }
        val now = System.currentTimeMillis()
        val threeDaysMs = 3 * 24 * 60 * 60 * 1000L

        for (q in bookmarkedQuestions) {
            if (now - q.createdAt >= threeDaysMs) {
                val hasReviewed = gamificationDao.hasTransaction(uid, "REVIEW_${q.id}")
                if (!hasReviewed) {
                    val notifId = "REMINDER_${q.id}"
                    val cleanSubjectStr = AnswerFormatter.sanitizeSubject(q.subject)
                    val subjectStr = if (cleanSubjectStr.isNotBlank()) cleanSubjectStr else "study subject"
                    createNotification(
                        uid = uid,
                        id = notifId,
                        category = NotificationPrefs.CATEGORY_STUDY_REMINDER,
                        title = "Time to Review!",
                        description = "You saved an answer for $subjectStr. Revisit it now to solidify your knowledge.",
                        targetId = q.id
                    )
                }
            }
        }
    }

    // Category 2: Motivational Messages
    suspend fun checkMotivationalMessages(uid: String) = withContext(Dispatchers.IO) {
        val quizzes = quizDao.getAllByUid(uid)
        val now = System.currentTimeMillis()
        val oneWeekMs = 7 * 24 * 60 * 60 * 1000L

        val quizzesThisWeek = quizzes.filter { now - it.createdAt <= oneWeekMs }
        if (quizzesThisWeek.size >= 5) {
            val weekKey = SimpleDateFormat("yyyy_ww", Locale.getDefault()).format(Date())
            val notifId = "MOTIVATION_5QUIZZES_$weekKey"
            createNotification(
                uid = uid,
                id = notifId,
                category = NotificationPrefs.CATEGORY_MOTIVATION,
                title = "Great Progress!",
                description = "You completed 5 Quiz practices this week. Keep up the great study momentum!",
                targetId = "quiz"
            )
        }

        if (quizzes.size >= 10) {
            val notifId = "MOTIVATION_10QUIZZES"
            createNotification(
                uid = uid,
                id = notifId,
                category = NotificationPrefs.CATEGORY_MOTIVATION,
                title = "Congratulations! 10 Quiz Milestone",
                description = "You persistently completed 10 Quiz practice sessions. Keep leveling up your knowledge!",
                targetId = "quiz"
            )
        }
    }

    // Category 3: Weekly Learning Summaries
    suspend fun generateWeeklySummary(uid: String, periodKeyOverride: String? = null): WeeklySummaryEntity? = withContext(Dispatchers.IO) {
        val cal = Calendar.getInstance(Locale.getDefault())
        cal.firstDayOfWeek = Calendar.MONDAY

        val periodKey: String
        val startTimeMs: Long
        val endTimeMs: Long
        val periodLabel: String

        if (periodKeyOverride != null) {
            periodKey = periodKeyOverride
            startTimeMs = System.currentTimeMillis() - (7 * 24 * 60 * 60 * 1000L)
            endTimeMs = System.currentTimeMillis()
            periodLabel = "Past Week"
        } else {
            // Set to previous week's Monday
            cal.add(Calendar.WEEK_OF_YEAR, -1)
            cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            startTimeMs = cal.timeInMillis

            val startDate = cal.time

            // Set to previous week's Sunday
            cal.add(Calendar.DAY_OF_WEEK, 6)
            cal.set(Calendar.HOUR_OF_DAY, 23)
            cal.set(Calendar.MINUTE, 59)
            cal.set(Calendar.SECOND, 59)
            cal.set(Calendar.MILLISECOND, 999)
            endTimeMs = cal.timeInMillis

            val endDate = cal.time

            val year = cal.get(Calendar.YEAR)
            val weekNum = cal.get(Calendar.WEEK_OF_YEAR)
            periodKey = String.format("%d-W%02d", year, weekNum)

            val dateFormat = SimpleDateFormat("MM/dd/yyyy", Locale.getDefault())
            periodLabel = "${dateFormat.format(startDate)} - ${dateFormat.format(endDate)}"
        }

        // Duplicate prevention
        val existingSummary = dao.getWeeklySummary(uid, periodKey)
        if (existingSummary != null) return@withContext existingSummary

        val allQuestions = questionDao.getRecentByUid(uid, 500)
        val questionsInPeriod = allQuestions.filter { it.createdAt in startTimeMs..endTimeMs }

        val allQuizzes = quizDao.getAllByUid(uid)
        val quizzesInPeriod = allQuizzes.filter { it.createdAt in startTimeMs..endTimeMs }

        // Skip generating summary if there was no activity
        if (questionsInPeriod.isEmpty() && quizzesInPeriod.isEmpty()) return@withContext null

        val questionsAsked = questionsInPeriod.size
        val rawTopSubject = questionsInPeriod.groupBy { it.subject }
            .maxByOrNull { it.value.size }?.key?.ifBlank { "Math" } ?: "Math"
        val topSubject = AnswerFormatter.sanitizeSubject(rawTopSubject)

        val quizzesCompleted = quizzesInPeriod.size
        val totalQuestions = quizzesInPeriod.sumOf { it.total }
        val correctCount = quizzesInPeriod.sumOf { it.correct }
        val incorrectCount = (totalQuestions - correctCount).coerceAtLeast(0)
        val avgAccuracy = if (totalQuestions > 0) (correctCount * 100 / totalQuestions) else 0

        val summaryEntity = WeeklySummaryEntity(
            id = "${uid}_$periodKey",
            uid = uid,
            reportingPeriodKey = periodKey,
            periodLabel = periodLabel,
            questionsAsked = questionsAsked,
            topSubject = topSubject,
            quizzesCompleted = quizzesCompleted,
            avgAccuracy = avgAccuracy,
            correctCount = correctCount,
            incorrectCount = incorrectCount,
            createdAt = System.currentTimeMillis()
        )

        dao.upsertWeeklySummary(summaryEntity)

        val notifId = "WEEKLY_$periodKey"
        val notifDesc = "$questionsAsked AI questions, $quizzesCompleted Quiz practices ($avgAccuracy% accuracy). Top subject: $topSubject."

        createNotification(
            uid = uid,
            id = notifId,
            category = NotificationPrefs.CATEGORY_WEEKLY_SUMMARY,
            title = "This Week's Learning Summary",
            description = notifDesc,
            targetId = periodKey
        )

        return@withContext summaryEntity
    }

    // Category 4: Level-Up Notifications
    suspend fun createLevelUpNotification(
        uid: String,
        newLevel: Int,
        rankTitle: String,
        totalXp: Long,
        frameResId: Int
    ) = withContext(Dispatchers.IO) {
        val notifId = "LEVELUP_LEVEL_$newLevel"

        val jsonObj = JSONObject().apply {
            put("level", newLevel)
            put("rankTitle", rankTitle)
            put("totalXp", totalXp)
            put("frameResId", frameResId)
        }

        createNotification(
            uid = uid,
            id = notifId,
            category = NotificationPrefs.CATEGORY_LEVEL_UP,
            title = "Congratulations! Level Up",
            description = "You reached Level $newLevel – $rankTitle and unlocked a new avatar frame!",
            targetId = newLevel.toString(),
            extraDataJson = jsonObj.toString()
        )
    }

    suspend fun getWeeklySummary(uid: String, periodKey: String): WeeklySummaryEntity? = withContext(Dispatchers.IO) {
        return@withContext dao.getWeeklySummary(uid, periodKey)
    }

    private fun NotificationEntity.toModel(): NotificationModel {
        val categoryLabelStr = when (category) {
            NotificationPrefs.CATEGORY_STUDY_REMINDER -> "Study Reminder"
            NotificationPrefs.CATEGORY_MOTIVATION -> "Motivational Message"
            NotificationPrefs.CATEGORY_WEEKLY_SUMMARY -> "Weekly Summary"
            NotificationPrefs.CATEGORY_LEVEL_UP -> "Avatar Frame Unlocked"
            else -> "Notification"
        }

        return NotificationModel(
            id = id,
            uid = uid,
            category = category,
            categoryLabel = categoryLabelStr,
            title = title,
            description = description,
            createdAt = createdAt,
            isRead = isRead,
            targetId = targetId,
            extraDataJson = extraDataJson
        )
    }
}
