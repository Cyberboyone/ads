package com.nelfrefund.app.data

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [RefundRequestEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class RefundDatabase : RoomDatabase() {
    abstract fun refundRequestDao(): RefundRequestDao
}
