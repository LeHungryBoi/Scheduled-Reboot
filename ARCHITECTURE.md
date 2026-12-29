# Architecture

## Overview

Scheduled Reboot is a small Kotlin Android application for scheduling recurring device reboots. Users select weekly reboot days, a local wall-clock time, a scheduling strategy, and a reboot execution method.

Scheduling and reboot authorization are separate concerns:
- **Scheduling** uses AlarmManager Exact Alarm, AlarmManager Inexact Alarm, or WorkManager.
- **Execution** uses either the root manager through the fixed command `su -c reboot`, or Android's Device Owner-only `DevicePolicyManager.reboot()` API.

The app does not request the signature-level Android `REBOOT` permission and does not attempt to bypass Android's permission model.

## Module map

```text
app/src/main/java/dev/lehungryboi/scheduledreboot/
├── data/       # Persisted schedule and one-shot execution state
├── model/      # Schedule configuration, scheduler modes, reboot methods
├── receiver/   # Alarm delivery, device-admin component, system maintenance
├── root/       # Root and Device Owner reboot adapters
├── schedule/   # Next-run calculation, scheduler adapters, execution coordinator
├── ui/         # Native view UI and setup guidance
└── worker/     # Deferrable WorkManager path
```

## Core components

- **ScheduleConfig** represents the enabled flag, local hour/minute, selected weekdays, scheduler mode, reboot method, and the in-use postpone minutes (default 15, range 1–180).
- **ScheduleStore** persists configuration (including postpone minutes), next trigger timestamp, last claimed trigger, and a user-visible status string.
- **NextRunCalculator** is deterministic and independent of Android framework classes.
- **PostponeCalculator** holds the deterministic in-use postponement rules (retry time and the 06:00 cutoff) and is also framework-free.
- **UserActivityChecker** reports whether the device is interactive.
- **RebootScheduler** installs one future trigger using the selected scheduler API, both for regular weekly runs and for postponed retries. Alarm modes use one-shot `RTC_WAKEUP` PendingIntents; WorkManager uses a one-time delayed worker.
- **RebootAlarmReceiver** and **RebootWorker** forward to **RebootCoordinator**.
- **RebootCoordinator** atomically claims the due timestamp. If the device is in use it schedules a postponed retry (or skips to the next weekly occurrence when the retry would reach the 06:00 cutoff); otherwise it schedules the next weekly occurrence and invokes the selected reboot adapter.
- **RootCommandRunner** is the only module allowed to create a `su` process.
- **DeviceOwnerRebootRunner** verifies that this package is the active Device Owner before calling `DevicePolicyManager.reboot()`.

## Data and control flow

1. The activity reads configuration from ScheduleStore and lets the user edit it.
2. Saving cancels the previous alarm/work, stores configuration, calculates the next local occurrence, and schedules it.
3. An alarm or worker passes its scheduled timestamp to RebootCoordinator.
4. The coordinator verifies that the timestamp is current and has not already run. It records the claim before doing anything destructive.
5. If the screen is on (user active), the coordinator installs a retry at `now + postponeMinutes` when that retry stays strictly before the trigger's 06:00 cutoff; otherwise it skips the reboot and installs the next regular occurrence. No reboot command is issued.
6. When the device is idle, the next weekly occurrence is installed, then the selected reboot adapter is invoked.
7. Device boot and clock-related broadcasts rebuild the next trigger from persisted configuration.

## Lifecycle and persistence

AlarmManager alarms are cleared by device shutdown and are rebuilt after `BOOT_COMPLETED`. Schedule maintenance also runs after app replacement, wall-clock changes, timezone changes, and exact-alarm access grants. WorkManager persists its own work, but the app rebuilds the selected schedule after boot so all modes share one recovery path.

The schedule uses local wall-clock time and weekday selection. A timezone change changes the absolute instant of the next run while preserving the selected local time.

## Safety and failure behavior

The app never repeats a reboot request for the same scheduled timestamp. A trigger is claimed before reboot execution. If Root is denied or unavailable, or if Device Owner status is missing or Android rejects the Device Owner reboot call, the app records a status and leaves the next occurrence scheduled. A successful reboot is followed by the boot recovery path.

Device Owner provisioning is a separate, user-initiated ADB setup process and can restrict normal uninstall/deactivation. See [docs/DEVICE_OWNER.md](docs/DEVICE_OWNER.md) before enabling it.

The root operation may behave differently across Magisk, KernelSU, APatch, vendor ROMs, and power-management policies. The Device Owner API is also subject to Android's device-policy enforcement. Physical-device validation is required.
