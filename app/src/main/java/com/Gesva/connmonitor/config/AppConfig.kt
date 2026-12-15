package com.Gesva.connmonitor.config

data class AppConfig(
    val serverUrl: String,
    val deviceId: String,
    val deviceToken: String,
    val sendIntervalSeconds: Int,
    val allowInsecureHttp: Boolean = false
) {
    val isComplete: Boolean
        get() = serverUrl.isNotBlank() &&
                deviceId.isNotBlank() &&
                deviceToken.isNotBlank() &&
                hasValidScheme()

    private fun hasValidScheme(): Boolean =
        serverUrl.startsWith("https://", ignoreCase = true) ||
                (allowInsecureHttp && serverUrl.startsWith("http://", ignoreCase = true))

    /** Nunca imprime el token completo (evita filtrarlo en logs). */
    override fun toString(): String =
        "AppConfig(serverUrl=$serverUrl, deviceId=$deviceId, deviceToken=***, " +
                "sendIntervalSeconds=$sendIntervalSeconds)"

    companion object {
        const val DEFAULT_INTERVAL_SECONDS = 60
        const val MIN_INTERVAL_SECONDS = 30
        const val MAX_INTERVAL_SECONDS = 900

        fun fromValues(
            serverUrl: String?,
            deviceId: String?,
            deviceToken: String?,
            sendIntervalSeconds: Int?,
            allowInsecureHttp: Boolean = false
        ): AppConfig {
            val interval = when {
                sendIntervalSeconds == null || sendIntervalSeconds <= 0 -> DEFAULT_INTERVAL_SECONDS
                else -> sendIntervalSeconds.coerceIn(MIN_INTERVAL_SECONDS, MAX_INTERVAL_SECONDS)
            }
            return AppConfig(
                serverUrl = serverUrl?.trim().orEmpty(),
                deviceId = deviceId?.trim().orEmpty(),
                deviceToken = deviceToken?.trim().orEmpty(),
                sendIntervalSeconds = interval,
                allowInsecureHttp = allowInsecureHttp
            )
        }
    }
}
