package com.kroos.aistudymentor.model

data class SubjectProgress(
    val subject: String,
    val questionsAsked: Int = 0,
    val quizzesCompleted: Int = 0,
    val quizCorrect: Int = 0,
    val quizIncorrect: Int = 0,
    val quizAccuracy: Int = -1
)

data class Progress(
    val totalQuestions: Int = 0,
    val totalQuizzes: Int = 0,
    val subjectStats: List<SubjectProgress> = emptyList(),
    val bookmarked: Int = 0,
    val daysActive: Int = 0
)

object ProgressCalculator {

    fun compute(questions: List<Question>, quizzes: List<QuizResult>): Progress {

        val knownSubjects = (questions.map { it.subject } + quizzes.map { it.subject })
            .filter { it.isNotBlank() && !it.equals("Khác", ignoreCase = true) && !it.equals("Other", ignoreCase = true) }
            .distinct()

        val subjectStats = knownSubjects.map { subject ->
            val qCount = questions.count { it.subject.equals(subject, ignoreCase = true) }
            val subjectQuizzes = quizzes.filter { it.subject.equals(subject, ignoreCase = true) }
            val quizCount = subjectQuizzes.size
            val correct = subjectQuizzes.sumOf { it.correct }
            val totalAns = subjectQuizzes.sumOf { it.total }
            val incorrect = (totalAns - correct).coerceAtLeast(0)
            val accuracy = if (totalAns == 0) -1 else (correct * 100 / totalAns)

            SubjectProgress(
                subject = subject,
                questionsAsked = qCount,
                quizzesCompleted = quizCount,
                quizCorrect = correct,
                quizIncorrect = incorrect,
                quizAccuracy = accuracy
            )
        }.sortedByDescending { it.questionsAsked + it.quizzesCompleted }.toMutableList()

        val otherQuestionsCount = questions.count { q ->
            q.subject.isBlank() ||
            q.subject.equals("Khác", ignoreCase = true) ||
            q.subject.equals("Other", ignoreCase = true) ||
            !knownSubjects.any { it.equals(q.subject, ignoreCase = true) }
        }

        if (otherQuestionsCount > 0) {
            subjectStats.add(
                SubjectProgress(
                    subject = "Other",
                    questionsAsked = otherQuestionsCount,
                    quizzesCompleted = 0,
                    quizCorrect = 0,
                    quizIncorrect = 0,
                    quizAccuracy = -1
                )
            )
        }

        val days = questions
            .map { it.createdAt / (24L * 60 * 60 * 1000) }
            .distinct().size

        return Progress(
            totalQuestions = questions.size,
            totalQuizzes   = quizzes.size,
            subjectStats   = subjectStats,
            bookmarked     = questions.count { it.bookmarked },
            daysActive     = days
        )
    }

    fun insights(p: Progress): List<String> {
        val out = mutableListOf<String>()

        val validStats = p.subjectStats.filter { !it.subject.equals("Khác", ignoreCase = true) && !it.subject.equals("Other", ignoreCase = true) }

        validStats.firstOrNull()?.let { top ->
            if (top.questionsAsked >= 1) {
                out += "Subject ${top.subject}: You study this subject most frequently with ${top.questionsAsked} questions asked."
            }
        }

        validStats.forEach { stat ->
            if (stat.quizzesCompleted > 0) {
                when {
                    stat.quizAccuracy >= 80 ->
                        out += "Subject ${stat.subject}: Excellent practice results (${stat.quizAccuracy}% accuracy)."
                    stat.quizAccuracy in 50..79 ->
                        out += "Subject ${stat.subject}: Completed ${stat.quizzesCompleted} practice sessions with ${stat.quizAccuracy}% accuracy."
                    stat.quizAccuracy >= 0 ->
                        out += "Subject ${stat.subject}: Current accuracy is ${stat.quizAccuracy}%. Consider spending more time reviewing this subject."
                }
            } else if (stat.questionsAsked >= 2) {
                out += "Subject ${stat.subject}: No practice completed yet. Try 'Practice with AI'!"
            }
        }

        if (p.bookmarked > 0) {
            out += "You have bookmarked ${p.bookmarked} key questions for review."
        }

        if (p.daysActive >= 2) {
            out += "You have maintained study habits across ${p.daysActive} different days. Keep up the momentum!"
        }

        return out
    }
}
