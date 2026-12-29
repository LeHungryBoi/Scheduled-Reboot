package dev.lehungryboi.scheduledreboot.data

import android.content.Context
import dev.lehungryboi.scheduledreboot.model.RebootMethod
import dev.lehungryboi.scheduledreboot.model.ScheduleConfig
import dev.lehungryboi.scheduledreboot.model.SchedulerMode
import dev.lehungryboi.scheduledreboot.schedule.PostponeCalculator

object ScheduleStore {
    private const val PREFS = "scheduled_reboot"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_HOUR = "hour"
    private const val KEY_MINUTE = "minute"
    private const val KEY_WEEKDAYS = "weekdays"
    private const val KEY_MODE = "mode"
    private const val KEY_REBOOT_METHOD = "reboot_method"
    private const val KEY_POSTPONE_MINUTES = "postpone_minutes"
    private const val KEY_NEXT_RUN = "next_run_at"
    private const val KEY_LAST_RUN = "last_claimed_run_at"
    private const val KEY_STATUS = "status"

    private val lock = Any()

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(context: Context): ScheduleConfig {
        val p = prefs(context)
        val mask = p.getInt(KEY_WEEKDAYS, 0b1111111)
        val days = (1..7).filter { mask and (1 shl (it - 1)) != 0 }.toSet()
        return ScheduleConfig(
            enabled = p.getBoolean(KEY_ENABLED, false),
            hour = p.getInt(KEY_HOUR, 4).coerceIn(0, 23),
            minute = p.getInt(KEY_MINUTE, 0).coerceIn(0, 59),
            weekdays = days,
            mode = SchedulerMode.fromStorage(p.getString(KEY_MODE, null)),
            rebootMethod = RebootMethod.fromStorage(p.getString(KEY_REBOOT_METHOD, null)),
            postponeMinutes = PostponeCalculator.clampMinutes(
                p.getInt(KEY_POSTPONE_MINUTES, PostponeCalculator.DEFAULT_POSTPONE_MINUTES)
            )
        )
    }

    fun save(context: Context, config: ScheduleConfig) {
        var mask = 0
        config.weekdays.forEach { day ->
            if (day in 1..7) mask = mask or (1 shl (day - 1))
        }
        prefs(context).edit()
            .putBoolean(KEY_ENABLED, config.enabled)
            .putInt(KEY_HOUR, config.hour.coerceIn(0, 23))
            .putInt(KEY_MINUTE, config.minute.coerceIn(0, 59))
            .putInt(KEY_WEEKDAYS, mask)
            .putString(KEY_MODE, config.mode.storageValue)
            .putString(KEY_REBOOT_METHOD, config.rebootMethod.storageValue)
            .putInt(KEY_POSTPONE_MINUTES, PostponeCalculator.clampMinutes(config.postponeMinutes))
            .apply()
    }

    fun nextRunAt(context: Context): Long =
        prefs(context).getLong(KEY_NEXT_RUN, 0L)

    fun setNextRunAt(context: Context, timestamp: Long) {
        prefs(context).edit().putLong(KEY_NEXT_RUN, timestamp).apply()
    }

    fun clearNextRun(context: Context) {
        setNextRunAt(context, 0L)
    }

    fun claimRun(context: Context, scheduledAt: Long): Boolean = synchronized(lock) {
        val p = prefs(context)
        val current = p.getLong(KEY_NEXT_RUN, 0L)
        val last = p.getLong(KEY_LAST_RUN, 0L)
        if (!p.getBoolean(KEY_ENABLED, false) || current != scheduledAt || last == scheduledAt) {
            return@synchronized false
        }
        p.edit()
            .putLong(KEY_LAST_RUN, scheduledAt)
            .putLong(KEY_NEXT_RUN, 0L)
            .commit()
    }

    fun setStatus(context: Context, status: String) {
        prefs(context).edit().putString(KEY_STATUS, status.take(500)).apply()
    }

    fun status(context: Context): String =
        prefs(context).getString(KEY_STATUS, null).orEmpty()
}
