package com.nelfrefund.app.domain

import android.content.Context
import kotlinx.serialization.SerializationException
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import java.io.IOException

class SchoolConfigLoader(
    private val assets: AssetTextReader,
    private val json: Json = Json {
        ignoreUnknownKeys = false
        isLenient = false
    },
) {
    fun loadAll(): List<SchoolConfig> = SCHOOL_ASSETS.map(::load)

    fun load(assetName: String): SchoolConfig {
        require(assetName in SCHOOL_ASSETS) { "Unknown school configuration" }
        val text = try {
            assets.read("schools/$assetName")
        } catch (exception: IOException) {
            throw IllegalStateException("Unable to read school configuration: $assetName", exception)
        }
        return try {
            json.decodeFromString<SchoolConfig>(text).also(::validate)
        } catch (exception: SerializationException) {
            throw IllegalArgumentException("Invalid school configuration: $assetName", exception)
        }
    }

    private fun validate(config: SchoolConfig) {
        require(config.schoolId.isNotBlank()) { "School id must not be blank" }
        require(config.name.isNotBlank()) { "School name must not be blank" }
        require(config.fields.map(SchoolField::id).distinct().size == config.fields.size) {
            "School field ids must be unique"
        }
        require(config.fields.all { it.id.isNotBlank() && it.label.isNotBlank() }) {
            "Every school field needs an id and label"
        }
        require(config.fields.all { it.length == null || it.length > 0 }) {
            "Field lengths must be positive"
        }
        require(config.fields.filter { it.source in setOf("eligibility_categories", "academic_sessions") }
            .all { it.type == FieldType.choice }) {
            "Fields backed by configured choices must use the choice type"
        }
        if (config.eligibilityCategories.isNotEmpty()) {
            require(config.fields.any { it.source == "eligibility_categories" }) {
                "Eligibility categories need a matching choice field"
            }
        }
        require(config.pdf.title.isNotBlank() && config.pdf.unofficialNotice.isNotBlank()) {
            "PDF title and unofficial notice are required"
        }
        config.pdf.schoolNameField?.let { schoolNameField ->
            require(config.fields.any { it.id == schoolNameField && it.type == FieldType.text }) {
                "PDF school-name substitution must reference a text field"
            }
        }
    }

    companion object {
        val SCHOOL_ASSETS = listOf("ui.json", "atbu.json", "fuk.json", "other.json")
    }
}

fun interface AssetTextReader {
    fun read(path: String): String
}

class AndroidAssetTextReader(context: Context) : AssetTextReader {
    private val assets = context.applicationContext.assets

    override fun read(path: String): String = assets.open(path).bufferedReader().use { it.readText() }
}
