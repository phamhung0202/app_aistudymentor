package com.kroos.aistudymentor.ai

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.kroos.aistudymentor.model.QuizItem
import com.kroos.aistudymentor.model.QuizSet

object QuizParser {

    private val gson: Gson = GsonBuilder()
        .setLenient()
        .create()

    fun parse(raw: String): Result<QuizSet> = try {

        val start = raw.indexOf('{')
        val end = raw.lastIndexOf('}')
        if (start < 0 || end <= start) throw IllegalArgumentException("JSON not found in response")

        val jsonSubstring = raw.substring(start, end + 1)

        val set = gson.fromJson(jsonSubstring, QuizSet::class.java)
            ?: throw IllegalArgumentException("Empty JSON data")

        val valid = set.questions.mapNotNull { item ->
            if (item.question.isBlank()) return@mapNotNull null

            val type = item.type.ifBlank { QuizItem.TYPE_MULTIPLE_CHOICE }

            when (type) {
                QuizItem.TYPE_MULTIPLE_CHOICE -> {
                    if (item.options.isNotEmpty() && item.answerIndex in item.options.indices) {
                        item.copy(type = QuizItem.TYPE_MULTIPLE_CHOICE)
                    } else null
                }
                QuizItem.TYPE_SHORT_ANSWER -> {
                    if (item.correctAnswer.isNotBlank()) {
                        item.copy(type = QuizItem.TYPE_SHORT_ANSWER)
                    } else null
                }
                QuizItem.TYPE_FILL_BLANK -> {
                    if (item.correctAnswer.isNotBlank()) {
                        val formattedQuestion = if (item.question.contains("___")) {
                            item.question
                        } else {
                            "${item.question} ___"
                        }
                        item.copy(type = QuizItem.TYPE_FILL_BLANK, question = formattedQuestion)
                    } else null
                }
                else -> null
            }
        }

        if (valid.isEmpty()) Result.failure(AiException("AI returned a practice set with no valid questions."))
        else Result.success(QuizSet(valid))

    } catch (e: Exception) {
        Result.failure(AiException("Unable to read practice quiz data: ${e.message}"))
    }
}
