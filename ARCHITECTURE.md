# Architecture

## Overview

Scheduled Reboot is a small Kotlin Android application for rooted devices. Users select weekly reboot days, a local wall-clock time, and one of three scheduling strategies. At the scheduled time, the app asks the installed root manager to execute the fixed command `reboot` through `su -c`.

The app does not request the signature-level Android `REBOOT` permission and does not attempt to bypass Android's permission model.

## Module map

```text
app/src/main/java/dev/lehungryboi/scheduledreboot/
├── data/       # Persisted schedule and one-shot execution state
├── model/      # Schedule configuration and scheduler modes
├── receiver/   # Alarm delivery and system maintenance events
├── root/       # Isolated su process adapter
├── schedule/   # Next-run calculation, scheduler adapters, execution coordinator
├── ui/         # Native view UI and permission explanation
└── worker/     # Deferrable WorkManager path
```

## Core components

- **ScheduleConfig** represents the enabled flag, local hour/minute, selected weekdays, and scheduler mode.
- **ScheduleStore** persists configuration, next trigger timestamp, last claimed trigger, and a user-visible status string.
- **NextRunCalculator** is deterministic and independent of Android framework classes.
- **RebootScheduler** installs one future trigger using the selected API. Alarm modes use one-shot `RTC_WAKEUP` PendingIntents; WorkManager uses a one-time delayed worker.
- **RebootAlarmReceiver** and **RebootWorker** forward to **RebootCoordinator**.
- **RebootCoordinator** atomically claims the due timestamp, schedules the next weekly occurrence, then invokes the fixed root reboot command.
- **RootCommandRunner** is the only module allowed to create a `su` process.

## Data and control flow

1. The activity reads configuration from ScheduleStore and lets the user edit it.
2. Saving cancels the previous alarm/work, stores configuration, calculates the next local occurrence, and schedules it.
3. An alarm or worker passes its scheduled timestamp to RebootCoordinator.
4. The coordinator verifies that the timestamp is current and has not already run. It records the claim before doing anything destructive.
5. The next weekly occurrence is installed, then RootCommandRunner invokes `su -c reboot`.
6. Device boot and clock-related broadcasts rebuild the next trigger from persisted configuration.

## Lifecycle and persistence

AlarmManager alarms are cleared by device shutdown and are rebuilt after `BOOT_COMPLETED`. Schedule maintenance also runs after app replacement, wall-clock changes, timezone changes, and exact-alarm access grants. WorkManager persists its own work, but the app rebuilds the selected schedule after boot so all modes share one recovery path.

The schedule uses local wall-clock time and weekday selection. A timezone change changes the absolute instant of the next run while preserving the selected local time.

## Safety and failure behavior

The app never repeats a reboot request for the same scheduled timestamp. A trigger is claimed before root execution. If root is unavailable, denied, times out, or returns a failure code, the app records a status and leaves the next occurrence scheduled. A successful reboot is followed by the boot recovery path.

The root operation may behave differently across Magisk, KernelSU, APatch, vendor ROMs, and power-management policies. Physical-device validation is required.
