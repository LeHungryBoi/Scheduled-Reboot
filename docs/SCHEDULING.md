# Scheduling behavior

The app stores a weekly local-time schedule and installs one future trigger at a time. It does not use repeating AlarmManager alarms. After a trigger is claimed, the next weekly occurrence is calculated and installed before the reboot request is issued.

## Reboot execution method

Choose the privilege source independently from the scheduler:

### Root

The app invokes the fixed command `su -c reboot` using a process argument array. The installed root manager handles the authorization prompt. Use **Test Root Authorization** before relying on a schedule; grant the request in Magisk, KernelSU, APatch, or the root manager installed on the device.

The manual command shown in the app is `su -c reboot` and does not include `adb shell`. It is only a fallback for a terminal emulator; normal scheduled operation does not require a terminal.

### Device Owner (no root)

The app uses `DevicePolicyManager.reboot()`, which Android permits for the active Device Owner app. This requires a one-time ADB provisioning step and has device-management lifecycle implications. See [DEVICE_OWNER.md](DEVICE_OWNER.md) before enabling it.

The app does not silently fall back to Root if Device Owner is not active. That avoids unexpected Root authorization prompts and makes the selected execution method explicit.

## Exact Alarm

Uses `AlarmManager.setExactAndAllowWhileIdle(RTC_WAKEUP, ...)`.

- Closest match to the requested wall-clock time.
- Can be delivered during Doze.
- On Android 12 and newer, apps targeting API 31+ need user-granted `SCHEDULE_EXACT_ALARM` special app access. The app explains the need and opens the system's Alarms & reminders page.
- Exact means the OS will not intentionally batch the alarm like an inexact alarm; it is not a hard real-time guarantee.

## Inexact Alarm

Uses `AlarmManager.setAndAllowWhileIdle(RTC_WAKEUP, ...)`.

- Does not require exact-alarm special access.
- Can run while idle, but Android may defer or batch it to save battery.
- Choose this when the approximate time is acceptable.

## WorkManager

Uses a one-time delayed WorkManager request, then schedules the next weekly occurrence after execution.

- Designed for deferrable background work that should eventually run.
- Subject to JobScheduler, Doze, and battery optimization delays.
- A weekly delay is supported, but the worker is not promised to run at the selected minute.
- This is intentionally presented as the least time-precise choice.

Android's PeriodicWorkRequest has a 15-minute minimum interval and is itself inexact. This app uses a one-time request for the next selected date instead of misrepresenting periodic work as a clock.

## Recovery and duplicate protection

- AlarmManager alarms are rebuilt after `BOOT_COMPLETED`.
- The app rebuilds after app replacement, system time changes, timezone changes, and exact-alarm permission grants.
- Each trigger carries its expected timestamp. ScheduleStore atomically claims the current timestamp before invoking reboot, preventing duplicate receiver/worker delivery from issuing the same reboot twice.
- The next occurrence is installed before the reboot request. If reboot execution fails, the next weekly occurrence remains scheduled.
- A successful reboot is followed by the normal boot recovery path.

## Known platform constraints

Android vendors may apply additional background restrictions. Root manager behavior, Device Owner provisioning support, and reboot behavior vary by OS build. The app cannot guarantee that a device will reboot at the exact time on every vendor build. Validate the chosen mode on the target device.
