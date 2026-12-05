package com.kroos.aistudymentor.data

import android.content.Context
import android.content.SharedPreferences

object NotificationPrefs {

    private const val PREFS_NAME = "ai_study_mentor_notification_prefs"

    const val CATEGORY_STUDY_REMINDER = "STUDY_REMINDER"
    const val CATEGORY_MOTIVATION = "MOTIVATION"
    const val CATEGORY_WEEKLY_SUMMARY = "WEEKLY_SUMMARY"
    const val CATEGORY_LEVEL_UP = "LEVEL_UP"

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun isCategoryEnabled(context: Context, category: String): Boolean {
        return getPrefs(context).getBoolean("pref_$category", true)
    }

    fun setCategoryEnabled(context: Context, category: String, enabled: Boolean) {
        getPrefs(context).edit().putBoolean("pref_$category", enabled).apply()
    }
}

