package com.Gesva.connmonitor.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Reinicia el monitoreo al encender el equipo o tras actualizar la app. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> MonitorService.start(context)
        }
    }
}
