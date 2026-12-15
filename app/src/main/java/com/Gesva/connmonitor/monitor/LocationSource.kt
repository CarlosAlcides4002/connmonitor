package com.Gesva.connmonitor.monitor

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import android.util.Log
import com.Gesva.connmonitor.domain.LocationFix
import com.Gesva.connmonitor.domain.LocationPolicy
import com.Gesva.connmonitor.permissions.AppPermissions

/** Fuente de ubicación. Se separa en interfaz para poder cambiarla (por ejemplo a Fused) sin tocar el servicio. */
interface LocationSource {
    /** Mejor posición conocida, o null si no hay ninguna. Puede ser antigua: valida con LocationPolicy.isFresh. */
    val latest: LocationFix?

    /** Idempotente: si ya está iniciada o falta el permiso, no hace nada. */
    fun start()

    fun stop()
}

/** Usa el LocationManager de Android (no depende de Google Play Services). */
class PlatformLocationSource(
    context: Context,
    private val intervalMs: Long = DEFAULT_INTERVAL_MS
) : LocationSource {

    private val appContext = context.applicationContext
    private val manager = appContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    @Volatile
    private var current: LocationFix? = null
    private var started = false

    override val latest: LocationFix? get() = current

    // Se implementan todos los métodos: en Android < 11 los de proveedor son abstractos.
    private val listener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            offer(location.toFix())
        }

        @Deprecated("Deprecated in Java")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit

        override fun onProviderEnabled(provider: String) = Unit

        override fun onProviderDisabled(provider: String) = Unit
    }

    @SuppressLint("MissingPermission") // se comprueba con AppPermissions antes de usarlo
    override fun start() {
        if (started) return
        if (!AppPermissions.hasLocation(appContext)) {
            Log.w(TAG, "Sin permiso de ubicación; no se inicia")
            return
        }
        started = true
        PROVIDERS.forEach { provider ->
            try {
                if (provider !in manager.allProviders) return@forEach
                manager.getLastKnownLocation(provider)?.let { offer(it.toFix()) }
                manager.requestLocationUpdates(provider, intervalMs, 0f, listener, Looper.getMainLooper())
            } catch (e: SecurityException) {
                Log.w(TAG, "Sin permiso para el proveedor $provider")
            } catch (e: IllegalArgumentException) {
                Log.w(TAG, "Proveedor no disponible: $provider")
            }
        }
    }

    override fun stop() {
        if (!started) return
        started = false
        try {
            manager.removeUpdates(listener)
        } catch (e: SecurityException) {
            Log.w(TAG, "No se pudo detener la ubicación", e)
        }
    }

    private fun offer(fix: LocationFix) {
        if (LocationPolicy.isBetter(current, fix)) current = fix
    }

    private fun Location.toFix() = LocationFix(
        latitude = latitude,
        longitude = longitude,
        accuracyMeters = if (hasAccuracy()) accuracy else null,
        timeMillis = time
    )

    companion object {
        private const val TAG = "PlatformLocationSource"
        const val DEFAULT_INTERVAL_MS = 5 * 60_000L
        private val PROVIDERS = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
    }
}
