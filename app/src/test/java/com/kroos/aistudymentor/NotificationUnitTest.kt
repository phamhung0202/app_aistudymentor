package com.kroos.aistudymentor

import com.kroos.aistudymentor.data.NotificationPrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class NotificationUnitTest {

    @Test
    fun testNotificationCategories() {
        assertEquals("STUDY_REMINDER", NotificationPrefs.CATEGORY_STUDY_REMINDER)
        assertEquals("MOTIVATION", NotificationPrefs.CATEGORY_MOTIVATION)
        assertEquals("WEEKLY_SUMMARY", NotificationPrefs.CATEGORY_WEEKLY_SUMMARY)
        assertEquals("LEVEL_UP", NotificationPrefs.CATEGORY_LEVEL_UP)
    }

    @Test
    fun testWeeklyPeriodKeyFormat() {
        val cal = Calendar.getInstance(Locale.getDefault())
        cal.firstDayOfWeek = Calendar.MONDAY
        cal.set(2025, Calendar.MARCH, 10) // 10/03/2025

        val year = cal.get(Calendar.YEAR)
        val weekNum = cal.get(Calendar.WEEK_OF_YEAR)
        val periodKey = String.format("%d-W%02d", year, weekNum)

        assertTrue(periodKey.startsWith("2025-W"))
    }

    @Test
    fun testWeeklyDateRangeFormat() {
        val cal = Calendar.getInstance(Locale.getDefault())
        cal.firstDayOfWeek = Calendar.MONDAY
        cal.set(2025, Calendar.MARCH, 3, 0, 0, 0)
        val startDate = cal.time

        cal.add(Calendar.DAY_OF_WEEK, 6)
        val endDate = cal.time

        val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        val periodLabel = "${dateFormat.format(startDate)} - ${dateFormat.format(endDate)}"

        assertEquals("03/03/2025 - 09/03/2025", periodLabel)
    }
}

