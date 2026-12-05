package com.kroos.aistudymentor.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey val id: String,
    val uid: String,
    val category: String, // "STUDY_REMINDER", "MOTIVATION", "WEEKLY_SUMMARY", "LEVEL_UP"
    val title: String,
    val description: String,
    val createdAt: Long = System.currentTimeMillis(),
    val isRead: Boolean = false,
    val targetId: String = "",
    val extraDataJson: String = ""
)

@Entity(tableName = "weekly_summaries")
data class WeeklySummaryEntity(
    @PrimaryKey val id: String, // format: "${uid}_${reportingPeriodKey}"
    val uid: String,
    val reportingPeriodKey: String, // "2025-W10"
    val periodLabel: String, // "03/03/2025 - 09/03/2025"
    val questionsAsked: Int,
    val topSubject: String,
    val quizzesCompleted: Int,
    val avgAccuracy: Int,
    val correctCount: Int,
    val incorrectCount: Int,
    val createdAt: Long = System.currentTimeMillis()
)

