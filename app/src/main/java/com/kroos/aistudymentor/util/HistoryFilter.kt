package com.kroos.aistudymentor.util

import com.kroos.aistudymentor.model.Question

object HistoryFilter {

    /**
     * Filters a list of history questions based on query term, optional subject filter,
     * and bookmark filter.
     */
    fun filter(
        questions: List<Question>,
        query: String,
        subjectFilter: String? = null,
        onlyBookmarked: Boolean = false
    ): List<Question> {
        val term = Hashing.normalize(query)

        return questions.filter { q ->
            val matchText = term.isEmpty() ||
                    Hashing.normalize(q.text).contains(term) ||
                    Hashing.normalize(q.answer).contains(term)
            val matchSubject = (subjectFilter == null) || (q.subject == subjectFilter)
            val matchMark = !onlyBookmarked || q.bookmarked
            matchText && matchSubject && matchMark
        }
    }
}
