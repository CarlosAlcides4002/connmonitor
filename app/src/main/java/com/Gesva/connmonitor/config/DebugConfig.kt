package com.Gesva.connmonitor.config

/**
 * Configuración de respaldo SOLO para compilaciones debug cuando el MDM no entrega nada.
 * En release se ignora por completo (ver ConfigReader).
 *
 * IMPORTANTE: usa un token de PRUEBA que puedas revocar. No subas un token real a Git.
 */
object DebugConfig {
    const val SERVER_URL = "https://tu-dominio.com/api/v1/ingest.php"
    const val DEVICE_ID = "debug-device-001"
    const val DEVICE_TOKEN = ""
    const val SEND_INTERVAL_SECONDS = 60
}

