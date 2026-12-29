# Scheduled Reboot

A minimal Android app for scheduling automatic reboots.

Choose the reboot execution method independently from the scheduling strategy:
- **Root**: runs `su -c reboot` through the installed root manager.
- **Device Owner**: uses Android's `DevicePolicyManager.reboot()` API without root. It must be provisioned once through ADB.

When the scheduled time arrives while the phone is being used (screen on), the reboot is postponed by a configurable number of minutes (default 15, range 1–180) instead of rebooting. Postponed retries are never scheduled at or after 06:00, so continuous night-time use skips the reboot until the next scheduled day.

The schedule can use Exact Alarm, Inexact Alarm, or WorkManager. See [docs/SCHEDULING.md](docs/SCHEDULING.md) for their timing behavior, [docs/DEVICE_OWNER.md](docs/DEVICE_OWNER.md) for Device Owner setup and recovery, and [docs/RELEASE_SIGNING.md](docs/RELEASE_SIGNING.md) for stable APK signing and Obtainium updates.

## Device Owner removal and recovery

**Before enabling Device Owner, know how to remove it.** The app provides an in-app **解除 Device Owner** action and a persistent **Device Owner 解除／救援說明** page. The removal confirmation dialog also links directly to those recovery instructions.

If in-app removal fails or the app cannot be opened, each GitHub Release includes a separate `scheduled-reboot-recovery-vX.Y.Z.apk`. This is a test-only recovery build signed with the same key and package name as the normal APK. It is intended only to let Android's ADB `remove-active-admin` command remove the Device Owner:

1. Download the recovery APK from the Assets section of the [latest release](https://github.com/LeHungryBoi/Scheduled-Reboot/releases/latest). New releases use the name `scheduled-reboot-recovery-vX.Y.Z.apk`; older releases may show it as `app-recovery.apk`.
2. Rename it to `scheduled-reboot-recovery.apk` and place it in the computer's ADB working directory.
3. Install the recovery build:

   ```sh
   adb install -r -d -t scheduled-reboot-recovery.apk
   ```

4. Remove and verify Device Owner:

   ```sh
   adb shell dpm remove-active-admin --user 0 dev.lehungryboi.scheduledreboot/.receiver.ScheduledRebootAdminReceiver
   adb shell dpm list-owners
   ```

5. Once the owner is gone, uninstall normally or run:

   ```sh
   adb uninstall dev.lehungryboi.scheduledreboot
   ```

The normal release APK is **not** test-only, so running `dpm remove-active-admin` against it directly will be rejected by Android. The recovery APK must be installed with ADB's `-t` flag. Do not use the recovery APK as the day-to-day app. If a vendor ROM also rejects this recovery procedure, there is no universal supported ADB bypass; back up the device and factory-reset as a last resort. Full details are in [docs/DEVICE_OWNER.md](docs/DEVICE_OWNER.md).
