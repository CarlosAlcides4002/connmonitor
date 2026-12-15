package com.Gesva.connmonitor.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.Gesva.connmonitor.config.AppConfig
import com.Gesva.connmonitor.config.ConfigReader
import com.Gesva.connmonitor.data.local.AppDatabase
import com.Gesva.connmonitor.data.local.EventRepository
import com.Gesva.connmonitor.domain.ConnectivityState
import com.Gesva.connmonitor.domain.NetworkType
import com.Gesva.connmonitor.permissions.PermissionStatus
import com.Gesva.connmonitor.service.MonitorStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DiagnosticViewModel(app: Application) : AndroidViewModel(app) {

    private val appContext = app
    private val configReader = ConfigReader(app)
    private val repository = EventRepository(AppDatabase.get(app).pendingEventDao())

    private val _config = MutableStateFlow(configReader.read())
    val config: StateFlow<AppConfig> = _config.asStateFlow()

    private val _permissions = MutableStateFlow(PermissionStatus.from(app))
    val permissions: StateFlow<PermissionStatus> = _permissions.asStateFlow()

    val monitorRunning: StateFlow<Boolean> = MonitorStatus.running
    val lastSample: StateFlow<MonitorStatus.Sample?> = MonitorStatus.lastSample

    val pendingCount: StateFlow<Int> = repository.observePendingCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** Relee la configuración del MDM y el estado de los permisos. */
    fun refresh() {
        _config.value = configReader.read()
        _permissions.value = PermissionStatus.from(appContext)
    }

    /** Solo se expone en compilaciones debug (ver MainActivity). */
    fun insertTestEvent() {
        viewModelScope.launch {
            repository.enqueue(ConnectivityState.ONLINE, NetworkType.WIFI)
        }
    }
}
