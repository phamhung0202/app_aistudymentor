package com.kroos.aistudymentor.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.kroos.aistudymentor.R
import com.kroos.aistudymentor.data.NotificationPrefs
import com.kroos.aistudymentor.ui.MainActivity

object SystemNotificationHelper {

    private const val CHANNEL_STUDY_REMINDERS = "channel_study_reminders"
    private const val CHANNEL_MOTIVATION = "channel_motivation"
    private const val CHANNEL_WEEKLY_SUMMARIES = "channel_weekly_summaries"
    private const val CHANNEL_LEVEL_UP = "channel_level_up"

    fun initChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val chReminders = NotificationChannel(
                CHANNEL_STUDY_REMINDERS,
                "Study Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply { description = "Reminders to review saved study questions" }

            val chMotivation = NotificationChannel(
                CHANNEL_MOTIVATION,
                "Motivational Messages",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply { description = "Encouraging messages to maintain study habits" }

            val chWeekly = NotificationChannel(
                CHANNEL_WEEKLY_SUMMARIES,
                "Weekly Learning Summaries",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply { description = "Weekly learning progress report" }

            val chLevelUp = NotificationChannel(
                CHANNEL_LEVEL_UP,
                "Avatar Frame Unlocks",
                NotificationManager.IMPORTANCE_HIGH
            ).apply { description = "Level-up alerts and avatar frame unlock notifications" }

            manager.createNotificationChannel(chReminders)
            manager.createNotificationChannel(chMotivation)
            manager.createNotificationChannel(chWeekly)
            manager.createNotificationChannel(chLevelUp)
        }
    }

    fun sendSystemNotification(
        context: Context,
        notificationIdStr: String,
        category: String,
        title: String,
        description: String,
        targetId: String = ""
    ) {
        initChannels(context)

        if (!NotificationPrefs.isCategoryEnabled(context, category)) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ActivityCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                return
            }
        }

        val channelId = when (category) {
            NotificationPrefs.CATEGORY_STUDY_REMINDER -> CHANNEL_STUDY_REMINDERS
            NotificationPrefs.CATEGORY_MOTIVATION -> CHANNEL_MOTIVATION
            NotificationPrefs.CATEGORY_WEEKLY_SUMMARY -> CHANNEL_WEEKLY_SUMMARIES
            NotificationPrefs.CATEGORY_LEVEL_UP -> CHANNEL_LEVEL_UP
            else -> CHANNEL_STUDY_REMINDERS
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("extra_notification_id", notificationIdStr)
            putExtra("extra_category", category)
            putExtra("extra_target_id", targetId)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationIdStr.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_badge_question)
            .setContentTitle(title)
            .setContentText(description)
            .setStyle(NotificationCompat.BigTextStyle().bigText(description))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        try {
            NotificationManagerCompat.from(context)
                .notify(notificationIdStr.hashCode(), builder.build())
        } catch (e: Exception) {
            // Ignore permission/notification exceptions
        }
    }
}
