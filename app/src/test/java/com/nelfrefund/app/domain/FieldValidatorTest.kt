package com.nelfrefund.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FieldValidatorTest {
    @Test
    fun accountNumberMustContainExactlyTenDigits() {
        val account = SchoolField("account_number", "Account number", FieldType.digits, true, length = 10)
        assertNull(FieldValidator.validate(account, "0000000000"))
        assertEquals("Enter exactly 10 digits.", FieldValidator.validate(account, "123456789"))
        assertEquals("Enter exactly 10 digits.", FieldValidator.validate(account, "123456789a"))
    }

    @Test
    fun phoneMustBeAValidNigerianNumber() {
        val phone = SchoolField("phone", "Phone", FieldType.phone, true)
        assertNull(FieldValidator.validate(phone, "08012345678"))
        assertNull(FieldValidator.validate(phone, "+2348012345678"))
        assertEquals("Enter a valid Nigerian phone number.", FieldValidator.validate(phone, "12345"))
    }

    @Test
    fun moneyMustBeNonNegativeAndRequiredValuesCannotBeBlank() {
        val money = SchoolField("amount", "Amount", FieldType.money, true)
        assertNull(FieldValidator.validate(money, "12,500.00"))
        assertEquals("Enter a non-negative amount, such as 12500 or 12,500.00.", FieldValidator.validate(money, "-1"))
        assertEquals("This field is required.", FieldValidator.validate(money, ""))
    }

    @Test
    fun unknownRequiredStateDoesNotBecomeImplicitlyRequired() {
        val field = SchoolField("name", "Name", FieldType.text, required = null)
        assertNull(FieldValidator.validate(field, ""))
    }
}
