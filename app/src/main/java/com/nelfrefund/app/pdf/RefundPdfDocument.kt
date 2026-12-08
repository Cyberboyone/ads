package com.nelfrefund.app.pdf

import com.nelfrefund.app.domain.SchoolConfig
import java.text.DateFormat
import java.util.Date
import java.util.Locale

/** Text-only intermediate model keeps school content/configuration separate from drawing code. */
data class PdfTextLine(
    val text: String,
    val emphasis: Boolean = false,
    val gapBefore: Int = 0,
    val tableLabel: String? = null,
    val tableValue: String? = null,
)

data class RefundPdfDocument(val title: String, val lines: List<PdfTextLine>, val isTable: Boolean)

class RefundPdfContentBuilder(
    private val dateText: () -> String = {
        DateFormat.getDateInstance(DateFormat.LONG, Locale.getDefault()).format(Date())
    },
) {
    fun build(school: SchoolConfig, values: Map<String, String>): RefundPdfDocument {
        val lines = if (school.format == "letter") letterLines(school, values) else tableLines(school, values)
        return RefundPdfDocument(school.pdf.title, lines, isTable = school.format != "letter")
    }

    private fun letterLines(school: SchoolConfig, values: Map<String, String>): List<PdfTextLine> {
        fun value(id: String): String = values[id].orEmpty().trim()

        val lines = mutableListOf<PdfTextLine>()
        school.pdf.schoolNameField?.let(::value)?.takeIf(String::isNotBlank)?.let {
            lines += PdfTextLine(it, emphasis = true)
        }

        // Sender block: the student's own details, one per line.
        val hasMatric = school.fields.any { it.id == "matric_number" }
        val identifierId = if (hasMatric) "matric_number" else "registration_number"
        val identifierLabel = if (hasMatric) "Matriculation number" else "Registration number"
        val name = value("full_name")
        val identifier = value(identifierId)
        val department = value("department")
        val faculty = value("faculty")
        val phone = value("phone_number")
        listOf(
            name,
            if (identifier.isNotBlank()) "$identifierLabel: $identifier" else "",
            if (department.isNotBlank()) "Department of $department" else "",
            if (faculty.isNotBlank()) "Faculty of $faculty" else "",
            if (phone.isNotBlank()) "Phone: $phone" else "",
        ).filter(String::isNotBlank).forEachIndexed { index, text ->
            lines += PdfTextLine(text, emphasis = index == 0, gapBefore = if (index == 0) 4 else 0)
        }

        lines += PdfTextLine("Date: ${dateText()}", gapBefore = 14)
        if (school.addressee.isNotBlank()) lines += PdfTextLine(school.addressee, gapBefore = 12)
        school.through.map { fill(it, values) }.filter(String::isNotBlank).forEach { lines += PdfTextLine(it) }

        if (school.subjectLine.isNotBlank()) {
            lines += PdfTextLine(school.subjectLine, emphasis = true, gapBefore = 14)
        }
        lines += PdfTextLine("Sir/Madam,", gapBefore = 12)

        val who = buildString {
            append("I, ").append(name.ifBlank { "the undersigned" })
            if (identifier.isNotBlank()) append(", with ${identifierLabel.lowercase()} $identifier")
            if (department.isNotBlank()) append(", a student of the Department of $department")
            if (faculty.isNotBlank()) append(", Faculty of $faculty")
        }
        val session = value("session")
        val sessionText = if (session.isNotBlank()) "the $session academic session" else "the relevant academic session"
        val amount = value("refund_amount").ifBlank { "________" }

        lines += PdfTextLine(
            "$who, respectfully write to request a review of the school fees I paid for $sessionText " +
                "before the NELFUND loan was disbursed to the bursary.",
            gapBefore = 10,
        )
        lines += PdfTextLine(
            "I paid the sum of NGN $amount as school fees for this session. Because the payment was made " +
                "before the loan funds reached the bursary, I respectfully ask that the amount be reviewed and " +
                "refunded to me.",
            gapBefore = 8,
        )
        lines += PdfTextLine(
            "Kindly credit the refund to the bank account below, which is in my name. I confirm that the " +
                "information in this letter is correct and true. I will provide my fee receipt, NELFUND loan " +
                "notification, and any other document the bursary requires for verification.",
            gapBefore = 8,
        )

        val bankFields = listOf("account_name", "bank_name", "account_number")
        val bankLines = bankFields.mapNotNull { id ->
            val field = school.fields.firstOrNull { it.id == id } ?: return@mapNotNull null
            val text = value(id)
            if (text.isBlank()) null else "${field.label}: $text"
        }
        bankLines.forEachIndexed { index, text ->
            lines += PdfTextLine(text, gapBefore = if (index == 0) 10 else 0)
        }

        lines += PdfTextLine("Thank you for your time and consideration. I look forward to your positive response.", gapBefore = 10)
        lines += PdfTextLine("Yours sincerely,", gapBefore = 16)
        lines += PdfTextLine("______________________________", gapBefore = 28)
        if (name.isNotBlank()) lines += PdfTextLine(name)
        return lines
    }

    private fun tableLines(school: SchoolConfig, values: Map<String, String>): List<PdfTextLine> {
        val lines = mutableListOf<PdfTextLine>()
        lines += PdfTextLine(school.pdf.title, emphasis = true)
        school.pdf.schoolNameField?.let { fieldId ->
            values[fieldId]?.takeIf(String::isNotBlank)?.let { lines += PdfTextLine("University: $it") }
        }
        lines += PdfTextLine("To: ${school.addressee}", gapBefore = 12)
        school.through.map { fill(it, values) }.filter(String::isNotBlank).forEach { lines += PdfTextLine("Through: $it") }
        school.fields.forEach { field ->
            val value = values[field.id].orEmpty()
            if (value.isNotBlank()) {
                lines += PdfTextLine(
                    text = "${field.label}: $value",
                    tableLabel = field.label,
                    tableValue = value,
                )
            }
        }
        if (school.subjectLine.isNotBlank()) {
            lines += PdfTextLine("Subject: ${school.subjectLine}", emphasis = true, gapBefore = 12)
        }
        return lines
    }

    /** Replaces {{field_id}} placeholders with entered values. A line with any empty placeholder is dropped. */
    private fun fill(template: String, values: Map<String, String>): String {
        val anyMissing = PLACEHOLDER.findAll(template).any { values[it.groupValues[1]].isNullOrBlank() }
        if (anyMissing) return ""
        return PLACEHOLDER.replace(template) { match -> values.getValue(match.groupValues[1]).trim() }
    }

    private companion object {
        val PLACEHOLDER = Regex("\\{\\{(\\w+)\\}\\}")
    }
}
