package com.nelfrefund.app.data

import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.util.UUID

class RefundRequestRepository(
    private val dao: RefundRequestDao,
    private val clock: () -> Long = System::currentTimeMillis,
    private val newId: () -> String = { UUID.randomUUID().toString() },
    private val json: Json = Json,
) {
    fun observeAll(): Flow<List<RefundRequestEntity>> = dao.observeAll()

    suspend fun getById(id: String): RefundRequestEntity? = dao.getById(id)

    suspend fun save(
        schoolId: String,
        fields: Map<String, String>,
        id: String? = null,
    ): String {
        require(schoolId.isNotBlank()) { "School id must not be blank" }
        val now = clock()
        val existing = if (id == null) null else dao.getById(id)
        val requestId = existing?.id ?: id ?: newId()
        dao.upsert(
            RefundRequestEntity(
                id = requestId,
                schoolId = schoolId,
                fieldsJson = json.encodeToString(fields),
                createdAt = existing?.createdAt ?: now,
                updatedAt = now,
            ),
        )
        return requestId
    }

    suspend fun delete(id: String) = dao.deleteById(id)

    fun fields(request: RefundRequestEntity): Map<String, String> =
        json.parseToJsonElement(request.fieldsJson).jsonObject.mapValues { (_, value) ->
            value.jsonPrimitive.content
        }
}
