package com.Gesva.connmonitor.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.Gesva.connmonitor.domain.EventStatus

@Entity(
    tableName = "pending_events",
    indices = [
        Index(value = ["event_id"], unique = true),
        Index(value = ["status", "next_retry_at"])
    ]
)
data class PendingEvent(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "local_id") val localId: Long = 0,
    @ColumnInfo(name = "event_id") val eventId: String,
    /** Milisegundos desde epoch (UTC). */
    @ColumnInfo(name = "recorded_at_utc") val recordedAtUtc: Long,
    @ColumnInfo(name = "connectivity_state") val connectivityState: String,
    @ColumnInfo(name = "network_type") val networkType: String,
    @ColumnInfo(name = "latitude") val latitude: Double? = null,
    @ColumnInfo(name = "longitude") val longitude: Double? = null,
    @ColumnInfo(name = "accuracy_meters") val accuracyMeters: Float? = null,
    @ColumnInfo(name = "retry_count") val retryCount: Int = 0,
    @ColumnInfo(name = "next_retry_at") val nextRetryAt: Long = 0,
    @ColumnInfo(name = "status") val status: String = EventStatus.PENDING
)
