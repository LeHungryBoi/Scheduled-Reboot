package dev.lehungryboi.scheduledreboot.ui

import android.app.Activity
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import android.text.InputType
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.EditText
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.TimePicker
import android.widget.Toast
import dev.lehungryboi.scheduledreboot.data.ScheduleStore
import dev.lehungryboi.scheduledreboot.model.RebootMethod
import dev.lehungryboi.scheduledreboot.model.ScheduleConfig
import dev.lehungryboi.scheduledreboot.model.SchedulerMode
import dev.lehungryboi.scheduledreboot.root.DeviceOwnerRebootRunner
import dev.lehungryboi.scheduledreboot.root.RootCommandRunner
import dev.lehungryboi.scheduledreboot.schedule.PostponeCalculator
import dev.lehungryboi.scheduledreboot.schedule.RebootScheduler
import dev.lehungryboi.scheduledreboot.schedule.ScheduleResult
import java.text.DateFormat
import java.util.Date
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private lateinit var enabledSwitch: Switch
    private lateinit var timePicker: TimePicker
    private lateinit var postponeMinutesInput: EditText
    private lateinit var rebootMethodGroup: RadioGroup
    private lateinit var rebootMethodDescriptionText: TextView
    private lateinit var modeGroup: RadioGroup
    private lateinit var modeDescriptionText: TextView
    private lateinit var dayChecks: Map<Int, CheckBox>
    private lateinit var statusText: TextView
    private val rootExecutor = Executors.newSingleThreadExecutor()
    private val radioIds = SchedulerMode.entries.associateWith { View.generateViewId() }
    private val rebootMethodRadioIds = RebootMethod.entries.associateWith { View.generateViewId() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        loadUi()
    }

    override fun onResume() {
        super.onResume()
        if (!::statusText.isInitialized) return

        val config = ScheduleStore.load(this)
        if (config.enabled &&
            config.mode == SchedulerMode.EXACT &&
            hasExactAlarmAccess() &&
            ScheduleStore.nextRunAt(this) == 0L
        ) {
            RebootScheduler.schedule(this, config)
        }
        refreshStatus()
    }

    private fun buildUi() {
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(28))
        }
        scroll.addView(content)
        setContentView(scroll)

        addText(content, "Scheduled Reboot", 26f, true)
        addText(
            content,
            "安排 Android 裝置在指定的星期與時間自動重新啟動。可使用 Root，或先透過 ADB 設定 Device Owner 來免 Root 執行。",
            15f
        )

        enabledSwitch = Switch(this).apply {
            text = "啟用自動重開機"
            textSize = 17f
        }
        content.addView(enabledSwitch, matchWrap())

        addSectionTitle(content, "重開機時間")
        timePicker = TimePicker(this).apply { setIs24HourView(true) }
        content.addView(timePicker, matchWrap())

        addSectionTitle(content, "使用中延後重開機")
        postponeMinutesInput = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
            textSize = 16f
            hint = "分鐘（${PostponeCalculator.MIN_POSTPONE_MINUTES}–${PostponeCalculator.MAX_POSTPONE_MINUTES}）"
            setSingleLine()
        }
        content.addView(postponeMinutesInput, matchWrap())
        addText(
            content,
            "到重開機時間時，如果手機正在使用中（螢幕亮著），不會重開機，而是延後上面設定的分鐘數再試。重試時間必須早於早上 06:00；若下一次重試會到 06:00 或之後，就略過這次重開機，直到下一個排定的日期。",
            12f
        )

        addSectionTitle(content, "星期")
        val dayNames = listOf(
            1 to "週一", 2 to "週二", 3 to "週三", 4 to "週四",
            5 to "週五", 6 to "週六", 7 to "週日"
        )
        val checks = linkedMapOf<Int, CheckBox>()
        dayNames.chunked(4).forEach { rowDays ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            rowDays.forEach { (day, label) ->
                val check = CheckBox(this).apply {
                    text = label
                    isChecked = true
                    textSize = 14f
                }
                checks[day] = check
                row.addView(check, LinearLayout.LayoutParams(0, dp(48), 1f))
            }
            content.addView(row, matchWrap())
        }
        dayChecks = checks

        addSectionTitle(content, "重開機執行權限")
        rebootMethodGroup = RadioGroup(this).apply { orientation = RadioGroup.VERTICAL }
        RebootMethod.entries.forEach { method ->
            val radio = RadioButton(this).apply {
                id = rebootMethodRadioIds.getValue(method)
                text = method.title
                textSize = 16f
                setPadding(0, dp(6), 0, dp(2))
            }
            rebootMethodGroup.addView(radio, matchWrap())
        }
        content.addView(rebootMethodGroup, matchWrap())
        rebootMethodDescriptionText = addText(content, "", 13f)
        rebootMethodGroup.setOnCheckedChangeListener { _, checkedId ->
            val selected = rebootMethodRadioIds.entries.firstOrNull { it.value == checkedId }?.key
            rebootMethodDescriptionText.text = selected?.description.orEmpty()
            refreshStatus()
        }

        content.addView(Button(this).apply {
            text = "測試 Root 授權"
            setOnClickListener { testRoot() }
        }, matchWrap())

        content.addView(Button(this).apply {
            text = "檢查 Device Owner 狀態"
            setOnClickListener { checkDeviceOwner() }
        }, matchWrap())

        content.addView(Button(this).apply {
            text = "解除 Device Owner（可恢復一般解除安裝）"
            setOnClickListener { confirmRemoveDeviceOwner() }
        }, matchWrap())

        content.addView(Button(this).apply {
            text = "複製 ADB 強制解除指令"
            setOnClickListener { copyRemoveDeviceOwnerCommand() }
        }, matchWrap())

        content.addView(Button(this).apply {
            text = "Device Owner 解除／救援說明"
            setOnClickListener { showDeviceOwnerRecoveryHelp() }
        }, matchWrap())

        content.addView(Button(this).apply {
            text = "複製 Device Owner ADB 啟用指令"
            setOnClickListener { copyDeviceOwnerCommand() }
        }, matchWrap())

        addText(
            content,
            "Device Owner 是 Android 的裝置管理者身分，不是一般權限開關。設定前請閱讀 README 的注意事項；設為 Device Owner 後，Android 會限制一般解除安裝與停用操作。",
            12f
        )

        addSectionTitle(content, "排程方式")
        modeGroup = RadioGroup(this).apply { orientation = RadioGroup.VERTICAL }
        SchedulerMode.entries.forEach { mode ->
            val radio = RadioButton(this).apply {
                id = radioIds.getValue(mode)
                text = mode.title
                textSize = 16f
                setPadding(0, dp(6), 0, dp(2))
            }
            modeGroup.addView(radio, matchWrap())
        }
        content.addView(modeGroup, matchWrap())
        modeDescriptionText = addText(content, "", 13f)
        modeGroup.setOnCheckedChangeListener { _, checkedId ->
            val selected = radioIds.entries.firstOrNull { it.value == checkedId }?.key
            modeDescriptionText.text = selected?.description.orEmpty()
        }

        addSectionTitle(content, "狀態")
        statusText = addText(content, "尚未排程", 14f)

        content.addView(Button(this).apply {
            text = "儲存排程"
            setOnClickListener { saveSchedule() }
        }, matchWrap())

        content.addView(Button(this).apply {
            text = "複製手動 Root 重開機指令"
            setOnClickListener { copyRebootCommand() }
        }, matchWrap())

        addText(
            content,
            "Root 手動指令：su -c reboot。Device Owner 模式不需要這個指令。",
            12f
        )
    }

    private fun loadUi() {
        val config = ScheduleStore.load(this)
        enabledSwitch.isChecked = config.enabled
        timePicker.hour = config.hour
        timePicker.minute = config.minute
        postponeMinutesInput.setText(config.postponeMinutes.toString())
        dayChecks.forEach { (day, check) -> check.isChecked = day in config.weekdays }
        rebootMethodGroup.check(rebootMethodRadioIds.getValue(config.rebootMethod))
        rebootMethodDescriptionText.text = config.rebootMethod.description
        modeGroup.check(radioIds.getValue(config.mode))
        modeDescriptionText.text = config.mode.description
        refreshStatus()
    }

    private fun saveSchedule() {
        val selectedDays = dayChecks.filterValues { it.isChecked }.keys
        if (enabledSwitch.isChecked && selectedDays.isEmpty()) {
            Toast.makeText(this, "至少選擇一個星期", Toast.LENGTH_SHORT).show()
            return
        }

        val selectedMode = radioIds.entries.firstOrNull { (_, id) ->
            id == modeGroup.checkedRadioButtonId
        }?.key ?: SchedulerMode.EXACT
        val selectedRebootMethod = rebootMethodRadioIds.entries.firstOrNull { (_, id) ->
            id == rebootMethodGroup.checkedRadioButtonId
        }?.key ?: RebootMethod.ROOT
        val postponeMinutes = postponeMinutesInput.text.toString().trim().toIntOrNull()
        if (postponeMinutes == null ||
            postponeMinutes !in PostponeCalculator.MIN_POSTPONE_MINUTES..PostponeCalculator.MAX_POSTPONE_MINUTES
        ) {
            Toast.makeText(
                this,
                "延後分鐘需在 ${PostponeCalculator.MIN_POSTPONE_MINUTES}–${PostponeCalculator.MAX_POSTPONE_MINUTES} 之間",
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        val config = ScheduleConfig(
            enabled = enabledSwitch.isChecked,
            hour = timePicker.hour,
            minute = timePicker.minute,
            weekdays = selectedDays,
            mode = selectedMode,
            rebootMethod = selectedRebootMethod,
            postponeMinutes = postponeMinutes
        )
        ScheduleStore.save(this, config)

        when (RebootScheduler.schedule(this, config)) {
            ScheduleResult.EXACT_PERMISSION_REQUIRED -> {
                statusText.text = "需要「鬧鐘與提醒」特殊存取權，接著會開啟 Android 設定。"
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                        .setData(Uri.parse("package:$packageName"))
                    startActivity(intent)
                }
            }
            ScheduleResult.SCHEDULED -> refreshStatus()
            ScheduleResult.DISABLED -> statusText.text = "排程已停用"
            ScheduleResult.NO_DAYS_SELECTED -> statusText.text = "請至少選擇一個星期"
        }
    }

    private fun testRoot() {
        statusText.text = "正在向 Root 管理器要求授權…"
        rootExecutor.execute {
            val result = RootCommandRunner.checkRoot()
            runOnUiThread {
                statusText.text = if (result.success) {
                    "Root 已授權：${result.output}"
                } else {
                    "Root 測試失敗：${result.output}"
                }
                Toast.makeText(
                    this,
                    if (result.success) "Root OK" else "Root 未授權或指令失敗",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun checkDeviceOwner() {
        val isOwner = DeviceOwnerRebootRunner.isDeviceOwner(this)
        val message = if (isOwner) {
            "Device Owner 已啟用，可以使用免 Root 重開機。"
        } else {
            "目前不是 Device Owner。請在電腦完成 ADB 設定後再選用此模式。"
        }
        statusText.text = message
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    private fun confirmRemoveDeviceOwner() {
        if (!DeviceOwnerRebootRunner.isDeviceOwner(this)) {
            Toast.makeText(this, "目前不是 Device Owner，無需解除", Toast.LENGTH_SHORT).show()
            return
        }

        AlertDialog.Builder(this)
            .setTitle("解除 Device Owner？")
            .setMessage(
                "這會停用排程並嘗試移除 Scheduled Reboot 的 Device Owner 身分。成功後即可像一般 App 一樣解除安裝。此操作無法直接復原；若要再次啟用，必須重新透過 ADB 設定。若解除失敗，可以查看救援步驟並使用專用 Recovery APK。"
            )
            .setNegativeButton("取消", null)
            .setNeutralButton("查看救援說明") { _, _ -> showDeviceOwnerRecoveryHelp() }
            .setPositiveButton("解除管理者") { _, _ -> removeDeviceOwner() }
            .show()
    }

    private fun showDeviceOwnerRecoveryHelp() {
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(8), dp(20), dp(16))
        }
        scroll.addView(content)

        addText(content, "1. 先試 App 內解除", 17f, true)
        addText(
            content,
            "回到主畫面，點「解除 Device Owner」並確認。App 會先停用排程，再呼叫 Android API 解除自己的管理者身分。成功後即可正常解除安裝。",
            14f
        )

        addText(content, "2. App 無法解除時：使用 Recovery APK", 17f, true)
        addText(
            content,
            "在電腦開啟最新 GitHub Release 的 Assets 區，下載檔名含 recovery 的 APK（新版本會叫 scheduled-reboot-recovery-vX.Y.Z.apk；較舊版本可能顯示 app-recovery.apk）。Recovery APK 與一般版使用相同套件名稱及簽章，但額外標記為 testOnly，讓 Android 的 ADB 管理指令可以移除它。它只作救援用途，不要拿來日常使用。",
            14f
        )
        content.addView(Button(this).apply {
            text = "開啟最新 Recovery APK 下載頁"
            setOnClickListener {
                startActivity(
                    Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse("https://github.com/LeHungryBoi/Scheduled-Reboot/releases/latest")
                    )
                )
            }
        }, matchWrap())

        addText(
            content,
            "將下載的 APK 改名為 scheduled-reboot-recovery.apk，放到電腦目前的 ADB 工作資料夾，接著依序執行：",
            14f
        )
        addHelpCommand(content, "安裝 Recovery APK（-t 允許安裝 testOnly APK）")
        content.addView(Button(this).apply {
            text = "複製 Recovery APK 安裝指令"
            setOnClickListener {
                copyTextToClipboard(
                    "adb install -r -d -t scheduled-reboot-recovery.apk",
                    "已複製 Recovery APK 安裝指令"
                )
            }
        }, matchWrap())

        addHelpCommand(content, "移除 Device Owner")
        content.addView(Button(this).apply {
            text = "複製 Device Owner 解除指令"
            setOnClickListener { copyRemoveDeviceOwnerCommand() }
        }, matchWrap())

        addHelpCommand(content, "確認 Device Owner 已移除")
        content.addView(Button(this).apply {
            text = "複製狀態確認指令"
            setOnClickListener {
                copyTextToClipboard("adb shell dpm list-owners", "已複製狀態確認指令")
            }
        }, matchWrap())

        addText(
            content,
            "確認輸出中已沒有 Scheduled Reboot 後，可在手機設定中解除安裝，或執行 adb uninstall dev.lehungryboi.scheduledreboot。",
            14f
        )
        content.addView(Button(this).apply {
            text = "複製 ADB 解除安裝指令"
            setOnClickListener {
                copyTextToClipboard(
                    "adb uninstall dev.lehungryboi.scheduledreboot",
                    "已複製 ADB 解除安裝指令"
                )
            }
        }, matchWrap())

        addText(content, "重要限制", 17f, true)
        addText(
            content,
            "一般正式版沒有 android:testOnly 標記，所以直接對一般版執行 dpm remove-active-admin 會被 Android 拒絕。必須先安裝 Recovery APK，再執行解除指令。若 Recovery APK 也無法安裝或 ROM 拒絕解除，Android 沒有通用且受支援的 ADB 強制移除方式；最後手段是備份資料後恢復原廠設定。不要自行刪除 /data/system 裡猜測的檔案。",
            14f
        )

        AlertDialog.Builder(this)
            .setTitle("Device Owner 解除與救援")
            .setView(scroll)
            .setPositiveButton("關閉", null)
            .show()
    }

    private fun addHelpCommand(parent: LinearLayout, caption: String) {
        addText(parent, caption, 13f, true)
        val command = when (caption) {
            "安裝 Recovery APK（-t 允許安裝 testOnly APK）" ->
                "adb install -r -d -t scheduled-reboot-recovery.apk"
            "移除 Device Owner" ->
                "adb shell dpm remove-active-admin --user 0 dev.lehungryboi.scheduledreboot/.receiver.ScheduledRebootAdminReceiver"
            else -> "adb shell dpm list-owners"
        }
        val view = TextView(this).apply {
            text = command
            textSize = 12f
            typeface = android.graphics.Typeface.MONOSPACE
            setTextIsSelectable(true)
            setPadding(dp(10), dp(8), dp(10), dp(8))
        }
        parent.addView(view, matchWrap())
    }

    private fun copyTextToClipboard(text: String, toast: String) {
        val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Scheduled Reboot", text))
        Toast.makeText(this, toast, Toast.LENGTH_SHORT).show()
    }

    private fun removeDeviceOwner() {
        val config = ScheduleStore.load(this).copy(
            enabled = false,
            rebootMethod = RebootMethod.ROOT
        )
        ScheduleStore.save(this, config)
        RebootScheduler.schedule(this, config)
        enabledSwitch.isChecked = false
        rebootMethodGroup.check(rebootMethodRadioIds.getValue(RebootMethod.ROOT))
        rebootMethodDescriptionText.text = RebootMethod.ROOT.description

        val result = DeviceOwnerRebootRunner.removeDeviceOwner(this)
        statusText.text = result
        Toast.makeText(this, result, Toast.LENGTH_LONG).show()
        refreshStatus()
    }

    private fun copyRemoveDeviceOwnerCommand() {
        val command = "adb shell dpm remove-active-admin --user 0 dev.lehungryboi.scheduledreboot/.receiver.ScheduledRebootAdminReceiver"
        copyTextToClipboard(command, "已複製解除指令。請先安裝 testOnly Recovery APK，再執行此指令。")
    }

    private fun copyDeviceOwnerCommand() {
        val command = "adb shell dpm set-device-owner dev.lehungryboi.scheduledreboot/.receiver.ScheduledRebootAdminReceiver"
        val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Device Owner setup command", command))
        Toast.makeText(this, "已複製 ADB 指令，請在電腦終端機執行", Toast.LENGTH_LONG).show()
    }

    private fun copyRebootCommand() {
        val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Root reboot command", "su -c reboot"))
        Toast.makeText(this, "已複製 su -c reboot", Toast.LENGTH_SHORT).show()
    }

    private fun refreshStatus() {
        val config = ScheduleStore.load(this)
        if (!config.enabled) {
            statusText.text = "目前未啟用排程"
            return
        }
        if (config.rebootMethod == RebootMethod.DEVICE_OWNER &&
            !DeviceOwnerRebootRunner.isDeviceOwner(this)
        ) {
            statusText.text = "Device Owner 尚未啟用。排程設定已儲存，但目前無法執行免 Root 重開機。請先執行上方的 ADB 啟用指令。"
            return
        }
        if (config.mode == SchedulerMode.EXACT && !hasExactAlarmAccess()) {
            statusText.text = "尚未授予「鬧鐘與提醒」特殊存取權"
            return
        }
        val next = ScheduleStore.nextRunAt(this)
        val nextText = if (next > 0L) DateFormat.getDateTimeInstance().format(Date(next)) else "尚未建立"
        val detail = ScheduleStore.status(this)
        statusText.text = "下一次：$nextText\n重開機權限：${config.rebootMethod.title}\n排程方式：${config.mode.title}\n使用中延後：${config.postponeMinutes} 分鐘\n$detail"
    }

    private fun hasExactAlarmAccess(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val manager = getSystemService(ALARM_SERVICE) as android.app.AlarmManager
        return manager.canScheduleExactAlarms()
    }

    private fun addSectionTitle(parent: LinearLayout, text: String) {
        addText(parent, text, 18f, true).setPadding(0, dp(18), 0, dp(6))
    }

    private fun addText(
        parent: LinearLayout,
        text: String,
        size: Float,
        bold: Boolean = false
    ): TextView {
        val view = TextView(this).apply {
            this.text = text
            textSize = size
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
            setPadding(0, dp(5), 0, dp(5))
        }
        parent.addView(view, matchWrap())
        return view
    }

    private fun matchWrap() =
        LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
