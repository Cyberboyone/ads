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
    fun build(
        school: SchoolConfig,
        values: Map<String, String>,
        checkedAttachments: List<String> = emptyList(),
    ): RefundPdfDocument {
        val schoolName = school.pdf.schoolNameField?.let { values[it] }?.takeIf(String::isNotBlank) ?: school.name
        val lines = mutableListOf<PdfTextLine>()
        lines += PdfTextLine(school.pdf.unofficialNotice, emphasis = true, gapBefore = 0)
        lines += PdfTextLine(school.pdf.title, emphasis = true, gapBefore = 24)
        school.pdf.schoolNameField?.let { fieldId ->
            values[fieldId]?.takeIf(String::isNotBlank)?.let { lines += PdfTextLine("University: $it") }
        }

        if (school.format == "letter") {
            val sender = listOf("full_name", "matric_number", "registration_number", "department", "faculty", "phone_number")
                .mapNotNull { id -> school.fields.firstOrNull { it.id == id }?.let { it.label to values[id].orEmpty() } }
                .filter { it.second.isNotBlank() }
            sender.forEach { (label, value) -> lines += PdfTextLine("$label: $value") }
            lines += PdfTextLine("Date: ${dateText()}", gapBefore = 8)
            lines += PdfTextLine("To: ${school.addressee}", gapBefore = 16)
            school.through.forEach { lines += PdfTextLine("Through: $it") }
            if (school.subjectLine.isNotBlank()) {
                lines += PdfTextLine("RE: ${school.subjectLine}", emphasis = true, gapBefore = 16)
            }
            lines += PdfTextLine(
                "I respectfully request consideration of a refund relating to NELFUND-covered " +
                    "institutional fees. The information below is provided for review.",
                gapBefore = 12,
            )
            val senderFieldIds = setOf("full_name", "matric_number", "registration_number", "department", "faculty", "phone_number")
            val bankFieldIds = setOf("account_name", "bank_name", "account_number")
            val requestDetails = school.fields.filter { it.id !in senderFieldIds && it.id !in bankFieldIds && it.id != school.pdf.schoolNameField }
                .filter { values[it.id].orEmpty().isNotBlank() }
            if (requestDetails.isNotEmpty()) {
                lines += PdfTextLine("Request details", emphasis = true, gapBefore = 12)
                requestDetails.forEach { field -> addFieldLine(lines, field.label, values[field.id].orEmpty(), tableRow = false) }
            }
            school.fields.filter { it.id in bankFieldIds }
                .forEach { field -> addFieldLine(lines, field.label, values[field.id].orEmpty(), tableRow = false) }
            lines += PdfTextLine("Attachments (filenames only)", emphasis = true, gapBefore = 12)
            lines += PdfTextLine("Attach selected documents separately when submitting.")
            if (checkedAttachments.isEmpty()) {
                lines += PdfTextLine("None listed")
            } else {
                checkedAttachments.forEach { lines += PdfTextLine("• $it") }
            }
            lines += PdfTextLine("Signature: ______________________________", gapBefore = 24)
            lines += PdfTextLine("Name: ${values["full_name"].orEmpty()}")
        } else {
            lines += PdfTextLine("To: ${school.addressee}", gapBefore = 12)
            school.through.forEach { lines += PdfTextLine("Through: $it") }
            school.fields.forEach { field ->
                val value = values[field.id].orEmpty()
                if (value.isNotBlank()) addFieldLine(lines, field.label, value, tableRow = true)
            }
            if (school.attachments != null) {
                lines += PdfTextLine("Attachments (filenames only)", emphasis = true, gapBefore = 12)
                lines += PdfTextLine("Attach selected documents separately when submitting.")
                if (checkedAttachments.isEmpty()) lines += PdfTextLine("None listed")
                else checkedAttachments.forEach { lines += PdfTextLine("• $it") }
            }
            if (school.subjectLine.isNotBlank()) {
                lines += PdfTextLine("Subject: ${school.subjectLine}", emphasis = true, gapBefore = 12)
            }
        }
        fun substitute(value: String) = value.replace("{{school_name}}", schoolName)
        val resolvedLines = lines.map { line ->
            line.copy(
                text = substitute(line.text),
                tableLabel = line.tableLabel?.let(::substitute),
                tableValue = line.tableValue?.let(::substitute),
            )
        }
        return RefundPdfDocument(substitute(school.pdf.title), resolvedLines, isTable = school.format != "letter")
    }

    private fun addFieldLine(lines: MutableList<PdfTextLine>, label: String, value: String, tableRow: Boolean) {
        if (value.isNotBlank()) {
            lines += PdfTextLine(
                text = "$label: $value",
                tableLabel = label.takeIf { tableRow },
                tableValue = value.takeIf { tableRow },
            )
        }
    }
}
