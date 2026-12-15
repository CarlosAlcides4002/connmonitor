package com.Gesva.connmonitor.data.local

import com.Gesva.connmonitor.domain.ConnectivityState
import com.Gesva.connmonitor.domain.NetworkType
import java.util.UUID
import kotlinx.coroutines.flow.Flow

class EventRepository(
    private val dao: PendingEventDao,
    private val clock: () -> Long = { System.currentTimeMillis() },
    private val newId: () -> String = { UUID.randomUUID().toString() },
    private val maxQueueSize: Int = MAX_QUEUE_SIZE
) {

    /** Encola un evento localmente. No depende de internet. */
    suspend fun enqueue(
        state: ConnectivityState,
        network: NetworkType,
        latitude: Double? = null,
        longitude: Double? = null,
        accuracyMeters: Float? = null
    ): Long {
        val event = PendingEvent(
            eventId = newId(),
            recordedAtUtc = clock(),
            connectivityState = state.name,
            networkType = network.name,
            latitude = latitude,
            longitude = longitude,
            accuracyMeters = accuracyMeters
        )
        return dao.insertAndTrim(event, maxQueueSize)
    }

    fun observePendingCount(): Flow<Int> = dao.observeCount()

    companion object {
        const val MAX_QUEUE_SIZE = 3_000
    }
}
