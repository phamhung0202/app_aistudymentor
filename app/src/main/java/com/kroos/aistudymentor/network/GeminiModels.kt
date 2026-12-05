package com.kroos.aistudymentor.network

data class GeminiRequest(
    val contents: List<Content>,
    val generationConfig: GenerationConfig? = null
)

data class Content(val parts: List<Part>)

data class Part(
    val text: String? = null,
    val inlineData: InlineData? = null
)

data class InlineData(
    val mimeType: String,
    val data: String
)

data class GenerationConfig(
    val temperature: Float = 0.3f,
    val maxOutputTokens: Int = 2048
)

data class GeminiResponse(val candidates: List<Candidate>? = null)

data class Candidate(
    val content: Content? = null,
    val finishReason: String? = null
)

data class GeminiErrorResponse(
    val error: GeminiErrorDetails? = null
)

data class GeminiErrorDetails(
    val code: Int? = null,
    val message: String? = null,
    val status: String? = null
)
