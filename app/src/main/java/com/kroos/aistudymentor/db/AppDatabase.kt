package com.kroos.aistudymentor.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        QuestionEntity::class,
        QuizResultEntity::class,
        UserProfileEntity::class,
        XpTransactionEntity::class,
        AchievementEntity::class,
        UserActivityDayEntity::class,
        NotificationEntity::class,
        WeeklySummaryEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun questionDao(): QuestionDao
    abstract fun quizDao(): QuizDao
    abstract fun userProfileDao(): UserProfileDao
    abstract fun gamificationDao(): GamificationDao
    abstract fun notificationDao(): NotificationDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `user_profiles` ADD COLUMN `name` TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `xp_transactions` (" +
                            "`id` TEXT NOT NULL, " +
                            "`uid` TEXT NOT NULL, " +
                            "`amount` INTEGER NOT NULL, " +
                            "`type` TEXT NOT NULL, " +
                            "`createdAt` INTEGER NOT NULL, " +
                            "`isSynced` INTEGER NOT NULL, " +
                            "PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `achievements` (" +
                            "`id` TEXT NOT NULL, " +
                            "`uid` TEXT NOT NULL, " +
                            "`achievementId` TEXT NOT NULL, " +
                            "`unlockedAt` INTEGER NOT NULL, " +
                            "`isSynced` INTEGER NOT NULL, " +
                            "PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `user_activity_days` (" +
                            "`id` TEXT NOT NULL, " +
                            "`uid` TEXT NOT NULL, " +
                            "`dateStr` TEXT NOT NULL, " +
                            "`createdAt` INTEGER NOT NULL, " +
                            "`isSynced` INTEGER NOT NULL, " +
                            "PRIMARY KEY(`id`))"
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `notifications` (" +
                            "`id` TEXT NOT NULL, " +
                            "`uid` TEXT NOT NULL, " +
                            "`category` TEXT NOT NULL, " +
                            "`title` TEXT NOT NULL, " +
                            "`description` TEXT NOT NULL, " +
                            "`createdAt` INTEGER NOT NULL, " +
                            "`isRead` INTEGER NOT NULL, " +
                            "`targetId` TEXT NOT NULL, " +
                            "`extraDataJson` TEXT NOT NULL, " +
                            "PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `weekly_summaries` (" +
                            "`id` TEXT NOT NULL, " +
                            "`uid` TEXT NOT NULL, " +
                            "`reportingPeriodKey` TEXT NOT NULL, " +
                            "`periodLabel` TEXT NOT NULL, " +
                            "`questionsAsked` INTEGER NOT NULL, " +
                            "`topSubject` TEXT NOT NULL, " +
                            "`quizzesCompleted` INTEGER NOT NULL, " +
                            "`avgAccuracy` INTEGER NOT NULL, " +
                            "`correctCount` INTEGER NOT NULL, " +
                            "`incorrectCount` INTEGER NOT NULL, " +
                            "`createdAt` INTEGER NOT NULL, " +
                            "PRIMARY KEY(`id`))"
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `user_profiles` ADD COLUMN `avatarPath` TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "app_database"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
