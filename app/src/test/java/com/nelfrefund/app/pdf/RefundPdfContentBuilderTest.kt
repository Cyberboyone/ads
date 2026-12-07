package com.nelfrefund.app.pdf

import com.nelfrefund.app.domain.SchoolConfigLoader
import com.nelfrefund.app.domain.AssetTextReader
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RefundPdfContentBuilderTest {
    private val loader = SchoolConfigLoader(
        AssetTextReader { path ->
            val root = System.getProperty("app.assets.dir") ?: error("Missing assets test path")
            File(root, path.removePrefix("schools/")).readText()
        },
    )

    @Test
    fun generatedDocumentStartsWithUnofficialNoticeAndContainsEnteredData() {
        val school = loader.load("fuk.json")
        val document = RefundPdfContentBuilder { "7 December 2026" }.build(
            school = school,
            values = mapOf(
                "full_name" to "Test Student",
                "matric_number" to "TEST/0001",
                "phone_number" to "08012345678",
                "amount_paid_by_student" to "12,500.00",
                "refund_amount" to "12,500.00",
                "account_name" to "Test Student",
            ),
            checkedAttachments = listOf("Fee receipt (test fixture)"),
        )

        assertEquals(school.pdf.unofficialNotice, document.lines.first().text)
        assertTrue(document.lines.any { it.text.contains("Test Student") })
        assertTrue(document.lines.any { it.text.contains("7 December 2026") })
        assertTrue(document.lines.any { it.text.contains("Fee receipt (test fixture)") })
        assertTrue(document.lines.any { it.text == "Attach selected documents separately when submitting." })
        assertTrue(document.lines.any { it.text == "Amount paid before NELFUND disbursement (NGN): 12,500.00" })
        assertTrue(document.lines.any { it.text == "Refund amount entered by student (NGN): 12,500.00" })
        assertTrue(document.lines.none { it.text.contains("CALCULATION") })
        assertTrue(document.lines.any { it.text.contains("Through: The Dean, Faculty of the applicant") })
    }

    @Test
    fun genericTemplateSubstitutesSelectedUniversityIntoUnofficialNotice() {
        val school = loader.load("other.json")
        val document = RefundPdfContentBuilder { "7 December 2026" }.build(
            school = school,
            values = mapOf("school_name" to "Example State University", "full_name" to "Test Student"),
        )

        assertEquals(
            "Prepared with an unofficial tool. Not an official Example State University or NELFUND document.",
            document.lines.first().text,
        )
        assertTrue(document.lines.any { it.text == "University: Example State University" })
        assertTrue(document.lines.any { it.text == "To: The appropriate university office (confirm with your school)" })
    }

    @Test
    fun tableStyleSchoolUsesLabeledFieldsAndUnofficialNotice() {
        val school = loader.load("ui.json")
        val document = RefundPdfContentBuilder().build(
            school = school,
            values = mapOf(
                "full_name" to "Test Student",
                "registration_number" to "TEST/0001",
                "refund_amount" to "17,500.00",
            ),
        )

        assertEquals(school.pdf.unofficialNotice, document.lines.first().text)
        assertTrue(document.lines.any { it.text == "Full name: Test Student" })
        assertTrue(document.lines.any { it.text == "Registration number: TEST/0001" })
        assertTrue(document.lines.any { it.text == "Refund amount entered by student (NGN): 17,500.00" })
        assertTrue(document.lines.none { it.text.contains("CALCULATION") })
    }
}
