package com.Gesva.connmonitor.service

import com.Gesva.connmonitor.domain.ConnectivityState
import com.Gesva.connmonitor.domain.NetworkType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Estado del servicio visible para la pantalla de diagnóstico (mismo proceso). */
object MonitorStatus {

    data class Sample(
        val state: ConnectivityState,
        val networkType: NetworkType,
        val withLocation: Boolean,
        val atMillis: Long
    )

    private val _running = MutableStateFlow(false)
    val running: StateFlow<Boolean> = _running.asStateFlow()

    private val _lastSample = MutableStateFlow<Sample?>(null)
    val lastSample: StateFlow<Sample?> = _lastSample.asStateFlow()

    fun setRunning(value: Boolean) {
        _running.value = value
    }

    fun setLastSample(sample: Sample) {
        _lastSample.value = sample
    }
}
