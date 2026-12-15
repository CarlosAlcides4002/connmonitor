package com.Gesva.connmonitor.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
abstract class PendingEventDao {

    /** Devuelve -1 si el eventId ya existía (duplicado ignorado). */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insert(event: PendingEvent): Long

    /** Siguiente lote listo para enviar, del más antiguo al más nuevo. */
    @Query(
        "SELECT * FROM pending_events " +
            "WHERE status = 'PENDING' AND next_retry_at <= :now " +
            "ORDER BY recorded_at_utc ASC, local_id ASC LIMIT :limit"
    )
    abstract suspend fun nextBatch(now: Long, limit: Int): List<PendingEvent>

    /** Solo debe llamarse tras confirmación del servidor (HTTP 200). */
    @Query("DELETE FROM pending_events WHERE event_id IN (:eventIds)")
    abstract suspend fun deleteByEventIds(eventIds: List<String>): Int

    @Query("UPDATE pending_events SET status = 'FAILED' WHERE event_id IN (:eventIds)")
    abstract suspend fun markFailed(eventIds: List<String>): Int

    @Query(
        "UPDATE pending_events SET retry_count = retry_count + 1, next_retry_at = :nextRetryAt " +
            "WHERE event_id IN (:eventIds)"
    )
    abstract suspend fun scheduleRetry(eventIds: List<String>, nextRetryAt: Long): Int

    @Query("SELECT COUNT(*) FROM pending_events")
    abstract fun observeCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM pending_events")
    abstract suspend fun count(): Int

    @Query(
        "DELETE FROM pending_events WHERE local_id IN " +
            "(SELECT local_id FROM pending_events ORDER BY recorded_at_utc ASC, local_id ASC LIMIT :excess)"
    )
    abstract suspend fun deleteOldest(excess: Int): Int

    /** Inserta y, si la cola supera el tope, descarta los eventos más antiguos. */
    @Transaction
    open suspend fun insertAndTrim(event: PendingEvent, maxSize: Int): Long {
        val id = insert(event)
        val excess = count() - maxSize
        if (excess > 0) deleteOldest(excess)
        return id
    }
}
