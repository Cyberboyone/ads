package com.nelfrefund.app.domain

object FieldValidator {
    private val moneyPattern = Regex("(?:[0-9]+|[0-9]{1,3}(?:,[0-9]{3})+)(?:\\.[0-9]{1,2})?")

    fun validate(field: SchoolField, raw: String): String? {
        val value = raw.trim()
        if (field.required == true && value.isEmpty()) return "This field is required."
        if (value.isEmpty()) return null
        return when (field.type) {
            FieldType.money -> if (moneyPattern.matches(value)) null
                else "Enter a non-negative amount, such as 12500 or 12,500.00."
            FieldType.digits -> if (!value.all(Char::isDigit) || (field.length != null && value.length != field.length)) {
                field.length?.let { "Enter exactly $it digits." } ?: "Enter digits only."
            } else null
            FieldType.phone -> if (!isNigerianPhone(value)) "Enter a valid Nigerian phone number." else null
            else -> null
        }
    }

    private fun isNigerianPhone(value: String): Boolean {
        val normalized = value.trim().replace(Regex("[\\s()-]"), "").removePrefix("+")
        return normalized.matches(Regex("(?:0[789][01]\\d{8}|234[789][01]\\d{8})"))
    }
}
