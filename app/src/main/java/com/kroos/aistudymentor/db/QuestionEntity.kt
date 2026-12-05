package com.kroos.aistudymentor.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.kroos.aistudymentor.model.Question

@Entity(tableName = "questions")
data class QuestionEntity(
    @PrimaryKey val id: String,
    val uid: String,
    val text: String,
    val subject: String,
    val answer: String,
    val imageUrl: String?,
    val hash: String,
    val bookmarked: Boolean,
    val createdAt: Long,
    val isSynced: Boolean = true
) {
    fun toQuestion() = Question(
        id = id,
        text = text,
        subject = subject,
        answer = answer,
        imageUrl = imageUrl,
        hash = hash,
        bookmarked = bookmarked,
        createdAt = createdAt
    )

    companion object {
        fun fromQuestion(q: Question, uid: String, isSynced: Boolean = true) = QuestionEntity(
            id = q.id,
            uid = uid,
            text = q.text,
            subject = q.subject,
            answer = q.answer,
            imageUrl = q.imageUrl,
            hash = q.hash,
            bookmarked = q.bookmarked,
            createdAt = q.createdAt,
            isSynced = isSynced
        )
    }
}
