package com.Gesva.connmonitor.domain

enum class ConnectivityState { ONLINE, NO_INTERNET, NO_NETWORK }

enum class NetworkType { WIFI, CELLULAR, OTHER, NONE }

/** Si cambias estos valores, actualiza también los literales en PendingEventDao. */
object EventStatus {
    const val PENDING = "PENDING"
    const val FAILED = "FAILED"
}

data class ConnectivitySnapshot(
    val state: ConnectivityState,
    val networkType: NetworkType
)

data class LocationFix(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float?,
    /** Milisegundos desde epoch (UTC) en que se obtuvo la posición. */
    val timeMillis: Long
)
