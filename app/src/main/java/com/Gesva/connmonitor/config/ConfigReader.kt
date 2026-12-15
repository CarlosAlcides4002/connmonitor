package com.Gesva.connmonitor.config

import android.content.Context
import android.content.RestrictionsManager
import android.content.pm.ApplicationInfo
import android.os.Bundle

/**
 * Lee la configuración administrada que entrega el MDM (ManageEngine).
 * No guarda el token en disco: se vuelve a leer del MDM cuando hace falta.
 */
class ConfigReader(private val context: Context) {

    fun read(): AppConfig {
        val debuggable = isDebuggable()
        val manager = context.getSystemService(Context.RESTRICTIONS_SERVICE) as RestrictionsManager
        val bundle = manager.applicationRestrictions

        val fromMdm = AppConfig.fromValues(
            serverUrl = bundle.getString(KEY_SERVER_URL),
            deviceId = bundle.getString(KEY_DEVICE_ID),
            deviceToken = bundle.getString(KEY_DEVICE_TOKEN),
            sendIntervalSeconds = bundle.intOrNull(KEY_SEND_INTERVAL),
            allowInsecureHttp = debuggable
        )

        if (fromMdm.isComplete || !debuggable) return fromMdm

        return AppConfig.fromValues(
            serverUrl = DebugConfig.SERVER_URL,
            deviceId = DebugConfig.DEVICE_ID,
            deviceToken = DebugConfig.DEVICE_TOKEN,
            sendIntervalSeconds = DebugConfig.SEND_INTERVAL_SECONDS,
            allowInsecureHttp = true
        )
    }

    private fun isDebuggable(): Boolean =
        (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

    // Algunos MDM entregan los enteros como texto, por eso se aceptan ambos tipos.
    @Suppress("DEPRECATION")
    private fun Bundle.intOrNull(key: String): Int? = when (val value = get(key)) {
        is Int -> value
        is String -> value.trim().toIntOrNull()
        else -> null
    }

    companion object {
        const val KEY_SERVER_URL = "server_url"
        const val KEY_DEVICE_ID = "device_id"
        const val KEY_DEVICE_TOKEN = "device_token"
        const val KEY_SEND_INTERVAL = "send_interval_seconds"
    }
}
