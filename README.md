# Scheduled Reboot

A minimal Android app for scheduling automatic reboots on rooted devices.

The app uses Android's AlarmManager or WorkManager for scheduling and invokes the root manager through `su -c reboot` when the scheduled work runs.

See [docs/SCHEDULING.md](docs/SCHEDULING.md) for the timing guarantees and [docs/RELEASE_SIGNING.md](docs/RELEASE_SIGNING.md) for stable APK signing and Obtainium updates.
