package com.Gesva.connmonitor

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import com.Gesva.connmonitor.permissions.AppPermissions
import com.Gesva.connmonitor.service.MonitorService
import com.Gesva.connmonitor.ui.DiagnosticActions
import com.Gesva.connmonitor.ui.DiagnosticScreen
import com.Gesva.connmonitor.ui.DiagnosticViewModel
import com.Gesva.connmonitor.ui.theme.ConnMonitorTheme

class MainActivity : ComponentActivity() {

    private val viewModel: DiagnosticViewModel by viewModels()

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            refreshAndStartService()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val isDebuggable = (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        val actions = DiagnosticActions(
            onInsertTestEvent = viewModel::insertTestEvent,
            onRequestPermissions = { permissionLauncher.launch(AppPermissions.runtimePermissionsToRequest()) },
            onOpenSettings = ::openAppSettings,
            onStartService = { refreshAndStartService() },
            onStopService = { MonitorService.stop(this) }
        )
        setContent {
            ConnMonitorTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    DiagnosticScreen(
                        viewModel = viewModel,
                        showDebugTools = isDebuggable,
                        actions = actions,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Al abrir la app (o volver a ella) se relee el MDM y se asegura que el servicio corra.
        refreshAndStartService()
    }

    private fun refreshAndStartService() {
        viewModel.refresh()
        MonitorService.start(this) // no hace nada si falta el permiso de ubicación
    }

    private fun openAppSettings() {
        startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
        )
    }
}
