package com.oneplusguard.app.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.oneplusguard.app.data.AppLanguage
import com.oneplusguard.app.data.AppPreferences
import com.oneplusguard.app.data.BackupPartitionItem
import com.oneplusguard.app.data.DeviceInfo
import com.oneplusguard.app.data.FlashJobItem
import com.oneplusguard.app.data.GuardPartition
import com.oneplusguard.app.data.GuardProfileManager
import com.oneplusguard.app.data.LogLevel
import com.oneplusguard.app.data.LogLine
import com.oneplusguard.app.data.MainTab
import com.oneplusguard.app.data.PartitionFileMeta
import com.oneplusguard.app.data.PowerAction
import com.oneplusguard.app.data.RootUtils
import com.oneplusguard.app.data.SlotTarget
import com.oneplusguard.app.data.StagedManualFile
import com.oneplusguard.app.data.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class FlashLogState(
    val isVisible: Boolean = false,
    val isRunning: Boolean = false,
    val isSuccess: Boolean = false,
    val title: String = "",
    val stepLabel: String = "",
    val progress: Float = 0f,
    val logs: List<LogLine> = emptyList(),
    val showRebootButton: Boolean = false
)

data class MainUiState(
    val selectedTab: MainTab = MainTab.DEVICE,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val language: AppLanguage = AppLanguage.VI,

    val deviceInfo: DeviceInfo = DeviceInfo(),
    val isRefreshingDevice: Boolean = true,

    // Tab 1: Post-OTA 3-Partition Flasher
    val guardProfile: Map<GuardPartition, PartitionFileMeta> = emptyMap(),
    val guardSelection: Map<GuardPartition, Boolean> = mapOf(
        GuardPartition.INIT_BOOT to true,
        GuardPartition.RECOVERY to true,
        GuardPartition.ABL to true
    ),

    // Tab 2: Backup Scanner
    val backupPartitions: List<BackupPartitionItem> = emptyList(),
    val isScanningPartitions: Boolean = false,
    val isScanningSha: Boolean = false,
    val extraPartitions: List<BackupPartitionItem> = emptyList(),
    val isLoadingExtraPartitions: Boolean = false,

    // Tab 3: Manual Flash
    val manualPartition: String = "init_boot",
    val manualSlotTarget: SlotTarget = SlotTarget.INACTIVE,
    val stagedManualFile: StagedManualFile? = null,

    val isImportingFile: Boolean = false,
    val snackbarMessage: String? = null,
    val pendingConfirmJobs: List<FlashJobItem>? = null,
    val flashLogState: FlashLogState = FlashLogState()
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = AppPreferences(application)
    private val profileManager = GuardProfileManager(application)
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())

    private val _uiState = MutableStateFlow(
        MainUiState(
            themeMode = prefs.getThemeMode(),
            language = prefs.getLanguage()
        )
    )
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        loadSavedProfile()
        refreshDeviceInfo()
    }

    fun selectTab(tab: MainTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.setThemeMode(mode)
        _uiState.update { it.copy(themeMode = mode) }
    }

    fun setLanguage(language: AppLanguage) {
        prefs.setLanguage(language)
        _uiState.update { it.copy(language = language) }
    }

    private fun loadSavedProfile() {
        viewModelScope.launch(Dispatchers.IO) {
            val profile = profileManager.loadProfile()
            _uiState.update { state ->
                val updatedSelection = GuardPartition.entries.associateWith { part ->
                    if (profile.containsKey(part)) state.guardSelection[part] ?: true else false
                }
                state.copy(
                    guardProfile = profile,
                    guardSelection = updatedSelection
                )
            }
        }
    }

    fun refreshDeviceInfo() {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isRefreshingDevice = true) }
            val info = RootUtils.fetchDeviceInfo(getApplication())
            _uiState.update {
                it.copy(
                    deviceInfo = info,
                    isRefreshingDevice = false
                )
            }
            if (info.isRooted) {
                scanBackupPartitionsInternal(info.activeSlot)
            }
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Tab 2: Active Slot Partition Scanner & Backup
    // ─────────────────────────────────────────────────────────────────────────

    fun rescanBackupPartitions() {
        val info = _uiState.value.deviceInfo
        if (!info.isRooted) {
            showSnackbar("Cần quyền Root để quét phân vùng.")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            scanBackupPartitionsInternal(info.activeSlot)
        }
    }

    private fun scanBackupPartitionsInternal(activeSlot: String) {
        _uiState.update { it.copy(isScanningPartitions = true) }
        val existingShaByPath = _uiState.value.backupPartitions
            .mapNotNull { item -> item.sha256?.let { item.blockPath to it } }
            .toMap()

        val scanned = RootUtils.scanCoreActivePartitions(activeSlot).map { item ->
            item.copy(sha256 = existingShaByPath[item.blockPath])
        }
        _uiState.update {
            it.copy(
                backupPartitions = scanned,
                isScanningPartitions = false
            )
        }
    }

    fun scanBackupSha256() {
        val items = _uiState.value.backupPartitions
        if (!_uiState.value.deviceInfo.isRooted || items.isEmpty() || _uiState.value.isScanningSha) return

        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isScanningSha = true) }
            for (item in items) {
                val hash = RootUtils.computePartitionSha256(item.blockPath)
                if (hash != null) {
                    _uiState.update { state ->
                        state.copy(
                            backupPartitions = state.backupPartitions.map { existing ->
                                if (existing.blockPath == item.blockPath) existing.copy(sha256 = hash)
                                else existing
                            }
                        )
                    }
                }
            }
            _uiState.update {
                it.copy(
                    isScanningSha = false,
                    snackbarMessage = if (it.language == AppLanguage.VI) {
                        "Đã quét xong SHA-256 cho ${items.size} phân vùng"
                    } else {
                        "Finished SHA-256 scan for ${items.size} partitions"
                    }
                )
            }
        }
    }

    fun toggleBackupPartition(blockPath: String, checked: Boolean) {
        _uiState.update { state ->
            state.copy(
                backupPartitions = state.backupPartitions.map { item ->
                    if (item.blockPath == blockPath) item.copy(isSelected = checked) else item
                }
            )
        }
    }

    fun toggleSelectAllBackup(selectAll: Boolean) {
        _uiState.update { state ->
            state.copy(
                backupPartitions = state.backupPartitions.map { it.copy(isSelected = selectAll) }
            )
        }
    }

    fun loadExtraPartitions() {
        val info = _uiState.value.deviceInfo
        if (!info.isRooted) return
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isLoadingExtraPartitions = true) }
            val existingBases = _uiState.value.backupPartitions.map { it.baseName }.toSet()
            val extras = RootUtils.scanExtraDevicePartitions(info.activeSlot, existingBases)
            _uiState.update {
                it.copy(
                    extraPartitions = extras,
                    isLoadingExtraPartitions = false
                )
            }
        }
    }

    fun addExtraPartition(item: BackupPartitionItem) {
        _uiState.update { state ->
            if (state.backupPartitions.any { it.blockPath == item.blockPath }) return@update state
            state.copy(
                backupPartitions = state.backupPartitions + item.copy(isSelected = true),
                extraPartitions = state.extraPartitions.filterNot { it.blockPath == item.blockPath }
            )
        }
    }

    fun backupSinglePartition(item: BackupPartitionItem) {
        executeBackupItems(listOf(item))
    }

    fun backupSelectedPartitions() {
        val selected = _uiState.value.backupPartitions.filter { it.isSelected }
        if (selected.isEmpty()) {
            showSnackbar(
                if (_uiState.value.language == AppLanguage.VI) "Vui lòng chọn ít nhất 1 phân vùng để Backup."
                else "Please select at least 1 partition to Backup."
            )
            return
        }
        executeBackupItems(selected)
    }

    private fun executeBackupItems(items: List<BackupPartitionItem>) {
        val info = _uiState.value.deviceInfo
        if (!info.isRooted) {
            showSnackbar("Root required.")
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            val backupTimestamp = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.getDefault()).format(Date())
            val sdcardBackupDir = RootUtils.buildSdcardBackupDir(
                osDisplayId = info.osDisplayId.ifBlank { info.model },
                timestamp = backupTimestamp
            )

            val runningTitle = if (items.size == 1) {
                "Đang Backup ${items.first().blockName}"
            } else {
                "Đang Backup ${items.size} phân vùng"
            }

            _uiState.update {
                it.copy(
                    flashLogState = FlashLogState(
                        isVisible = true,
                        isRunning = true,
                        isSuccess = false,
                        title = runningTitle,
                        stepLabel = "Chuẩn bị sao lưu sang bộ nhớ...",
                        progress = 0.05f,
                        logs = emptyList(),
                        showRebootButton = false
                    )
                )
            }

            appendLog("━━━ Bắt đầu Backup (${items.size} phân vùng) ━━━", LogLevel.INFO)
            appendLog("Đường dẫn lưu: $sdcardBackupDir", LogLevel.INFO)

            var successCount = 0
            val checksumEntries = mutableListOf<Pair<String, String>>()

            items.forEachIndexed { idx, item ->
                val baseProgress = idx.toFloat() / items.size.toFloat()
                updateLogProgress(baseProgress + 0.1f, "Đang backup ${item.blockName}...")

                val sha256 = RootUtils.backupPartitionToSdcard(
                    item = item,
                    sdcardDir = sdcardBackupDir,
                    onLog = { msg, level -> appendLog(msg, level) }
                )

                if (sha256 != null) {
                    successCount++
                    checksumEntries.add("${item.baseName}.img" to sha256)

                    // Update SHA-256 directly on the Backup Scanner row
                    _uiState.update { state ->
                        state.copy(
                            backupPartitions = state.backupPartitions.map { existing ->
                                if (existing.blockPath == item.blockPath) existing.copy(sha256 = sha256)
                                else existing
                            }
                        )
                    }
                }
            }

            if (checksumEntries.isNotEmpty()) {
                RootUtils.writeBackupChecksumsToSdcard(sdcardBackupDir, checksumEntries)
                appendLog("✓ Đã tạo file xác thực: $sdcardBackupDir/sha256sums.txt", LogLevel.INFO)
                appendLog("✓ Backup thành công tại:\n$sdcardBackupDir", LogLevel.SUCCESS)
            }

            val allOk = successCount == items.size && successCount > 0
            appendLog(
                if (allOk) "━━━ Hoàn tất Backup ($successCount/${items.size} phân vùng) ━━━"
                else "━━━ Kết thúc Backup ($successCount/${items.size} thành công) ━━━",
                if (allOk) LogLevel.SUCCESS else LogLevel.WARNING
            )

            _uiState.update { state ->
                state.copy(
                    flashLogState = state.flashLogState.copy(
                        isRunning = false,
                        isSuccess = allOk,
                        progress = 1f,
                        title = if (allOk) {
                            if (items.size == 1) "Đã Backup xong ${items.first().blockName}"
                            else "Đã Backup xong $successCount phân vùng"
                        } else {
                            "Backup chưa hoàn tất ($successCount/${items.size})"
                        },
                        stepLabel = if (successCount > 0) {
                            "Đã lưu tại: $sdcardBackupDir"
                        } else {
                            "Backup thất bại — kiểm tra log bên dưới."
                        },
                        showRebootButton = false
                    )
                )
            }
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Tab 1: Post-OTA 3-Partition Flasher
    // ─────────────────────────────────────────────────────────────────────────

    fun toggleGuardPartition(partition: GuardPartition, checked: Boolean) {
        _uiState.update { state ->
            if (!state.guardProfile.containsKey(partition)) return@update state
            state.copy(
                guardSelection = state.guardSelection + (partition to checked)
            )
        }
    }

    fun importGuardPartition(partition: GuardPartition, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isImportingFile = true) }
            val result = profileManager.importPartitionFromUri(partition, uri)
            result.onSuccess { meta ->
                _uiState.update { state ->
                    state.copy(
                        isImportingFile = false,
                        guardProfile = state.guardProfile + (partition to meta),
                        guardSelection = state.guardSelection + (partition to true),
                        snackbarMessage = "Đã nhập ${meta.fileName} (${RootUtils.formatBytes(meta.sizeBytes)})"
                    )
                }
            }.onFailure { err ->
                _uiState.update { state ->
                    state.copy(
                        isImportingFile = false,
                        snackbarMessage = err.message ?: "Không thể nhập tệp .img"
                    )
                }
            }
        }
    }

    fun loadFromLatestBackup() {
        if (!_uiState.value.deviceInfo.isRooted) {
            showSnackbar("Cần quyền Root để đọc thư mục Backup.")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isImportingFile = true) }
            val result = profileManager.importFromLatestSdcardBackup()
            result.onSuccess { (folderName, importedMap) ->
                _uiState.update { state ->
                    val mergedProfile = state.guardProfile + importedMap
                    val mergedSelection = state.guardSelection + importedMap.keys.associateWith { true }
                    state.copy(
                        isImportingFile = false,
                        guardProfile = mergedProfile,
                        guardSelection = mergedSelection,
                        snackbarMessage = if (state.language == AppLanguage.VI) {
                            "Đã nạp ${importedMap.size} file từ Backup: $folderName"
                        } else {
                            "Loaded ${importedMap.size} image(s) from: $folderName"
                        }
                    )
                }
            }.onFailure { err ->
                _uiState.update { state ->
                    state.copy(
                        isImportingFile = false,
                        snackbarMessage = err.message ?: "Không tìm thấy bản Backup hợp lệ."
                    )
                }
            }
        }
    }

    fun clearGuardPartition(partition: GuardPartition) {
        viewModelScope.launch(Dispatchers.IO) {
            profileManager.clearPartition(partition)
            _uiState.update { state ->
                state.copy(
                    guardProfile = state.guardProfile - partition,
                    guardSelection = state.guardSelection + (partition to false),
                    snackbarMessage = "Đã xóa ${partition.defaultFileName}"
                )
            }
        }
    }

    fun requestPostOtaFlash() {
        val state = _uiState.value
        if (!state.deviceInfo.isRooted) {
            showSnackbar("Cần quyền Root để thực hiện Flash.")
            return
        }
        val targetSlot = state.deviceInfo.inactiveSlot
        if (targetSlot.isBlank()) {
            showSnackbar("Không xác định được Inactive Slot trên thiết bị này.")
            return
        }

        val jobs = GuardPartition.entries.mapNotNull { part ->
            val checked = state.guardSelection[part] == true
            val meta = state.guardProfile[part]
            if (checked && meta != null) {
                FlashJobItem(
                    partition = part.partitionName,
                    slotSuffix = targetSlot,
                    sourceFilePath = meta.filePath,
                    displayName = meta.fileName,
                    sizeBytes = meta.sizeBytes,
                    sha256 = meta.sha256,
                    isDangerous = part.isDangerous,
                    isTemporaryFile = false
                )
            } else null
        }

        if (jobs.isEmpty()) {
            showSnackbar("Vui lòng chọn ít nhất 1 phân vùng đã có file .img.")
            return
        }

        _uiState.update { it.copy(pendingConfirmJobs = jobs) }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Tab 3: Manual Flash
    // ─────────────────────────────────────────────────────────────────────────

    fun selectManualPartition(partition: String) {
        _uiState.update { it.copy(manualPartition = partition.trim()) }
    }

    fun selectManualSlotTarget(target: SlotTarget) {
        _uiState.update { it.copy(manualSlotTarget = target) }
    }

    fun importManualFile(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isImportingFile = true) }
            val result = profileManager.stageManualFlashUri(uri)
            result.onSuccess { staged ->
                _uiState.update {
                    it.copy(
                        isImportingFile = false,
                        stagedManualFile = staged,
                        snackbarMessage = "Đã chọn ${staged.fileName} (${RootUtils.formatBytes(staged.sizeBytes)})"
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isImportingFile = false,
                        snackbarMessage = err.message ?: "Không thể đọc tệp .img"
                    )
                }
            }
        }
    }

    fun clearManualFile() {
        viewModelScope.launch(Dispatchers.IO) {
            profileManager.cleanupManualCache()
            _uiState.update { it.copy(stagedManualFile = null) }
        }
    }

    fun requestManualFlash() {
        val state = _uiState.value
        if (!state.deviceInfo.isRooted) {
            showSnackbar("Cần quyền Root để thực hiện Flash.")
            return
        }
        val partition = state.manualPartition.trim()
        if (!RootUtils.isValidPartitionName(partition)) {
            showSnackbar("Tên phân vùng không hợp lệ (chỉ dùng chữ cái, số và dấu gạch dưới '_').")
            return
        }
        val staged = state.stagedManualFile
        if (staged == null) {
            showSnackbar("Vui lòng chọn file .img trước khi Flash.")
            return
        }

        val slotSuffix = when (state.manualSlotTarget) {
            SlotTarget.INACTIVE -> state.deviceInfo.inactiveSlot.ifBlank {
                showSnackbar("Không xác định được Inactive Slot.")
                return
            }
            SlotTarget.ACTIVE -> state.deviceInfo.activeSlot.ifBlank {
                showSnackbar("Không xác định được Active Slot.")
                return
            }
            SlotTarget.NO_SUFFIX -> ""
        }

        val job = FlashJobItem(
            partition = partition,
            slotSuffix = slotSuffix,
            sourceFilePath = staged.filePath,
            displayName = staged.fileName,
            sizeBytes = staged.sizeBytes,
            sha256 = staged.sha256,
            isDangerous = partition.equals("abl", ignoreCase = true) ||
                partition.equals("xbl", ignoreCase = true),
            isTemporaryFile = true
        )

        _uiState.update { it.copy(pendingConfirmJobs = listOf(job)) }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Flash Execution & Power Actions
    // ─────────────────────────────────────────────────────────────────────────

    fun dismissConfirmSheet() {
        _uiState.update { it.copy(pendingConfirmJobs = null) }
    }

    fun executeConfirmedJobs() {
        val jobs = _uiState.value.pendingConfirmJobs ?: return
        _uiState.update {
            it.copy(
                pendingConfirmJobs = null,
                flashLogState = FlashLogState(
                    isVisible = true,
                    isRunning = true,
                    isSuccess = false,
                    title = if (jobs.size == 1) {
                        "Đang Flash ${jobs.first().partition}${jobs.first().slotSuffix}"
                    } else {
                        "Đang Flash ${jobs.size} phân vùng"
                    },
                    stepLabel = "Khởi tạo tiến trình Root...",
                    progress = 0.02f,
                    logs = emptyList(),
                    showRebootButton = false
                )
            )
        }

        viewModelScope.launch(Dispatchers.IO) {
            var allSucceeded = true
            val hasTemporaryFile = jobs.any { it.isTemporaryFile }

            try {
                jobs.forEachIndexed { index, job ->
                    val stepWeight = 1f / jobs.size.toFloat()
                    val baseProgress = index * stepWeight

                    val ok = RootUtils.flashPartition(
                        item = job,
                        onStepProgress = { subProgress, label ->
                            updateLogProgress(baseProgress + subProgress * stepWeight, label)
                        },
                        onLog = { msg, level -> appendLog(msg, level) }
                    )

                    if (!ok) {
                        allSucceeded = false
                        appendLog(
                            "✗ Đã dừng tiến trình ngay lập tức do lỗi tại ${job.partition}${job.slotSuffix}!",
                            LogLevel.ERROR
                        )
                        return@forEachIndexed
                    }
                }
            } finally {
                if (hasTemporaryFile) {
                    profileManager.cleanupManualCache()
                    _uiState.update { it.copy(stagedManualFile = null) }
                    appendLog("Đã dọn dẹp tệp tạm trong cacheDir.", LogLevel.INFO)
                }
            }

            if (allSucceeded) {
                appendLog(
                    "━━━ TẤT CẢ ${jobs.size} PHÂN VÙNG ĐÃ FLASH & XÁC MINH SHA-256 THÀNH CÔNG ━━━",
                    LogLevel.SUCCESS
                )
            }

            val finishedTitle = if (allSucceeded) {
                if (jobs.size == 1) {
                    "Đã Flash xong ${jobs.first().partition}${jobs.first().slotSuffix}"
                } else {
                    "Đã Flash xong ${jobs.size} phân vùng"
                }
            } else {
                if (jobs.size == 1) {
                    "Flash thất bại: ${jobs.first().partition}${jobs.first().slotSuffix}"
                } else {
                    "Flash thất bại"
                }
            }

            _uiState.update { state ->
                state.copy(
                    flashLogState = state.flashLogState.copy(
                        isRunning = false,
                        isSuccess = allSucceeded,
                        progress = if (allSucceeded) 1f else state.flashLogState.progress,
                        title = finishedTitle,
                        stepLabel = if (allSucceeded) {
                            "Hoàn tất! Đã xác minh SHA-256 thành công."
                        } else {
                            "Quá trình Flash thất bại — kiểm tra log bên dưới."
                        },
                        showRebootButton = allSucceeded
                    )
                )
            }
        }
    }

    fun dismissLogSheet() {
        if (_uiState.value.flashLogState.isRunning) return
        _uiState.update {
            it.copy(flashLogState = it.flashLogState.copy(isVisible = false))
        }
    }

    fun executePowerAction(action: PowerAction) {
        viewModelScope.launch(Dispatchers.IO) {
            val ok = RootUtils.executePowerAction(action)
            if (!ok) {
                showSnackbar("Không thể thực thi lệnh '${action.command}' (kiểm tra quyền Root).")
            }
        }
    }

    fun showSnackbar(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    private fun appendLog(message: String, level: LogLevel) {
        val line = LogLine(
            timestamp = timeFormat.format(Date()),
            message = message,
            level = level
        )
        _uiState.update { state ->
            state.copy(
                flashLogState = state.flashLogState.copy(
                    logs = state.flashLogState.logs + line
                )
            )
        }
    }

    private fun updateLogProgress(progress: Float, label: String) {
        _uiState.update { state ->
            state.copy(
                flashLogState = state.flashLogState.copy(
                    progress = progress.coerceIn(0f, 1f),
                    stepLabel = label
                )
            )
        }
    }
}
