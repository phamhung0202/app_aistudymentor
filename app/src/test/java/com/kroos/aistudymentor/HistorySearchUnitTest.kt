package com.kroos.aistudymentor

import com.kroos.aistudymentor.model.Question
import com.kroos.aistudymentor.util.HistoryFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HistorySearchUnitTest {

    private val sampleQuestions = listOf(
        Question(
            id = "q1",
            text = "What is the derivative of x^2?",
            subject = "Math",
            answer = "The derivative is 2x using the power rule.",
            bookmarked = true
        ),
        Question(
            id = "q2",
            text = "Explain Newton's Second Law of Motion",
            subject = "Physics",
            answer = "Force equals mass times acceleration (F = m * a).",
            bookmarked = false
        ),
        Question(
            id = "q3",
            text = "Giải bài toán hình học về tam giác vuông",
            subject = "Math",
            answer = "Sử dụng định lý Pitago: a^2 + b^2 = c^2.",
            bookmarked = true
        ),
        Question(
            id = "q4",
            text = "Write a Python function for binary search",
            subject = "Programming",
            answer = "def binary_search(arr, target): ...",
            bookmarked = false
        )
    )

    @Test
    fun testSearchMatchingKeywordReturnsResult() {
        // Search in text
        val resultText = HistoryFilter.filter(sampleQuestions, query = "derivative")
        assertEquals(1, resultText.size)
        assertEquals("q1", resultText[0].id)

        // Search in answer
        val resultAnswer = HistoryFilter.filter(sampleQuestions, query = "acceleration")
        assertEquals(1, resultAnswer.size)
        assertEquals("q2", resultAnswer[0].id)
    }

    @Test
    fun testSearchNonMatchingKeywordReturnsEmpty() {
        val result = HistoryFilter.filter(sampleQuestions, query = "quantum electrodynamics")
        assertTrue(result.isEmpty())
    }

    @Test
    fun testSearchEmptyKeywordReturnsAll() {
        val resultEmpty = HistoryFilter.filter(sampleQuestions, query = "")
        assertEquals(sampleQuestions.size, resultEmpty.size)

        val resultSpacesOnly = HistoryFilter.filter(sampleQuestions, query = "   ")
        assertEquals(sampleQuestions.size, resultSpacesOnly.size)
    }

    @Test
    fun testCaseInsensitiveSearch() {
        val uppercase = HistoryFilter.filter(sampleQuestions, query = "DERIVATIVE")
        assertEquals(1, uppercase.size)
        assertEquals("q1", uppercase[0].id)

        val mixedCase = HistoryFilter.filter(sampleQuestions, query = "pYtHoN")
        assertEquals(1, mixedCase.size)
        assertEquals("q4", mixedCase[0].id)
    }

    @Test
    fun testPartialKeywordAndDiacriticsSearch() {
        // Partial keyword
        val partial = HistoryFilter.filter(sampleQuestions, query = "bin")
        assertEquals(1, partial.size)
        assertEquals("q4", partial[0].id)

        // Diacritics / Accent search: "toan" matches "Giải bài toán..."
        val diacriticsUnaccented = HistoryFilter.filter(sampleQuestions, query = "toan")
        assertEquals(1, diacriticsUnaccented.size)
        assertEquals("q3", diacriticsUnaccented[0].id)

        val diacriticsAccented = HistoryFilter.filter(sampleQuestions, query = "toán")
        assertEquals(1, diacriticsAccented.size)
        assertEquals("q3", diacriticsAccented[0].id)
    }

    @Test
    fun testSearchOnEmptyHistoryReturnsEmpty() {
        val result = HistoryFilter.filter(questions = emptyList(), query = "math")
        assertTrue(result.isEmpty())
    }

    @Test
    fun testSearchWithLeadingTrailingWhitespace() {
        val result = HistoryFilter.filter(sampleQuestions, query = "  Newton  ")
        assertEquals(1, result.size)
        assertEquals("q2", result[0].id)
    }

    @Test
    fun testSearchWithSubjectAndBookmarkFilters() {
        // Filter by subject "Math" with empty query
        val mathOnly = HistoryFilter.filter(sampleQuestions, query = "", subjectFilter = "Math")
        assertEquals(2, mathOnly.size)
        assertTrue(mathOnly.all { it.subject == "Math" })

        // Filter by bookmarked only
        val bookmarkedOnly = HistoryFilter.filter(sampleQuestions, query = "", onlyBookmarked = true)
        assertEquals(2, bookmarkedOnly.size)
        assertTrue(bookmarkedOnly.all { it.bookmarked })

        // Filter by query "derivative" AND bookmarked only
        val combined = HistoryFilter.filter(sampleQuestions, query = "derivative", onlyBookmarked = true)
        assertEquals(1, combined.size)
        assertEquals("q1", combined[0].id)
    }
}
