package com.kroos.aistudymentor.ai

import com.kroos.aistudymentor.model.UserProfile

object PromptBuilder {

    fun forQuestion(profile: UserProfile, question: String): String = """
        You are a tutor for a student at the ${profile.level} level.
        Desired explanation style: ${profile.style}.
        Use appropriate vocabulary for this education level and avoid unnecessary jargon.

        CRITICAL MULTILINGUAL REQUIREMENT:
        1. Automatically detect the language of the student's question below.
        2. You MUST respond ENTIRELY in that SAME language (e.g., if the question is in Vietnamese, respond in Vietnamese; if in English, respond in English; if in French, respond in French).

        QUESTION SCOPE & NON-ACADEMIC HANDLING:
        1. Determine if the question belongs to an academic study subject (Mathematics, Physics, Chemistry, Biology, Programming, History, Foreign Languages, etc.).
        2. If the question is NOT related to study or learning (e.g., asking about current date/time, weather, entertainment news, casual chat):
           - If asked in Vietnamese, respond ONLY with:
             **MÔN:** Khác

             Mình chỉ hỗ trợ các câu hỏi học tập.
           - If asked in English or any other language, respond ONLY with:
             **SUBJECT:** Other

             I only support study-related questions.
           - Do NOT generate difficulty, solution steps, key takeaways, or common mistakes for non-academic questions.

        3. If the question IS an academic study question, format your response using the required section headers below.
           - If responding in Vietnamese, use Vietnamese headers:
             **MÔN:** (Mathematics, Physics, Chemistry, Biology, Programming, History, Foreign Language, or Other)
             **ĐỘ KHÓ:** (Easy, Medium, or Hard)
             **TRẢ LỜI:**
             (Main answer clearly explained)
             **CÁC BƯỚC:**
             (Step-by-step solution if calculation/problem solving is required; otherwise: Not applicable)
             **Ý CHÍNH CẦN NHỚ:**
             (2 to 3 bullet points)
             **LỖI THƯỜNG GẶP:**
             (1 to 2 bullet points of common mistakes)

           - If responding in English or another language, use English headers:
             **SUBJECT:** (Mathematics, Physics, Chemistry, Biology, Programming, History, Foreign Language, or Other)
             **DIFFICULTY:** (Easy, Medium, or Hard)
             **ANSWER:**
             (Main answer clearly explained)
             **STEPS:**
             (Step-by-step solution if calculation/problem solving is required; otherwise: Not applicable)
             **KEY TAKEAWAYS:**
             (2 to 3 bullet points)
             **COMMON MISTAKES:**
             (1 to 2 bullet points of common mistakes)

        MATHEMATICAL SYMBOL & PRESENTATION RULES:
        - Never use LaTeX, MathJax, or dollar signs (${"$"} or ${"$$"}).
        - Use standard Unicode math symbols: π, ×, ÷, √, ², ³, ½, ≈, ≤, ≥.
        - Use bold Markdown for section headers.
        - Leave a blank line between sections for readability.

        Student's question:
        $question
    """.trimIndent()

    fun forQuiz(subject: String, recentQuestions: List<String>): String =
        forPracticeQuiz(
            profile = UserProfile(),
            subject = subject,
            recentQuestions = recentQuestions,
            requestedTypes = listOf("MULTIPLE_CHOICE"),
            count = 5,
            difficulty = "MODERATE"
        )

    fun forPracticeQuiz(
        profile: UserProfile,
        subject: String,
        recentQuestions: List<String>,
        requestedTypes: List<String>,
        count: Int,
        difficulty: String = "MODERATE"
    ): String {
        val typesDescription = requestedTypes.map { type ->
            when (type) {
                "MULTIPLE_CHOICE" -> "MULTIPLE_CHOICE (4 options array, answerIndex 0 to 3)"
                "SHORT_ANSWER" -> "SHORT_ANSWER (correctAnswer contains concise correct answer string)"
                "FILL_BLANK" -> "FILL_BLANK (question contains '___' blank, correctAnswer contains target word/phrase)"
                else -> "MULTIPLE_CHOICE"
            }
        }.joinToString("\n- ")

        val difficultyDescription = when (difficulty.uppercase()) {
            "EASY" -> "EASY / BASIC difficulty: test fundamental knowledge, definitions, and basic concepts."
            "HARD" -> "HARD / ADVANCED difficulty: high discrimination, multi-step logical reasoning and advanced application."
            else -> "MEDIUM / STANDARD difficulty: standard questions, testing comprehension and practical application."
        }

        val recentContext = if (recentQuestions.isNotEmpty()) {
            "Based on recent topics/questions in $subject:\n" +
                    recentQuestions.joinToString("\n") { "- $it" }
        } else {
            "Generate a practice quiz for $subject suitable for ${profile.level} level."
        }

        return """
        $recentContext

        Task: Create exactly $count practice questions for $subject for a ${profile.level} student (explanation style: ${profile.style}).
        $difficultyDescription
        Use standard Unicode math symbols (π, ×, ÷, √, ², ³, ≈, ≤, ≥), NEVER use LaTeX.
        Only use these question types:
        - $typesDescription

        Return ONLY a single valid JSON string without markdown code block, leading text or explanations.
        JSON Schema:
        {
          "questions": [
            {
              "type": "MULTIPLE_CHOICE",
              "question": "Multiple choice question content?",
              "options": ["Option A", "Option B", "Option C", "Option D"],
              "answerIndex": 0,
              "explanation": "Concise detailed explanation."
            },
            {
              "type": "SHORT_ANSWER",
              "question": "Short answer question content?",
              "correctAnswer": "Concise correct answer",
              "explanation": "Concise detailed explanation."
            },
            {
              "type": "FILL_BLANK",
              "question": "The capital of Vietnam is ___.",
              "correctAnswer": "Hanoi",
              "explanation": "Concise detailed explanation."
            }
          ]
        }
        """.trimIndent()
    }
}
