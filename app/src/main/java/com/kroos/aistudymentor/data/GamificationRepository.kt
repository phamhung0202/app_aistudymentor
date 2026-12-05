package com.kroos.aistudymentor.data

import android.content.Context
import com.kroos.aistudymentor.db.AchievementEntity
import com.kroos.aistudymentor.db.AppDatabase
import com.kroos.aistudymentor.db.UserActivityDayEntity
import com.kroos.aistudymentor.db.XpTransactionEntity
import com.kroos.aistudymentor.model.Achievement
import com.kroos.aistudymentor.model.AchievementDefinitions
import com.kroos.aistudymentor.model.GamificationCalculator
import com.kroos.aistudymentor.model.LevelInfo
import com.kroos.aistudymentor.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AwardXpResult(
    val xpAdded: Int,
    val newTotalXp: Long,
    val levelUpOccurred: Boolean,
    val oldLevel: LevelInfo,
    val newLevel: LevelInfo,
    val newlyUnlockedAchievements: List<Achievement> = emptyList()
)

data class UserGamificationData(
    val totalXp: Long,
    val levelInfo: LevelInfo,
    val achievements: List<Achievement>
)

class GamificationRepository(
    private val context: Context
) {
    private val db = AppDatabase.getInstance(context)
    private val dao = db.gamificationDao()
    private val profileDao = db.userProfileDao()
    private val questionDao = db.questionDao()
    private val quizDao = db.quizDao()
    private val firestore = FirebaseFirestore.getInstance()

    private val authRepo = AuthRepository(context)

    suspend fun getGamificationData(uid: String): UserGamificationData = withContext(Dispatchers.IO) {
        val userProfile = profileDao.getByUid(uid)?.toUserProfile() ?: authRepo.profile() ?: UserProfile(uid = uid)
        val levelInfo = GamificationCalculator.getLevelInfo(userProfile.xp)
        val achievements = evaluateAchievements(uid)

        UserGamificationData(
            totalXp = userProfile.xp,
            levelInfo = levelInfo,
            achievements = achievements
        )
    }

    suspend fun recordQuestionAsked(uid: String, questionId: String): AwardXpResult = withContext(Dispatchers.IO) {
        val txId = "ASK_$questionId"
        return@withContext awardXp(uid, txId, 2, "ASK")
    }

    suspend fun recordAnswerReview(uid: String, questionId: String): AwardXpResult = withContext(Dispatchers.IO) {
        val txId = "REVIEW_$questionId"
        return@withContext awardXp(uid, txId, 1, "REVIEW")
    }

    suspend fun recordQuizCompleted(
        uid: String,
        quizId: String,
        correct: Int,
        total: Int
    ): AwardXpResult = withContext(Dispatchers.IO) {
        val awardedXp = GamificationCalculator.calculateQuizXp(correct, total)

        val txId = "QUIZ_$quizId"
        return@withContext awardXp(uid, txId, awardedXp, "QUIZ")
    }

    suspend fun awardXp(
        uid: String,
        txId: String,
        amount: Int,
        type: String
    ): AwardXpResult = withContext(Dispatchers.IO) {
        val profileEntity = profileDao.getByUid(uid)
        val currentProfile = profileEntity?.toUserProfile() ?: authRepo.profile() ?: UserProfile(uid = uid)
        val oldTotalXp = currentProfile.xp
        val oldLevelInfo = GamificationCalculator.getLevelInfo(oldTotalXp)

        if (dao.hasTransaction(uid, txId)) {
            val achievements = evaluateAchievements(uid)
            return@withContext AwardXpResult(
                xpAdded = 0,
                newTotalXp = oldTotalXp,
                levelUpOccurred = false,
                oldLevel = oldLevelInfo,
                newLevel = oldLevelInfo,
                newlyUnlockedAchievements = emptyList()
            )
        }

        // Insert XP Transaction
        dao.insertTransaction(
            XpTransactionEntity(
                id = txId,
                uid = uid,
                amount = amount,
                type = type,
                createdAt = System.currentTimeMillis()
            )
        )

        // Record Activity Day
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val dayId = "${uid}_$todayStr"
        dao.insertActivityDay(
            UserActivityDayEntity(
                id = dayId,
                uid = uid,
                dateStr = todayStr
            )
        )

        val newTotalXp = oldTotalXp + amount
        val newLevelInfo = GamificationCalculator.getLevelInfo(newTotalXp)
        val levelUpOccurred = newLevelInfo.level > oldLevelInfo.level

        if (levelUpOccurred) {
            val notifRepo = NotificationRepository(context)
            for (lvl in (oldLevelInfo.level + 1)..newLevelInfo.level) {
                val lvlInfo = GamificationCalculator.getLevelInfo(GamificationCalculator.LEVEL_THRESHOLDS[lvl - 1])
                notifRepo.createLevelUpNotification(
                    uid = uid,
                    newLevel = lvl,
                    rankTitle = lvlInfo.title,
                    totalXp = newTotalXp,
                    frameResId = lvlInfo.frameResId
                )
            }
        }

        // Update local Room profile XP
        val updatedProfile = currentProfile.copy(xp = newTotalXp)
        profileDao.upsert(com.kroos.aistudymentor.db.UserProfileEntity.fromUserProfile(updatedProfile, isSynced = true))

        // Update Firestore profile XP
        try {
            firestore.collection("users").document(uid)
                .update("xp", newTotalXp)
                .await()
        } catch (e: Exception) {
            // Updated in Room, will sync later
        }

        // Evaluate achievements
        val newlyUnlocked = checkAndUnlockAchievements(uid)
        val allAchievements = evaluateAchievements(uid)

        return@withContext AwardXpResult(
            xpAdded = amount,
            newTotalXp = newTotalXp,
            levelUpOccurred = levelUpOccurred,
            oldLevel = oldLevelInfo,
            newLevel = newLevelInfo,
            newlyUnlockedAchievements = newlyUnlocked
        )
    }

    private suspend fun checkAndUnlockAchievements(uid: String): List<Achievement> = withContext(Dispatchers.IO) {
        val allDefs = AchievementDefinitions.getAllDefinitions()
        val existingDbAchievements = dao.getAchievements(uid).associateBy { it.achievementId }

        val questions = questionDao.getRecentByUid(uid, 500)
        val quizzes = quizDao.getAllByUid(uid)
        val transactions = dao.getXpTransactions(uid)
        val activityDays = dao.getActivityDays(uid)

        val reviewTxCount = transactions.count { it.type == "REVIEW" }
        val uniqueSubjectsCount = (questions.map { it.subject } + quizzes.map { it.subject })
            .filter { it.isNotBlank() }
            .distinct().size

        val newlyUnlocked = mutableListOf<Achievement>()

        allDefs.forEach { def ->
            val isAlreadyUnlocked = existingDbAchievements.containsKey(def.id)
            if (!isAlreadyUnlocked) {
                var isSatisfied = false
                when (def.id) {
                    AchievementDefinitions.FIRST_QUESTION -> isSatisfied = questions.isNotEmpty()
                    AchievementDefinitions.CURIOUS_LEARNER -> isSatisfied = questions.size >= 10
                    AchievementDefinitions.ACTIVE_REVIEWER -> isSatisfied = reviewTxCount >= 10
                    AchievementDefinitions.FIRST_QUIZ -> isSatisfied = quizzes.isNotEmpty()
                    AchievementDefinitions.QUIZ_ENTHUSIAST -> isSatisfied = quizzes.size >= 5
                    AchievementDefinitions.PERFECT_SCORE -> isSatisfied = quizzes.any { it.total > 0 && it.correct == it.total }
                    AchievementDefinitions.CONSISTENT_LEARNER -> isSatisfied = activityDays.size >= 7
                    AchievementDefinitions.SUBJECT_EXPLORER -> isSatisfied = uniqueSubjectsCount >= 5
                }

                if (isSatisfied) {
                    val unlockedAt = System.currentTimeMillis()
                    val entity = AchievementEntity(
                        id = "${uid}_${def.id}",
                        uid = uid,
                        achievementId = def.id,
                        unlockedAt = unlockedAt
                    )
                    dao.upsertAchievement(entity)
                    newlyUnlocked.add(def.copy(isUnlocked = true, unlockedAt = unlockedAt, currentProgress = def.maxProgress))
                }
            }
        }
        return@withContext newlyUnlocked
    }

    suspend fun evaluateAchievements(uid: String): List<Achievement> = withContext(Dispatchers.IO) {
        val allDefs = AchievementDefinitions.getAllDefinitions()
        val existingDbAchievements = dao.getAchievements(uid).associateBy { it.achievementId }

        val questions = questionDao.getRecentByUid(uid, 500)
        val quizzes = quizDao.getAllByUid(uid)
        val transactions = dao.getXpTransactions(uid)
        val activityDays = dao.getActivityDays(uid)

        val reviewTxCount = transactions.count { it.type == "REVIEW" }
        val uniqueSubjectsCount = (questions.map { it.subject } + quizzes.map { it.subject })
            .filter { it.isNotBlank() }
            .distinct().size

        allDefs.map { def ->
            val dbEntity = existingDbAchievements[def.id]
            val isUnlocked = dbEntity != null
            val unlockedAt = dbEntity?.unlockedAt

            val currentProgress = when (def.id) {
                AchievementDefinitions.FIRST_QUESTION -> questions.size.coerceAtMost(1)
                AchievementDefinitions.CURIOUS_LEARNER -> questions.size.coerceAtMost(10)
                AchievementDefinitions.ACTIVE_REVIEWER -> reviewTxCount.coerceAtMost(10)
                AchievementDefinitions.FIRST_QUIZ -> quizzes.size.coerceAtMost(1)
                AchievementDefinitions.QUIZ_ENTHUSIAST -> quizzes.size.coerceAtMost(5)
                AchievementDefinitions.PERFECT_SCORE -> if (quizzes.any { it.total > 0 && it.correct == it.total }) 1 else 0
                AchievementDefinitions.CONSISTENT_LEARNER -> activityDays.size.coerceAtMost(7)
                AchievementDefinitions.SUBJECT_EXPLORER -> uniqueSubjectsCount.coerceAtMost(5)
                else -> 0
            }

            def.copy(
                isUnlocked = isUnlocked,
                unlockedAt = unlockedAt,
                currentProgress = if (isUnlocked) def.maxProgress else currentProgress
            )
        }
    }
}

