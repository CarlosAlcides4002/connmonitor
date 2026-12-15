package com.Gesva.connmonitor.domain

/** Lógica pura (sin Android) que decide el estado de conectividad. Fácil de probar. */
object ConnectivityClassifier {

    val NO_NETWORK = ConnectivitySnapshot(ConnectivityState.NO_NETWORK, NetworkType.NONE)

    /**
     * ONLINE solo si la red declara internet Y Android la validó (llegó a internet de verdad).
     * Una red sin validar (portal cautivo, Wi-Fi sin salida) cuenta como NO_INTERNET.
     */
    fun classify(
        hasInternetCapability: Boolean,
        isValidated: Boolean,
        isWifi: Boolean,
        isCellular: Boolean
    ): ConnectivitySnapshot {
        val type = when {
            isWifi -> NetworkType.WIFI
            isCellular -> NetworkType.CELLULAR
            else -> NetworkType.OTHER
        }
        val state = if (hasInternetCapability && isValidated) {
            ConnectivityState.ONLINE
        } else {
            ConnectivityState.NO_INTERNET
        }
        return ConnectivitySnapshot(state, type)
    }
}
