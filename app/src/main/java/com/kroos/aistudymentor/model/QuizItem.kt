package com.kroos.aistudymentor.model

data class QuizSet(val questions: List<QuizItem> = emptyList())

data class QuizItem(
    val type: String = TYPE_MULTIPLE_CHOICE,
    val question: String = "",
    val options: List<String> = emptyList(),
    val answerIndex: Int = 0,
    val correctAnswer: String = "",
    val explanation: String = ""
) {
    companion object {
        const val TYPE_MULTIPLE_CHOICE = "MULTIPLE_CHOICE"
        const val TYPE_SHORT_ANSWER = "SHORT_ANSWER"
        const val TYPE_FILL_BLANK = "FILL_BLANK"
    }
}

