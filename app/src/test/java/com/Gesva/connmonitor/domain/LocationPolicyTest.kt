package com.Gesva.connmonitor.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocationPolicyTest {

    private fun fix(timeMillis: Long, accuracy: Float? = 50f) =
        LocationFix(latitude = 12.13, longitude = -86.25, accuracyMeters = accuracy, timeMillis = timeMillis)

    private val now = 1_000_000_000L

    // ---- isFresh ----

    @Test fun recentFix_isFresh() {
        assertTrue(LocationPolicy.isFresh(fix(now - 60_000), now))
    }

    @Test fun oldFix_isNotFresh() {
        assertFalse(LocationPolicy.isFresh(fix(now - LocationPolicy.MAX_FIX_AGE_MS - 1), now))
    }

    @Test fun fixExactlyAtMaxAge_isFresh() {
        assertTrue(LocationPolicy.isFresh(fix(now - LocationPolicy.MAX_FIX_AGE_MS), now))
    }

    @Test fun slightlyFutureFix_isTolerated() {
        assertTrue(LocationPolicy.isFresh(fix(now + 30_000), now))
    }

    @Test fun farFutureFix_isNotFresh() {
        assertFalse(LocationPolicy.isFresh(fix(now + 10 * 60_000), now))
    }

    // ---- isBetter ----

    @Test fun anyCandidate_beatsNoCurrent() {
        assertTrue(LocationPolicy.isBetter(null, fix(now)))
    }

    @Test fun muchNewerCandidate_isBetter() {
        assertTrue(LocationPolicy.isBetter(fix(now), fix(now + 3 * 60_000, accuracy = 500f)))
    }

    @Test fun muchOlderCandidate_isNotBetter() {
        assertFalse(LocationPolicy.isBetter(fix(now), fix(now - 3 * 60_000, accuracy = 5f)))
    }

    @Test fun moreAccurateCandidate_isBetterEvenIfSlightlyOlder() {
        assertTrue(LocationPolicy.isBetter(fix(now, accuracy = 50f), fix(now - 60_000, accuracy = 10f)))
    }

    @Test fun newerWithSimilarAccuracy_isBetter() {
        assertTrue(LocationPolicy.isBetter(fix(now, accuracy = 50f), fix(now + 30_000, accuracy = 100f)))
    }

    @Test fun newerButSignificantlyLessAccurate_isNotBetter() {
        assertFalse(LocationPolicy.isBetter(fix(now, accuracy = 50f), fix(now + 30_000, accuracy = 500f)))
    }

    @Test fun olderAndLessAccurate_isNotBetter() {
        assertFalse(LocationPolicy.isBetter(fix(now, accuracy = 50f), fix(now - 30_000, accuracy = 80f)))
    }

    @Test fun unknownAccuracyCandidate_losesToKnownAccuracy() {
        assertFalse(LocationPolicy.isBetter(fix(now, accuracy = 50f), fix(now + 30_000, accuracy = null)))
    }

    @Test fun knownAccuracyCandidate_beatsUnknownAccuracy() {
        assertTrue(LocationPolicy.isBetter(fix(now, accuracy = null), fix(now - 30_000, accuracy = 50f)))
    }
}
