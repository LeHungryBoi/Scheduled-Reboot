package dev.lehungryboi.scheduledreboot.schedule

import java.time.ZonedDateTime

object NextRunCalculator {
    /**
     * Returns the next selected local weekday/time strictly after [now].
     * The calculation is timezone-aware and contains no Android framework dependencies.
     */
    fun nextRunAt(
        now: ZonedDateTime,
        hour: Int,
        minute: Int,
        weekdays: Set<Int>
    ): Long? {
        if (weekdays.isEmpty()) return null
        require(hour in 0..23)
        require(minute in 0..59)

        for (offset in 0L..7L) {
            val date = now.toLocalDate().plusDays(offset)
            if (date.dayOfWeek.value !in weekdays) continue
            val candidate = date.atTime(hour, minute).atZone(now.zone)
            if (candidate.isAfter(now)) {
                return candidate.toInstant().toEpochMilli()
            }
        }
        return null
    }
}
