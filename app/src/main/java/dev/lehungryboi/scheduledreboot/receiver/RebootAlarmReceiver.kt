package dev.lehungryboi.scheduledreboot.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dev.lehungryboi.scheduledreboot.schedule.RebootCoordinator
import dev.lehungryboi.scheduledreboot.schedule.RebootScheduler
import java.util.concurrent.Executors

class RebootAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val scheduledAt = intent?.getLongExtra(RebootScheduler.EXTRA_SCHEDULED_AT, 0L) ?: 0L
        if (scheduledAt <= 0L) return

        val pendingResult = goAsync()
        executor.execute {
            try {
                RebootCoordinator.execute(context.applicationContext, scheduledAt)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private val executor = Executors.newSingleThreadExecutor()
    }
}
