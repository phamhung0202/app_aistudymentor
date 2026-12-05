package com.kroos.aistudymentor.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.kroos.aistudymentor.model.QuizResult

@Entity(tableName = "quizzes")
data class QuizResultEntity(
    @PrimaryKey val id: String,
    val uid: String,
    val subject: String,
    val total: Int,
    val correct: Int,
    val createdAt: Long,
    val isSynced: Boolean = true
) {
    fun toQuizResult() = QuizResult(
        id = id,
        subject = subject,
        total = total,
        correct = correct,
        createdAt = createdAt
    )

    companion object {
        fun fromQuizResult(r: QuizResult, uid: String, isSynced: Boolean = true) = QuizResultEntity(
            id = r.id,
            uid = uid,
            subject = r.subject,
            total = r.total,
            correct = r.correct,
            createdAt = r.createdAt,
            isSynced = isSynced
        )
    }
}
