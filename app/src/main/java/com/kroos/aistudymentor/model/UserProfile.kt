package com.kroos.aistudymentor.model

import java.util.Calendar

data class UserProfile(
    val uid: String = "",
    val email: String = "",
    val name: String = "",
    val level: String = "High School",
    val subjects: List<String> = emptyList(),
    val style: String = "Step-by-step",
    val xp: Long = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val dob: String = "",
    val phoneNumber: String = "",
    val bio: String = "",
    val avatarPath: String = ""
) {
    val age: Int?
        get() {
            if (dob.isBlank()) return null
            return try {
                val parts = if (dob.contains("-")) dob.split("-") else dob.split("/")
                if (parts.size < 3) return null
                val year = if (parts[0].length == 4) parts[0].toInt() else parts[2].toInt()
                val month = if (parts[0].length == 4) parts[1].toInt() else parts[1].toInt()
                val day = if (parts[0].length == 4) parts[2].toInt() else parts[0].toInt()

                val today = Calendar.getInstance()
                var computedAge = today.get(Calendar.YEAR) - year
                val currentMonth = today.get(Calendar.MONTH) + 1
                val currentDay = today.get(Calendar.DAY_OF_MONTH)

                if (currentMonth < month || (currentMonth == month && currentDay < day)) {
                    computedAge--
                }
                if (computedAge in 0..120) computedAge else null
            } catch (e: Exception) {
                null
            }
        }
}
