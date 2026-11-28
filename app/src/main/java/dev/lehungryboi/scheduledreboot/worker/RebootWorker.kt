package dev.lehungryboi.scheduledreboot.worker

import android.content.Context
import androidx.work.Worker
import androidx.work.WorkerParameters
import dev.lehungryboi.scheduledreboot.schedule.RebootCoordinator
import dev.lehungryboi.scheduledreboot.schedule.RebootScheduler

class RebootWorker(
    appContext: Context,
    params: WorkerParameters
) : Worker(appContext, params) {
    override fun doWork(): Result {
        val scheduledAt = inputData.getLong(RebootScheduler.EXTRA_SCHEDULED_AT, 0L)
        if (scheduledAt <= 0L) return Result.failure()
        RebootCoordinator.execute(applicationContext, scheduledAt)
        // Do not retry a failed reboot: an automatic retry could reboot the phone unexpectedly later.
        return Result.success()
    }
}
