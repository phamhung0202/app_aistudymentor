package com.kroos.aistudymentor

import com.kroos.aistudymentor.model.AchievementDefinitions
import com.kroos.aistudymentor.model.GamificationCalculator
import org.junit.Assert.assertEquals
import org.junit.Test

class GamificationUnitTest {

    @Test
    fun testZeroXpInitialLevel() {
        val info = GamificationCalculator.getLevelInfo(0)
        assertEquals(1, info.level)
        assertEquals("Beginner", info.title)
        assertEquals(0L, info.minXp)
        assertEquals(100L, info.nextXp)
        assertEquals(0L, info.currentXp)
        assertEquals(100L, info.xpRemainingForNext)
        assertEquals(0, info.progressPercent)
    }

    @Test
    fun testLevelBoundaries() {
        val expected = listOf(
            0L to (1 to "Beginner"),
            100L to (2 to "Apprentice"),
            250L to (3 to "Explorer"),
            450L to (4 to "Scholar"),
            700L to (5 to "Expert"),
            1000L to (6 to "Master"),
            1400L to (7 to "Grandmaster"),
            1900L to (8 to "Elite"),
            2500L to (9 to "Challenger"),
            3200L to (10 to "Legend")
        )

        for ((xp, levelAndTitle) in expected) {
            val (expectedLevel, expectedTitle) = levelAndTitle
            val info = GamificationCalculator.getLevelInfo(xp)
            assertEquals("XP $xp level mismatch", expectedLevel, info.level)
            assertEquals("XP $xp title mismatch", expectedTitle, info.title)
        }
    }

    @Test
    fun testXPJustBelowAndAboveThresholds() {
        // Threshold Level 2: 100 XP
        val justBelow100 = GamificationCalculator.getLevelInfo(99)
        assertEquals(1, justBelow100.level)
        assertEquals("Beginner", justBelow100.title)
        assertEquals(1L, justBelow100.xpRemainingForNext)
        assertEquals(99, justBelow100.progressPercent)

        val at100 = GamificationCalculator.getLevelInfo(100)
        assertEquals(2, at100.level)
        assertEquals("Apprentice", at100.title)
        assertEquals(150L, at100.xpRemainingForNext)
        assertEquals(0, at100.progressPercent)

        val justAbove100 = GamificationCalculator.getLevelInfo(101)
        assertEquals(2, justAbove100.level)
        assertEquals(149L, justAbove100.xpRemainingForNext)

        // Threshold Level 3: 250 XP
        val justBelow250 = GamificationCalculator.getLevelInfo(249)
        assertEquals(2, justBelow250.level)
        assertEquals(1L, justBelow250.xpRemainingForNext)
        assertEquals(99, justBelow250.progressPercent)

        val at250 = GamificationCalculator.getLevelInfo(250)
        assertEquals(3, at250.level)
        assertEquals(200L, at250.xpRemainingForNext)
        assertEquals(0, at250.progressPercent)

        val justAbove250 = GamificationCalculator.getLevelInfo(251)
        assertEquals(3, justAbove250.level)
        assertEquals(199L, justAbove250.xpRemainingForNext)

        // Threshold Level 10: 3200 XP
        val justBelow3200 = GamificationCalculator.getLevelInfo(3199)
        assertEquals(9, justBelow3200.level)
        assertEquals(1L, justBelow3200.xpRemainingForNext)

        val at3200 = GamificationCalculator.getLevelInfo(3200)
        assertEquals(10, at3200.level)
        assertEquals(0L, at3200.xpRemainingForNext)
        assertEquals(100, at3200.progressPercent)
    }

    @Test
    fun testLargeXpReachesMaxLevel() {
        val info5k = GamificationCalculator.getLevelInfo(5000)
        assertEquals(10, info5k.level)
        assertEquals("Legend", info5k.title)
        assertEquals(0L, info5k.xpRemainingForNext)
        assertEquals(100, info5k.progressPercent)

        val info100k = GamificationCalculator.getLevelInfo(100000)
        assertEquals(10, info100k.level)
        assertEquals("Legend", info100k.title)
        assertEquals(0L, info100k.xpRemainingForNext)
        assertEquals(100, info100k.progressPercent)
    }

    @Test
    fun testNegativeXpHandledSafely() {
        val infoNeg50 = GamificationCalculator.getLevelInfo(-50)
        assertEquals(1, infoNeg50.level)
        assertEquals("Beginner", infoNeg50.title)
        assertEquals(0L, infoNeg50.currentXp)
        assertEquals(100L, infoNeg50.xpRemainingForNext)
        assertEquals(0, infoNeg50.progressPercent)

        val infoNeg1000 = GamificationCalculator.getLevelInfo(-1000)
        assertEquals(1, infoNeg1000.level)
        assertEquals(0L, infoNeg1000.currentXp)
    }

    @Test
    fun testQuizXpCalculationCorrect() {
        // 10 questions: 7 correct, 3 incorrect -> 5 + 7 - 3 = 9 XP
        assertEquals(9, GamificationCalculator.calculateQuizXp(correct = 7, total = 10))

        // 10 questions: 10 correct, 0 incorrect -> 5 + 10 - 0 = 15 XP
        assertEquals(15, GamificationCalculator.calculateQuizXp(correct = 10, total = 10))

        // 5 questions: 3 correct, 2 incorrect -> 5 + 3 - 2 = 6 XP
        assertEquals(6, GamificationCalculator.calculateQuizXp(correct = 3, total = 5))

        // 0 questions
        assertEquals(5, GamificationCalculator.calculateQuizXp(correct = 0, total = 0))
    }

    @Test
    fun testQuizXpNeverNegative() {
        // 10 questions: 1 correct, 9 incorrect -> 5 + 1 - 9 = -3 -> clamped to 0
        assertEquals(0, GamificationCalculator.calculateQuizXp(correct = 1, total = 10))

        // 10 questions: 0 correct, 10 incorrect -> 5 + 0 - 10 = -5 -> clamped to 0
        assertEquals(0, GamificationCalculator.calculateQuizXp(correct = 0, total = 10))

        // 10 questions: 2 correct, 8 incorrect -> 5 + 2 - 8 = -1 -> clamped to 0
        assertEquals(0, GamificationCalculator.calculateQuizXp(correct = 2, total = 10))
    }

    @Test
    fun testNextLevelAndProgressCalculation() {
        // Level 2 with 175 XP (min=100, next=250, range=150)
        // Progress: (175 - 100) / 150 = 75 / 150 = 50%
        // Remaining: 250 - 175 = 75 XP
        val lvl2Mid = GamificationCalculator.getLevelInfo(175)
        assertEquals(2, lvl2Mid.level)
        assertEquals(75L, lvl2Mid.xpRemainingForNext)
        assertEquals(50, lvl2Mid.progressPercent)

        // Level 5 with 850 XP (min=700, next=1000, range=300)
        // Progress: (850 - 700) / 300 = 150 / 300 = 50%
        // Remaining: 1000 - 850 = 150 XP
        val lvl5Mid = GamificationCalculator.getLevelInfo(850)
        assertEquals(5, lvl5Mid.level)
        assertEquals(150L, lvl5Mid.xpRemainingForNext)
        assertEquals(50, lvl5Mid.progressPercent)
    }

    @Test
    fun testAchievementDefinitionsCount() {
        val defs = AchievementDefinitions.getAllDefinitions()
        assertEquals(8, defs.size)
    }
}
