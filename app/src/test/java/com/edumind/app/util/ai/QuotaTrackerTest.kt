package com.edumind.app.util.ai

import com.edumind.app.util.ClockProvider
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class QuotaTrackerTest {

    private var nowMillis = START_MILLIS
    private lateinit var tracker: QuotaTracker

    @Before
    fun setUp() {
        nowMillis = START_MILLIS
        tracker = QuotaTracker(InMemoryPreferencesDataStore(), ClockProvider { nowMillis })
    }

    @Test
    fun freshTracker_canAskWithFullQuota() = runTest {
        val snapshot = tracker.snapshot()

        assertTrue(tracker.canAsk())
        assertEquals(50, snapshot.remaining)
        assertEquals(50, snapshot.dailyLimit)
    }

    @Test
    fun consumeFiftyTimes_blocksAsking() = runTest {
        repeat(49) { tracker.consume() }

        assertTrue(tracker.canAsk())
        assertEquals(1, tracker.snapshot().remaining)

        tracker.consume()

        assertFalse(tracker.canAsk())
        assertEquals(0, tracker.snapshot().remaining)
    }

    @Test
    fun newDay_resetsConsumedQuota() = runTest {
        repeat(50) { tracker.consume() }
        assertFalse(tracker.canAsk())

        nowMillis += ONE_HOUR_MILLIS
        assertFalse(tracker.canAsk())

        nowMillis += ONE_DAY_MILLIS
        assertTrue(tracker.canAsk())
        assertEquals(50, tracker.snapshot().remaining)
    }

    @Test
    fun sync_overridesLocalCountWithServerRemaining() = runTest {
        repeat(3) { tracker.consume() }

        tracker.sync(remaining = 45)

        val snapshot = tracker.snapshot()
        assertEquals(45, snapshot.remaining)
        assertEquals(50, snapshot.dailyLimit)

        tracker.consume()

        assertEquals(44, tracker.snapshot().remaining)
    }

    @Test
    fun sync_withDailyLimit_updatesLimit() = runTest {
        tracker.sync(remaining = 5, dailyLimit = 20)

        val snapshot = tracker.snapshot()
        assertEquals(5, snapshot.remaining)
        assertEquals(20, snapshot.dailyLimit)
    }

    @Test
    fun sync_zeroRemaining_blocksAsking() = runTest {
        tracker.sync(remaining = 0)

        assertFalse(tracker.canAsk())
    }

    private companion object {
        const val START_MILLIS = 1_800_000_000_000L
        const val ONE_HOUR_MILLIS = 60 * 60 * 1000L
        const val ONE_DAY_MILLIS = 24 * ONE_HOUR_MILLIS
    }
}
