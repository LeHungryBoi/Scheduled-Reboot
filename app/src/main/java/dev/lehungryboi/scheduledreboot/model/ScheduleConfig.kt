package dev.lehungryboi.scheduledreboot.model

import dev.lehungryboi.scheduledreboot.schedule.PostponeCalculator

enum class SchedulerMode(
    val storageValue: String,
    val title: String,
    val description: String
) {
    EXACT(
        "exact",
        "Exact Alarm",
        "最接近指定時間。Android 12 以上需要「鬧鐘與提醒」特殊存取權；待機時也會盡量準時送達。"
    ),
    INEXACT(
        "inexact",
        "Inexact Alarm",
        "不需要特殊存取權。系統可以延後或合併觸發，但會允許在 Doze 待機期間送達。"
    ),
    WORK_MANAGER(
        "work_manager",
        "WorkManager",
        "最適合可延後的背景工作。會受省電與 Doze 影響，可能延遲一段時間，不適合要求準點重開機。"
    );

    companion object {
        fun fromStorage(value: String?): SchedulerMode =
            entries.firstOrNull { it.storageValue == value } ?: EXACT
    }
}

enum class RebootMethod(
    val storageValue: String,
    val title: String,
    val description: String
) {
    ROOT(
        "root",
        "Root（su）",
        "透過 Root 管理器執行 su -c reboot。需要先在 Magisk、KernelSU 或 APatch 授權。"
    ),
    DEVICE_OWNER(
        "device_owner",
        "Device Owner（免 Root）",
        "透過 Android DevicePolicyManager.reboot() 重開機。需要先用 ADB 將本 App 設為 Device Owner；不需要 Root，也不會在每次重開機時跳授權視窗。"
    );

    companion object {
        fun fromStorage(value: String?): RebootMethod =
            entries.firstOrNull { it.storageValue == value } ?: ROOT
    }
}

data class ScheduleConfig(
    val enabled: Boolean = false,
    val hour: Int = 4,
    val minute: Int = 0,
    /** java.time.DayOfWeek values: Monday=1 through Sunday=7. */
    val weekdays: Set<Int> = (1..7).toSet(),
    val mode: SchedulerMode = SchedulerMode.EXACT,
    val rebootMethod: RebootMethod = RebootMethod.ROOT,
    /** Minutes to postpone the reboot when the device is in use. */
    val postponeMinutes: Int = PostponeCalculator.DEFAULT_POSTPONE_MINUTES
)
