package com.oneplusguard.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.oneplusguard.app.data.GuardPartition
import com.oneplusguard.app.data.MainTab
import com.oneplusguard.app.data.PowerAction
import com.oneplusguard.app.ota.query.OtaUpdate
import com.oneplusguard.app.ota.query.OtaUtils.resolvedOtaVersion
import com.oneplusguard.app.ui.components.AppUpdateBottomSheet
import com.oneplusguard.app.ui.components.AquamorphicFloatingNavBar
import com.oneplusguard.app.ui.components.BackupScannerCard
import com.oneplusguard.app.ui.components.ConfirmFlashBottomSheet
import com.oneplusguard.app.ui.components.DeviceDashboardContent
import com.oneplusguard.app.ui.components.DownloadManagerBottomSheet
import com.oneplusguard.app.ui.components.ExtraPartitionsBottomSheet
import com.oneplusguard.app.ui.components.FlashLogBottomSheet
import com.oneplusguard.app.ui.components.FloatingDownloadProgressFab
import com.oneplusguard.app.ui.components.FloatingNavTabItem
import com.oneplusguard.app.ui.components.ManualFlashCard
import com.oneplusguard.app.ui.components.OtaDetailsBottomSheet
import com.oneplusguard.app.ui.components.PartitionExtractPickerSheet
import com.oneplusguard.app.viewmodel.DownloadTaskStatus
import com.oneplusguard.app.ui.components.PartitionPickerBottomSheet
import com.oneplusguard.app.ui.components.PostOtaFlashCard
import com.oneplusguard.app.ui.components.PowerMenuBottomSheet
import com.oneplusguard.app.ui.components.SettingsBottomSheet
import com.oneplusguard.app.ui.components.UpdateAndExtractTabContent
import com.oneplusguard.app.ui.i18n.AppI18n
import com.oneplusguard.app.ui.theme.AquamorphicTheme
import com.oneplusguard.app.viewmodel.MainViewModel

@Composable
fun MainScreen(viewModel: MainViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = AquamorphicTheme.colors
    val strings = AppI18n.strings
    val context = LocalContext.current
    val density = LocalDensity.current
    val snackbarHostState = remember { SnackbarHostState() }

    var showPowerSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showPartitionPicker by remember { mutableStateOf(false) }
    var showExtraPartitionsSheet by remember { mutableStateOf(false) }
    var showDownloadManagerSheet by remember { mutableStateOf(false) }
    var selectedOtaUrlForDetails by remember { mutableStateOf<String?>(null) }
    var pendingGuardPartitionPick by remember { mutableStateOf<GuardPartition?>(null) }
    var navBarHeightPx by remember { mutableIntStateOf(0) }

    val navBarHeightDp = remember(navBarHeightPx, density) {
        with(density) { navBarHeightPx.toDp() }
    }

    val guardFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        val target = pendingGuardPartitionPick
        pendingGuardPartitionPick = null
        if (uri != null && target != null) {
            viewModel.importGuardPartition(target, uri)
        }
    }

    val manualFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importManualFile(uri)
        }
    }

    val localZipPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            var displayName = uri.lastPathSegment?.substringAfterLast('/') ?: "ota.zip"
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) displayName = cursor.getString(idx) ?: displayName
                    }
                }
            viewModel.setLocalExtractZip(uri, displayName)
        }
    }

    val copyToClipboard: (String, String) -> Unit = { label, value ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, value))
        viewModel.showSnackbar("Đã sao chép $label")
    }

    val copySha256: (String, String) -> Unit = { label, sha256 ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("SHA-256 $label", sha256))
        viewModel.showSnackbar(strings.copiedShaToast(label))
    }

    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    val navItems = remember(strings) {
        listOf(
            FloatingNavTabItem(MainTab.DEVICE, strings.tabDevice, Icons.Rounded.Smartphone),
            FloatingNavTabItem(MainTab.UPDATES, strings.tabUpdates, Icons.Rounded.SystemUpdateAlt),
            FloatingNavTabItem(MainTab.POST_OTA, strings.tabPostOta, Icons.Rounded.Shield),
            FloatingNavTabItem(MainTab.BACKUP, strings.tabBackup, Icons.Rounded.Backup),
            FloatingNavTabItem(MainTab.MANUAL, strings.tabManual, Icons.Rounded.Memory)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        Scaffold(
            containerColor = colors.background,
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = navBarHeightDp + 8.dp)
                )
            },
            topBar = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.background)
                        .statusBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(SpanStyle(color = colors.textPrimary, fontWeight = FontWeight.ExtraBold)) {
                                        append("OnePlus ")
                                    }
                                    withStyle(SpanStyle(color = colors.primary, fontWeight = FontWeight.ExtraBold)) {
                                        append("Guard")
                                    }
                                },
                                fontSize = 22.sp,
                                letterSpacing = (-0.4).sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            val isRooted = state.deviceInfo.isRooted
                            val badgeColor = if (isRooted) colors.success else colors.danger
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = badgeColor.copy(alpha = 0.14f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(badgeColor)
                                    )
                                    Text(
                                        text = if (isRooted) strings.rooted else strings.noRoot,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = badgeColor,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }

                        // Max 2 crisp vector buttons separated by 10.dp
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = colors.secondarySurface,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .clickable { viewModel.refreshDeviceInfo() }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = strings.refresh,
                                        tint = colors.textPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            Surface(
                                shape = CircleShape,
                                color = colors.secondarySurface,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .clickable { showPowerSheet = true }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.PowerSettingsNew,
                                        contentDescription = strings.powerOptions,
                                        tint = colors.textPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (state.isImportingFile || state.isScanningPayload) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp),
                            color = colors.primary,
                            trackColor = colors.secondarySurface
                        )
                    }
                }
            }
        ) { innerPadding ->
            val isBusy = state.isImportingFile || state.flashLogState.isRunning

            if (state.selectedTab == MainTab.BACKUP) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            top = 6.dp,
                            bottom = navBarHeightDp + 10.dp
                        )
                ) {
                    BackupScannerCard(
                        deviceInfo = state.deviceInfo,
                        language = state.language,
                        partitions = state.backupPartitions,
                        isScanningPartitions = state.isScanningPartitions,
                        isScanningSha = state.isScanningSha,
                        isBusy = isBusy,
                        onRescan = { viewModel.rescanBackupPartitions() },
                        onToggleSelectAll = { viewModel.toggleSelectAllBackup(it) },
                        onTogglePartition = { path, checked ->
                            viewModel.toggleBackupPartition(path, checked)
                        },
                        onBackupSingle = { item -> viewModel.backupSinglePartition(item) },
                        onBackupSelected = { viewModel.backupSelectedPartitions() },
                        onOpenExtraPartitions = {
                            showExtraPartitionsSheet = true
                            viewModel.loadExtraPartitions()
                        },
                        onCopySha256 = copySha256,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            top = 6.dp,
                            bottom = navBarHeightDp + 28.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (state.selectedTab) {
                        MainTab.DEVICE -> {
                            DeviceDashboardContent(
                                info = state.deviceInfo,
                                language = state.language,
                                isRefreshing = state.isRefreshingDevice,
                                onOpenSettings = { showSettingsSheet = true },
                                onCopyBuildId = { buildId ->
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText("Build ID", buildId))
                                    viewModel.showSnackbar(strings.copiedBuildToast(buildId))
                                }
                            )
                        }

                        MainTab.UPDATES -> {
                            val regionOrder = listOf("IN", "EU", "GLO", "CN", "NA")
                            val availableRegions = regionOrder.filter { it in state.otaRegionalVariants }
                                .ifEmpty { listOf("IN", "EU", "GLO", "CN") }

                            UpdateAndExtractTabContent(
                                language = state.language,
                                isRooted = state.deviceInfo.isRooted,
                                queryConfig = state.otaQueryConfig,
                                availableRegions = availableRegions,
                                isCheckingOta = state.isCheckingOta,
                                otaResults = state.otaResults,
                                otaError = state.otaError,
                                arbCheckingUrls = state.otaArbCheckingUrls,
                                isScanningPayload = state.isScanningPayload,
                                localZipName = state.localExtractName,
                                hasLocalZip = state.localExtractUri != null,
                                onUpdateConfig = { viewModel.updateOtaConfig(it) },
                                onResetConfig = { viewModel.resetOtaConfig() },
                                onCheckOta = { viewModel.checkForOtaUpdates() },
                                onScanSystemOtaDb = { viewModel.readSystemOtaDb() },
                                onSelectOtaDetails = { ota -> selectedOtaUrlForDetails = ota.downloadUrl },
                                onScanPayloadFromUrl = { url, label ->
                                    viewModel.scanPayloadPartitions(url, label)
                                },
                                onPickLocalZip = { localZipPicker.launch(arrayOf("*/*")) },
                                onScanLocalZip = {
                                    val uri = state.localExtractUri
                                    if (uri != null) {
                                        viewModel.scanPayloadPartitions(
                                            uri.toString(),
                                            state.localExtractName.removeSuffix(".zip")
                                        )
                                    }
                                },
                                onPasteFromClipboard = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
                                }
                            )
                        }

                        MainTab.POST_OTA -> {
                            PostOtaFlashCard(
                                deviceInfo = state.deviceInfo,
                                language = state.language,
                                profile = state.guardProfile,
                                selection = state.guardSelection,
                                isBusy = isBusy,
                                onLoadLatestBackup = { viewModel.loadFromLatestBackup() },
                                onTogglePartition = { part, checked ->
                                    viewModel.toggleGuardPartition(part, checked)
                                },
                                onPickPartitionFile = { part ->
                                    pendingGuardPartitionPick = part
                                    guardFilePicker.launch(arrayOf("*/*"))
                                },
                                onClearPartitionFile = { part ->
                                    viewModel.clearGuardPartition(part)
                                },
                                onCopySha256 = copySha256,
                                onFlashSelected = { viewModel.requestPostOtaFlash() }
                            )
                        }

                        MainTab.MANUAL -> {
                            ManualFlashCard(
                                deviceInfo = state.deviceInfo,
                                language = state.language,
                                selectedPartition = state.manualPartition,
                                slotTarget = state.manualSlotTarget,
                                stagedFile = state.stagedManualFile,
                                isBusy = isBusy,
                                onOpenPartitionPicker = { showPartitionPicker = true },
                                onSelectSlotTarget = { viewModel.selectManualSlotTarget(it) },
                                onPickManualFile = { manualFilePicker.launch(arrayOf("*/*")) },
                                onClearManualFile = { viewModel.clearManualFile() },
                                onFlashManual = { viewModel.requestManualFlash() }
                            )
                        }

                        MainTab.BACKUP -> Unit
                    }
                }
            }
        }

        // Bottom-right Floating Download Progress FAB (visible on Updates tab or while downloading)
        val hasActiveDownload = state.firmwareDownloads.any { it.status == DownloadTaskStatus.DOWNLOADING }
        if (state.selectedTab == MainTab.UPDATES || hasActiveDownload) {
            FloatingDownloadProgressFab(
                downloads = state.firmwareDownloads,
                onClick = { showDownloadManagerSheet = true },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = navBarHeightDp + 10.dp)
            )
        }

        // Floating animated pill navigation bar (OTA-Pulse spring physics + ColorOS 17 Aquamorphic)
        AquamorphicFloatingNavBar(
            items = navItems,
            selectedTab = state.selectedTab,
            onSelectTab = { viewModel.selectTab(it) },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .onGloballyPositioned { coords ->
                    if (coords.size.height != navBarHeightPx) {
                        navBarHeightPx = coords.size.height
                    }
                }
        )
    }

    // Bottom Sheets
    if (showDownloadManagerSheet) {
        DownloadManagerBottomSheet(
            downloads = state.firmwareDownloads,
            language = state.language,
            onCancelDownload = { viewModel.cancelFirmwareDownload(it) },
            onRetryDownload = { viewModel.retryFirmwareDownload(it) },
            onRemoveTask = { viewModel.removeDownloadTask(it) },
            onDeleteFile = { viewModel.deleteDownloadedFirmware(it) },
            onDismiss = { showDownloadManagerSheet = false }
        )
    }

    val detailOta = selectedOtaUrlForDetails?.let { targetUrl ->
        state.otaResults?.firstOrNull { it.downloadUrl == targetUrl }
    }
    if (detailOta != null) {
        OtaDetailsBottomSheet(
            ota = detailOta,
            language = state.language,
            isCheckingArb = detailOta.downloadUrl in state.otaArbCheckingUrls,
            changelogState = state.otaChangelogs[detailOta.downloadUrl],
            isScanningPayload = state.isScanningPayload,
            isDownloadingFirmware = false,
            onDismiss = { selectedOtaUrlForDetails = null },
            onLoadChangelog = { viewModel.loadChangelogForOta(detailOta) },
            onCheckArb = { viewModel.checkArbForOta(detailOta) },
            onScanPartitions = {
                val label = detailOta.versionName ?: detailOta.resolvedOtaVersion().ifBlank { detailOta.componentName }
                viewModel.scanPayloadPartitions(detailOta.downloadUrl, label)
            },
            onDownloadFirmware = { viewModel.startFirmwareDownload(detailOta) },
            onCopyText = copyToClipboard
        )
    }

    val extractPicker = state.extractionPicker
    if (extractPicker != null) {
        PartitionExtractPickerSheet(
            picker = extractPicker,
            language = state.language,
            onDismiss = { viewModel.dismissExtractionPicker() },
            onConfirmExtract = { selected -> viewModel.extractSelectedPartitions(selected) }
        )
    }

    if (showSettingsSheet) {
        SettingsBottomSheet(
            themeMode = state.themeMode,
            amoledDark = state.amoledDark,
            language = state.language,
            autoArbDetection = state.autoArbDetection,
            hapticEnabled = state.hapticEnabled,
            appUpdateState = state.appUpdateState,
            onSelectThemeMode = { viewModel.setThemeMode(it) },
            onToggleAmoledDark = { viewModel.setAmoledDark(it) },
            onSelectLanguage = { viewModel.setLanguage(it) },
            onToggleAutoArb = { viewModel.setAutoArbDetection(it) },
            onToggleHaptic = { viewModel.setHapticEnabled(it) },
            onCheckAppUpdate = { viewModel.checkForAppUpdate(manual = true) },
            onOpenAppUpdateSheet = { viewModel.openAvailableAppUpdateSheet() },
            onDismiss = { showSettingsSheet = false }
        )
    }

    if (state.appUpdateState.showSheet && state.appUpdateState.availableRelease != null) {
        AppUpdateBottomSheet(
            language = state.language,
            state = state.appUpdateState,
            onDownloadAndInstall = { viewModel.downloadAndInstallAppUpdate() },
            onSkipVersion = { viewModel.skipAvailableAppUpdate() },
            onDismiss = { viewModel.dismissAppUpdateSheet() }
        )
    }

    if (showExtraPartitionsSheet) {
        ExtraPartitionsBottomSheet(
            extraPartitions = state.extraPartitions,
            isLoading = state.isLoadingExtraPartitions,
            onAddPartition = { viewModel.addExtraPartition(it) },
            onDismiss = { showExtraPartitionsSheet = false }
        )
    }

    if (showPowerSheet) {
        PowerMenuBottomSheet(
            isRooted = state.deviceInfo.isRooted,
            onDismiss = { showPowerSheet = false },
            onExecutePower = { action -> viewModel.executePowerAction(action) }
        )
    }

    if (showPartitionPicker) {
        PartitionPickerBottomSheet(
            currentPartition = state.manualPartition,
            onDismiss = { showPartitionPicker = false },
            onSelectPartition = { viewModel.selectManualPartition(it) }
        )
    }

    val confirmJobs = state.pendingConfirmJobs
    if (confirmJobs != null) {
        ConfirmFlashBottomSheet(
            jobs = confirmJobs,
            onDismiss = { viewModel.dismissConfirmSheet() },
            onConfirm = { viewModel.executeConfirmedJobs() }
        )
    }

    if (state.flashLogState.isVisible) {
        FlashLogBottomSheet(
            state = state.flashLogState,
            onDismiss = { viewModel.dismissLogSheet() },
            onCopyLog = { msg -> viewModel.showSnackbar(msg) },
            onRebootNow = { viewModel.executePowerAction(PowerAction.REBOOT) }
        )
    }
}
