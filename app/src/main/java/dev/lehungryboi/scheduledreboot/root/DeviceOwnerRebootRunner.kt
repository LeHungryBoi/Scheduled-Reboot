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

    @Suppress("DEPRECATION")
    fun removeDeviceOwner(context: Context): String {
        val manager = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val admin = ComponentName(context, ScheduledRebootAdminReceiver::class.java)

        if (!manager.isDeviceOwnerApp(context.packageName)) {
            return "目前已不是 Device Owner。"
        }

        return try {
            manager.clearDeviceOwnerApp(context.packageName)
            if (manager.isAdminActive(admin)) {
                manager.removeActiveAdmin(admin)
            }
            if (manager.isDeviceOwnerApp(context.packageName)) {
                "Android 尚未清除 Device Owner 狀態。請使用 ADB 復原指引。"
            } else {
                "Device Owner 已解除。排程已停用，現在可以正常解除安裝 App。"
            }
        } catch (error: Exception) {
            "解除 Device Owner 失敗：${error.message ?: error.javaClass.simpleName}。請使用 ADB 復原指引。"
        }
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
