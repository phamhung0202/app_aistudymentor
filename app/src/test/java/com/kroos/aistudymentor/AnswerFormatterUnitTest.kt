package com.kroos.aistudymentor

import com.kroos.aistudymentor.util.AnswerFormatter
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AnswerFormatterUnitTest {

    @Test
    fun testMathSymbolFormatting() {
        val rawInput = """
            MÔN: Toán
            ĐỘ KHÓ: Dễ
            TRẢ LỜI:
            Diện tích hình tròn được tính bằng công thức S = \pi \times R^2.
            Nếu biết đường kính, bán kính R = \frac{d}{2}.
            Giá trị x \approx 3.14, x \leq 10 và y \geq 5, căn \sqrt{25} = 5, thể tích V = a^3.
            CÁC BƯỚC:
            1. Tìm R.
            2. Tính \pi \times R^2.
            Ý CHÍNH CẦN NHỚ:
            - Công thức S = \pi \times R^2.
            LỖI THƯỜNG GẶP:
            - Nhầm đường kính d với bán kính R.
        """.trimIndent()

        val formatted = AnswerFormatter.format(rawInput)

        // Verify LaTeX removed and replaced with Unicode math symbols
        assertFalse("Should not contain raw \\pi", formatted.contains("\\pi"))
        assertFalse("Should not contain raw \\times", formatted.contains("\\times"))
        assertFalse("Should not contain raw \\frac", formatted.contains("\\frac"))
        assertFalse("Should not contain raw \\sqrt", formatted.contains("\\sqrt"))
        assertFalse("Should not contain raw \\approx", formatted.contains("\\approx"))
        assertFalse("Should not contain raw \\leq", formatted.contains("\\leq"))
        assertFalse("Should not contain raw \\geq", formatted.contains("\\geq"))
        assertFalse("Should not contain ^2", formatted.contains("^2"))
        assertFalse("Should not contain ^3", formatted.contains("^3"))

        assertTrue("Should contain π", formatted.contains("π"))
        assertTrue("Should contain ×", formatted.contains("×"))
        assertTrue("Should contain d ÷ 2", formatted.contains("d ÷ 2"))
        assertTrue("Should contain √25", formatted.contains("√25"))
        assertTrue("Should contain R²", formatted.contains("R²"))
        assertTrue("Should contain a³", formatted.contains("a³"))
        assertTrue("Should contain ≈", formatted.contains("≈"))
        assertTrue("Should contain ≤", formatted.contains("≤"))
        assertTrue("Should contain ≥", formatted.contains("≥"))
    }

    @Test
    fun testHeadingsBoldAndSpacing() {
        val rawInput = """
            MÔN: Toán
            ĐỘ KHÓ: Dễ
            TRẢ LỜI:
            Nội dung câu trả lời
            CÁC BƯỚC:
            Không áp dụng
            Ý CHÍNH CẦN NHỚ:
            - Ý 1
            LỖI THƯỜNG GẶP:
            - Lỗi 1
        """.trimIndent()

        val formatted = AnswerFormatter.format(rawInput)

        // Verify all 6 headings are bold
        assertTrue("MÔN heading should be bold", formatted.contains("**MÔN:**"))
        assertTrue("ĐỘ KHÓ heading should be bold", formatted.contains("**ĐỘ KHÓ:**"))
        assertTrue("TRẢ LỜI heading should be bold", formatted.contains("**TRẢ LỜI:**"))
        assertTrue("CÁC BƯỚC heading should be bold", formatted.contains("**CÁC BƯỚC:**"))
        assertTrue("Ý CHÍNH CẦN NHỚ heading should be bold", formatted.contains("**Ý CHÍNH CẦN NHỚ:**"))
        assertTrue("LỖI THƯỜNG GẶP heading should be bold", formatted.contains("**LỖI THƯỜNG GẶP:**"))

        // Verify spacing between sections (blank lines before headings)
        assertTrue("Spacing before ĐỘ KHÓ", formatted.contains("\n\n**ĐỘ KHÓ:**"))
        assertTrue("Spacing before TRẢ LỜI", formatted.contains("\n\n**TRẢ LỜI:**"))
        assertTrue("Spacing before CÁC BƯỚC", formatted.contains("\n\n**CÁC BƯỚC:**"))
        assertTrue("Spacing before Ý CHÍNH CẦN NHỚ", formatted.contains("\n\n**Ý CHÍNH CẦN NHỚ:**"))
        assertTrue("Spacing before LỖI THƯỜNG GẶP", formatted.contains("\n\n**LỖI THƯỜNG GẶP:**"))
    }

    @Test
    fun testSubjectSanitization() {
        org.junit.Assert.assertEquals("Other", AnswerFormatter.sanitizeSubject("*** Khác"))
        org.junit.Assert.assertEquals("Other", AnswerFormatter.sanitizeSubject("**Môn:** *** Khác"))
        org.junit.Assert.assertEquals("Math", AnswerFormatter.sanitizeSubject("*** Toán ***"))
        org.junit.Assert.assertEquals("Physics", AnswerFormatter.sanitizeSubject("**Lý**."))
        org.junit.Assert.assertEquals("Chemistry", AnswerFormatter.sanitizeSubject("Hóa học"))
        org.junit.Assert.assertEquals("Biology", AnswerFormatter.sanitizeSubject("Sinh học"))
        org.junit.Assert.assertEquals("Programming", AnswerFormatter.sanitizeSubject("*Lập trình*"))
        org.junit.Assert.assertEquals("History", AnswerFormatter.sanitizeSubject("Lịch sử."))
        org.junit.Assert.assertEquals("Foreign Language", AnswerFormatter.sanitizeSubject("Ngoại ngữ:"))
    }

    @Test
    fun testCleanAnswerWithoutSubject() {
        val raw = "**MÔN:** Khác\n\nMình chỉ hỗ trợ các câu hỏi học tập."
        val cleaned = AnswerFormatter.cleanAnswerWithoutSubject(raw)
        org.junit.Assert.assertEquals("Mình chỉ hỗ trợ các câu hỏi học tập.", cleaned)
    }

    @Test
    fun testFormattingArtifactsCleanup() {
        val rawInput = """
            **CÁC BƯỚC:**

            **

            **

            không áp dụng

            **Ý CHÍNH CẦN NHỚ:**

            **

            **

            - Học thuộc lòng cả tên gọi, chiều xuôi và chiều ngược của từng hằng đẳng thức.
        """.trimIndent()

        val formatted = AnswerFormatter.format(rawInput)

        assertFalse("Should not contain orphan ** lines", formatted.contains("\n**\n"))
        assertTrue("Should contain CÁC BƯỚC", formatted.contains("**CÁC BƯỚC:**"))
        assertTrue("Should contain Ý CHÍNH CẦN NHỚ", formatted.contains("**Ý CHÍNH CẦN NHỚ:**"))
        assertTrue("Should convert dash bullets to bullet points", formatted.contains("• Học thuộc lòng"))
    }
}
