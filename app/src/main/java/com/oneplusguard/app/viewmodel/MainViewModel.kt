package com.oneplusguard.app.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.oneplusguard.app.BuildConfig
import com.oneplusguard.app.data.AppLanguage
import com.oneplusguard.app.data.AppPreferences
import com.oneplusguard.app.data.AppReleaseInfo
import com.oneplusguard.app.data.AppUpdater
import com.oneplusguard.app.data.BackupPartitionItem
import com.oneplusguard.app.data.DeviceInfo
import com.oneplusguard.app.data.ExtractablePartition
import com.oneplusguard.app.data.ExtractionPickerState
import com.oneplusguard.app.data.FlashErrorDiagnosis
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
import com.oneplusguard.app.ota.arb.ArbChecker
import com.oneplusguard.app.ota.arb.ArbLookupService
import com.oneplusguard.app.ota.changelog.OtaChangelogFetcher
import com.oneplusguard.app.ota.download.FirmwareDownloadProgress
import com.oneplusguard.app.ota.download.FirmwareDownloader
import com.oneplusguard.app.ota.engine.OtaExtractor
import com.oneplusguard.app.ota.query.DeviceRegionProfile
import com.oneplusguard.app.ota.query.OnePlusDeviceCatalog
import com.oneplusguard.app.ota.query.OtaQueryClient
import com.oneplusguard.app.ota.query.OtaQueryConfig
import com.oneplusguard.app.ota.query.OtaUpdate
import com.oneplusguard.app.ota.query.OtaUtils.resolvedOtaVersion
import com.oneplusguard.app.ota.query.SystemOtaDbReader
import shop.terramoor.github.io.settings.ColorLyricBridge
import kotlinx.coroutines.Job
import java.io.File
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
    val showRebootButton: Boolean = false,
    val errorDiagnosis: FlashErrorDiagnosis? = null
)

data class ChangelogState(
    val isLoading: Boolean = false,
    val content: String? = null,
    val error: String? = null
)

enum class DownloadTaskStatus {
    DOWNLOADING,
    COMPLETED,
    FAILED,
    CANCELLED
}

data class FirmwareDownloadTask(
    val id: String,
    val url: String,
    val fileName: String,
    val destPath: String,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val speedBytesPerSec: Long = 0L,
    val status: DownloadTaskStatus = DownloadTaskStatus.DOWNLOADING,
    val error: String? = null
) {
    val fraction: Float
        get() = when {
            status == DownloadTaskStatus.COMPLETED -> 1f
            totalBytes > 0L -> (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
            else -> 0f
        }
}

data class AppUpdateState(
    val isChecking: Boolean = false,
    val availableRelease: AppReleaseInfo? = null,
    val showSheet: Boolean = false,
    val isDownloading: Boolean = false,
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val downloadedApkPath: String? = null,
    val error: String? = null
) {
    val downloadFraction: Float
        get() = if (totalBytes > 0L) {
            (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
        } else 0f
}

data class ChangelogHistoryState(
    val showSheet: Boolean = false,
    val isLoading: Boolean = false,
    val releases: List<AppReleaseInfo> = emptyList(),
    val selectedTag: String = "",
    val error: String? = null
) {
    val selectedRelease: AppReleaseInfo?
        get() = releases.firstOrNull {
            AppUpdater.normalizeTag(it.tagName) == AppUpdater.normalizeTag(selectedTag)
        } ?: releases.firstOrNull()
}

data class MainUiState(
    val selectedTab: MainTab = MainTab.DEVICE,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val amoledDark: Boolean = false,
    val language: AppLanguage = AppLanguage.VI,
    val autoArbDetection: Boolean = true,
    val hapticEnabled: Boolean = true,

    val deviceInfo: DeviceInfo = DeviceInfo(),
    val isRefreshingDevice: Boolean = true,

    // Tab 2: OTA Update Checker & Partition Extractor
    val otaQueryConfig: OtaQueryConfig = OtaQueryConfig(),
    val otaRegionalVariants: Map<String, DeviceRegionProfile> = emptyMap(),
    val isCheckingOta: Boolean = false,
    val otaResults: List<OtaUpdate>? = null,
    val otaError: String? = null,
    val otaArbCheckingUrls: Set<String> = emptySet(),
    val otaChangelogs: Map<String, ChangelogState> = emptyMap(),
    val firmwareDownloads: List<FirmwareDownloadTask> = emptyList(),
    val isScanningPayload: Boolean = false,
    val extractionPicker: ExtractionPickerState? = null,
    val localExtractUri: Uri? = null,
    val localExtractName: String = "",

    // Tab 3: Post-OTA 3-Partition Flasher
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
    val flashLogState: FlashLogState = FlashLogState(),
    val appUpdateState: AppUpdateState = AppUpdateState(),
    val changelogHistoryState: ChangelogHistoryState = ChangelogHistoryState()
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = AppPreferences(application)
    private val profileManager = GuardProfileManager(application)
    private val otaExtractor = OtaExtractor(application)
    private val arbLookupService = ArbLookupService(ArbChecker(otaExtractor))
    private val changelogFetcher = OtaChangelogFetcher.getDefault()
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    private val activeDownloadJobs = mutableMapOf<String, Job>()

    private val _uiState = MutableStateFlow(
        run {
            val defaults = OtaQueryClient.detectDeviceDefaults()
            val variants = OnePlusDeviceCatalog.findRegionalVariantsForDevice(
                context = application,
                currentModel = defaults.model
            )
            MainUiState(
                themeMode = prefs.getThemeMode(),
                amoledDark = prefs.isAmoledDark(),
                language = prefs.getLanguage(),
                autoArbDetection = prefs.isAutoArbDetection(),
                hapticEnabled = prefs.isHapticEnabled(),
                otaQueryConfig = defaults,
                otaRegionalVariants = variants
            )
        }
    )
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        loadSavedProfile()
        refreshDeviceInfo()
        checkForAppUpdate(manual = false)
    }

    // ─────────────────────────────────────────────────────────────────────────
    // App Self-Update (GitHub Releases)
    // ─────────────────────────────────────────────────────────────────────────

    fun checkForAppUpdate(manual: Boolean) {
        if (_uiState.value.appUpdateState.isChecking || _uiState.value.appUpdateState.isDownloading) return
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update {
                it.copy(
                    appUpdateState = it.appUpdateState.copy(
                        isChecking = true,
                        error = null
                    )
                )
            }
            val result = AppUpdater.checkLatestRelease(BuildConfig.VERSION_NAME)
            val isVi = _uiState.value.language == AppLanguage.VI
            result.onSuccess { release ->
                if (release != null) {
                    val skippedTag = prefs.getSkippedUpdateTag()
                    val shouldShow = manual || !release.tagName.equals(skippedTag, ignoreCase = true)
                    _uiState.update {
                        it.copy(
                            appUpdateState = it.appUpdateState.copy(
                                isChecking = false,
                                availableRelease = release,
                                showSheet = shouldShow,
                                error = null
                            )
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            appUpdateState = it.appUpdateState.copy(
                                isChecking = false,
                                availableRelease = null,
                                showSheet = false,
                                error = null
                            ),
                            snackbarMessage = if (manual) {
                                if (isVi) "Bạn đang dùng phiên bản mới nhất (v${BuildConfig.VERSION_NAME})."
                                else "You're already on the latest version (v${BuildConfig.VERSION_NAME})."
                            } else it.snackbarMessage
                        )
                    }
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        appUpdateState = it.appUpdateState.copy(
                            isChecking = false,
                            error = if (manual) err.message else null
                        ),
                        snackbarMessage = if (manual) {
                            if (isVi) "Không thể kiểm tra cập nhật: ${err.message ?: "Lỗi mạng"}"
                            else "Update check failed: ${err.message ?: "Network error"}"
                        } else it.snackbarMessage
                    )
                }
            }
        }
    }

    fun openAvailableAppUpdateSheet() {
        val release = _uiState.value.appUpdateState.availableRelease ?: return
        _uiState.update {
            it.copy(appUpdateState = it.appUpdateState.copy(availableRelease = release, showSheet = true))
        }
    }

    fun dismissAppUpdateSheet() {
        if (_uiState.value.appUpdateState.isDownloading) return
        _uiState.update {
            it.copy(appUpdateState = it.appUpdateState.copy(showSheet = false, error = null))
        }
    }

    fun openChangelogSheet() {
        val currentTag = AppUpdater.normalizeTag(BuildConfig.VERSION_NAME)
        val existing = _uiState.value.changelogHistoryState.releases
        val bundled = if (existing.isEmpty()) {
            AppUpdater.loadBundledChangelogs(getApplication())
        } else {
            existing
        }
        val initialSelected = _uiState.value.changelogHistoryState.selectedTag.ifBlank {
            bundled.firstOrNull { AppUpdater.normalizeTag(it.tagName) == currentTag }?.tagName
                ?: bundled.firstOrNull()?.tagName
                ?: currentTag
        }

        _uiState.update {
            it.copy(
                changelogHistoryState = it.changelogHistoryState.copy(
                    showSheet = true,
                    isLoading = true,
                    releases = bundled,
                    selectedTag = initialSelected,
                    error = null
                )
            )
        }

        viewModelScope.launch(Dispatchers.IO) {
            val bundledNow = AppUpdater.loadBundledChangelogs(getApplication())
            AppUpdater.fetchReleaseHistory().onSuccess { remote ->
                val merged = AppUpdater.mergeReleaseLists(remote = remote, bundled = bundledNow)
                _uiState.update { state ->
                    val currentSel = state.changelogHistoryState.selectedTag
                    val nextSel = if (merged.any { AppUpdater.normalizeTag(it.tagName) == AppUpdater.normalizeTag(currentSel) }) {
                        currentSel
                    } else {
                        merged.firstOrNull { AppUpdater.normalizeTag(it.tagName) == currentTag }?.tagName
                            ?: merged.firstOrNull()?.tagName
                            ?: currentTag
                    }
                    state.copy(
                        changelogHistoryState = state.changelogHistoryState.copy(
                            isLoading = false,
                            releases = merged,
                            selectedTag = nextSel,
                            error = null
                        )
                    )
                }
            }.onFailure { err ->
                _uiState.update { state ->
                    val fallback = if (state.changelogHistoryState.releases.isNotEmpty()) {
                        state.changelogHistoryState.releases
                    } else {
                        bundledNow
                    }
                    state.copy(
                        changelogHistoryState = state.changelogHistoryState.copy(
                            isLoading = false,
                            releases = fallback,
                            error = if (fallback.isEmpty()) err.message else null
                        )
                    )
                }
            }
        }
    }

    fun selectChangelogTag(tag: String) {
        _uiState.update {
            it.copy(changelogHistoryState = it.changelogHistoryState.copy(selectedTag = tag))
        }
    }

    fun dismissChangelogSheet() {
        _uiState.update {
            it.copy(changelogHistoryState = it.changelogHistoryState.copy(showSheet = false))
        }
    }

    fun skipAvailableAppUpdate() {
        if (_uiState.value.appUpdateState.isDownloading) return
        val tag = _uiState.value.appUpdateState.availableRelease?.tagName.orEmpty()
        if (tag.isNotBlank()) {
            prefs.setSkippedUpdateTag(tag)
        }
        _uiState.update {
            it.copy(appUpdateState = it.appUpdateState.copy(showSheet = false, error = null))
        }
    }

    fun downloadAndInstallAppUpdate() {
        val current = _uiState.value.appUpdateState
        val release = current.availableRelease ?: return
        if (current.isDownloading) return

        val existingPath = current.downloadedApkPath
        if (!existingPath.isNullOrBlank()) {
            val existingFile = File(existingPath)
            if (existingFile.exists() && existingFile.length() > 0L) {
                val launched = AppUpdater.launchApkInstaller(getApplication(), existingFile)
                if (!launched) {
                    val isVi = _uiState.value.language == AppLanguage.VI
                    showSnackbar(
                        if (isVi) "Không thể mở trình cài đặt APK."
                        else "Unable to launch Android package installer."
                    )
                }
                return
            }
        }

        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update {
                it.copy(
                    appUpdateState = it.appUpdateState.copy(
                        isDownloading = true,
                        downloadedBytes = 0L,
                        totalBytes = release.apkSizeBytes,
                        error = null
                    )
                )
            }

            val result = AppUpdater.downloadApk(
                context = getApplication(),
                release = release,
                onProgress = { downloaded, total ->
                    _uiState.update {
                        it.copy(
                            appUpdateState = it.appUpdateState.copy(
                                downloadedBytes = downloaded,
                                totalBytes = if (total > 0L) total else it.appUpdateState.totalBytes
                            )
                        )
                    }
                }
            )

            val isVi = _uiState.value.language == AppLanguage.VI
            result.onSuccess { apkFile ->
                _uiState.update {
                    it.copy(
                        appUpdateState = it.appUpdateState.copy(
                            isDownloading = false,
                            downloadedApkPath = apkFile.absolutePath,
                            downloadedBytes = apkFile.length(),
                            totalBytes = apkFile.length(),
                            error = null
                        )
                    )
                }
                val launched = AppUpdater.launchApkInstaller(getApplication(), apkFile)
                if (!launched) {
                    showSnackbar(
                        if (isVi) "Đã tải xong APK nhưng không thể mở trình cài đặt."
                        else "APK downloaded, but failed to open package installer."
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        appUpdateState = it.appUpdateState.copy(
                            isDownloading = false,
                            error = err.message ?: (if (isVi) "Tải bản cập nhật thất bại." else "Update download failed.")
                        )
                    )
                }
            }
        }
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

    fun setAmoledDark(enabled: Boolean) {
        prefs.setAmoledDark(enabled)
        _uiState.update { it.copy(amoledDark = enabled) }
    }

    fun setAutoArbDetection(enabled: Boolean) {
        prefs.setAutoArbDetection(enabled)
        _uiState.update { it.copy(autoArbDetection = enabled) }
    }

    fun setHapticEnabled(enabled: Boolean) {
        prefs.setHapticEnabled(enabled)
        _uiState.update { it.copy(hapticEnabled = enabled) }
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
            val variants = OnePlusDeviceCatalog.findRegionalVariantsForDevice(
                context = getApplication(),
                currentModel = info.model,
                marketName = info.marketName
            )
            _uiState.update { state ->
                val activeRegion = state.otaQueryConfig.region.uppercase()
                val matchedVariant = variants[activeRegion]
                val updatedConfig = if (matchedVariant != null) {
                    state.otaQueryConfig.copy(
                        model = matchedVariant.productModel,
                        productName = matchedVariant.productName,
                        nvId = matchedVariant.nvId ?: state.otaQueryConfig.nvId,
                        versionLetter = matchedVariant.versionLetter ?: state.otaQueryConfig.versionLetter
                    )
                } else state.otaQueryConfig

                state.copy(
                    deviceInfo = info,
                    isRefreshingDevice = false,
                    otaRegionalVariants = variants,
                    otaQueryConfig = updatedConfig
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

    private var shaScanJob: Job? = null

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
        autoComputeShaForVisiblePartitions(scanned)
    }

    private fun autoComputeShaForVisiblePartitions(items: List<BackupPartitionItem>) {
        val pending = items.filter { it.sha256 == null }
        if (pending.isEmpty()) return
        shaScanJob?.cancel()
        shaScanJob = viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isScanningSha = true) }
            try {
                for (item in pending) {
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
            } finally {
                _uiState.update { it.copy(isScanningSha = false) }
            }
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
        val alreadyExists = _uiState.value.backupPartitions.any { it.blockPath == item.blockPath }
        if (alreadyExists) return
        _uiState.update { state ->
            state.copy(
                backupPartitions = state.backupPartitions + item.copy(isSelected = true),
                extraPartitions = state.extraPartitions.filterNot { it.blockPath == item.blockPath }
            )
        }
        // Automatically compute SHA-256 only for the newly added visible partition
        viewModelScope.launch(Dispatchers.IO) {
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
                val isVi = state.language == AppLanguage.VI
                val diagnosis = if (allOk) null
                else RootUtils.diagnoseFlashError(state.flashLogState.logs, isVi)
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
                            "Backup thất bại — kiểm tra nguyên nhân bên dưới."
                        },
                        showRebootButton = false,
                        errorDiagnosis = diagnosis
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
                for ((index, job) in jobs.withIndex()) {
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
                        break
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
                val isVi = state.language == AppLanguage.VI
                val diagnosis = if (allSucceeded) null
                else RootUtils.diagnoseFlashError(state.flashLogState.logs, isVi)
                state.copy(
                    flashLogState = state.flashLogState.copy(
                        isRunning = false,
                        isSuccess = allSucceeded,
                        progress = if (allSucceeded) 1f else state.flashLogState.progress,
                        title = finishedTitle,
                        stepLabel = if (allSucceeded) {
                            "Hoàn tất! Đã xác minh SHA-256 thành công."
                        } else {
                            diagnosis?.title ?: "Quá trình Flash thất bại — kiểm tra log bên dưới."
                        },
                        showRebootButton = allSucceeded,
                        errorDiagnosis = diagnosis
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
            val isVi = _uiState.value.language == AppLanguage.VI
            val ok = RootUtils.executePowerAction(action)
            if (action == PowerAction.REFRESH_ALL) {
                showSnackbar(
                    if (ok) {
                        if (isVi) "Đã làm mới SystemUI, Launcher và các ứng dụng tùy biến."
                        else "Refreshed SystemUI, Launcher & tweaked apps."
                    } else {
                        if (isVi) "Cần quyền Root để làm mới toàn bộ."
                        else "Root access is required to refresh all."
                    }
                )
            } else if (!ok) {
                showSnackbar(
                    if (isVi) "Không thể thực thi lệnh '${action.command}' (kiểm tra quyền Root)."
                    else "Failed to execute '${action.command}' (check Root access)."
                )
            }
        }
    }

    fun restartSystemUi() {
        viewModelScope.launch(Dispatchers.IO) {
            val isVi = _uiState.value.language == AppLanguage.VI
            val ok = ColorLyricBridge.restartSystemUiWithRoot()
            showSnackbar(
                if (ok) {
                    if (isVi) "Đã khởi động lại SystemUI." else "SystemUI restarted."
                } else {
                    if (isVi) "Cần quyền Root để khởi động lại SystemUI." else "Root access is required to restart SystemUI."
                }
            )
        }
    }

    fun showSnackbar(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Tab: OTA Update Checker & Payload Partition Extractor
    // ─────────────────────────────────────────────────────────────────────────

    fun updateOtaConfig(config: OtaQueryConfig) {
        _uiState.update { state ->
            val targetRegion = config.region.trim().uppercase()
            val regionChanged = !targetRegion.equals(state.otaQueryConfig.region, ignoreCase = true)
            val resolved = if (regionChanged) {
                val variant = state.otaRegionalVariants[targetRegion]
                if (variant != null) {
                    config.copy(
                        region = targetRegion,
                        model = variant.productModel,
                        productName = variant.productName,
                        nvId = variant.nvId ?: "",
                        versionLetter = variant.versionLetter ?: config.versionLetter
                    )
                } else {
                    config.copy(region = targetRegion)
                }
            } else {
                config
            }
            state.copy(otaQueryConfig = resolved)
        }
    }

    fun resetOtaConfig() {
        _uiState.update {
            it.copy(
                otaQueryConfig = OtaQueryClient.detectDeviceDefaults(),
                snackbarMessage = if (it.language == AppLanguage.VI) {
                    "Đã khôi phục thông số mặc định của thiết bị"
                } else {
                    "Reset query parameters to device defaults"
                }
            )
        }
    }

    fun checkForOtaUpdates() {
        val config = _uiState.value.otaQueryConfig
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isCheckingOta = true, otaError = null) }
            val result = OtaQueryClient.queryUpdates(config)
            result.onSuccess { list ->
                _uiState.update {
                    it.copy(
                        isCheckingOta = false,
                        otaResults = list,
                        otaError = if (list.isEmpty()) {
                            if (it.language == AppLanguage.VI) {
                                "Không tìm thấy gói cập nhật OTA nào cho cấu hình này."
                            } else {
                                "No OTA update found for this configuration."
                            }
                        } else null
                    )
                }
                // Auto-check ARB & pre-fetch changelog in background
                if (list.isNotEmpty()) {
                    if (_uiState.value.autoArbDetection) {
                        list.forEach { ota -> checkArbForOta(ota) }
                    }
                    list.forEach { ota -> loadChangelogForOta(ota) }
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isCheckingOta = false,
                        otaError = err.message ?: "Lỗi truy vấn máy chủ OTA"
                    )
                }
            }
        }
    }

    fun readSystemOtaDb() {
        val state = _uiState.value
        val isVi = state.language == AppLanguage.VI
        if (!state.deviceInfo.isRooted) {
            showSnackbar(
                if (isVi) "Cần quyền Root để đọc cơ sở dữ liệu OTA hệ thống (ota.db)."
                else "Root access is required to read system OTA database (ota.db)."
            )
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isCheckingOta = true, otaError = null) }
            val result = SystemOtaDbReader.readUpdates(getApplication())
            result.onSuccess { list ->
                if (list.isEmpty()) {
                    _uiState.update {
                        it.copy(
                            isCheckingOta = false,
                            otaError = if (isVi) {
                                "Chưa có gói OTA nào trong ota.db hệ thống. Hãy vào Cài đặt → Cập nhật phần mềm kiểm tra trước rồi thử lại."
                            } else {
                                "No cached OTA found in system ota.db. Check for updates in System Settings first, then retry."
                            }
                        )
                    }
                } else {
                    _uiState.update { current ->
                        val merged = OtaQueryClient.mergeAndDeduplicate(list + current.otaResults.orEmpty())
                        current.copy(
                            isCheckingOta = false,
                            otaResults = merged,
                            otaError = null,
                            snackbarMessage = if (isVi) {
                                "Đã đọc ${list.size} gói OTA từ hệ thống (ota.db)."
                            } else {
                                "Found ${list.size} OTA package(s) from system ota.db."
                            }
                        )
                    }
                    if (_uiState.value.autoArbDetection) {
                        list.forEach { ota -> checkArbForOta(ota) }
                    }
                    list.forEach { ota -> loadChangelogForOta(ota) }
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isCheckingOta = false,
                        otaError = err.message ?: (if (isVi) "Không thể đọc ota.db hệ thống." else "Failed to read system ota.db.")
                    )
                }
            }
        }
    }

    fun checkArbForOta(ota: OtaUpdate) {
        val url = ota.downloadUrl
        if (url.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(otaArbCheckingUrls = it.otaArbCheckingUrls + url) }
            val info = arbLookupService.lookupByUrl(url)
            val statusLabel = when {
                info == null -> "N/A"
                info.isSafe -> "ARB ${info.arbIndex} (An toàn)"
                else -> "ARB ${info.arbIndex} (Bảo vệ)"
            }
            _uiState.update { state ->
                state.copy(
                    otaArbCheckingUrls = state.otaArbCheckingUrls - url,
                    otaResults = state.otaResults?.map { existing ->
                        if (existing.downloadUrl == url) existing.copy(arbStatus = statusLabel)
                        else existing
                    }
                )
            }
        }
    }

    fun loadChangelogForOta(ota: OtaUpdate) {
        val key = ota.downloadUrl
        if (!ota.changelogText.isNullOrBlank()) {
            _uiState.update {
                it.copy(otaChangelogs = it.otaChangelogs + (key to ChangelogState(content = ota.changelogText)))
            }
            return
        }
        val panelUrl = ota.panelUrl?.trim().orEmpty()
        if (panelUrl.isBlank()) return
        val existing = _uiState.value.otaChangelogs[key]
        if (existing?.isLoading == true || !existing?.content.isNullOrBlank()) return

        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update {
                it.copy(otaChangelogs = it.otaChangelogs + (key to ChangelogState(isLoading = true)))
            }
            val res = changelogFetcher.fetchChangelog(panelUrl)
            res.onSuccess { text ->
                _uiState.update {
                    it.copy(otaChangelogs = it.otaChangelogs + (key to ChangelogState(content = text)))
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        otaChangelogs = it.otaChangelogs + (
                            key to ChangelogState(error = err.message ?: "Không thể tải Changelog")
                            )
                    )
                }
            }
        }
    }

    fun startFirmwareDownload(ota: OtaUpdate) {
        val fwName = (ota.versionName ?: ota.resolvedOtaVersion().ifBlank { ota.fileName }).trim()
        val (fileName, targetPath) = FirmwareDownloader.buildTargetFirmwarePath(fwName)
        val existingActive = _uiState.value.firmwareDownloads.firstOrNull {
            it.fileName == fileName && it.status == DownloadTaskStatus.DOWNLOADING
        }
        if (existingActive != null) {
            showSnackbar("Tệp $fileName đang được tải về.")
            return
        }

        val taskId = "${fileName}_${System.currentTimeMillis()}"
        val initialTask = FirmwareDownloadTask(
            id = taskId,
            url = ota.downloadUrl,
            fileName = fileName,
            destPath = targetPath,
            status = DownloadTaskStatus.DOWNLOADING
        )
        _uiState.update { state ->
            state.copy(
                firmwareDownloads = listOf(initialTask) + state.firmwareDownloads.filterNot { it.fileName == fileName },
                snackbarMessage = "Bắt đầu tải $fileName..."
            )
        }

        val job = viewModelScope.launch(Dispatchers.IO) {
            val res = FirmwareDownloader.downloadFirmware(
                context = getApplication(),
                rawUrl = ota.downloadUrl,
                firmwareName = fwName,
                onProgress = { prog ->
                    _uiState.update { state ->
                        state.copy(
                            firmwareDownloads = state.firmwareDownloads.map { task ->
                                if (task.id == taskId) {
                                    task.copy(
                                        destPath = prog.destPath,
                                        downloadedBytes = prog.downloadedBytes,
                                        totalBytes = prog.totalBytes,
                                        speedBytesPerSec = prog.speedBytesPerSec
                                    )
                                } else task
                            }
                        )
                    }
                }
            )

            activeDownloadJobs.remove(taskId)
            res.onSuccess { savedPath ->
                _uiState.update { state ->
                    state.copy(
                        firmwareDownloads = state.firmwareDownloads.map { task ->
                            if (task.id == taskId) {
                                task.copy(
                                    destPath = savedPath,
                                    speedBytesPerSec = 0L,
                                    status = DownloadTaskStatus.COMPLETED,
                                    error = null
                                )
                            } else task
                        },
                        snackbarMessage = "Đã tải xong $fileName"
                    )
                }
            }.onFailure { err ->
                if (err is kotlinx.coroutines.CancellationException) return@onFailure
                _uiState.update { state ->
                    state.copy(
                        firmwareDownloads = state.firmwareDownloads.map { task ->
                            if (task.id == taskId) {
                                task.copy(
                                    speedBytesPerSec = 0L,
                                    status = DownloadTaskStatus.FAILED,
                                    error = err.message ?: "Tải Firmware thất bại"
                                )
                            } else task
                        }
                    )
                }
            }
        }
        activeDownloadJobs[taskId] = job
    }

    fun cancelFirmwareDownload(taskId: String) {
        activeDownloadJobs.remove(taskId)?.cancel()
        _uiState.update { state ->
            state.copy(
                firmwareDownloads = state.firmwareDownloads.map { task ->
                    if (task.id == taskId) {
                        task.copy(status = DownloadTaskStatus.CANCELLED, speedBytesPerSec = 0L)
                    } else task
                },
                snackbarMessage = "Đã hủy tải Firmware"
            )
        }
    }

    fun removeDownloadTask(taskId: String) {
        activeDownloadJobs.remove(taskId)?.cancel()
        _uiState.update { state ->
            state.copy(firmwareDownloads = state.firmwareDownloads.filterNot { it.id == taskId })
        }
    }

    fun deleteDownloadedFirmware(task: FirmwareDownloadTask) {
        viewModelScope.launch(Dispatchers.IO) {
            activeDownloadJobs.remove(task.id)?.cancel()
            val quoted = "'${task.destPath.replace("'", "'\\''")}'"
            com.topjohnwu.superuser.Shell.cmd("rm -f $quoted").exec()
            File(task.destPath).delete()
            _uiState.update { state ->
                state.copy(
                    firmwareDownloads = state.firmwareDownloads.filterNot { it.id == task.id },
                    snackbarMessage = "Đã xóa ${task.fileName}"
                )
            }
        }
    }

    fun retryFirmwareDownload(task: FirmwareDownloadTask) {
        val dummy = OtaUpdate(
            componentId = "",
            componentName = task.fileName,
            componentVersion = "",
            size = "",
            manualUrl = null,
            url = task.url,
            md5 = "",
            versionName = task.fileName.removeSuffix(".zip"),
            realAndroidVersion = null,
            realOsVersion = null,
            securityPatch = null,
            panelUrl = null,
            fileName = task.fileName,
            downloadUrl = task.url
        )
        startFirmwareDownload(dummy)
    }

    fun setLocalExtractZip(uri: Uri, displayName: String) {
        _uiState.update {
            it.copy(
                localExtractUri = uri,
                localExtractName = displayName
            )
        }
    }

    fun scanPayloadPartitions(source: String, versionLabel: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isScanningPayload = true) }
            try {
                val session = otaExtractor.open(source)
                val partitions = otaExtractor.listPartitions(session).map {
                    ExtractablePartition(name = it.name, sizeBytes = it.sizeBytes)
                }
                val resolvedLabel = session.metadataMap.otaId.ifBlank { versionLabel }
                _uiState.update {
                    it.copy(
                        isScanningPayload = false,
                        extractionPicker = ExtractionPickerState(
                            source = source,
                            versionLabel = resolvedLabel,
                            partitions = partitions
                        )
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isScanningPayload = false,
                        snackbarMessage = e.message ?: "Không thể đọc bảng phân vùng payload.bin"
                    )
                }
            }
        }
    }

    fun dismissExtractionPicker() {
        _uiState.update { it.copy(extractionPicker = null) }
    }

    fun extractSelectedPartitions(partitionNames: List<String>) {
        val picker = _uiState.value.extractionPicker ?: return
        if (partitionNames.isEmpty()) return

        _uiState.update {
            it.copy(
                extractionPicker = null,
                flashLogState = FlashLogState(
                    isVisible = true,
                    isRunning = true,
                    isSuccess = false,
                    title = "Đang trích xuất ${partitionNames.size} phân vùng",
                    stepLabel = "Đang mở phiên payload.bin...",
                    progress = 0.03f,
                    logs = emptyList(),
                    showRebootButton = false
                )
            )
        }

        viewModelScope.launch(Dispatchers.IO) {
            val timestamp = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.getDefault()).format(Date())
            val safeLabel = RootUtils.sanitizeFolderComponent(picker.versionLabel)
            val sdcardOutDir = "/sdcard/OnePlus Guard/Extracted/$safeLabel - $timestamp"
            val tempDir = File(getApplication<Application>().cacheDir, "extracted_tmp").apply {
                deleteRecursively()
                mkdirs()
            }

            appendLog("━━━ Bắt đầu trích xuất (${partitionNames.size} phân vùng) ━━━", LogLevel.INFO)
            appendLog("Nguồn: ${picker.source.take(80)}", LogLevel.INFO)
            appendLog("Thư mục lưu: $sdcardOutDir", LogLevel.INFO)

            var successCount = 0
            val checksums = mutableListOf<Pair<String, String>>()

            try {
                val session = otaExtractor.open(picker.source)
                partitionNames.forEachIndexed { idx, partName ->
                    val base = idx.toFloat() / partitionNames.size.toFloat()
                    val weight = 1f / partitionNames.size.toFloat()
                    updateLogProgress(base + 0.05f * weight, "Đang trích xuất $partName.img...")
                    appendLog("Đang giải nén $partName.img...", LogLevel.INFO)

                    val tmpOut = File(tempDir, "$partName.img")
                    otaExtractor.clearExtractionState(partName)
                    otaExtractor.extractToFile(session, partName, tmpOut) { progressState ->
                        val frac = if (progressState.totalBytes > 0L) {
                            (progressState.bytesWritten.toFloat() / progressState.totalBytes.toFloat()).coerceIn(0f, 1f)
                        } else 0.5f
                        updateLogProgress(
                            base + frac * weight,
                            "Đang trích $partName.img (${(frac * 100).toInt()}%)"
                        )
                    }

                    val sha = RootUtils.computeFileSha256(tmpOut)
                    checksums.add("$partName.img" to sha)
                    appendLog("✓ $partName.img (${RootUtils.formatBytes(tmpOut.length())})", LogLevel.SUCCESS)
                    appendLog("  SHA-256: $sha", LogLevel.INFO)

                    if (_uiState.value.deviceInfo.isRooted) {
                        RootUtils.exportBackupFileToSdcard(
                            srcFile = tmpOut,
                            sdcardDir = sdcardOutDir,
                            fileName = "$partName.img",
                            onLog = { msg, level -> appendLog(msg, level) }
                        )
                    }
                    successCount++
                }

                if (_uiState.value.deviceInfo.isRooted && checksums.isNotEmpty()) {
                    RootUtils.writeBackupChecksumsToSdcard(sdcardOutDir, checksums)
                    appendLog("✓ Trích xuất thành công tại:\n$sdcardOutDir", LogLevel.SUCCESS)
                }
            } catch (e: Exception) {
                appendLog("LỖI trích xuất: ${e.message}", LogLevel.ERROR)
            } finally {
                tempDir.deleteRecursively()
            }

            val allOk = successCount == partitionNames.size && successCount > 0
            _uiState.update { state ->
                state.copy(
                    flashLogState = state.flashLogState.copy(
                        isRunning = false,
                        isSuccess = allOk,
                        progress = 1f,
                        title = if (allOk) {
                            "Đã trích xuất xong $successCount phân vùng"
                        } else {
                            "Trích xuất chưa hoàn tất ($successCount/${partitionNames.size})"
                        },
                        stepLabel = if (successCount > 0) "Đã lưu tại: $sdcardOutDir" else "Trích xuất thất bại",
                        showRebootButton = false
                    )
                )
            }
        }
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
