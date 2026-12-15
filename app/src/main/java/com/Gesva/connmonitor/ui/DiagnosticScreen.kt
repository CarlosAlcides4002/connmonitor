package com.Gesva.connmonitor.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.Gesva.connmonitor.R
import com.Gesva.connmonitor.config.AppConfig
import com.Gesva.connmonitor.domain.ConnectivityState
import com.Gesva.connmonitor.domain.NetworkType
import com.Gesva.connmonitor.permissions.PermissionStatus
import com.Gesva.connmonitor.service.MonitorStatus
import com.Gesva.connmonitor.ui.theme.ConnMonitorTheme
import java.text.DateFormat
import java.util.Date

data class DiagnosticUiState(
    val config: AppConfig,
    val pendingCount: Int,
    val permissions: PermissionStatus,
    val monitorRunning: Boolean,
    val lastSample: MonitorStatus.Sample?
)

data class DiagnosticActions(
    val onInsertTestEvent: () -> Unit = {},
    val onRequestPermissions: () -> Unit = {},
    val onOpenSettings: () -> Unit = {},
    val onStartService: () -> Unit = {},
    val onStopService: () -> Unit = {}
)

/** Versión con estado: conecta el ViewModel con la pantalla. */
@Composable
fun DiagnosticScreen(
    viewModel: DiagnosticViewModel,
    showDebugTools: Boolean,
    actions: DiagnosticActions,
    modifier: Modifier = Modifier
) {
    val config by viewModel.config.collectAsState()
    val pending by viewModel.pendingCount.collectAsState()
    val permissions by viewModel.permissions.collectAsState()
    val running by viewModel.monitorRunning.collectAsState()
    val lastSample by viewModel.lastSample.collectAsState()

    DiagnosticContent(
        state = DiagnosticUiState(config, pending, permissions, running, lastSample),
        showDebugTools = showDebugTools,
        actions = actions,
        modifier = modifier
    )
}

/** Versión sin estado: no depende del ViewModel, por eso se puede previsualizar. */
@Composable
fun DiagnosticContent(
    state: DiagnosticUiState,
    showDebugTools: Boolean,
    actions: DiagnosticActions,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = stringResource(R.string.diag_title),
            style = MaterialTheme.typography.headlineSmall
        )

        // Configuración
        Text(
            if (state.config.isComplete) {
                stringResource(R.string.diag_config_ok)
            } else {
                stringResource(R.string.diag_config_incomplete)
            }
        )
        Text(stringResource(R.string.diag_device, state.config.deviceId.ifBlank { "—" }))
        Text(stringResource(R.string.diag_interval, state.config.sendIntervalSeconds))

        // Servicio
        Text(
            if (state.monitorRunning) {
                stringResource(R.string.diag_service_running)
            } else {
                stringResource(R.string.diag_service_stopped)
            }
        )
        Text(lastSampleText(state.lastSample))
        Text(stringResource(R.string.diag_pending, state.pendingCount))

        // Permisos
        Text(stringResource(R.string.diag_perm_location, yesNo(state.permissions.location)))
        Text(stringResource(R.string.diag_perm_background, yesNo(state.permissions.backgroundLocation)))
        Text(stringResource(R.string.diag_perm_notifications, yesNo(state.permissions.notifications)))

        if (showDebugTools) {
            Button(onClick = actions.onRequestPermissions) {
                Text(stringResource(R.string.diag_request_permissions))
            }
            OutlinedButton(onClick = actions.onOpenSettings) {
                Text(stringResource(R.string.diag_open_settings))
            }
            Button(onClick = actions.onStartService) {
                Text(stringResource(R.string.diag_start_service))
            }
            OutlinedButton(onClick = actions.onStopService) {
                Text(stringResource(R.string.diag_stop_service))
            }
            OutlinedButton(onClick = actions.onInsertTestEvent) {
                Text(stringResource(R.string.diag_insert_test))
            }
        }
    }
}

@Composable
private fun yesNo(value: Boolean): String =
    stringResource(if (value) R.string.common_yes else R.string.common_no)

@Composable
private fun lastSampleText(sample: MonitorStatus.Sample?): String {
    if (sample == null) return stringResource(R.string.diag_no_sample)
    val location = stringResource(
        if (sample.withLocation) R.string.diag_with_location else R.string.diag_without_location
    )
    val time = DateFormat.getTimeInstance(DateFormat.MEDIUM).format(Date(sample.atMillis))
    return stringResource(
        R.string.diag_last_sample,
        sample.state.name,
        sample.networkType.name,
        location,
        time
    )
}

@Preview(showBackground = true)
@Composable
private fun DiagnosticContentPreview() {
    ConnMonitorTheme {
        DiagnosticContent(
            state = DiagnosticUiState(
                config = AppConfig.fromValues(
                    serverUrl = "https://example.com/api/v1/ingest.php",
                    deviceId = "demo-001",
                    deviceToken = "token",
                    sendIntervalSeconds = 60
                ),
                pendingCount = 12,
                permissions = PermissionStatus(location = true, backgroundLocation = false, notifications = true),
                monitorRunning = true,
                lastSample = MonitorStatus.Sample(
                    ConnectivityState.ONLINE, NetworkType.WIFI, withLocation = true, atMillis = 0L
                )
            ),
            showDebugTools = true,
            actions = DiagnosticActions()
        )
    }
}
