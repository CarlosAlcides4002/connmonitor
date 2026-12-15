package com.Gesva.connmonitor.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.Gesva.connmonitor.domain.EventStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PendingEventDaoTest {

    private lateinit var db: AppDatabase
    private lateinit var dao: PendingEventDao

    @Before fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.pendingEventDao()
    }

    @After fun tearDown() {
        db.close()
    }

    private fun event(id: String, recordedAt: Long, nextRetryAt: Long = 0) = PendingEvent(
        eventId = id,
        recordedAtUtc = recordedAt,
        connectivityState = "ONLINE",
        networkType = "WIFI",
        nextRetryAt = nextRetryAt
    )

    @Test fun duplicateEventId_isIgnored() = runBlocking {
        assertTrue(dao.insert(event("a", 1)) > 0)
        assertEquals(-1L, dao.insert(event("a", 2)))
        assertEquals(1, dao.count())
    }

    @Test fun nextBatch_isOrderedAndRespectsLimit() = runBlocking {
        dao.insert(event("c", 30))
        dao.insert(event("a", 10))
        dao.insert(event("b", 20))
        val batch = dao.nextBatch(now = 1_000, limit = 2)
        assertEquals(listOf("a", "b"), batch.map { it.eventId })
    }

    @Test fun nextBatch_skipsEventsWaitingForRetry() = runBlocking {
        dao.insert(event("ready", 10, nextRetryAt = 0))
        dao.insert(event("later", 20, nextRetryAt = 5_000))
        val batch = dao.nextBatch(now = 1_000, limit = 10)
        assertEquals(listOf("ready"), batch.map { it.eventId })
    }

    @Test fun deleteByEventIds_removesOnlyThoseIds() = runBlocking {
        dao.insert(event("a", 1))
        dao.insert(event("b", 2))
        dao.insert(event("c", 3))
        assertEquals(2, dao.deleteByEventIds(listOf("a", "c")))
        assertEquals(listOf("b"), dao.nextBatch(1_000, 10).map { it.eventId })
    }

    @Test fun markFailed_excludesFromBatch() = runBlocking {
        dao.insert(event("a", 1))
        dao.insert(event("b", 2))
        dao.markFailed(listOf("a"))
        assertEquals(listOf("b"), dao.nextBatch(1_000, 10).map { it.eventId })
        assertEquals(2, dao.count()) // sigue guardado, no se borra
    }

    @Test fun scheduleRetry_incrementsCounterAndDelays() = runBlocking {
        dao.insert(event("a", 1))
        dao.scheduleRetry(listOf("a"), nextRetryAt = 9_000)
        assertTrue(dao.nextBatch(now = 1_000, limit = 10).isEmpty())
        val retried = dao.nextBatch(now = 9_000, limit = 10).single()
        assertEquals(1, retried.retryCount)
        assertEquals(EventStatus.PENDING, retried.status)
    }

    @Test fun insertAndTrim_dropsOldestBeyondLimit() = runBlocking {
        dao.insertAndTrim(event("a", 10), maxSize = 2)
        dao.insertAndTrim(event("b", 20), maxSize = 2)
        dao.insertAndTrim(event("c", 30), maxSize = 2)
        assertEquals(listOf("b", "c"), dao.nextBatch(1_000, 10).map { it.eventId })
    }

    @Test fun observeCount_reflectsInserts() = runBlocking {
        dao.insert(event("a", 1))
        dao.insert(event("b", 2))
        assertEquals(2, dao.observeCount().first())
    }
}
