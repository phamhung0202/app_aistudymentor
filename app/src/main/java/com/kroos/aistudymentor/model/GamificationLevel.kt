package com.kroos.aistudymentor.model

import com.kroos.aistudymentor.R

data class LevelInfo(
    val level: Int,
    val title: String,
    val currentXp: Long,
    val minXp: Long,
    val nextXp: Long,
    val frameResId: Int,
    val progressPercent: Int,
    val xpRemainingForNext: Long
)

object GamificationCalculator {

    val LEVEL_THRESHOLDS = listOf(
        0L,    // Level 1: Beginner
        100L,  // Level 2: Apprentice
        250L,  // Level 3: Explorer
        450L,  // Level 4: Scholar
        700L,  // Level 5: Expert
        1000L, // Level 6: Master
        1400L, // Level 7: Grandmaster
        1900L, // Level 8: Elite
        2500L, // Level 9: Challenger
        3200L  // Level 10: Legend
    )

    val LEVEL_TITLES = listOf(
        "Beginner",
        "Apprentice",
        "Explorer",
        "Scholar",
        "Expert",
        "Master",
        "Grandmaster",
        "Elite",
        "Challenger",
        "Legend"
    )

    val FRAME_RESOURCES = listOf(
        R.drawable.avatar_frame_level_1,
        R.drawable.avatar_frame_level_2,
        R.drawable.avatar_frame_level_3,
        R.drawable.avatar_frame_level_4,
        R.drawable.avatar_frame_level_5,
        R.drawable.avatar_frame_level_6,
        R.drawable.avatar_frame_level_7,
        R.drawable.avatar_frame_level_8,
        R.drawable.avatar_frame_level_9,
        R.drawable.avatar_frame_level_10
    )

    fun getLevelInfo(totalXp: Long): LevelInfo {
        val xp = maxOf(0L, totalXp)
        var lvl = 1
        for (i in 0 until LEVEL_THRESHOLDS.size) {
            if (xp >= LEVEL_THRESHOLDS[i]) {
                lvl = i + 1
            } else {
                break
            }
        }

        val minXp = LEVEL_THRESHOLDS[lvl - 1]
        val nextXp = if (lvl < 10) LEVEL_THRESHOLDS[lvl] else LEVEL_THRESHOLDS[9]
        val title = LEVEL_TITLES[lvl - 1]
        val frameResId = FRAME_RESOURCES[lvl - 1]

        val progressPercent = if (lvl == 10) {
            100
        } else {
            val range = nextXp - minXp
            if (range > 0) {
                (((xp - minXp).toDouble() / range) * 100).toInt().coerceIn(0, 100)
            } else 100
        }

        val xpRemainingForNext = if (lvl == 10) 0L else (nextXp - xp)

        return LevelInfo(
            level = lvl,
            title = title,
            currentXp = xp,
            minXp = minXp,
            nextXp = nextXp,
            frameResId = frameResId,
            progressPercent = progressPercent,
            xpRemainingForNext = xpRemainingForNext
        )
    }

    fun calculateQuizXp(correct: Int, total: Int): Int {
        val incorrect = (total - correct).coerceAtLeast(0)
        return (5 + correct - incorrect).coerceAtLeast(0)
    }

    fun getFrameDrawableRes(level: Int): Int {
        val clampedLevel = level.coerceIn(1, 10)
        return FRAME_RESOURCES[clampedLevel - 1]
    }
}
