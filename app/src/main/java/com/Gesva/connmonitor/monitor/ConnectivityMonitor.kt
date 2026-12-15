package com.Gesva.connmonitor.monitor

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.Gesva.connmonitor.domain.ConnectivityClassifier
import com.Gesva.connmonitor.domain.ConnectivitySnapshot
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

/** Lee el estado de la red por defecto y avisa cuando cambia. */
class ConnectivityMonitor(context: Context) {

    private val manager =
        context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    /** Estado actual, en este instante. */
    fun current(): ConnectivitySnapshot =
        manager.activeNetwork?.let { snapshotOf(it) } ?: ConnectivityClassifier.NO_NETWORK

    /** Emite el estado inicial y luego cada cambio (sin repetidos consecutivos). */
    fun changes(): Flow<ConnectivitySnapshot> = callbackFlow {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(snapshotOf(network))
            }

            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                trySend(classify(networkCapabilities))
            }

            override fun onLost(network: Network) {
                trySend(ConnectivityClassifier.NO_NETWORK)
            }
        }
        trySend(current())
        manager.registerDefaultNetworkCallback(callback)
        awaitClose { manager.unregisterNetworkCallback(callback) }
    }.distinctUntilChanged()

    private fun snapshotOf(network: Network): ConnectivitySnapshot =
        manager.getNetworkCapabilities(network)?.let { classify(it) } ?: ConnectivityClassifier.NO_NETWORK

    private fun classify(caps: NetworkCapabilities): ConnectivitySnapshot =
        ConnectivityClassifier.classify(
            hasInternetCapability = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET),
            isValidated = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED),
            isWifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI),
            isCellular = caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
        )
}
