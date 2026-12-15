package com.Gesva.connmonitor.domain

/** Reglas puras para elegir y validar posiciones. */
object LocationPolicy {

    const val MAX_FIX_AGE_MS = 10 * 60_000L
    private const val FUTURE_TOLERANCE_MS = 60_000L
    private const val SIGNIFICANT_TIME_MS = 2 * 60_000L
    private const val UNKNOWN_ACCURACY_METERS = 10_000f
    private const val SIGNIFICANTLY_LESS_ACCURATE_METERS = 200f

    /** Una posición solo se adjunta al evento si es reciente. */
    fun isFresh(fix: LocationFix, nowMillis: Long, maxAgeMs: Long = MAX_FIX_AGE_MS): Boolean {
        val age = nowMillis - fix.timeMillis
        return age <= maxAgeMs && age >= -FUTURE_TOLERANCE_MS
    }

    /** ¿El candidato es mejor que la posición actual? (más nuevo y/o más preciso). */
    fun isBetter(current: LocationFix?, candidate: LocationFix): Boolean {
        if (current == null) return true

        val timeDelta = candidate.timeMillis - current.timeMillis
        if (timeDelta > SIGNIFICANT_TIME_MS) return true
        if (timeDelta < -SIGNIFICANT_TIME_MS) return false

        val accuracyDelta = (candidate.accuracyMeters ?: UNKNOWN_ACCURACY_METERS) -
            (current.accuracyMeters ?: UNKNOWN_ACCURACY_METERS)
        val isMoreAccurate = accuracyDelta < 0
        val isLessAccurate = accuracyDelta > 0
        val isSignificantlyLessAccurate = accuracyDelta > SIGNIFICANTLY_LESS_ACCURATE_METERS
        val isNewer = timeDelta > 0

        return isMoreAccurate ||
            (isNewer && !isLessAccurate) ||
            (isNewer && !isSignificantlyLessAccurate)
    }
}
