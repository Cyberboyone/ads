package com.nelfrefund.app.pdf

import com.nelfrefund.app.domain.AssetTextReader
import com.nelfrefund.app.domain.SchoolConfigLoader
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RefundPdfContentBuilderTest {
    private val loader = SchoolConfigLoader(
        AssetTextReader { path ->
            val root = System.getProperty("app.assets.dir") ?: error("Missing assets test path")
            File(root, path).readText()
        },
    )

    private val fukValues = mapOf(
        "full_name" to "Test Student",
        "matric_number" to "TEST/0001",
        "department" to "Test Department",
        "faculty" to "Test Faculty",
        "session" to "2026/2027",
        "phone_number" to "08000000000",
        "refund_amount" to "12,500.00",
        "account_name" to "Test Student",
        "bank_name" to "Test Bank",
        "account_number" to "0000000000",
    )

    @Test
    fun letterHasStudentDetailsFullBodyAndBankDetailsWithoutNotice() {
        val school = loader.load("fuk.json")
        val document = RefundPdfContentBuilder { "7 December 2026" }.build(school, fukValues)

        assertFalse(document.isTable)
        assertEquals(school.pdf.title, document.title)
        assertTrue(document.lines.any { it.text == "Test Student" })
        assertTrue(document.lines.any { it.text == "Date: 7 December 2026" })
        assertTrue(document.lines.any { it.text == "The Dean, Faculty of Test Faculty" })
        assertTrue(document.lines.any { it.text == "Sir/Madam," })
        assertTrue(document.lines.any { it.text.contains("I paid the sum of NGN 12,500.00") })
        assertTrue(document.lines.any { it.text == "Account holder name: Test Student" })
        assertTrue(document.lines.any { it.text == "Yours sincerely," })
    }

    @Test
    fun letterHasNoNoticeAttachmentsOrFormLabels() {
        val school = loader.load("fuk.json")
        val document = RefundPdfContentBuilder { "7 December 2026" }.build(school, fukValues)
        val text = document.lines.joinToString("\n") { it.text }

        assertFalse(text.contains("unofficial", ignoreCase = true))
        assertFalse(text.contains("Attach", ignoreCase = true))
        assertFalse(text.contains("Request details"))
        assertFalse(text.contains("Refund amount"))
    }

    @Test
    fun genericTemplateUsesEnteredUniversityName() {
        val school = loader.load("other.json")
        val document = RefundPdfContentBuilder { "7 December 2026" }.build(
            school,
            mapOf("school_name" to "Example State University", "full_name" to "Test Student"),
        )

        assertEquals("Example State University", document.lines.first().text)
        assertTrue(document.lines.any { it.text == "The Bursar" })
        assertFalse(document.lines.any { it.text.contains("unofficial", ignoreCase = true) })
    }

    @Test
    fun tableStyleSchoolUsesLabeledFieldsWithoutNotice() {
        val school = loader.load("ui.json")
        val document = RefundPdfContentBuilder().build(
            school,
            mapOf(
                "full_name" to "Test Student",
                "registration_number" to "TEST/0001",
                "refund_amount" to "17,500.00",
            ),
        )

        assertTrue(document.isTable)
        assertEquals(school.pdf.title, document.lines.first().text)
        assertTrue(document.lines.any { it.text == "Full name: Test Student" })
        assertTrue(document.lines.any { it.text == "School fees paid by student (NGN): 17,500.00" })
        assertFalse(document.lines.any { it.text.contains("unofficial", ignoreCase = true) })
    }
}
