package com.kroos.aistudymentor.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "xp_transactions")
data class XpTransactionEntity(
    @PrimaryKey val id: String,
    val uid: String,
    val amount: Int,
    val type: String, // "ASK", "REVIEW", "QUIZ"
    val createdAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = true
)

@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey val id: String, // format: "${uid}_${achievementId}"
    val uid: String,
    val achievementId: String,
    val unlockedAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = true
)

@Entity(tableName = "user_activity_days")
data class UserActivityDayEntity(
    @PrimaryKey val id: String, // format: "${uid}_${dateStr}"
    val uid: String,
    val dateStr: String, // format: "YYYY-MM-DD"
    val createdAt: Long = System.currentTimeMillis(),
    val isSynced: Boolean = true
)

