package dev.lehungryboi.scheduledreboot.schedule

import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

/**
 * Pure scheduling rules for postponing a reboot while the device is in use.
 * Contains no Android framework dependencies so it can be unit tested.
 */
object PostponeCalculator {
    const val DEFAULT_POSTPONE_MINUTES = 15
    const val MIN_POSTPONE_MINUTES = 1
    const val MAX_POSTPONE_MINUTES = 180
    val MORNING_CUTOFF: LocalTime = LocalTime.of(6, 0)

    fun clampMinutes(minutes: Int): Int =
        minutes.coerceIn(MIN_POSTPONE_MINUTES, MAX_POSTPONE_MINUTES)

    /**
     * Local 06:00 boundary for a trigger.
     * For a trigger at or before 06:00 local time the deadline is 06:00 the same day;
     * for a later trigger it is 06:00 the following day.
     */
    fun deadlineAt(scheduledAt: Long, zone: ZoneId): Long {
        val scheduled = Instant.ofEpochMilli(scheduledAt).atZone(zone)
        val sameDayCutoff = scheduled.toLocalDate().atTime(MORNING_CUTOFF).atZone(zone)
        val cutoff = if (scheduled.isAfter(sameDayCutoff)) {
            scheduled.toLocalDate().plusDays(1).atTime(MORNING_CUTOFF).atZone(zone)
        } else {
            sameDayCutoff
        }
        return cutoff.toInstant().toEpochMilli()
    }

    /**
     * Returns the retry timestamp when the device is in use, or null when the retry
     * would land at or after the morning cutoff. A null result means the reboot is
     * skipped until the next regular scheduled occurrence.
     */
    fun nextRetryAt(
        scheduledAt: Long,
        now: Long,
        postponeMinutes: Int,
        zone: ZoneId
    ): Long? {
        val retryAt = now + clampMinutes(postponeMinutes) * 60_000L
        return if (retryAt < deadlineAt(scheduledAt, zone)) retryAt else null
    }
}
