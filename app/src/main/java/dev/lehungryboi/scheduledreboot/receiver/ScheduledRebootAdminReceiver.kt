package dev.lehungryboi.scheduledreboot.receiver

import android.app.admin.DeviceAdminReceiver

/**
 * Device-admin component used only to identify this app as Device Owner.
 * The app does not request or enforce any other device-admin policies.
 */
class ScheduledRebootAdminReceiver : DeviceAdminReceiver()
