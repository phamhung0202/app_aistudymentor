package com.kroos.aistudymentor.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface GamificationDao {

    @Query("SELECT * FROM xp_transactions WHERE uid = :uid ORDER BY createdAt DESC")
    suspend fun getXpTransactions(uid: String): List<XpTransactionEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM xp_transactions WHERE uid = :uid AND id = :txId)")
    suspend fun hasTransaction(uid: String, txId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTransaction(tx: XpTransactionEntity): Long

    @Query("SELECT * FROM achievements WHERE uid = :uid")
    suspend fun getAchievements(uid: String): List<AchievementEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAchievement(a: AchievementEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAchievements(list: List<AchievementEntity>)

    @Query("SELECT * FROM user_activity_days WHERE uid = :uid")
    suspend fun getActivityDays(uid: String): List<UserActivityDayEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertActivityDay(day: UserActivityDayEntity)

    @Query("SELECT * FROM xp_transactions WHERE isSynced = 0")
    suspend fun getUnsyncedTransactions(): List<XpTransactionEntity>

    @Query("SELECT * FROM achievements WHERE isSynced = 0")
    suspend fun getUnsyncedAchievements(): List<AchievementEntity>
}

