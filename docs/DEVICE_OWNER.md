# Device Owner setup and removal (no root)

Device Owner mode reboots through Android's `DevicePolicyManager.reboot()` API. Android permits this call for the device-owner app; an ordinary installed app cannot use it just by requesting a normal runtime permission.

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
4. Confirm ADB sees the device with `adb devices`.
5. Run this command from the computer:

   ```sh
   adb shell dpm set-device-owner dev.lehungryboi.scheduledreboot/.receiver.ScheduledRebootAdminReceiver
   ```

6. Open Scheduled Reboot, check Device Owner status, select **Device Owner**, and save the schedule.

The command is run on the computer, not in the phone's terminal.

## Remove Device Owner from inside the app

The main screen includes **解除 Device Owner** (Remove Device Owner) and a persistent **Device Owner 解除／救援說明** help button. The confirmation dialog also includes a **查看救援說明** action, so the instructions are available both before and after attempting removal. Open the app, tap Remove Device Owner, and confirm the warning. The app disables and cancels its reboot schedule, calls Android's `DevicePolicyManager.clearDeviceOwnerApp()` to relinquish its own Device Owner role, then calls `removeActiveAdmin()` to remove the now-ordinary active-admin component.

`clearDeviceOwnerApp()` is deprecated and Android documents it as intended for testing. It remains the public self-removal API available to the current owner. Android warns that clearing ownership only best-effort clears policies. This app does not set restrictive device policies of its own. Active-admin removal can complete asynchronously.

After successful removal, Android should allow normal uninstall. To use Device Owner again, provision it again through ADB.

## ADB recovery if the app cannot remove itself

Android documents this command for removing an active admin and Device Owner:

```sh
adb shell dpm remove-active-admin --user 0 dev.lehungryboi.scheduledreboot/.receiver.ScheduledRebootAdminReceiver
```

**Important limitation:** Android's `dpm remove-active-admin` shell command only accepts admin apps that declare `android:testOnly="true"`. The normal release APK does not declare that flag, so the command above will be rejected on the normal release.

This repository therefore publishes a separate **Device Owner recovery APK** alongside each normal release. It has the same package name and signing key, but is marked test-only specifically so Android's documented ADB removal command can remove it. It is not the APK to use day-to-day.

Recovery steps:

1. Download the recovery APK from the Assets section of the GitHub Release. New releases use `scheduled-reboot-recovery-vX.Y.Z.apk`; older releases may show the asset as `app-recovery.apk`.
2. Rename it to `scheduled-reboot-recovery.apk` and place it in the computer's current ADB working directory. Connect the phone with USB debugging enabled.
3. Install it over the existing app, allowing test-only install and version downgrade:

   ```sh
   adb install -r -d -t scheduled-reboot-recovery-vX.Y.Z.apk
   ```

4. Remove the Device Owner:

   ```sh
   adb shell dpm remove-active-admin --user 0 dev.lehungryboi.scheduledreboot/.receiver.ScheduledRebootAdminReceiver
   ```

5. Verify that Android removed the owner:

   ```sh
   adb shell dpm list-owners
   ```

6. Uninstall the app normally. If you want the regular build again, install the standard release APK after uninstalling the recovery build.

The recovery APK is signed with the same public test key as the normal release. Android's test-only restriction means it must be installed through ADB with `-t`; a normal tap-to-install flow will reject it.

If recovery APK installation or the documented ADB removal command also fails on a vendor-modified ROM, back up the device and use Android Recovery/Settings to factory reset. Do not delete guessed files under `/data/system`; Device Policy Manager state is spread across persistent files and manual edits can leave it inconsistent.

There is no supported generic ADB command that forcibly strips Device Owner from an arbitrary production app while bypassing Android's test-only restriction. If you have root access, use a device-specific recovery procedure from your ROM maintainer rather than deleting guessed files under `/data/system`; policy storage and related state vary by Android release, and deleting the wrong files can leave Device Policy Manager inconsistent.

## What the app does with Device Owner

The app declares a minimal `DeviceAdminReceiver` component so Android can associate the package with the Device Owner role. It does not request password, camera, wipe, lock-task, or other device-admin policies. When a scheduled trigger runs, it verifies that this package is still Device Owner and calls:

```kotlin
devicePolicyManager.reboot(adminComponent)
```

It does not silently fall back to Root. If Device Owner status is missing or Android rejects the call, the app records a failure and leaves the next weekly occurrence scheduled.

Device Owner survives normal reboots, so the app can rebuild its schedule after boot and continue recurring without Root Manager approval prompts.