package dev.lehungryboi.scheduledreboot.root

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import dev.lehungryboi.scheduledreboot.receiver.ScheduledRebootAdminReceiver
import dev.lehungryboi.scheduledreboot.schedule.RebootExecutionResult

object DeviceOwnerRebootRunner {
    fun isDeviceOwner(context: Context): Boolean {
        val manager = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        return manager.isDeviceOwnerApp(context.packageName)
    }

    fun reboot(context: Context): RebootExecutionResult {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) {
            return RebootExecutionResult(false, "Device Owner reboot requires Android 7.0 or newer")
        }

        return try {
            val manager = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
            if (!manager.isDeviceOwnerApp(context.packageName)) {
                return RebootExecutionResult(false, "This app is not configured as Device Owner")
            }

            manager.reboot(ComponentName(context, ScheduledRebootAdminReceiver::class.java))
            RebootExecutionResult(true, "Device Owner reboot request accepted")
        } catch (error: SecurityException) {
            RebootExecutionResult(false, "Android denied the Device Owner reboot request: ${error.message}")
        } catch (error: IllegalStateException) {
            RebootExecutionResult(false, "The device cannot reboot right now: ${error.message}")
        } catch (error: Exception) {
            RebootExecutionResult(false, "Device Owner reboot failed: ${error.message}")
        }
    }
}
