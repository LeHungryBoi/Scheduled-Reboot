package dev.lehungryboi.scheduledreboot.schedule

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.ZoneId
import java.time.ZonedDateTime

class NextRunCalculatorTest {
    private val zone = ZoneId.of("America/New_York")

    @Test
    fun picksTodayWhenSelectedTimeIsStillAhead() {
        val now = ZonedDateTime.of(2026, 11, 28, 1, 0, 0, 0, zone)
        val expected = ZonedDateTime.of(2026, 11, 28, 4, 30, 0, 0, zone).toInstant().toEpochMilli()

        val actual = NextRunCalculator.nextRunAt(
            now,
            hour = 4,
            minute = 30,
            weekdays = setOf(DayOfWeek.SATURDAY.value)
        )

        assertEquals(expected, actual)
    }

    @Test
    fun skipsTodayWhenSelectedTimeHasPassed() {
        val now = ZonedDateTime.of(2026, 11, 28, 5, 0, 0, 0, zone)
        val expected = ZonedDateTime.of(2026, 11, 29, 4, 0, 0, 0, zone).toInstant().toEpochMilli()

        val actual = NextRunCalculator.nextRunAt(
            now,
            hour = 4,
            minute = 0,
            weekdays = setOf(DayOfWeek.SATURDAY.value, DayOfWeek.SUNDAY.value)
        )

        assertEquals(expected, actual)
    }

    @Test
    fun returnsNullWhenNoWeekdaysAreSelected() {
        val now = ZonedDateTime.now(zone)
        assertNull(NextRunCalculator.nextRunAt(now, 4, 0, emptySet()))
    }
}
