package com.kroos.aistudymentor.util

object PasswordRules {

    fun problemWith(p: String): String? = when {
        p.length < 8                      -> "Password must be at least 8 characters long"
        p.none { it.isDigit() }          -> "Must contain at least 1 digit"
        p.none { it.isUpperCase() }      -> "Must contain at least 1 uppercase letter"
        p.none { it.isLowerCase() }      -> "Must contain at least 1 lowercase letter"
        p.none { !it.isLetterOrDigit() } -> "Must contain at least 1 special character"
        else                             -> null
    }

    fun strength(p: String): Int {
        var s = 0
        if (p.length >= 8) s++
        if (p.length >= 12) s++
        if (p.any { it.isDigit() } && p.any { it.isLetter() }) s++
        if (p.any { !it.isLetterOrDigit() }) s++
        return s
    }
}
