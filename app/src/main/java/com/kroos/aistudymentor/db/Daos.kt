package com.kroos.aistudymentor.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface QuestionDao {
    @Query("SELECT * FROM questions WHERE uid = :uid ORDER BY createdAt DESC LIMIT :limit")
    suspend fun getRecentByUid(uid: String, limit: Long = 100): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE uid = :uid AND hash = :hash LIMIT 1")
    suspend fun findByHash(uid: String, hash: String): QuestionEntity?

    @Query("SELECT * FROM questions WHERE uid = :uid AND id = :id LIMIT 1")
    suspend fun findById(uid: String, id: String): QuestionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(q: QuestionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(list: List<QuestionEntity>)

    @Query("UPDATE questions SET bookmarked = :value, isSynced = :isSynced WHERE id = :id AND uid = :uid")
    suspend fun updateBookmark(uid: String, id: String, value: Boolean, isSynced: Boolean = true)

    @Query("SELECT * FROM questions WHERE isSynced = 0")
    suspend fun getUnsynced(): List<QuestionEntity>
}

@Dao
interface QuizDao {
    @Query("SELECT * FROM quizzes WHERE uid = :uid ORDER BY createdAt DESC")
    suspend fun getAllByUid(uid: String): List<QuizResultEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(r: QuizResultEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(list: List<QuizResultEntity>)

    @Query("SELECT * FROM quizzes WHERE isSynced = 0")
    suspend fun getUnsynced(): List<QuizResultEntity>
}

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profiles WHERE uid = :uid LIMIT 1")
    suspend fun getByUid(uid: String): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(p: UserProfileEntity)

    @Query("SELECT * FROM user_profiles WHERE isSynced = 0")
    suspend fun getUnsynced(): List<UserProfileEntity>
}
