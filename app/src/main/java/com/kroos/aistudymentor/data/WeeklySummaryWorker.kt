package com.kroos.aistudymentor.data

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.google.firebase.auth.FirebaseAuth
import java.util.Calendar
import java.util.concurrent.TimeUnit

class WeeklySummaryWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid != null) {
            try {
                val repo = NotificationRepository(applicationContext)
                repo.generateWeeklySummary(uid)
            } catch (e: Exception) {
                // Retry if failed
            }
        }

        // Schedule next Monday 8:00 AM execution
        scheduleNextWeeklySummary(applicationContext)

        return Result.success()
    }

    companion object {
        const val WORK_NAME = "WeeklySummaryWorkerJob"

        fun scheduleNextWeeklySummary(context: Context) {
            val cal = Calendar.getInstance()
            val now = cal.timeInMillis

            cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
            cal.set(Calendar.HOUR_OF_DAY, 8)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)

            if (cal.timeInMillis <= now) {
                cal.add(Calendar.WEEK_OF_YEAR, 1)
            }

            val initialDelayMs = cal.timeInMillis - now

            val workRequest = OneTimeWorkRequestBuilder<WeeklySummaryWorker>()
                .setInitialDelay(initialDelayMs, TimeUnit.MILLISECONDS)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                WORK_NAME,
                ExistingWorkPolicy.KEEP,
                workRequest
            )
        }
    }
}

