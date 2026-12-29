package dev.lehungryboi.scheduledreboot.schedule

import android.content.Context
import android.os.PowerManager

/** Detects whether the device is currently interactive (screen in use). */
object UserActivityChecker {
    fun isUserActive(context: Context): Boolean {
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            ?: return false
        return powerManager.isInteractive
    }
}
