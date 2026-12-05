package com.kroos.aistudymentor.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface NotificationDao {

    @Query("SELECT * FROM notifications WHERE uid = :uid ORDER BY createdAt DESC")
    suspend fun getNotificationsByUid(uid: String): List<NotificationEntity>

    @Query("SELECT COUNT(*) FROM notifications WHERE uid = :uid AND isRead = 0")
    suspend fun getUnreadCount(uid: String): Int

    @Query("SELECT EXISTS(SELECT 1 FROM notifications WHERE uid = :uid AND id = :id)")
    suspend fun hasNotification(uid: String, id: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNotification(n: NotificationEntity)

    @Query("UPDATE notifications SET isRead = 1 WHERE uid = :uid AND id = :id")
    suspend fun markAsRead(uid: String, id: String)

    @Query("UPDATE notifications SET isRead = 1 WHERE uid = :uid")
    suspend fun markAllAsRead(uid: String)

    @Query("DELETE FROM notifications WHERE uid = :uid AND id = :id")
    suspend fun deleteNotification(uid: String, id: String)

    // Weekly Summary queries
    @Query("SELECT * FROM weekly_summaries WHERE uid = :uid AND reportingPeriodKey = :periodKey LIMIT 1")
    suspend fun getWeeklySummary(uid: String, periodKey: String): WeeklySummaryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWeeklySummary(s: WeeklySummaryEntity)
}

