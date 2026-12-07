package com.nelfrefund.app.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RefundRequestRepositoryTest {
    private lateinit var database: RefundDatabase
    private lateinit var repository: RefundRequestRepository
    private var now = 1_000L

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, RefundDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = RefundRequestRepository(
            dao = database.refundRequestDao(),
            clock = { now },
            newId = { "fake-request-id" },
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun savesUpdatesListsAndDeletesRequestLocally() = runBlocking {
        val id = repository.save("fuk", mapOf("full_name" to "Test Student"))
        val created = repository.getById(id)
        assertNotNull(created)
        assertEquals(1_000L, created?.createdAt)
        assertEquals(mapOf("full_name" to "Test Student"), created?.let(repository::fields))

        now = 2_000L
        repository.save("fuk", mapOf("full_name" to "Test Student", "account_number" to "0000000000"), id)
        val updated = repository.getById(id)
        assertEquals(1_000L, updated?.createdAt)
        assertEquals(2_000L, updated?.updatedAt)
        assertEquals(1, repository.observeAll().first().size)

        repository.delete(id)
        assertNull(repository.getById(id))
        assertFalse(repository.observeAll().first().any { it.id == id })
    }
}
