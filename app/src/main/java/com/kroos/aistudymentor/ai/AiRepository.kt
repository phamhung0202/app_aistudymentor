package com.kroos.aistudymentor.ai

import android.content.Context
import android.net.Uri
import android.util.Log
import com.google.gson.Gson
import com.kroos.aistudymentor.BuildConfig
import com.kroos.aistudymentor.model.QuizSet
import com.kroos.aistudymentor.model.UserProfile
import com.kroos.aistudymentor.network.AiClient
import com.kroos.aistudymentor.network.Content
import com.kroos.aistudymentor.network.GeminiErrorDetails
import com.kroos.aistudymentor.network.GeminiErrorResponse
import com.kroos.aistudymentor.network.GeminiRequest
import com.kroos.aistudymentor.network.GeminiResponse
import com.kroos.aistudymentor.network.GenerationConfig
import com.kroos.aistudymentor.network.InlineData
import com.kroos.aistudymentor.network.Part
import com.kroos.aistudymentor.util.AnswerFormatter
import com.kroos.aistudymentor.util.ImageUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException

class AiRepository {

    private val gson = Gson()
    private val tag = "GeminiApi"

    private object Logger {
        fun d(tag: String, msg: String) {
            try { Log.d(tag, msg) } catch (_: Throwable) { println("[$tag] $msg") }
        }
        fun w(tag: String, msg: String) {
            try { Log.w(tag, msg) } catch (_: Throwable) { println("[$tag] $msg") }
        }
        fun e(tag: String, msg: String, tr: Throwable? = null) {
            try {
                if (tr != null) Log.e(tag, msg, tr) else Log.e(tag, msg)
            } catch (_: Throwable) {
                println("[$tag] ERROR: $msg ${tr?.message ?: ""}")
            }
        }
    }

    suspend fun ask(profile: UserProfile, question: String): Result<AiAnswer> =
        withContext(Dispatchers.IO) {
            val body = GeminiRequest(
                contents = listOf(
                    Content(parts = listOf(
                        Part(text = PromptBuilder.forQuestion(profile, question))
                    ))
                ),
                generationConfig = GenerationConfig()
            )

            executeWithFallback("text_question", body) { rawText ->
                parse(rawText)
            }
        }

    suspend fun askWithImage(
        context: Context,
        profile: UserProfile,
        question: String,
        imageUri: Uri
    ): Result<AiAnswer> = withContext(Dispatchers.IO) {
        try {
            val bytes = ImageUtils.readScaledJpeg(context, imageUri)
            Logger.d("AiCost", "Anh sau khi nen: ${bytes.size / 1024} KB")

            val promptText = PromptBuilder.forQuestion(
                profile,
                question.ifBlank { "Hãy đọc đề bài trong ảnh và giải giúp mình." }
            )

            val body = GeminiRequest(
                contents = listOf(
                    Content(parts = listOf(
                        Part(text = promptText),
                        Part(inlineData = InlineData(
                            mimeType = "image/jpeg",
                            data = ImageUtils.toBase64(bytes)
                        ))
                    ))
                ),
                generationConfig = GenerationConfig()
            )

            executeWithFallback("image_question", body) { rawText ->
                parse(rawText)
            }
        } catch (e: Exception) {
            Logger.e(tag, "Lỗi chuẩn bị ảnh trước khi gửi API: ${e.message}", e)
            Result.failure(AiException("Không thể xử lý hình ảnh: ${e.message ?: "Lỗi không xác định"}"))
        }
    }

    suspend fun generateQuiz(subject: String, recent: List<String>): Result<QuizSet> =
        generatePracticeQuiz(
            profile = UserProfile(),
            subject = subject,
            recent = recent,
            types = listOf("MULTIPLE_CHOICE"),
            count = 5
        )

    suspend fun generatePracticeQuiz(
        profile: UserProfile,
        subject: String,
        recent: List<String>,
        types: List<String>,
        count: Int,
        difficulty: String = "MODERATE"
    ): Result<QuizSet> =
        withContext(Dispatchers.IO) {
            val prompt = PromptBuilder.forPracticeQuiz(
                profile = profile,
                subject = subject,
                recentQuestions = recent,
                requestedTypes = types,
                count = count,
                difficulty = difficulty
            )

            val body = GeminiRequest(
                contents = listOf(
                    Content(parts = listOf(
                        Part(text = prompt)
                    ))
                ),
                generationConfig = GenerationConfig(temperature = 0.7f, maxOutputTokens = 3000)
            )

            executeWithFallback("quiz_generation", body) { rawText ->
                QuizParser.parse(rawText).getOrThrow()
            }
        }

    private suspend fun <T> executeWithFallback(
        opName: String,
        body: GeminiRequest,
        transform: (String) -> T
    ): Result<T> {
        val modelsToTry = listOf(AiClient.MODEL, AiClient.FALLBACK_MODEL).distinct()
        var lastException: Throwable? = null

        for ((index, modelName) in modelsToTry.withIndex()) {
            val startTime = System.currentTimeMillis()
            Logger.d(tag, "[$opName] Đang gửi yêu cầu tới mô hình $modelName...")

            try {
                val res = AiClient.api.generate(
                    model = modelName,
                    apiKey = BuildConfig.GEMINI_API_KEY,
                    body = body
                )
                val durationMs = System.currentTimeMillis() - startTime

                if (res.isSuccessful) {
                    val rawText = extractContentText(res.body())
                    if (rawText.isNullOrBlank()) {
                        val finishReason = res.body()?.candidates?.firstOrNull()?.finishReason
                        val msg = "AI không trả lời được câu này${if (finishReason != null) " ($finishReason)" else ""}. Thử diễn đạt lại."
                        Logger.w(tag, "[$opName] Mô hình $modelName phản hồi rỗng. Duration: ${durationMs}ms, finishReason: $finishReason")
                        return Result.failure(AiException(msg))
                    }

                    Logger.d(tag, "[$opName] Thành công với $modelName! Duration: ${durationMs}ms, Output length: ${rawText.length}")
                    return try {
                        Result.success(transform(rawText))
                    } catch (e: Exception) {
                        Logger.e(tag, "[$opName] Lỗi parse dữ liệu từ $modelName: ${e.message}", e)
                        Result.failure(AiException("Không đọc được dữ liệu phản hồi từ AI: ${e.message}"))
                    }
                } else {
                    val errorBody = res.errorBody()?.string().orEmpty()
                    val parsedError = parseGeminiError(errorBody)
                    val code = res.code()

                    Logger.e(
                        tag,
                        "[$opName] Gọi thất bại với $modelName. Code: $code, Duration: ${durationMs}ms, " +
                                "GeminiCode: ${parsedError?.code}, GeminiStatus: ${parsedError?.status}, " +
                                "GeminiMessage: ${parsedError?.message}, ErrorBody: $errorBody"
                    )

                    val isRetryable = code == 503 || code == 429
                    if (isRetryable && index < modelsToTry.size - 1) {
                        Logger.w(tag, "[$opName] Mô hình $modelName gặp lỗi $code. Thử mô hình dự phòng ${modelsToTry[index + 1]}...")
                        continue
                    }

                    val userMessage = mapErrorToUserMessage(code, parsedError?.message ?: errorBody)
                    return Result.failure(AiException(userMessage))
                }
            } catch (e: Exception) {
                val durationMs = System.currentTimeMillis() - startTime
                lastException = e
                Logger.e(tag, "[$opName] Ngoại lệ khi gọi $modelName (${e.javaClass.simpleName}): ${e.message}. Duration: ${durationMs}ms", e)

                val isNetworkRetryable = e is SocketTimeoutException || e is IOException
                if (isNetworkRetryable && index < modelsToTry.size - 1) {
                    Logger.w(tag, "[$opName] Thử lại với mô hình dự phòng ${modelsToTry[index + 1]} do ngoại lệ mạng...")
                    continue
                }

                val userMessage = when (e) {
                    is SocketTimeoutException -> "Hết thời gian chờ phản hồi từ máy chủ AI. Thử lại sau."
                    is IOException -> "Mất kết nối mạng. Kiểm tra wifi hoặc 4G rồi thử lại."
                    else -> "Lỗi kết nối AI: ${e.message ?: "Chưa rõ nguyên nhân"}"
                }
                return Result.failure(AiException(userMessage))
            }
        }

        return Result.failure(
            lastException?.let { AiException("Lỗi kết nối AI: ${it.message}") }
                ?: AiException("Máy chủ AI không thể xử lý yêu cầu lúc này.")
        )
    }

    internal fun handleResponse(res: Response<GeminiResponse>): Result<AiAnswer> {
        if (!res.isSuccessful) {
            val errorBody = res.errorBody()?.string().orEmpty()
            val parsed = parseGeminiError(errorBody)
            return Result.failure(AiException(mapErrorToUserMessage(res.code(), parsed?.message ?: errorBody)))
        }

        val text = extractContentText(res.body())
        if (text.isNullOrBlank()) {
            val reason = res.body()?.candidates?.firstOrNull()?.finishReason
            return Result.failure(AiException(
                "AI không trả lời được câu này" + (if (reason != null) " ($reason)" else "") +
                        ". Thử diễn đạt lại."
            ))
        }

        return Result.success(parse(text))
    }

    private fun extractContentText(response: GeminiResponse?): String? {
        val candidate = response?.candidates?.firstOrNull() ?: return null
        val parts = candidate.content?.parts ?: return null
        val textParts = parts.mapNotNull { it.text?.takeIf { t -> t.isNotBlank() } }
        return if (textParts.isNotEmpty()) textParts.joinToString("\n") else null
    }

    private fun parseGeminiError(errorJson: String): GeminiErrorDetails? {
        if (errorJson.isBlank()) return null
        return try {
            gson.fromJson(errorJson, GeminiErrorResponse::class.java)?.error
        } catch (e: Exception) {
            null
        }
    }

    private fun mapErrorToUserMessage(code: Int, detailMessage: String): String {
        if (detailMessage.contains("API_KEY_INVALID") || detailMessage.contains("API key not valid")) {
            return "Invalid API key or permission not granted."
        }
        return when (code) {
            400 -> "Invalid request. Please check your question content."
            401 -> "Invalid API key. Please check configuration."
            403 -> "API key does not have permission to access Gemini service."
            404 -> "AI model not found. Please check model name."
            429 -> "Usage limit exceeded. Please wait a moment and try again."
            in 500..599 -> "AI server is busy or unavailable. Please try again later."
            else -> "HTTP Error $code"
        }
    }

    private fun parse(raw: String): AiAnswer {
        val formatted = AnswerFormatter.format(raw)

        fun section(vararg tags: String): String {
            for (tag in tags) {
                val found = Regex("""(?:\*\*)?""" + Regex.escape(tag) + """(?:\*\*)?:\s*(.*?)(?=\n(?:\*\*)?[A-ZÀ-Ỹ ]{3,}(?:\*\*)?:|$)""", RegexOption.DOT_MATCHES_ALL)
                    .find(formatted)?.groupValues?.getOrNull(1)?.trim().orEmpty()
                if (found.isNotBlank()) return found
            }
            return ""
        }

        val rawSubject = section("MÔN", "SUBJECT")
        val cleanSubject = AnswerFormatter.sanitizeSubject(rawSubject)

        val isNonAcademic = cleanSubject == "Khác" || cleanSubject == "Other" ||
                raw.contains("Mình chỉ hỗ trợ các câu hỏi học tập", ignoreCase = true) ||
                raw.contains("I only support study-related questions", ignoreCase = true) ||
                raw.contains("không thuộc phạm vi học tập", ignoreCase = true) ||
                raw.contains("not within the scope of study", ignoreCase = true)

        if (isNonAcademic) {
            val isVietnameseMsg = raw.contains("Mình chỉ hỗ trợ", ignoreCase = true) || raw.contains("học tập", ignoreCase = true)
            val fallbackMsg = if (isVietnameseMsg) {
                "**MÔN:** Khác\n\nMình chỉ hỗ trợ các câu hỏi học tập."
            } else {
                "**SUBJECT:** Other\n\nI only support study-related questions."
            }
            return AiAnswer(
                subject = if (isVietnameseMsg) "Khác" else "Other",
                difficulty = "",
                full = fallbackMsg
            )
        }

        val rawDifficulty = section("ĐỘ KHÓ", "DIFFICULTY")

        return AiAnswer(
            subject = cleanSubject,
            difficulty = rawDifficulty,
            full = formatted
        )
    }
}
