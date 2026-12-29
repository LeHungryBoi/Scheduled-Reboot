package dev.lehungryboi.scheduledreboot.schedule

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import dev.lehungryboi.scheduledreboot.data.ScheduleStore
import dev.lehungryboi.scheduledreboot.model.ScheduleConfig
import dev.lehungryboi.scheduledreboot.model.SchedulerMode
import dev.lehungryboi.scheduledreboot.receiver.RebootAlarmReceiver
import dev.lehungryboi.scheduledreboot.worker.RebootWorker
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

enum class ScheduleResult {
    SCHEDULED,
    DISABLED,
    NO_DAYS_SELECTED,
    EXACT_PERMISSION_REQUIRED
}

object RebootScheduler {
    const val EXTRA_SCHEDULED_AT = "scheduled_at"
    const val ACTION_REBOOT = "dev.lehungryboi.scheduledreboot.ACTION_REBOOT"
    private const val ALARM_REQUEST_CODE = 4817
    private const val WORK_TAG = "scheduled-reboot"

    fun schedule(context: Context, config: ScheduleConfig = ScheduleStore.load(context)): ScheduleResult {
        cancelAlarm(context)
        WorkManager.getInstance(context).cancelAllWorkByTag(WORK_TAG)
        ScheduleStore.clearNextRun(context)

        if (!config.enabled) {
            ScheduleStore.setStatus(context, "排程已停用")
            return ScheduleResult.DISABLED
        }
        if (config.weekdays.isEmpty()) {
            ScheduleStore.setStatus(context, "請至少選擇一個星期")
            return ScheduleResult.NO_DAYS_SELECTED
        }
        return scheduleNext(context, config)
    }

    /** Schedules a deferred retry for the same trigger chain while the device is in use. */
    fun scheduleRetryAt(
        context: Context,
        config: ScheduleConfig,
        retryAt: Long
    ): ScheduleResult {
        if (!config.enabled) {
            ScheduleStore.clearNextRun(context)
            return ScheduleResult.DISABLED
        }
        return installTrigger(context, config, retryAt)
    }

    /** Used after a completed trigger. Does not cancel the worker currently executing. */
    fun scheduleNext(context: Context, config: ScheduleConfig = ScheduleStore.load(context)): ScheduleResult {
        if (!config.enabled) {
            ScheduleStore.clearNextRun(context)
            return ScheduleResult.DISABLED
        }

        val nextAt = NextRunCalculator.nextRunAt(
            now = ZonedDateTime.now(),
            hour = config.hour,
            minute = config.minute,
            weekdays = config.weekdays
        ) ?: run {
            ScheduleStore.clearNextRun(context)
            return ScheduleResult.NO_DAYS_SELECTED
        }
        return installTrigger(context, config, nextAt)
    }

    private fun installTrigger(context: Context, config: ScheduleConfig, triggerAt: Long): ScheduleResult {
        val nextAt = triggerAt
        if (config.mode == SchedulerMode.EXACT &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            !alarmManager(context).canScheduleExactAlarms()
        ) {
            ScheduleStore.clearNextRun(context)
            ScheduleStore.setStatus(context, "需要授予「鬧鐘與提醒」特殊存取權")
            return ScheduleResult.EXACT_PERMISSION_REQUIRED
        }

        ScheduleStore.setNextRunAt(context, nextAt)
        try {
            when (config.mode) {
                SchedulerMode.EXACT -> alarmManager(context).setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    nextAt,
                    alarmPendingIntent(context, nextAt)
                )
                SchedulerMode.INEXACT -> alarmManager(context).setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    nextAt,
                    alarmPendingIntent(context, nextAt)
                )
                SchedulerMode.WORK_MANAGER -> {
                    val delay = (nextAt - System.currentTimeMillis()).coerceAtLeast(0L)
                    val request = OneTimeWorkRequestBuilder<RebootWorker>()
                        .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                        .setInputData(workDataOf(EXTRA_SCHEDULED_AT to nextAt))
                        .addTag(WORK_TAG)
                        .build()
                    WorkManager.getInstance(context).enqueueUniqueWork(
                        "scheduled-reboot-$nextAt",
                        ExistingWorkPolicy.KEEP,
                        request
                    )
                }
            }
        } catch (_: SecurityException) {
            ScheduleStore.clearNextRun(context)
            ScheduleStore.setStatus(context, "排程權限已被撤銷，請重新授權")
            return ScheduleResult.EXACT_PERMISSION_REQUIRED
        }

        ScheduleStore.setStatus(context, "已排定下一次重開機")
        return ScheduleResult.SCHEDULED
    }

    private fun alarmManager(context: Context): AlarmManager =
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    private fun alarmPendingIntent(context: Context, scheduledAt: Long): PendingIntent {
        val intent = Intent(context, RebootAlarmReceiver::class.java)
            .setAction(ACTION_REBOOT)
            .putExtra(EXTRA_SCHEDULED_AT, scheduledAt)
        return PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun cancelAlarm(context: Context) {
        val intent = Intent(context, RebootAlarmReceiver::class.java).setAction(ACTION_REBOOT)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager(context).cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }
}
