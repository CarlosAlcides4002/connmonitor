package com.Gesva.connmonitor.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ConnectivityClassifierTest {

    private fun classify(
        internet: Boolean = true,
        validated: Boolean = true,
        wifi: Boolean = false,
        cellular: Boolean = false
    ) = ConnectivityClassifier.classify(internet, validated, wifi, cellular)

    @Test fun validatedWifi_isOnlineWifi() {
        assertEquals(
            ConnectivitySnapshot(ConnectivityState.ONLINE, NetworkType.WIFI),
            classify(wifi = true)
        )
    }

    @Test fun validatedCellular_isOnlineCellular() {
        assertEquals(
            ConnectivitySnapshot(ConnectivityState.ONLINE, NetworkType.CELLULAR),
            classify(cellular = true)
        )
    }

    @Test fun notValidatedNetwork_isNoInternet() {
        // Wi-Fi conectado pero sin salida real (portal cautivo, router sin internet)
        assertEquals(
            ConnectivitySnapshot(ConnectivityState.NO_INTERNET, NetworkType.WIFI),
            classify(validated = false, wifi = true)
        )
    }

    @Test fun networkWithoutInternetCapability_isNoInternet() {
        assertEquals(
            ConnectivitySnapshot(ConnectivityState.NO_INTERNET, NetworkType.CELLULAR),
            classify(internet = false, cellular = true)
        )
    }

    @Test fun otherTransport_isOther() {
        assertEquals(
            ConnectivitySnapshot(ConnectivityState.ONLINE, NetworkType.OTHER),
            classify()
        )
    }

    @Test fun wifiTakesPrecedenceOverCellular() {
        assertEquals(NetworkType.WIFI, classify(wifi = true, cellular = true).networkType)
    }

    @Test fun noNetworkConstant_hasNoneType() {
        assertEquals(
            ConnectivitySnapshot(ConnectivityState.NO_NETWORK, NetworkType.NONE),
            ConnectivityClassifier.NO_NETWORK
        )
    }
}
