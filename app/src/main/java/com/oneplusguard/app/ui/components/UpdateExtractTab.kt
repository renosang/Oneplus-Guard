package com.oneplusguard.app.ui.components

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.oneplusguard.app.data.AppLanguage
import com.oneplusguard.app.data.ExtractionPickerState
import com.oneplusguard.app.data.RootUtils
import com.oneplusguard.app.ota.query.OtaQueryConfig
import com.oneplusguard.app.ota.query.OtaUpdate
import com.oneplusguard.app.ota.query.OtaUtils.resolvedOtaVersion
import com.oneplusguard.app.ui.theme.AquamorphicTheme
import com.oneplusguard.app.viewmodel.ChangelogState
import com.oneplusguard.app.viewmodel.DownloadTaskStatus
import com.oneplusguard.app.viewmodel.FirmwareDownloadTask
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun formatOtaSize(rawSize: String): String {
    val bytes = rawSize.trim().toLongOrNull() ?: return rawSize.ifBlank { "—" }
    return if (bytes >= 1_000_000_000L) {
        String.format(Locale.getDefault(), "%.1f GB", bytes / 1_073_741_824.0)
    } else {
        RootUtils.formatBytes(bytes)
    }
}

private fun extractBuildDate(ota: OtaUpdate): String {
    val target = ota.realOtaVersion ?: ota.otaTargetVersion ?: ""
    val match = Regex("(20\\d{2})(\\d{2})(\\d{2})\\d{4}").find(target)
    if (match != null) {
        val (y, m, d) = match.destructured
        return "$y-$m-$d"
    }
    if (ota.publishedTime > 0L) {
        return SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(ota.publishedTime))
    }
    return "—"
}

private fun extractProjectId(ota: OtaUpdate): String {
    val id = ota.oplusSeparateSoft?.takeIf { it.isNotBlank() }
        ?: ota.versionTypeId?.takeIf { it.isNotBlank() }
        ?: ota.packetId?.takeIf { it.isNotBlank() }
        ?: ota.componentId.takeIf { it.isNotBlank() && it.length <= 10 }
    return id ?: "—"
}

private fun isOfficialRelease(ota: OtaUpdate): Boolean {
    val status = (ota.status ?: "").lowercase()
    val type = (ota.versionTypeH5 ?: "").lowercase()
    val source = (ota.sourceTag ?: "").lowercase()
    return !status.contains("beta") &&
        !type.contains("beta") &&
        !type.contains("alpha") &&
        !source.contains("beta") &&
        !source.contains("ota.db")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UpdateAndExtractTabContent(
    language: AppLanguage,
    isRooted: Boolean,
    queryConfig: OtaQueryConfig,
    availableRegions: List<String>,
    isCheckingOta: Boolean,
    otaResults: List<OtaUpdate>?,
    otaError: String?,
    arbCheckingUrls: Set<String>,
    isScanningPayload: Boolean,
    localZipName: String,
    hasLocalZip: Boolean,
    onUpdateConfig: (OtaQueryConfig) -> Unit,
    onResetConfig: () -> Unit,
    onCheckOta: () -> Unit,
    onScanSystemOtaDb: () -> Unit,
    onSelectOtaDetails: (OtaUpdate) -> Unit,
    onScanPayloadFromUrl: (String, String) -> Unit,
    onPickLocalZip: () -> Unit,
    onScanLocalZip: () -> Unit,
    onPasteFromClipboard: () -> String,
    modifier: Modifier = Modifier
) {
    val colors = AquamorphicTheme.colors
    val isVi = language == AppLanguage.VI

    var payloadUrlInput by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // ─────────────────────────────────────────────────────────────────────
        // SECTION 1: OTA Update Checker
        // ─────────────────────────────────────────────────────────────────────
        AquamorphicCard(highlighted = true) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(colors.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdateAlt,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isVi) "KIỂM TRA CẬP NHẬT OTA" else "OTA UPDATE CHECKER",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.3.sp,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "${queryConfig.productName.ifBlank { queryConfig.model.ifBlank { "Device" } }} (${queryConfig.region})",
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            color = colors.primary
                        )
                    }
                }

                // Region Selector: IN | EU | GLO | CN (| NA if device supports NA)
                val regions = availableRegions.ifEmpty { listOf("IN", "EU", "GLO", "CN") }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (isVi) "Khu vực (Region)" else "Region",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textSecondary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(50))
                            .background(colors.secondarySurface)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        regions.forEach { reg ->
                            val selected = queryConfig.region.equals(reg, ignoreCase = true)
                            val bg by animateColorAsState(
                                if (selected) colors.cardSurface else Color.Transparent,
                                label = "reg_bg"
                            )
                            val txt by animateColorAsState(
                                if (selected) colors.primary else colors.textSecondary,
                                label = "reg_txt"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(50))
                                    .background(bg)
                                    .clickable(enabled = !isCheckingOta) {
                                        onUpdateConfig(queryConfig.copy(region = reg))
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = reg,
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = txt,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                // Channel Selector: Official | Beta
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (isVi) "Kênh cập nhật" else "Release Channel",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textSecondary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(50))
                            .background(colors.secondarySurface)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val channels = listOf(
                            false to (if (isVi) "Official (Chính thức)" else "Official"),
                            true to (if (isVi) "Beta (Thử nghiệm)" else "Beta")
                        )
                        channels.forEach { (betaFlag, label) ->
                            val selected = queryConfig.isBeta == betaFlag
                            val bg by animateColorAsState(
                                if (selected) colors.cardSurface else Color.Transparent,
                                label = "chan_bg"
                            )
                            val txt by animateColorAsState(
                                if (selected) colors.primary else colors.textSecondary,
                                label = "chan_txt"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(50))
                                    .background(bg)
                                    .clickable(enabled = !isCheckingOta) {
                                        onUpdateConfig(queryConfig.copy(isBeta = betaFlag))
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = txt,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // Check OTA Primary CTA
                Button(
                    onClick = onCheckOta,
                    enabled = !isCheckingOta && !isScanningPayload,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primary,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    if (isCheckingOta) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isVi) "Đang truy vấn máy chủ OTA..." else "Checking OTA servers...",
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    } else {
                        Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(19.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isVi) "Kiểm tra cập nhật OTA" else "Check for OTA Updates",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                // Beta-only helper: Read cached Beta OTA directly from system ota.db via Root
                AnimatedVisibility(
                    visible = queryConfig.isBeta,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilledTonalButton(
                            onClick = onScanSystemOtaDb,
                            enabled = isRooted && !isCheckingOta && !isScanningPayload,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = colors.warning.copy(alpha = 0.14f),
                                contentColor = colors.warning
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdateAlt,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isVi) "Đọc gói Beta từ OTA hệ thống (ota.db)" else "Scan System OTA (ota.db · Root)",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = if (isVi) {
                                "Kết hợp truy vấn OPPO Beta/RC, Community Beta Feed và đọc trực tiếp ota.db khi máy vừa kiểm tra Beta trong Cài đặt."
                            } else {
                                "Combines OPPO Beta/RC query, Community Beta Feed, and direct Root ota.db scan after checking in System Settings."
                            },
                            fontSize = 11.sp,
                            color = colors.textSecondary,
                            lineHeight = 15.sp
                        )
                    }
                }

                if (!otaError.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.danger.copy(alpha = 0.10f))
                            .padding(12.dp)
                    ) {
                        Text(text = otaError, fontSize = 12.sp, color = colors.danger)
                    }
                }

                // Clickable OTA Result Cards (tap to open OTA-Pulse style OtaDetailsBottomSheet!)
                if (!otaResults.isNullOrEmpty()) {
                    HorizontalDivider(color = colors.cardBorder, thickness = 1.dp)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        otaResults.forEach { ota ->
                            OtaResultSummaryCard(
                                ota = ota,
                                isVi = isVi,
                                isCheckingArb = ota.downloadUrl in arbCheckingUrls,
                                onClick = { onSelectOtaDetails(ota) }
                            )
                        }
                    }
                }
            }
        }

        // ─────────────────────────────────────────────────────────────────────
        // SECTION 2: Direct Partition Extractor (URL & Local ZIP)
        // ─────────────────────────────────────────────────────────────────────
        AquamorphicCard {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(colors.secondarySurface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Archive,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isVi) "TRÍCH XUẤT PHÂN VÙNG" else "PARTITION EXTRACTOR",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.3.sp,
                            color = colors.textPrimary
                        )
                        Text(
                            text = if (isVi) "Trích init_boot, recovery, abl trực tiếp từ URL OTA hoặc tệp ZIP"
                            else "Extract partitions directly from remote OTA URL or local ZIP",
                            fontSize = 12.sp,
                            color = colors.textSecondary
                        )
                    }
                }

                OutlinedTextField(
                    value = payloadUrlInput,
                    onValueChange = { payloadUrlInput = it },
                    label = {
                        Text(
                            if (isVi) "Đường dẫn URL gói OTA (.zip)" else "Direct OTA ZIP URL",
                            fontSize = 12.sp
                        )
                    },
                    placeholder = { Text("https://gauss-componentotacostmanual...", fontSize = 12.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Link,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        if (payloadUrlInput.isNotBlank()) {
                            IconButton(onClick = { payloadUrlInput = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        } else {
                            IconButton(onClick = {
                                val clip = onPasteFromClipboard()
                                if (clip.isNotBlank()) payloadUrlInput = clip
                            }) {
                                Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                FilledTonalButton(
                    onClick = {
                        val trimmed = payloadUrlInput.trim()
                        if (trimmed.isNotBlank()) {
                            onScanPayloadFromUrl(trimmed, "Remote_OTA")
                        }
                    },
                    enabled = payloadUrlInput.trim().startsWith("http", ignoreCase = true) && !isScanningPayload,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = colors.primaryContainer,
                        contentColor = colors.primary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    if (isScanningPayload) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = colors.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isVi) "Đang đọc bảng phân vùng..." else "Reading payload manifest...",
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    } else {
                        Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isVi) "Quét phân vùng từ URL" else "Scan Partitions from URL",
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                HorizontalDivider(color = colors.cardBorder, thickness = 1.dp)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.secondarySurface.copy(alpha = 0.7f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FolderZip,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (hasLocalZip) localZipName
                            else if (isVi) "Chọn tệp OTA .zip trên máy" else "Pick local OTA .zip file",
                            fontSize = 13.sp,
                            fontWeight = if (hasLocalZip) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (hasLocalZip) colors.textPrimary else colors.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colors.cardSurface,
                        border = BorderStroke(1.dp, colors.cardBorder),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(enabled = !isScanningPayload) { onPickLocalZip() }
                    ) {
                        Text(
                            text = if (isVi) "Chọn tệp" else "Browse",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.primary,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                if (hasLocalZip) {
                    OutlinedButton(
                        onClick = onScanLocalZip,
                        enabled = !isScanningPayload,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.5.dp, colors.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                    ) {
                        Text(
                            text = if (isVi) "Quét phân vùng từ tệp ZIP" else "Scan Partitions from Local ZIP",
                            fontWeight = FontWeight.SemiBold,
                            color = colors.primary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

/**
 * Bottom-right Floating Download FAB with live circular progress ring around the button.
 * Tapping opens [DownloadManagerBottomSheet] to manage active & completed firmware downloads.
 */
@Composable
fun FloatingDownloadProgressFab(
    downloads: List<FirmwareDownloadTask>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AquamorphicTheme.colors
    val activeTask = downloads.firstOrNull { it.status == DownloadTaskStatus.DOWNLOADING }
    val isDownloading = activeTask != null
    val progress = activeTask?.fraction ?: 0f
    val countBadge = downloads.size

    Box(
        modifier = modifier.size(60.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = if (isDownloading) colors.cardSurface else colors.primary,
            shadowElevation = 6.dp,
            border = if (isDownloading) BorderStroke(1.dp, colors.cardBorder) else null,
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .clickable(onClick = onClick)
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (isDownloading) {
                    CircularProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.size(54.dp),
                        color = colors.primary,
                        trackColor = colors.primaryContainer,
                        strokeWidth = 4.dp,
                        strokeCap = StrokeCap.Round
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = "Downloads",
                            tint = colors.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${(progress * 100).toInt()}%",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace,
                            color = colors.primary
                        )
                    }
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = "Downloads",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        if (countBadge > 0 && !isDownloading) {
            Surface(
                shape = CircleShape,
                color = colors.danger,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(20.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = countBadge.coerceAtMost(9).toString(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadManagerBottomSheet(
    downloads: List<FirmwareDownloadTask>,
    language: AppLanguage,
    onCancelDownload: (String) -> Unit,
    onRetryDownload: (FirmwareDownloadTask) -> Unit,
    onRemoveTask: (String) -> Unit,
    onDeleteFile: (FirmwareDownloadTask) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = AquamorphicTheme.colors
    val isVi = language == AppLanguage.VI
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = colors.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (isVi) "Quản lý tải xuống" else "Download Manager",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
                Text(
                    text = "/sdcard/OnePlus Guard/Firmware/",
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = colors.primary
                )
            }

            if (downloads.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.cardSurface,
                    border = BorderStroke(1.dp, colors.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp, horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            tint = colors.textSecondary.copy(alpha = 0.6f),
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = if (isVi) "Chưa có tệp Firmware nào đang tải"
                            else "No active or recent firmware downloads",
                            fontSize = 13.sp,
                            color = colors.textSecondary
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(downloads, key = { it.id }) { task ->
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = colors.cardSurface,
                            border = BorderStroke(
                                1.dp,
                                if (task.status == DownloadTaskStatus.DOWNLOADING) colors.highlightBorder else colors.cardBorder
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = when (task.status) {
                                            DownloadTaskStatus.COMPLETED -> Icons.Rounded.CheckCircle
                                            DownloadTaskStatus.FAILED -> Icons.Rounded.ErrorOutline
                                            else -> Icons.Rounded.Download
                                        },
                                        contentDescription = null,
                                        tint = when (task.status) {
                                            DownloadTaskStatus.COMPLETED -> colors.success
                                            DownloadTaskStatus.FAILED -> colors.danger
                                            DownloadTaskStatus.DOWNLOADING -> colors.primary
                                            DownloadTaskStatus.CANCELLED -> colors.textSecondary
                                        },
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = task.fileName,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    when (task.status) {
                                        DownloadTaskStatus.DOWNLOADING -> {
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = colors.danger.copy(alpha = 0.14f),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(50))
                                                    .clickable { onCancelDownload(task.id) }
                                            ) {
                                                Text(
                                                    text = if (isVi) "Hủy" else "Cancel",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = colors.danger,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                        }

                                        DownloadTaskStatus.COMPLETED -> {
                                            IconButton(
                                                onClick = { onDeleteFile(task) },
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Delete",
                                                    tint = colors.danger,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }

                                        DownloadTaskStatus.FAILED, DownloadTaskStatus.CANCELLED -> {
                                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = colors.primaryContainer,
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(50))
                                                        .clickable { onRetryDownload(task) }
                                                ) {
                                                    Text(
                                                        text = if (isVi) "Thử lại" else "Retry",
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = colors.primary,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { onRemoveTask(task.id) },
                                                    modifier = Modifier.size(28.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        }
                                    }
                                }

                                LinearProgressIndicator(
                                    progress = { task.fraction },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50)),
                                    color = when (task.status) {
                                        DownloadTaskStatus.COMPLETED -> colors.success
                                        DownloadTaskStatus.FAILED -> colors.danger
                                        else -> colors.primary
                                    },
                                    trackColor = colors.secondarySurface,
                                    strokeCap = StrokeCap.Round
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    val downloadedStr = RootUtils.formatBytes(task.downloadedBytes)
                                    val totalStr = if (task.totalBytes > 0L) formatOtaSize(task.totalBytes.toString()) else "—"
                                    Text(
                                        text = when (task.status) {
                                            DownloadTaskStatus.DOWNLOADING -> "$downloadedStr / $totalStr (${(task.fraction * 100).toInt()}%)"
                                            DownloadTaskStatus.COMPLETED -> if (isVi) "Hoàn tất • $totalStr" else "Completed • $totalStr"
                                            DownloadTaskStatus.CANCELLED -> if (isVi) "Đã hủy" else "Cancelled"
                                            DownloadTaskStatus.FAILED -> task.error ?: (if (isVi) "Tải thất bại" else "Failed")
                                        },
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = if (task.status == DownloadTaskStatus.FAILED) colors.danger else colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (task.status == DownloadTaskStatus.DOWNLOADING && task.speedBytesPerSec > 0L) {
                                        Text(
                                            text = "${RootUtils.formatBytes(task.speedBytesPerSec)}/s",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace,
                                            color = colors.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OtaResultSummaryCard(
    ota: OtaUpdate,
    isVi: Boolean,
    isCheckingArb: Boolean,
    onClick: () -> Unit
) {
    val colors = AquamorphicTheme.colors
    val title = ota.versionName ?: ota.resolvedOtaVersion().ifBlank { ota.componentName }
    val official = isOfficialRelease(ota)

    val arbText = ota.arbStatus
    val arbColor = when {
        arbText == null -> colors.textSecondary
        arbText.contains("An toàn", ignoreCase = true) || arbText.contains("Safe", ignoreCase = true) -> colors.success
        arbText.contains("Bảo vệ", ignoreCase = true) || arbText.contains("Protected", ignoreCase = true) -> colors.warning
        else -> colors.textSecondary
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.secondarySurface.copy(alpha = 0.72f))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (official) colors.success.copy(alpha = 0.14f) else colors.warning.copy(alpha = 0.14f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = null,
                            tint = if (official) colors.success else colors.warning,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = if (official) {
                                if (isVi) "Bản chính thức" else "Official Update"
                            } else {
                                if (isVi) "Bản thử nghiệm" else "Beta Update"
                            },
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (official) colors.success else colors.warning,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                if (!ota.sourceTag.isNullOrBlank() && ota.sourceTag != "OPPO Official") {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colors.primaryContainer
                    ) {
                        Text(
                            text = ota.sourceTag,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.primary,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                if (isCheckingArb) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(12.dp),
                        strokeWidth = 1.6.dp,
                        color = colors.primary
                    )
                } else if (!arbText.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = arbColor.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = arbText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = arbColor,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(20.dp)
            )
        }

        Text(
            text = title,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = colors.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SummaryChip(formatOtaSize(ota.size))
            ota.securityPatch?.takeIf { it.isNotBlank() }?.let {
                SummaryChip("${if (isVi) "Vá" else "Patch"}: $it")
            }
            ota.realAndroidVersion?.takeIf { it.isNotBlank() }?.let {
                SummaryChip(it)
            }
        }
    }
}

/**
 * OTA-Pulse style detailed Bottom Sheet:
 * - Official Update badge + Component & Version header
 * - Clean 2-column metadata grid (Android, Security Patch, ARB Status, Size, NV ID, Project ID, Build Date, MD5, Target Version)
 * - In-app expandable Release Notes / Official Changelog card (zero external browser)
 * - Partition picker dropdown + Extract button
 * - Copy Link + Share + In-app Download to /sdcard/OnePlus Guard/Firmware/<name>.zip
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OtaDetailsBottomSheet(
    ota: OtaUpdate,
    language: AppLanguage,
    isCheckingArb: Boolean,
    changelogState: ChangelogState?,
    isScanningPayload: Boolean,
    isDownloadingFirmware: Boolean,
    onDismiss: () -> Unit,
    onLoadChangelog: () -> Unit,
    onCheckArb: () -> Unit,
    onScanPartitions: () -> Unit,
    onDownloadFirmware: () -> Unit,
    onCopyText: (String, String) -> Unit
) {
    val colors = AquamorphicTheme.colors
    val isVi = language == AppLanguage.VI
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var changelogExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(ota.downloadUrl) {
        onLoadChangelog()
        if (ota.arbStatus == null && !isCheckingArb) {
            onCheckArb()
        }
    }

    val official = isOfficialRelease(ota)
    val versionSubtitle = ota.versionName ?: ota.resolvedOtaVersion().ifBlank { ota.fileName }
    val androidShort = (ota.realAndroidVersion ?: ota.androidVersion ?: "—")
        .replace("Android", "", ignoreCase = true)
        .trim()
        .ifBlank { "—" }

    val arbDisplay = when {
        isCheckingArb -> if (isVi) "Đang kiểm tra..." else "Checking..."
        !ota.arbStatus.isNullOrBlank() -> ota.arbStatus
        else -> "N/A"
    }
    val arbColor = when {
        isCheckingArb -> colors.primary
        arbDisplay.contains("An toàn", ignoreCase = true) || arbDisplay.contains("Safe", ignoreCase = true) -> colors.success
        arbDisplay.contains("Bảo vệ", ignoreCase = true) || arbDisplay.contains("Protected", ignoreCase = true) -> colors.warning
        else -> colors.textSecondary
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = colors.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Header (Component + Official Badge + Version)
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = ota.componentName.ifBlank { "OTA Package" },
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (official) colors.success.copy(alpha = 0.14f) else colors.warning.copy(alpha = 0.14f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = null,
                                tint = if (official) colors.success else colors.warning,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (official) {
                                    if (isVi) "Chính thức" else "Official"
                                } else "Beta",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (official) colors.success else colors.warning
                            )
                        }
                    }
                }
                Text(
                    text = versionSubtitle,
                    fontSize = 13.sp,
                    color = colors.textSecondary
                )
            }

            HorizontalDivider(color = colors.cardBorder, thickness = 1.dp)

            // 2. Compact 2-Column Metadata Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.cardSurface,
                border = BorderStroke(1.dp, colors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    // Row 1: Android Version | Security Patch
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        DetailField(
                            label = if (isVi) "Phiên bản Android" else "Android Version",
                            value = androidShort,
                            modifier = Modifier.weight(1f)
                        )
                        DetailField(
                            label = if (isVi) "Bản vá bảo mật" else "Security Patch",
                            value = ota.securityPatch?.ifBlank { "—" } ?: "—",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Row 2: ARB Status | File Size
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        DetailField(
                            label = if (isVi) "Trạng thái ARB" else "ARB Status",
                            value = arbDisplay,
                            valueColor = arbColor,
                            modifier = Modifier.weight(1f)
                        )
                        DetailField(
                            label = if (isVi) "Kích thước" else "Size",
                            value = formatOtaSize(ota.size),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Row 3: NV ID | Project ID
                    val nvDisplay = ota.nvId16?.takeIf { it.isNotBlank() }?.let { raw ->
                        if (raw.startsWith("NV", ignoreCase = true)) raw else "NV$raw"
                    } ?: "—"
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        DetailField(
                            label = if (isVi) "Định danh NV" else "NV Identifier",
                            value = nvDisplay,
                            modifier = Modifier.weight(1f)
                        )
                        DetailField(
                            label = if (isVi) "ID dự án" else "Project ID",
                            value = extractProjectId(ota),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Row 4: Build Date
                    DetailField(
                        label = if (isVi) "Ngày bản dựng" else "Build Date",
                        value = extractBuildDate(ota)
                    )

                    // Row 5: MD5 (Tap to copy)
                    if (ota.md5.isNotBlank()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onCopyText("MD5", ota.md5) },
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = "MD5",
                                fontSize = 11.sp,
                                color = colors.textSecondary
                            )
                            Text(
                                text = ota.md5,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = FontFamily.Monospace,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Row 6: Target Version
                    val targetVer = ota.realOtaVersion ?: ota.otaTargetVersion
                    if (!targetVer.isNullOrBlank()) {
                        DetailField(
                            label = if (isVi) "Phiên bản mục tiêu" else "Target Version",
                            value = targetVer,
                            monospace = true
                        )
                    }
                }
            }

            // 3. In-App Expandable Release Notes / Official Changelog Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.cardSurface,
                border = BorderStroke(1.dp, colors.cardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                changelogExpanded = !changelogExpanded
                                if (changelogExpanded) onLoadChangelog()
                            }
                            .padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(colors.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Notes,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isVi) "Nhật ký thay đổi" else "Release Notes",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                                maxLines = 1
                            )
                            Text(
                                text = if (isVi) "Changelog chính thức" else "Official Changelog",
                                fontSize = 12.sp,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (changelogState?.isLoading == true) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = colors.primary
                            )
                        } else {
                            Icon(
                                imageVector = if (changelogExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                contentDescription = null,
                                tint = colors.textSecondary
                            )
                        }
                    }

                    AnimatedVisibility(
                        visible = changelogExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 14.dp, bottom = 14.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.secondarySurface.copy(alpha = 0.7f))
                                .padding(14.dp)
                        ) {
                            when {
                                changelogState?.isLoading == true -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = colors.primary
                                        )
                                        Text(
                                            text = if (isVi) "Đang tải nhật ký thay đổi..." else "Loading release notes...",
                                            fontSize = 13.sp,
                                            color = colors.textSecondary
                                        )
                                    }
                                }

                                !changelogState?.content.isNullOrBlank() -> {
                                    InAppChangelogRenderer(markdown = changelogState!!.content!!)
                                }

                                else -> {
                                    Text(
                                        text = changelogState?.error
                                            ?: if (isVi) "Bản cập nhật này không có nhật ký thay đổi chi tiết."
                                            else "No release notes available for this build.",
                                        fontSize = 13.sp,
                                        color = colors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Partition Selector + Extract Row (matching OTA-Pulse screenshot)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.cardSurface,
                    border = BorderStroke(1.dp, colors.cardBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(enabled = !isScanningPayload) { onScanPartitions() }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isScanningPayload) {
                                if (isVi) "Đang quét phân vùng..." else "Scanning partitions..."
                            } else {
                                if (isVi) "Chọn phân vùng" else "Select partitions"
                            },
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isScanningPayload) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = colors.primary
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = null,
                                tint = colors.textSecondary
                            )
                        }
                    }
                }

                FilledTonalButton(
                    onClick = onScanPartitions,
                    enabled = !isScanningPayload,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = colors.primaryContainer,
                        contentColor = colors.primary
                    ),
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    modifier = Modifier.height(50.dp)
                ) {
                    Text(
                        text = if (isVi) "Trích xuất" else "Extract",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            // 5. Bottom Action Row: Copy Link | Share | Download Firmware to /sdcard/OnePlus Guard/Firmware/
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.primaryContainer,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onCopyText("URL OTA", ota.downloadUrl) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Copy Link",
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.primaryContainer,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            val shareText = "$versionSubtitle\n${ota.downloadUrl}"
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            context.startActivity(Intent.createChooser(intent, versionSubtitle))
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "Share",
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Button(
                    onClick = {
                        onDownloadFirmware()
                        onDismiss()
                    },
                    enabled = !isDownloadingFirmware,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primary,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isVi) "Tải xuống" else "Download",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailField(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color? = null,
    monospace: Boolean = false
) {
    val colors = AquamorphicTheme.colors
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            color = colors.textSecondary
        )
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = if (monospace) FontFamily.Monospace else FontFamily.Default,
            color = valueColor ?: colors.textPrimary
        )
    }
}

@Composable
private fun InAppChangelogRenderer(markdown: String) {
    val colors = AquamorphicTheme.colors
    val lines = remember(markdown) {
        markdown.lines().map { it.trim() }.filter { it.isNotEmpty() }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        lines.forEach { raw ->
            when {
                raw.startsWith("###") || raw.startsWith("##") || raw.startsWith("#") -> {
                    Text(
                        text = raw.trimStart('#').trim(),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                raw.startsWith("**") && raw.endsWith("**") && raw.length > 4 -> {
                    Text(
                        text = raw.removePrefix("**").removeSuffix("**").trim(),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                raw.startsWith("- ") || raw.startsWith("* ") || raw.startsWith("• ") -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "•",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.primary
                        )
                        Text(
                            text = raw.drop(2).replace("**", "").trim(),
                            fontSize = 13.sp,
                            color = colors.textPrimary,
                            lineHeight = 19.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                else -> {
                    Text(
                        text = raw.replace("**", ""),
                        fontSize = 13.sp,
                        color = colors.textPrimary,
                        lineHeight = 19.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun SummaryChip(text: String) {
    val colors = AquamorphicTheme.colors
    Surface(
        shape = RoundedCornerShape(50),
        color = colors.cardSurface
    ) {
        Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            fontFamily = FontFamily.Monospace,
            color = colors.textPrimary,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PartitionExtractPickerSheet(
    picker: ExtractionPickerState,
    language: AppLanguage,
    onDismiss: () -> Unit,
    onConfirmExtract: (List<String>) -> Unit
) {
    val colors = AquamorphicTheme.colors
    val isVi = language == AppLanguage.VI

    var searchQuery by remember { mutableStateOf("") }
    val selectedNames = remember(picker) {
        mutableStateListOf<String>().apply {
            val defaults = setOf("init_boot", "recovery", "abl")
            picker.partitions.filter { it.name in defaults }.forEach { add(it.name) }
        }
    }

    val filtered = remember(picker.partitions, searchQuery) {
        if (searchQuery.isBlank()) picker.partitions
        else picker.partitions.filter { it.name.contains(searchQuery.trim(), ignoreCase = true) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = colors.cardSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (isVi) "Chọn phân vùng cần trích xuất" else "Select Partitions to Extract",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
                Text(
                    text = "${picker.versionLabel} • ${picker.partitions.size} ${if (isVi) "phân vùng" else "partitions"}",
                    fontSize = 12.sp,
                    color = colors.textSecondary
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = {
                        selectedNames.clear()
                        val otaSet = setOf("init_boot", "recovery", "abl")
                        picker.partitions.filter { it.name in otaSet }.forEach { selectedNames.add(it.name) }
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = colors.primaryContainer,
                        contentColor = colors.primary
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (isVi) "Chọn nhanh 3 phân vùng OTA" else "Quick: 3 Post-OTA",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                FilledTonalButton(
                    onClick = { selectedNames.clear() },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = colors.secondarySurface,
                        contentColor = colors.textPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (isVi) "Bỏ chọn" else "Clear",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text(if (isVi) "Tìm tên phân vùng (vd: init_boot, abl)..." else "Filter partitions...", fontSize = 13.sp) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.name }) { part ->
                    val checked = part.name in selectedNames
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (checked) colors.primaryContainer.copy(alpha = 0.55f) else colors.secondarySurface)
                            .clickable {
                                if (checked) selectedNames.remove(part.name) else selectedNames.add(part.name)
                            }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { isChecked ->
                                if (isChecked && !checked) selectedNames.add(part.name)
                                else if (!isChecked) selectedNames.remove(part.name)
                            },
                            colors = CheckboxDefaults.colors(checkedColor = colors.primary)
                        )
                        Text(
                            text = "${part.name}.img",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = FontFamily.Monospace,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = RootUtils.formatBytes(part.sizeBytes),
                            fontSize = 12.sp,
                            color = colors.textSecondary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Button(
                onClick = { onConfirmExtract(selectedNames.toList()) },
                enabled = selectedNames.isNotEmpty(),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(
                    text = if (isVi) "Trích xuất ${selectedNames.size} phân vùng" else "Extract ${selectedNames.size} Partition(s)",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}
