package com.nelfrefund.app.domain

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SchoolConfigLoaderTest {
    private val loader = SchoolConfigLoader(
        AssetTextReader { path ->
            val assetsDirectory = System.getProperty("app.assets.dir")
                ?: error("app.assets.dir test property was not configured")
            File(assetsDirectory, path).readText()
        },
    )

    @Test
    fun allSchoolConfigsLoadAndIncludeSessionAndManualRefundAmount() {
        val schools = loader.loadAll()

        assertEquals(setOf("ui", "atbu", "fuk", "other"), schools.map { it.schoolId }.toSet())
        schools.forEach { school ->
            assertTrue(school.fields.isNotEmpty())
            assertTrue("Missing selectable academic session for ${school.schoolId}",
                school.fields.any { it.id == "session" && it.type == FieldType.choice && it.source == "academic_sessions" })
            assertTrue("Missing student-entered refund amount for ${school.schoolId}",
                school.fields.any { it.id == "refund_amount" && it.type == FieldType.money })
            assertEquals("Expected exactly one amount field for ${school.schoolId}",
                1, school.fields.count { it.type == FieldType.money })
            school.fields.filter { it.required == true }.forEach { field ->
                assertNotNull(field.type)
                assertTrue("Invalid required field type for ${school.schoolId}/${field.id}",
                    field.type in FieldType.values())
            }
        }
    }

    @Test
    fun unresolvedSchoolRequirementsRemainUnresolved() {
        val atbu = loader.load("atbu.json")
        val fuk = loader.load("fuk.json")

        assertTrue(atbu.fields.any { it.required == null })
        assertTrue(fuk.fields.any { it.required == null })
    }

    @Test
    fun genericOtherSchoolTemplateRequiresSchoolNameAndStudentEnteredAmount() {
        val other = loader.load("other.json")

        assertEquals(ConfigStatus.needs_template, other.status)
        assertEquals(setOf("school_name", "refund_amount"), other.fields.filter { it.required == true }.map { it.id }.toSet())
        assertEquals("school_name", other.pdf.schoolNameField)
        assertTrue(other.fields.any { it.id == "session" && it.type == FieldType.choice && it.source == "academic_sessions" })
        assertTrue(other.fields.any { it.required == null })
    }

    @Test(expected = IllegalArgumentException::class)
    fun unknownSchoolAssetIsRejected() {
        loader.load("unknown.json")
    }
}
