package dev.lehungryboi.scheduledreboot.schedule

import android.content.Context
import dev.lehungryboi.scheduledreboot.data.ScheduleStore
import dev.lehungryboi.scheduledreboot.root.RootCommandRunner

object RebootCoordinator {
    fun execute(context: Context, scheduledAt: Long): Boolean {
        if (scheduledAt <= 0L || !ScheduleStore.claimRun(context, scheduledAt)) {
            return false
        }

        // Install the next weekly trigger before issuing the destructive command.
        RebootScheduler.scheduleNext(context, ScheduleStore.load(context))
        val result = RootCommandRunner.reboot()
        ScheduleStore.setStatus(
            context,
            if (result.success) "已送出 root 重開機命令" else "重開機失敗：${result.output}"
        )
        return result.success
    }
}
