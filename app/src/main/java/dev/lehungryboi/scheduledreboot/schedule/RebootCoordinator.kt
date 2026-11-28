package dev.lehungryboi.scheduledreboot.schedule

import android.content.Context
import dev.lehungryboi.scheduledreboot.data.ScheduleStore
import dev.lehungryboi.scheduledreboot.model.RebootMethod
import dev.lehungryboi.scheduledreboot.root.DeviceOwnerRebootRunner
import dev.lehungryboi.scheduledreboot.root.RootCommandRunner

object RebootCoordinator {
    fun execute(context: Context, scheduledAt: Long): Boolean {
        if (scheduledAt <= 0L || !ScheduleStore.claimRun(context, scheduledAt)) {
            return false
        }

        val config = ScheduleStore.load(context)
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
}
