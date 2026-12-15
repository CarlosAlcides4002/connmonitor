package com.Gesva.connmonitor.permissions

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

data class PermissionStatus(
    val location: Boolean,
    val backgroundLocation: Boolean,
    val notifications: Boolean
) {
    companion object {
        fun from(context: Context) = PermissionStatus(
            location = AppPermissions.hasLocation(context),
            backgroundLocation = AppPermissions.hasBackgroundLocation(context),
            notifications = AppPermissions.hasNotifications(context)
        )
    }
}

object AppPermissions {

    fun hasLocation(context: Context): Boolean =
        granted(context, Manifest.permission.ACCESS_FINE_LOCATION) ||
            granted(context, Manifest.permission.ACCESS_COARSE_LOCATION)

    /** "Permitir todo el tiempo". Antes de Android 10 no existe como permiso aparte. */
    fun hasBackgroundLocation(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            granted(context, Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        } else {
            hasLocation(context)
        }

    fun hasNotifications(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            granted(context, Manifest.permission.POST_NOTIFICATIONS)
        } else {
            true
        }

    /** Permisos que se pueden pedir con un diálogo. El de segundo plano se concede en Ajustes o por MDM. */
    fun runtimePermissionsToRequest(): Array<String> {
        val list = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            list += Manifest.permission.POST_NOTIFICATIONS
        }
        return list.toTypedArray()
    }

    private fun granted(context: Context, permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
}
