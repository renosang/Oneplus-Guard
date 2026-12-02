package com.oneplusguard.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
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
import com.oneplusguard.app.ui.components.BackupScannerCard
import com.oneplusguard.app.ui.components.ConfirmFlashBottomSheet
import com.oneplusguard.app.ui.components.DeviceDashboardContent
import com.oneplusguard.app.ui.components.ExtraPartitionsBottomSheet
import com.oneplusguard.app.ui.components.FlashLogBottomSheet
import com.oneplusguard.app.ui.components.ManualFlashCard
import com.oneplusguard.app.ui.components.PartitionPickerBottomSheet
import com.oneplusguard.app.ui.components.PostOtaFlashCard
import com.oneplusguard.app.ui.components.PowerMenuBottomSheet
import com.oneplusguard.app.ui.components.SettingsBottomSheet
import com.oneplusguard.app.ui.i18n.AppI18n
import com.oneplusguard.app.ui.theme.AquamorphicTheme
import com.oneplusguard.app.viewmodel.MainViewModel

@Composable
fun MainScreen(viewModel: MainViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = AquamorphicTheme.colors
    val strings = AppI18n.strings
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var showPowerSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showPartitionPicker by remember { mutableStateOf(false) }
    var showExtraPartitionsSheet by remember { mutableStateOf(false) }
    var pendingGuardPartitionPick by remember { mutableStateOf<GuardPartition?>(null) }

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

    Scaffold(
        containerColor = colors.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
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

                    // Max 2 crisp vector buttons with guaranteed 10.dp separation (no M3 IconButton overlap)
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

                if (state.isImportingFile) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp),
                        color = colors.primary,
                        trackColor = colors.secondarySurface
                    )
                }
            }
        },
        bottomBar = {
            Column {
                HorizontalDivider(color = colors.cardBorder, thickness = 1.dp)
                NavigationBar(
                    containerColor = colors.cardSurface,
                    tonalElevation = 0.dp
                ) {
                    val tabs = listOf(
                        Triple(MainTab.DEVICE, strings.tabDevice, Icons.Rounded.Smartphone),
                        Triple(MainTab.POST_OTA, strings.tabPostOta, Icons.Rounded.Shield),
                        Triple(MainTab.BACKUP, strings.tabBackup, Icons.Rounded.Backup),
                        Triple(MainTab.MANUAL, strings.tabManual, Icons.Rounded.Memory)
                    )
                    tabs.forEach { (tab, label, icon) ->
                        val selected = state.selectedTab == tab
                        NavigationBarItem(
                            selected = selected,
                            onClick = { viewModel.selectTab(tab) },
                            icon = {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                    modifier = Modifier.size(21.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = colors.primary,
                                selectedTextColor = colors.primary,
                                indicatorColor = colors.primaryContainer,
                                unselectedIconColor = colors.textSecondary,
                                unselectedTextColor = colors.textSecondary
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        val isBusy = state.isImportingFile || state.flashLogState.isRunning

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = 6.dp,
                    bottom = 40.dp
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

                MainTab.BACKUP -> {
                    BackupScannerCard(
                        deviceInfo = state.deviceInfo,
                        language = state.language,
                        partitions = state.backupPartitions,
                        isScanningPartitions = state.isScanningPartitions,
                        isScanningSha = state.isScanningSha,
                        isBusy = isBusy,
                        onRescan = { viewModel.rescanBackupPartitions() },
                        onScanSha = { viewModel.scanBackupSha256() },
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
                        onCopySha256 = copySha256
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
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = strings.footerText,
                fontSize = 11.sp,
                color = colors.textSecondary,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // Bottom Sheets
    if (showSettingsSheet) {
        SettingsBottomSheet(
            themeMode = state.themeMode,
            language = state.language,
            onSelectThemeMode = { viewModel.setThemeMode(it) },
            onSelectLanguage = { viewModel.setLanguage(it) },
            onDismiss = { showSettingsSheet = false }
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
