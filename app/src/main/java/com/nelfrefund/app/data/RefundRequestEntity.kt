package com.nelfrefund.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "refund_requests")
data class RefundRequestEntity(
    @PrimaryKey val id: String,
    val schoolId: String,
    /** JSON object of field id to value; the app never logs or transmits this sensitive data. */
    val fieldsJson: String,
    val createdAt: Long,
    val updatedAt: Long,
)
