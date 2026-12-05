package com.kroos.aistudymentor.util

import android.text.Html
import android.text.Spanned

object AnswerFormatter {

    val SUPPORTED_SUBJECTS = listOf(
        "Math", "Physics", "Chemistry", "Biology", "Programming", "History", "Foreign Language",
        "Toán", "Lý", "Hóa", "Sinh", "Lập trình", "Lịch sử", "Ngoại ngữ"
    )

    fun sanitizeSubject(rawSubject: String?): String {
        if (rawSubject.isNullOrBlank()) return "Other"

        // Strip markdown asterisks, hashes, backticks, quotes, colons, dots, underscores
        val cleaned = rawSubject.replace(Regex("""[*_`"#:\.\-\s\t]+"""), " ").trim()
        if (cleaned.isBlank()) return "Other"

        for (subject in SUPPORTED_SUBJECTS) {
            if (cleaned.equals(subject, ignoreCase = true)) {
                return when (subject.lowercase()) {
                    "toán", "math", "mathematics" -> "Math"
                    "lý", "vật lý", "physics" -> "Physics"
                    "hóa", "hóa học", "chemistry" -> "Chemistry"
                    "sinh", "sinh học", "biology" -> "Biology"
                    "lập trình", "tin học", "code", "programming" -> "Programming"
                    "lịch sử", "sử", "history" -> "History"
                    "ngoại ngữ", "tiếng anh", "anh văn", "foreign language" -> "Foreign Language"
                    else -> subject
                }
            }
        }

        val lower = cleaned.lowercase()
        return when {
            lower.contains("toán") || lower.contains("math") -> "Math"
            lower.contains("lý") || lower.contains("vật lý") || lower.contains("physic") -> "Physics"
            lower.contains("hóa") || lower.contains("hóa học") || lower.contains("chemis") -> "Chemistry"
            lower.contains("sinh") || lower.contains("sinh học") || lower.contains("biolog") -> "Biology"
            lower.contains("lập trình") || lower.contains("tin học") || lower.contains("code") || lower.contains("program") -> "Programming"
            lower.contains("lịch sử") || lower.contains("sử") || lower.contains("histor") -> "History"
            lower.contains("ngoại ngữ") || lower.contains("tiếng anh") || lower.contains("anh văn") || lower.contains("language") -> "Foreign Language"
            lower.contains("khác") || lower.contains("other") -> "Other"
            else -> cleaned
        }
    }

    fun cleanAnswerWithoutSubject(raw: String): String {
        if (raw.isBlank()) return raw
        var text = raw.trim()
        text = text.replace(Regex("""(?mi)^\s*\*+(?:MÔN|SUBJECT):?\*+:?\s*.*?(?:\n+|$)"""), "")
        text = text.replace(Regex("""(?mi)^\s*(?:MÔN|SUBJECT):\s*.*?(?:\n+|$)"""), "")
        return cleanFormattingArtifacts(text)
    }

    fun cleanFormattingArtifacts(input: String): String {
        if (input.isBlank()) return input

        var text = input

        // 1. Remove empty bold tags **** or ** **
        text = text.replace(Regex("""\*\*[\s]*\*\*"""), "")

        // 2. Remove lines containing only asterisks (*, **, ***) or whitespace
        text = text.replace(Regex("""(?m)^\s*\*+\s*$"""), "")

        // 3. Normalize bullet points at line start (* item or - item -> • item)
        text = text.replace(Regex("""(?m)^\s*[*–—]\s+"""), "• ")
        text = text.replace(Regex("""(?m)^\s*-\s+"""), "• ")

        // 4. Remove 3+ consecutive newlines -> 2 newlines
        text = text.replace(Regex("""\n{3,}"""), "\n\n")

        return text.trim()
    }

    fun format(raw: String): String {
        if (raw.isBlank()) return raw

        var text = raw.trim()

        // 1. Clean markdown artifacts & stray asterisks
        text = cleanFormattingArtifacts(text)

        // 2. Convert LaTeX math symbols to standard Unicode
        text = formatMathSymbols(text)

        // 3. Bold section headings
        text = normalizeHeadings(text)

        // 4. Add proper spacing between sections
        text = normalizeSpacing(text)

        // 5. Final artifact cleanup pass
        text = cleanFormattingArtifacts(text)

        return text.trim()
    }

    fun toSpanned(text: String): Spanned {
        if (text.isBlank()) return Html.fromHtml("", Html.FROM_HTML_MODE_LEGACY)

        val formattedText = format(text)
        val lines = formattedText.split("\n")
        val headings = setOf(
            "TRẢ LỜI:", "CÁC BƯỚC:", "Ý CHÍNH CẦN NHỚ:", "LỖI THƯỜNG GẶP:",
            "ANSWER:", "STEPS:", "KEY TAKEAWAYS:", "COMMON MISTAKES:"
        )

        val htmlLines = mutableListOf<String>()
        var isUnderHeading = false

        for (line in lines) {
            var l = line.trim()
            if (l.isEmpty()) {
                htmlLines.add("")
                continue
            }

            // Convert markdown bold **text** to HTML <b>text</b>
            l = l.replace(Regex("""\*\*(.*?)\*\*"""), "<b>$1</b>")

            // Strip any remaining unparsed stray ** or *** so literal markdown characters are never displayed as visual noise
            l = l.replace(Regex("""\*{2,}"""), "")

            val isHeadingLine = l.startsWith("<b>") && headings.any { l.contains(it) }

            if (isHeadingLine) {
                isUnderHeading = true
                htmlLines.add(l)
            } else {
                if (isUnderHeading) {
                    htmlLines.add("&nbsp;&nbsp;&nbsp;&nbsp;$l")
                } else {
                    htmlLines.add(l)
                }
            }
        }

        // Clean up 3+ consecutive <br/> tags in HTML output
        val htmlContent = htmlLines.joinToString("<br/>").replace(Regex("""(<br/>\s*){3,}"""), "<br/><br/>")
        return Html.fromHtml(htmlContent, Html.FROM_HTML_MODE_LEGACY)
    }

    private fun formatMathSymbols(input: String): String {
        var text = input

        // Strip $$...$$ and $...$ wrappers
        text = text.replace(Regex("""\$\$(.*?)\$\$"""), "$1")
        text = text.replace(Regex("""\$(.*?)\$"""), "$1")

        // Replace fractions \frac{a}{b} -> (a / b) or ½ or d ÷ 2
        text = text.replace(Regex("""\\frac\{([^}]+)\}\{([^}]+)\}""")) { match ->
            val num = match.groupValues[1].trim()
            val den = match.groupValues[2].trim()
            when {
                num == "d" && den == "2" -> "d ÷ 2"
                num == "1" && den == "2" -> "½"
                num == "1" && den == "4" -> "¼"
                num == "3" && den == "4" -> "¾"
                num.length <= 3 && den.length <= 3 && !num.contains(" ") && !den.contains(" ") -> "$num / $den"
                else -> "($num / $den)"
            }
        }

        // Replace square roots \sqrt{x} -> √(x) or √x
        text = text.replace(Regex("""\\sqrt\{([^}]+)\}""")) { match ->
            val inner = match.groupValues[1].trim()
            if (inner.length <= 3 && !inner.contains(" ")) "√$inner"
            else "√($inner)"
        }

        // Replace powers/superscripts
        text = text.replace(Regex("""\^\{?2\}?"""), "²")
            .replace(Regex("""\^\{?3\}?"""), "³")
            .replace(Regex("""\^\{?1\}?"""), "¹")
            .replace(Regex("""\^\{?0\}?"""), "⁰")
            .replace(Regex("""\^\{?n\}?"""), "ⁿ")

        // Replace math symbols
        text = text.replace(Regex("""\\pi\b"""), "π")
            .replace(Regex("""\\times\b"""), "×")
            .replace(Regex("""\\cdot\b"""), "×")
            .replace(Regex("""\\div\b"""), "÷")
            .replace(Regex("""\\approx\b"""), "≈")
            .replace(Regex("""\\leq?\b"""), "≤")
            .replace(Regex("""\\geq?\b"""), "≥")
            .replace(Regex("""\\pm\b"""), "±")
            .replace(Regex("""\\neq\b"""), "≠")
            .replace(Regex("""\\infty\b"""), "∞")

        // Common Greek letters
        text = text.replace(Regex("""\\alpha\b"""), "α")
            .replace(Regex("""\\beta\b"""), "β")
            .replace(Regex("""\\gamma\b"""), "γ")
            .replace(Regex("""\\delta\b"""), "δ")
            .replace(Regex("""\\Delta\b"""), "Δ")
            .replace(Regex("""\\theta\b"""), "θ")
            .replace(Regex("""\\lambda\b"""), "λ")
            .replace(Regex("""\\mu\b"""), "μ")
            .replace(Regex("""\\sigma\b"""), "σ")
            .replace(Regex("""\\omega\b"""), "ω")

        // Remove leftover vector or command wrappers
        text = text.replace(Regex("""\\vec\{([^}]+)\}"""), "vectơ $1")
        text = text.replace(Regex("""\\([a-zA-Z]+)"""), "$1")

        return text
    }

    private fun normalizeHeadings(input: String): String {
        var text = input
        val inlineHeadings = listOf("MÔN", "SUBJECT", "ĐỘ KHÓ", "DIFFICULTY")
        val sectionHeadings = listOf(
            "TRẢ LỜI", "ANSWER",
            "CÁC BƯỚC", "STEPS",
            "Ý CHÍNH CẦN NHỚ", "KEY TAKEAWAYS",
            "LỖI THƯỜNG GẶP", "COMMON MISTAKES"
        )

        for (h in inlineHeadings) {
            val regex = Regex("""(?mi)^(?:\*\*)?""" + Regex.escape(h) + """(?:\*\*)?:\s*""")
            text = text.replace(regex, "**$h:** ")
        }

        for (h in sectionHeadings) {
            val regex = Regex("""(?mi)^(?:\*\*)?""" + Regex.escape(h) + """(?:\*\*)?:\s*""")
            text = text.replace(regex, "**$h:**\n")
        }

        return text
    }

    private fun normalizeSpacing(input: String): String {
        var text = input
        val headings = listOf(
            "MÔN", "SUBJECT",
            "ĐỘ KHÓ", "DIFFICULTY",
            "TRẢ LỜI", "ANSWER",
            "CÁC BƯỚC", "STEPS",
            "Ý CHÍNH CẦN NHỚ", "KEY TAKEAWAYS",
            "LỖI THƯỜNG GẶP", "COMMON MISTAKES"
        )

        for (h in headings) {
            val pattern = Regex("""(?:\n\s*)*(\*\*""" + Regex.escape(h) + """:\*\*)""")
            text = text.replace(pattern) { match ->
                if (match.range.first == 0) match.groupValues[1]
                else "\n\n${match.groupValues[1]}"
            }
        }

        return text.replace(Regex("""\n{3,}"""), "\n\n").trim()
    }
}
