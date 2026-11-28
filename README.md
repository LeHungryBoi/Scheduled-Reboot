# Scheduled Reboot

A minimal Android app for scheduling automatic reboots.

Choose the reboot execution method independently from the scheduling strategy:
- **Root**: runs `su -c reboot` through the installed root manager.
- **Device Owner**: uses Android's `DevicePolicyManager.reboot()` API without root. It must be provisioned once through ADB.

The schedule can use Exact Alarm, Inexact Alarm, or WorkManager. See [docs/SCHEDULING.md](docs/SCHEDULING.md) for their timing behavior and [docs/DEVICE_OWNER.md](docs/DEVICE_OWNER.md) for Device Owner setup and limitations. See [docs/RELEASE_SIGNING.md](docs/RELEASE_SIGNING.md) for stable APK signing and Obtainium updates.
