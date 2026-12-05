package com.kroos.aistudymentor.util

import java.security.MessageDigest
import java.text.Normalizer

object Hashing {


    fun normalize(s: String): String =
        Normalizer.normalize(s, Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace('đ', 'd')
            .replace('Đ', 'D')
            .lowercase()
            .replace(Regex("[^a-z0-9+\\-*/=^(). ]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    // Băm SHA-256 chuỗi đã chuẩn hóa
    fun of(s: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(normalize(s).toByteArray())
            .joinToString("") { "%02x".format(it) }
}
