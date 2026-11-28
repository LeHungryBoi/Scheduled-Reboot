package dev.lehungryboi.scheduledreboot.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dev.lehungryboi.scheduledreboot.data.ScheduleStore
import dev.lehungryboi.scheduledreboot.schedule.RebootScheduler

class ScheduleMaintenanceReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val supported = action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == Intent.ACTION_TIME_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"

        if (!supported) return
        val config = ScheduleStore.load(context)
        if (config.enabled) {
            RebootScheduler.schedule(context, config)
        }
    }
}
