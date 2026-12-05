package com.kroos.aistudymentor

import com.kroos.aistudymentor.ai.AiRepository
import com.kroos.aistudymentor.model.UserProfile
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiApiUnitTest {

    @Test
    fun testAskTextQuestion() = runBlocking {
        val repo = AiRepository()
        val profile = UserProfile(level = "Lớp 10", style = "Chi tiết")
        var result = repo.ask(profile, "Giải thích định lý Pythagore và cho một ví dụ.")

        if (result.isFailure) {
            delay(1000)
            result = repo.ask(profile, "Giải thích định lý Pythagore và cho một ví dụ.")
        }

        assertTrue("Expected success, but got failure: ${result.exceptionOrNull()?.message}", result.isSuccess)
        val answer = result.getOrNull()
        assertNotNull("Answer should not be null", answer)
        assertTrue("Answer full text should contain MÔN", answer!!.full.contains("MÔN"))
    }

    @Test
    fun testGeneratePracticeQuiz() = runBlocking {
        val repo = AiRepository()
        val profile = UserProfile(level = "Lớp 10", style = "Chi tiết")
        var result = repo.generatePracticeQuiz(
            profile = profile,
            subject = "Toán",
            recent = emptyList(),
            types = listOf("MULTIPLE_CHOICE"),
            count = 3,
            difficulty = "MODERATE"
        )

        if (result.isFailure) {
            delay(1500)
            result = repo.generatePracticeQuiz(
                profile = profile,
                subject = "Toán",
                recent = emptyList(),
                types = listOf("MULTIPLE_CHOICE"),
                count = 3,
                difficulty = "MODERATE"
            )
        }

        assertTrue("Expected quiz success, but got: ${result.exceptionOrNull()?.message}", result.isSuccess)
        val quiz = result.getOrNull()
        assertNotNull("Quiz should not be null", quiz)
        assertTrue("Quiz questions should not be empty", quiz!!.questions.isNotEmpty())
    }
}
