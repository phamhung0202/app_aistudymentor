package com.kroos.aistudymentor.ai

data class AiAnswer(
    val subject: String,
    val difficulty: String,
    val full: String
)

class AiException(message: String) : Exception(message)
