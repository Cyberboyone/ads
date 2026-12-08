package com.nelfrefund.app.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SchoolConfig(
    @SerialName("school_id") val schoolId: String,
    val name: String,
    val status: ConfigStatus,
    @SerialName("status_note") val statusNote: String,
    val format: String = "table",
    val addressee: String,
    val through: List<String> = emptyList(),
    @SerialName("subject_line") val subjectLine: String = "",
    @SerialName("eligibility_categories") val eligibilityCategories: List<String> = emptyList(),
    val fields: List<SchoolField>,
    val pdf: PdfConfig,
)

@Serializable
enum class ConfigStatus { partial, needs_template }

@Serializable
data class SchoolField(
    val id: String,
    val label: String,
    val type: FieldType,
    /** null means the source does not establish whether this item is required. */
    val required: Boolean?,
    val length: Int? = null,
    val source: String? = null,
)

@Serializable
enum class FieldType { text, money, digits, phone, choice }

@Serializable
data class PdfConfig(
    val title: String,
    @SerialName("school_name_field") val schoolNameField: String? = null,
)
