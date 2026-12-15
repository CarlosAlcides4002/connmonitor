package com.Gesva.connmonitor.config

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppConfigTest {

    private fun build(
        url: String? = "https://example.com/api/ingest.php",
        id: String? = "dev-1",
        token: String? = "secret-token",
        interval: Int? = 60,
        allowHttp: Boolean = false
    ) = AppConfig.fromValues(url, id, token, interval, allowHttp)

    @Test fun validValues_areComplete() {
        assertTrue(build().isComplete)
    }

    @Test fun nullValues_areIncomplete() {
        assertFalse(build(url = null).isComplete)
        assertFalse(build(id = null).isComplete)
        assertFalse(build(token = null).isComplete)
    }

    @Test fun blankValues_areIncomplete() {
        assertFalse(build(url = "   ").isComplete)
        assertFalse(build(id = "").isComplete)
        assertFalse(build(token = "  ").isComplete)
    }

    @Test fun valuesAreTrimmed() {
        val config = build(id = "  dev-1  ")
        assertEquals("dev-1", config.deviceId)
    }

    @Test fun http_isRejectedUnlessAllowed() {
        assertFalse(build(url = "http://example.com/x").isComplete)
        assertTrue(build(url = "http://example.com/x", allowHttp = true).isComplete)
    }

    @Test fun nullOrInvalidInterval_usesDefault() {
        assertEquals(AppConfig.DEFAULT_INTERVAL_SECONDS, build(interval = null).sendIntervalSeconds)
        assertEquals(AppConfig.DEFAULT_INTERVAL_SECONDS, build(interval = 0).sendIntervalSeconds)
        assertEquals(AppConfig.DEFAULT_INTERVAL_SECONDS, build(interval = -5).sendIntervalSeconds)
    }

    @Test fun interval_isClampedToLimits() {
        assertEquals(AppConfig.MIN_INTERVAL_SECONDS, build(interval = 5).sendIntervalSeconds)
        assertEquals(AppConfig.MAX_INTERVAL_SECONDS, build(interval = 99_999).sendIntervalSeconds)
        assertEquals(120, build(interval = 120).sendIntervalSeconds)
    }

    @Test fun toString_neverShowsToken() {
        assertFalse(build(token = "secret-token").toString().contains("secret-token"))
    }
}
