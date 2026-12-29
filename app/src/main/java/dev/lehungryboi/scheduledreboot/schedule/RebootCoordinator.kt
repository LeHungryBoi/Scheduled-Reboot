package dev.lehungryboi.scheduledreboot.schedule

import android.content.Context
import dev.lehungryboi.scheduledreboot.data.ScheduleStore
import dev.lehungryboi.scheduledreboot.model.RebootMethod
import dev.lehungryboi.scheduledreboot.model.ScheduleConfig
import dev.lehungryboi.scheduledreboot.root.DeviceOwnerRebootRunner
import dev.lehungryboi.scheduledreboot.root.RootCommandRunner
import java.text.DateFormat
import java.time.ZoneId
import java.util.Date

object RebootCoordinator {
    fun execute(context: Context, scheduledAt: Long): Boolean {
        if (scheduledAt <= 0L || !ScheduleStore.claimRun(context, scheduledAt)) {
            return false
        }

        val config = ScheduleStore.load(context)
        if (UserActivityChecker.isUserActive(context)) {
            return postponeOrSkipWhileActive(context, config, scheduledAt)
        }

        // Install the next weekly trigger before issuing the destructive command.
        RebootScheduler.scheduleNext(context, config)

        val result = when (config.rebootMethod) {
            RebootMethod.ROOT -> RootCommandRunner.reboot()
            RebootMethod.DEVICE_OWNER -> DeviceOwnerRebootRunner.reboot(context)
        }
        val methodLabel = config.rebootMethod.title
        ScheduleStore.setStatus(
            context,
            if (result.success) {
                "已送出重開機命令（$methodLabel）"
            } else {
                "重開機失敗（$methodLabel）：${result.output}"
            }
        )
        return result.success
    }

    private fun postponeOrSkipWhileActive(
        context: Context,
        config: ScheduleConfig,
        scheduledAt: Long
    ): Boolean {
        val retryAt = PostponeCalculator.nextRetryAt(
            scheduledAt = scheduledAt,
            now = System.currentTimeMillis(),
            postponeMinutes = config.postponeMinutes,
            zone = ZoneId.systemDefault()
        )
        if (retryAt != null) {
            if (RebootScheduler.scheduleRetryAt(context, config, retryAt) == ScheduleResult.SCHEDULED) {
                val time = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(retryAt))
                val minutes = PostponeCalculator.clampMinutes(config.postponeMinutes)
                ScheduleStore.setStatus(
                    context,
                    "偵測到正在使用手機，已延後 $minutes 分鐘（$time 再試）"
                )
            }
            return false
        }

        RebootScheduler.scheduleNext(context, config)
        ScheduleStore.setStatus(
            context,
            "偵測到正在使用手機且下一次重試會超過 06:00，略過本次重開機"
        )
        return false
    }
}
