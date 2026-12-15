package com.Gesva.connmonitor.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.Gesva.connmonitor.MainActivity
import com.Gesva.connmonitor.R
import com.Gesva.connmonitor.config.ConfigReader
import com.Gesva.connmonitor.data.local.AppDatabase
import com.Gesva.connmonitor.data.local.EventRepository
import com.Gesva.connmonitor.domain.ConnectivitySnapshot
import com.Gesva.connmonitor.domain.LocationPolicy
import com.Gesva.connmonitor.monitor.ConnectivityMonitor
import com.Gesva.connmonitor.monitor.LocationSource
import com.Gesva.connmonitor.monitor.PlatformLocationSource
import com.Gesva.connmonitor.permissions.AppPermissions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/**
 * Servicio en primer plano (tipo ubicación) que:
 *  - guarda una muestra de conectividad + ubicación cada `send_interval_seconds` (latido), y
 *  - guarda una muestra extra cuando el estado de la red cambia.
 * No envía nada al servidor: eso es la Fase 3. Solo llena la cola local.
 */
class MonitorService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var monitorJob: Job? = null

    private lateinit var repository: EventRepository
    private lateinit var connectivity: ConnectivityMonitor
    private lateinit var location: LocationSource
    private lateinit var configReader: ConfigReader

    override fun onCreate() {
        super.onCreate()
        repository = EventRepository(AppDatabase.get(this).pendingEventDao())
        connectivity = ConnectivityMonitor(this)
        location = PlatformLocationSource(this)
        configReader = ConfigReader(this)
        createNotificationChannel()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!enterForeground()) {
            stopSelf()
            return START_NOT_STICKY
        }
        MonitorStatus.setRunning(true)
        startMonitoring()
        return START_STICKY // si el sistema lo mata, intenta reiniciarlo
    }

    override fun onDestroy() {
        monitorJob?.cancel()
        scope.cancel()
        location.stop()
        MonitorStatus.setRunning(false)
        super.onDestroy()
    }

    // ---- Primer plano ----

    private fun enterForeground(): Boolean = try {
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            buildNotification(),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
        )
        true
    } catch (e: Exception) {
        // Ej.: sin permiso de ubicación (Android 14+) o inicio no permitido desde segundo plano.
        Log.e(TAG, "No se pudo pasar a primer plano", e)
        false
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.monitor_channel_name),
            NotificationManager.IMPORTANCE_LOW
        )
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation) // reemplazar luego por un ícono propio
            .setContentTitle(getString(R.string.monitor_notification_title))
            .setContentText(getString(R.string.monitor_notification_text))
            .setContentIntent(openApp)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }

    // ---- Monitoreo ----

    private fun startMonitoring() {
        if (monitorJob?.isActive == true) return
        monitorJob = scope.launch {
            launch { observeConnectivityChanges() }
            heartbeatLoop()
        }
    }

    /** Muestra extra cuando cambia la red. drop(1) omite el estado inicial (ya lo cubre el latido). */
    @OptIn(FlowPreview::class)
    private suspend fun observeConnectivityChanges() {
        connectivity.changes()
            .drop(1)
            .debounce(CHANGE_DEBOUNCE_MS) // evita ruido mientras Android valida la red
            .collect { snapshot ->
                if (configReader.read().isComplete) record(snapshot)
            }
    }

    private suspend fun heartbeatLoop() {
        while (true) {
            val config = configReader.read() // se relee: el MDM puede cambiar la configuración
            if (config.isComplete) {
                location.start() // idempotente; reintenta si el permiso llegó después
                record(connectivity.current())
                delay(config.sendIntervalSeconds * 1_000L)
            } else {
                Log.w(TAG, "Configuración incompleta; esperando al MDM")
                delay(CONFIG_RECHECK_MS)
            }
        }
    }

    private suspend fun record(snapshot: ConnectivitySnapshot) {
        try {
            val now = System.currentTimeMillis()
            val fix = location.latest?.takeIf { LocationPolicy.isFresh(it, now) }
            repository.enqueue(
                state = snapshot.state,
                network = snapshot.networkType,
                latitude = fix?.latitude,
                longitude = fix?.longitude,
                accuracyMeters = fix?.accuracyMeters
            )
            MonitorStatus.setLastSample(
                MonitorStatus.Sample(snapshot.state, snapshot.networkType, fix != null, now)
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "No se pudo guardar la muestra", e)
        }
    }

    companion object {
        private const val TAG = "MonitorService"
        private const val CHANNEL_ID = "monitor"
        private const val NOTIFICATION_ID = 1001
        private const val CHANGE_DEBOUNCE_MS = 3_000L
        private const val CONFIG_RECHECK_MS = 60_000L

        /** Inicia el servicio. Devuelve false si falta el permiso de ubicación o Android lo rechaza. */
        fun start(context: Context): Boolean {
            if (!AppPermissions.hasLocation(context)) return false
            return try {
                ContextCompat.startForegroundService(context, Intent(context, MonitorService::class.java))
                true
            } catch (e: Exception) {
                Log.e(TAG, "No se pudo iniciar el servicio", e)
                false
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, MonitorService::class.java))
        }
    }
}
