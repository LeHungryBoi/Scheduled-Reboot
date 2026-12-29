package dev.lehungryboi.scheduledreboot.schedule

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class PostponeCalculatorTest {
    private val zone = ZoneId.of("America/New_York")

    private fun at(day: Int, hour: Int, minute: Int): Long =
        ZonedDateTime.of(2026, 12, day, hour, minute, 0, 0, zone).toInstant().toEpochMilli()

    @Test
    fun retryBeforeCutoffIsAllowed() {
        val scheduled = at(30, 4, 0)
        val now = at(30, 4, 0)
        assertEquals(at(30, 4, 15), PostponeCalculator.nextRetryAt(scheduled, now, 15, zone))
    }

    @Test
    fun retryJustBeforeCutoffIsAllowed() {
        val scheduled = at(30, 4, 0)
        val now = at(30, 5, 44)
        assertEquals(at(30, 5, 59), PostponeCalculator.nextRetryAt(scheduled, now, 15, zone))
    }

    @Test
    fun retryLandingExactlyOnCutoffIsRejected() {
        assertNull(PostponeCalculator.nextRetryAt(at(30, 4, 0), at(30, 5, 45), 15, zone))
    }

    @Test
    fun retryCrossingCutoffIsRejected() {
        assertNull(PostponeCalculator.nextRetryAt(at(30, 4, 0), at(30, 5, 50), 15, zone))
    }

    @Test
    fun eveningScheduleUsesNextMorningCutoff() {
        val scheduled = at(29, 23, 0)
        assertEquals(at(30, 5, 55), PostponeCalculator.nextRetryAt(scheduled, at(30, 5, 40), 15, zone))
        assertNull(PostponeCalculator.nextRetryAt(scheduled, at(30, 5, 50), 15, zone))
    }

    @Test
    fun scheduleAtCutoffIsNeverPostponed() {
        assertNull(PostponeCalculator.nextRetryAt(at(30, 6, 0), at(30, 6, 0), 15, zone))
    }

    @Test
    fun daytimeScheduleAllowsRetryBeforeNextMorning() {
        assertEquals(at(30, 10, 15), PostponeCalculator.nextRetryAt(at(30, 10, 0), at(30, 10, 0), 15, zone))
    }

    @Test
    fun postponeMinutesAreClamped() {
        assertEquals(PostponeCalculator.MIN_POSTPONE_MINUTES, PostponeCalculator.clampMinutes(0))
        assertEquals(PostponeCalculator.MAX_POSTPONE_MINUTES, PostponeCalculator.clampMinutes(999))
        assertEquals(at(30, 4, 1), PostponeCalculator.nextRetryAt(at(30, 4, 0), at(30, 4, 0), 0, zone))
    }

    @Test
    fun nonStopAllNightUsageProducesNoRetryAfterCutoff() {
        val scheduled = at(30, 3, 0)
        var triggerAt = scheduled
        var now = scheduled
        while (now < at(30, 7, 0)) {
            val retryAt = PostponeCalculator.nextRetryAt(triggerAt, now, 15, zone)
            if (retryAt == null) break
            assertTrue(retryAt < at(30, 6, 0))
            triggerAt = retryAt
            now = retryAt
        }
        assertNull(PostponeCalculator.nextRetryAt(triggerAt, now, 15, zone))
        assertTrue(now < at(30, 6, 0))
    }
}
