# Device Owner setup (no root)

Device Owner mode reboots through Android's public `DevicePolicyManager.reboot()` API. Android permits this call for the device-owner app; an ordinary installed app cannot use it just by requesting a normal runtime permission.

## Requirements

- Android 7.0 (API 24) or newer.
- A computer with Android Platform Tools (ADB).
- USB debugging enabled, or another working ADB connection.
- This app installed on the device.
- The app must be provisioned as the device's **Device Owner**.

Google's fully-managed-device test procedure requires that there be no other users or work profile and no accounts on the device before provisioning. Some vendor builds impose additional setup-state restrictions. On a device already in daily use, provisioning may be blocked; a factory reset and setting the owner before adding accounts may be the most reliable path.

## Enable Device Owner

1. Install the release APK on the phone.
2. Enable Developer options and USB debugging.
3. Connect the phone to the computer and accept its debugging authorization prompt.
4. Confirm ADB sees the device:

   ```sh
   adb devices
   ```

5. Run this command from the computer:

   ```sh
   adb shell dpm set-device-owner dev.lehungryboi.scheduledreboot/.receiver.ScheduledRebootAdminReceiver
   ```

6. Open Scheduled Reboot and tap **Check Device Owner Status**. Select **Device Owner** under reboot execution method, then save the schedule.

The app's UI can copy the ADB command for convenience. The command is run on the computer, not in the phone's terminal.

## Important removal warning

Device Owner is a device-management role, not a normal permission toggle. While this app is Device Owner, Android restricts ordinary uninstall/deactivation. The documented ADB `dpm remove-active-admin` command requires the app to declare `android:testOnly`; this release intentionally does not declare that flag. Do not provision this release as Device Owner on a device you cannot afford to factory-reset or otherwise re-provision. This app does not currently provide an in-app Device Owner removal flow.

Device Owner mode is intended for controlled devices where the administrator accepts that management lifecycle. Use Root mode if you need an easy way to remove the app later.

## What the app does with Device Owner

The app declares a minimal `DeviceAdminReceiver` component so Android can associate the package with the Device Owner role. It does not request password, camera, wipe, lock-task, or other device-admin policies. When a scheduled trigger runs, it verifies that this package is still Device Owner and calls:

```kotlin
devicePolicyManager.reboot(adminComponent)
```

It does not silently fall back to Root. If Device Owner status is missing or Android rejects the call, the app records a failure and leaves the next weekly occurrence scheduled.

Device Owner survives normal reboots, so the app can rebuild its schedule after boot and continue recurring without Root Manager approval prompts.
