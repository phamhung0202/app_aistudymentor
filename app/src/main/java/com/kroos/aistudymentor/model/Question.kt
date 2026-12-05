package com.kroos.aistudymentor.model

import com.google.firebase.firestore.DocumentId

data class Question(
    @DocumentId val id: String = "",
    val text: String = "",
    val subject: String = "Other",
    val answer: String = "",
    val imageUrl: String? = null,
    val hash: String = "",
    val bookmarked: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
