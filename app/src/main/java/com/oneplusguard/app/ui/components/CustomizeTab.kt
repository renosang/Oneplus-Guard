package com.oneplusguard.app.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.oneplusguard.app.BuildConfig
import com.oneplusguard.app.data.AppLanguage
import com.oneplusguard.app.ui.theme.AquamorphicTheme
import shop.terramoor.github.io.settings.ColorLyricBridge
import shop.terramoor.github.io.settings.FluidLyricsUiState
import shop.terramoor.github.io.settings.ManualLyricCandidate
import shop.terramoor.github.io.settings.XposedConnectionState
import kotlin.math.roundToInt

/**
 * Viewport-fitted "Customize / Tùy biến" hub pinned cleanly above the Floating NavBar.
 * Hosts Fluid Cloud Lyrics (LSPosed API 100–102) with inline Recent Lyrics,
 * Manual Search with artwork thumbnails, and 4 compact inner categories.
 */
@Composable
fun CustomizeTabContent(
    language: AppLanguage,
    isRooted: Boolean,
    lyricsState: FluidLyricsUiState,
    onRefreshLspStatus: () -> Unit,
    onRestartSystemUi: () -> Unit,
    onResetLyricsDefaults: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AquamorphicTheme.colors
    val isVi = language == AppLanguage.VI
    var customizeMode by rememberSaveable { mutableIntStateOf(0) } // 0=ColorOS Tweaks, 1=Fluid Cloud Lyrics
    var activeSection by rememberSaveable { mutableIntStateOf(0) } // 0=Lyrics, 1=Display, 2=Effects, 3=Sources

    var showPlayersSheet by remember { mutableStateOf(false) }
    var showSourceOrderSheet by remember { mutableStateOf(false) }
    var showManualSearchSheet by remember { mutableStateOf(false) }
    var showAiConfigSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        ColorLyricBridge.loadRecentLyrics()
    }

    val isReady = lyricsState.connection == XposedConnectionState.READY
    val statusColor = when (lyricsState.connection) {
        XposedConnectionState.READY -> colors.success
        XposedConnectionState.NO_SCOPE -> colors.warning
        XposedConnectionState.CHECKING -> colors.primary
        else -> colors.danger
    }
    val statusText = when (lyricsState.connection) {
        XposedConnectionState.READY -> if (isVi) "LSPosed API ${lyricsState.apiVersion} · Sẵn sàng" else "LSPosed API ${lyricsState.apiVersion} · Active"
        XposedConnectionState.NO_SCOPE -> if (isVi) "Thiếu scope SystemUI" else "Missing SystemUI scope"
        XposedConnectionState.CHECKING -> if (isVi) "Đang kiểm tra LSPosed..." else "Checking LSPosed..."
        XposedConnectionState.FAILED -> if (isVi) "Lỗi kết nối LSPosed" else "LSPosed error"
        XposedConnectionState.DISCONNECTED -> if (isVi) "Chưa bật LSPosed" else "LSPosed inactive"
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // ─────────────────────────────────────────────────────────────────────
        // 0. AQUAMORPHIC 2-PILL MODE SWITCHER (ColorOS Tweaks | Fluid Cloud Lyrics)
        // ─────────────────────────────────────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .background(colors.secondarySurface)
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(
                if (isVi) "Tùy biến ColorOS" else "ColorOS Tweaks",
                if (isVi) "Lời bài hát Fluid" else "Fluid Lyrics"
            ).forEachIndexed { idx, label ->
                val selected = customizeMode == idx
                val bg by animateColorAsState(
                    if (selected) colors.cardSurface else Color.Transparent,
                    label = "cust_mode_bg_$idx"
                )
                val txt by animateColorAsState(
                    if (selected) colors.primary else colors.textSecondary,
                    label = "cust_mode_txt_$idx"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .background(bg)
                        .clickable { customizeMode = idx }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = txt,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (customizeMode == 0) {
            AquamorphicTweaksHub(
                language = language,
                isRooted = isRooted,
                onShowMessage = onShowMessage,
                modifier = Modifier.weight(1f).fillMaxWidth()
            )
            return@Column
        }

        // ─────────────────────────────────────────────────────────────────────
        // 1. PINNED COMPACT 2-ROW HEADER CARD (Full Title + Status Pill + SystemUI Pill)
        // ─────────────────────────────────────────────────────────────────────
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = colors.cardSurface,
            border = BorderStroke(1.dp, if (isReady) colors.highlightBorder else colors.cardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Row 1: Icon + Full Title + Master Switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(colors.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Text(
                        text = if (isVi) "Lời bài hát Fluid Cloud" else "Fluid Cloud Lyrics",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = lyricsState.enabled,
                        enabled = isReady,
                        onCheckedChange = { ColorLyricBridge.setBooleanPref(ColorLyricBridge.Keys.ENABLED, it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = colors.primary
                        )
                    )
                }

                // Row 2: Full LSPosed Status Pill + Compact Restart SystemUI Pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = statusColor.copy(alpha = 0.12f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(statusColor)
                            )
                            Text(
                                text = statusText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = statusColor,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isRooted) colors.primaryContainer else colors.secondarySurface,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(enabled = isRooted, onClick = onRestartSystemUi)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = "Restart SystemUI",
                                tint = if (isRooted) colors.primary else colors.textSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "SystemUI",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isRooted) colors.primary else colors.textSecondary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                if (!isReady) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(statusColor.copy(alpha = 0.10f))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (isVi) {
                                "Bật OnePlus Guard (${BuildConfig.APPLICATION_ID}) trong LSPosed → tick SystemUI & Khung hệ thống (system)."
                            } else {
                                "Enable OnePlus Guard (${BuildConfig.APPLICATION_ID}) in LSPosed → select SystemUI & System Framework."
                            },
                            fontSize = 11.sp,
                            color = colors.textPrimary,
                            lineHeight = 15.sp
                        )
                        if (!lyricsState.lastError.isNullOrBlank()) {
                            Text(
                                text = "Debug: ${lyricsState.lastError}",
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                color = colors.danger
                            )
                        }
                    }
                }
            }
        }

        // ─────────────────────────────────────────────────────────────────────
        // 2. PINNED SLIM LIVE CAPSULE PREVIEW
        // ─────────────────────────────────────────────────────────────────────
        FluidCloudCapsulePreview(isVi = isVi, state = lyricsState)

        // ─────────────────────────────────────────────────────────────────────
        // 3. PINNED 4-WAY CATEGORY BAR (Lyrics | Display | Effects | Sources)
        // ─────────────────────────────────────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .background(colors.secondarySurface)
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            val tabs = listOf(
                if (isVi) "Lời bài" else "Lyrics",
                if (isVi) "Hiển thị" else "Display",
                if (isVi) "Hiệu ứng" else "Effects",
                if (isVi) "Nguồn" else "Sources"
            )
            tabs.forEachIndexed { idx, label ->
                val selected = activeSection == idx
                val bg by animateColorAsState(
                    if (selected) colors.cardSurface else Color.Transparent,
                    label = "cust_sub_bg"
                )
                val txt by animateColorAsState(
                    if (selected) colors.primary else colors.textSecondary,
                    label = "cust_sub_txt"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .background(bg)
                        .clickable { activeSection = idx }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = txt,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        // ─────────────────────────────────────────────────────────────────────
        // 4. BOUNDED SCROLLABLE CONTENT CARD (Fits cleanly above NavBar!)
        // ─────────────────────────────────────────────────────────────────────
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = colors.cardSurface,
            border = BorderStroke(1.dp, colors.cardBorder),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            when (activeSection) {
                0 -> LyricsHomeSection(
                    isVi = isVi,
                    state = lyricsState,
                    onOpenManualSearch = {
                        ColorLyricBridge.requestNowPlayingSnapshot()
                        showManualSearchSheet = true
                    },
                    onOpenPlayers = {
                        ColorLyricBridge.loadInstalledPlayers()
                        showPlayersSheet = true
                    },
                    onOpenSourceOrder = { showSourceOrderSheet = true },
                    onOpenAiConfig = { showAiConfigSheet = true }
                )

                1 -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DisplaySettingsSection(isVi = isVi, enabled = isReady, state = lyricsState)
                }

                2 -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    EffectsSettingsSection(isVi = isVi, enabled = isReady, state = lyricsState)
                }

                else -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SourcesAndBehaviorSection(
                        isVi = isVi,
                        enabled = isReady,
                        state = lyricsState,
                        onOpenPlayers = {
                            ColorLyricBridge.loadInstalledPlayers()
                            showPlayersSheet = true
                        },
                        onOpenSourceOrder = { showSourceOrderSheet = true },
                        onOpenAiConfig = { showAiConfigSheet = true },
                        onResetDefaults = onResetLyricsDefaults
                    )
                }
            }
        }
    }

    if (showPlayersSheet) {
        MusicPlayersBottomSheet(
            isVi = isVi,
            state = lyricsState,
            onDismiss = { showPlayersSheet = false }
        )
    }

    if (showSourceOrderSheet) {
        LyricsSourceOrderBottomSheet(
            isVi = isVi,
            enabledSources = lyricsState.enabledSources,
            allSources = lyricsState.allSources,
            onDismiss = { showSourceOrderSheet = false }
        )
    }

    if (showManualSearchSheet) {
        ManualLyricsSearchBottomSheet(
            isVi = isVi,
            state = lyricsState,
            onShowMessage = onShowMessage,
            onDismiss = { showManualSearchSheet = false }
        )
    }

    if (showAiConfigSheet) {
        AiTranslationConfigBottomSheet(
            isVi = isVi,
            state = lyricsState,
            onShowMessage = onShowMessage,
            onDismiss = { showAiConfigSheet = false }
        )
    }
}

@Composable
private fun LyricsHomeSection(
    isVi: Boolean,
    state: FluidLyricsUiState,
    onOpenManualSearch: () -> Unit,
    onOpenPlayers: () -> Unit,
    onOpenSourceOrder: () -> Unit,
    onOpenAiConfig: () -> Unit
) {
    val colors = AquamorphicTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Now Playing + 1-Tap Manual Search Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.primaryContainer.copy(alpha = 0.55f))
                .clickable(onClick = onOpenManualSearch)
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(colors.primary),
                contentAlignment = Alignment.Center
            ) {
                val liveCover = state.nowPlayingArtwork
                if (liveCover != null && !liveCover.isRecycled) {
                    Image(
                        bitmap = liveCover.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (state.nowPlayingTitle.isNotBlank()) {
                        state.nowPlayingTitle
                    } else {
                        if (isVi) "Tìm lời bài hát thủ công" else "Manual Lyrics Search"
                    },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    modifier = Modifier.basicMarquee()
                )
                Text(
                    text = if (state.nowPlayingTitle.isNotBlank()) {
                        state.nowPlayingArtist.ifBlank { if (isVi) "Đang phát nhạc" else "Now playing" }
                    } else {
                        if (isVi) "Tự điền bài đang phát & gắn lời" else "Auto-fill active song & bind lyrics"
                    },
                    fontSize = 11.sp,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = colors.primary
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                    Text(
                        text = if (isVi) "Tìm lời" else "Search",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        // Quick 3-chip utility bar: Music Apps | Source Order | AI API
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            QuickToolPill(
                icon = Icons.Rounded.MusicNote,
                label = if (isVi) "App (${state.boundPlayers.size})" else "Apps (${state.boundPlayers.size})",
                onClick = onOpenPlayers,
                modifier = Modifier.weight(1f)
            )
            QuickToolPill(
                icon = Icons.AutoMirrored.Rounded.Sort,
                label = if (isVi) "Nguồn (${state.enabledSources.size})" else "Sources (${state.enabledSources.size})",
                onClick = onOpenSourceOrder,
                modifier = Modifier.weight(1.1f)
            )
            QuickToolPill(
                icon = Icons.Rounded.Key,
                label = if (state.aiReady) "AI API ✓" else (if (isVi) "Dịch AI" else "AI API"),
                onClick = onOpenAiConfig,
                modifier = Modifier.weight(0.95f)
            )
        }

        HorizontalDivider(color = colors.cardBorder, thickness = 1.dp)

        // Inline Recent Cached Lyrics Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isVi) "Lời bài hát gần đây (${state.recentLyrics.size})" else "Recent Lyrics (${state.recentLyrics.size})",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )
            IconButton(
                onClick = { ColorLyricBridge.loadRecentLyrics() },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = colors.primary, modifier = Modifier.size(16.dp))
            }
        }

        // Inline Recent Cached Lyrics Scrollable List
        if (state.isLoadingRecentLyrics && state.recentLyrics.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp, color = colors.primary)
            }
        } else if (state.recentLyrics.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isVi) "Chưa có lời bài hát nào trong cache.\nHãy mở nhạc hoặc tìm lời thủ công ở trên."
                    else "No cached lyrics yet.\nPlay a song or use Manual Search above.",
                    fontSize = 12.sp,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                    lineHeight = 18.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.recentLyrics, key = { it.key }) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.secondarySurface.copy(alpha = 0.72f))
                            .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CachedSongCoverThumb(title = item.title, artist = item.artist)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title.ifBlank { item.key },
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary,
                                maxLines = 1,
                                modifier = Modifier.basicMarquee()
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (item.artist.isNotBlank()) {
                                    Text(
                                        text = item.artist,
                                        fontSize = 11.sp,
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                }
                                if (item.source.isNotBlank()) {
                                    Surface(shape = RoundedCornerShape(50), color = colors.primaryContainer) {
                                        Text(
                                            text = ColorLyricBridge.formatSourceNameEn(item.source),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = colors.primary,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                        IconButton(
                            onClick = { ColorLyricBridge.deleteCachedLyric(item.key) },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = colors.danger,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CachedSongCoverThumb(title: String, artist: String) {
    val colors = AquamorphicTheme.colors
    var bitmap by remember(title, artist) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(title, artist) {
        bitmap = ColorLyricBridge.loadCachedCover(title, artist)
    }

    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(colors.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        val loaded = bitmap
        if (loaded != null && !loaded.isRecycled) {
            Image(
                bitmap = loaded.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun QuickToolPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AquamorphicTheme.colors
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(colors.secondarySurface)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(14.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.textPrimary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun FluidCloudCapsulePreview(
    isVi: Boolean,
    state: FluidLyricsUiState
) {
    val colors = AquamorphicTheme.colors
    val tintBrush = if (state.artwork && state.lyricTintEnabled) {
        Brush.horizontalGradient(
            listOf(Color(0xFF0E1B3A), Color(0xFF1E3A6E), Color(0xFF0F2147))
        )
    } else {
        Brush.horizontalGradient(listOf(Color(0xFF141416), Color(0xFF1C1C1E)))
    }
    val borderColor = when {
        state.borderProgress && state.borderProgressFollowTint -> Color(0xFF60A5FA)
        state.borderProgress -> Color.White.copy(alpha = 0.7f)
        else -> colors.cardBorder.copy(alpha = 0.5f)
    }

    val widthFraction = ((state.islandWidth - 156f) / (202f - 156f)).coerceIn(0f, 1f) * 0.22f + 0.78f

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.secondarySurface.copy(alpha = 0.65f))
            .padding(vertical = 8.dp, horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth(widthFraction)
                .clip(RoundedCornerShape(50))
                .background(tintBrush)
                .border(
                    width = if (state.borderProgress) 1.5.dp else 1.dp,
                    color = borderColor,
                    shape = RoundedCornerShape(50)
                )
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (state.showCover) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(listOf(Color(0xFF3B82F6), Color(0xFF8B5CF6)))
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = if (state.lyricAlignment == "CENTER") Alignment.CenterHorizontally else Alignment.Start
            ) {
                val firstText = if (isVi) "Lời bài hát nổi trên Fluid Cloud" else "Floating lyrics on Fluid Cloud"
                val secondText = when (state.secondRowContent) {
                    "LYRIC" -> if (isVi) "Tô sáng từng chữ mượt mà theo nhịp" else "Word-by-word highlight with motion"
                    "PRONUNCIATION" -> "Loi bai hat noi tren Fluid Cloud"
                    else -> if (isVi) "Floating lyrics on ColorOS Fluid Cloud" else "ColorOS 17 Live Alerts Capsule"
                }
                val topLine = if (state.doubleLine && state.swapTranslation) secondText else firstText
                val bottomLine = if (state.doubleLine && state.swapTranslation) firstText else secondText

                Text(
                    text = topLine,
                    fontSize = state.firstRowSize.coerceIn(10, 13).sp,
                    fontWeight = if (state.lyricBold) FontWeight.Bold else FontWeight.Medium,
                    color = if (state.lyricTintEnabled) Color(0xFFDBEAFE) else Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = if (state.lyricAlignment == "CENTER") TextAlign.Center else TextAlign.Start
                )
                if (state.doubleLine) {
                    Text(
                        text = bottomLine,
                        fontSize = state.secondRowSize.coerceIn(8, 10).sp,
                        color = Color.White.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = if (state.lyricAlignment == "CENTER") TextAlign.Center else TextAlign.Start
                    )
                }
            }

            if (state.showWaveform) {
                Icon(
                    imageVector = Icons.Rounded.GraphicEq,
                    contentDescription = null,
                    tint = if (state.lyricTintEnabled) Color(0xFF93C5FD) else Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun DisplaySettingsSection(
    isVi: Boolean,
    enabled: Boolean,
    state: FluidLyricsUiState
) {
    CustomizeToggleRow(
        title = if (isVi) "Hiển thị 2 dòng" else "Double-Line Lyrics",
        subtitle = if (isVi) "Hiển thị thêm bản dịch, câu tiếp theo hoặc phiên âm" else "Show translation, next line, or pronunciation",
        checked = state.doubleLine,
        enabled = enabled,
        onCheckedChange = { ColorLyricBridge.setBooleanPref(ColorLyricBridge.Keys.DOUBLE_LINE, it) }
    )

    AnimatedVisibility(visible = state.doubleLine) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            CustomizeChipSelector(
                label = if (isVi) "Nội dung dòng 2" else "Second Row Content",
                options = listOf(
                    "TRANSLATION" to (if (isVi) "Bản dịch" else "Translation"),
                    "LYRIC" to (if (isVi) "Câu tiếp" else "Next Line"),
                    "PRONUNCIATION" to (if (isVi) "Phiên âm" else "Romaji")
                ),
                selectedKey = state.secondRowContent,
                enabled = enabled,
                onSelect = { ColorLyricBridge.setStringPref(ColorLyricBridge.Keys.SECOND_ROW_CONTENT, it) }
            )
            CustomizeToggleRow(
                title = if (isVi) "Đảo vị trí bản dịch lên trên" else "Swap Translation to Top",
                subtitle = if (isVi) "Đưa dòng bản dịch lên dòng chính" else "Place translation on the primary row",
                checked = state.swapTranslation,
                enabled = enabled,
                onCheckedChange = { ColorLyricBridge.setBooleanPref(ColorLyricBridge.Keys.SWAP_TRANSLATION, it) }
            )
        }
    }

    HorizontalDivider(color = AquamorphicTheme.colors.cardBorder, thickness = 1.dp)

    CustomizeToggleRow(
        title = if (isVi) "Tô sáng từng chữ (Word-by-Word)" else "Word-by-Word Highlight",
        subtitle = if (isVi) "Chạy tiến độ mượt theo từng từ (TTML / QRC / YRC)" else "Smooth per-word progress highlight",
        checked = state.wordLyrics,
        enabled = enabled,
        onCheckedChange = { ColorLyricBridge.setBooleanPref(ColorLyricBridge.Keys.WORD_LYRICS, it) }
    )
    CustomizeToggleRow(
        title = if (isVi) "Hiệu ứng nâng chữ đang hát" else "Word Lift Animation",
        subtitle = if (isVi) "Nâng nhẹ từ đang phát theo phong cách Apple Music" else "Subtle Apple Music-style lift on active words",
        checked = state.wordLift,
        enabled = enabled && state.wordLyrics,
        onCheckedChange = { ColorLyricBridge.setBooleanPref(ColorLyricBridge.Keys.WORD_LIFT, it) }
    )
    CustomizeToggleRow(
        title = if (isVi) "Chữ đậm (Bold)" else "Bold Lyric Text",
        subtitle = if (isVi) "Tăng độ rõ nét trên thanh trạng thái" else "Improve legibility on status bar",
        checked = state.lyricBold,
        enabled = enabled,
        onCheckedChange = { ColorLyricBridge.setBooleanPref(ColorLyricBridge.Keys.LYRIC_BOLD, it) }
    )
    CustomizeToggleRow(
        title = if (isVi) "Chấm chờ Intro" else "Intro Countdown Dots",
        subtitle = if (isVi) "Hiển thị 3 chấm đếm ngược khi nhạc dạo đầu" else "Show animated dots during instrumental intros",
        checked = state.introDots,
        enabled = enabled,
        onCheckedChange = { ColorLyricBridge.setBooleanPref(ColorLyricBridge.Keys.INTRO_DOTS, it) }
    )
    CustomizeToggleRow(
        title = if (isVi) "Né camera đục lỗ" else "Camera Cutout Avoidance",
        subtitle = if (isVi) "Tự căn chỉnh chữ không bị che bởi camera trước" else "Avoid overlapping the front camera punch-hole",
        checked = state.cameraWordAvoidance,
        enabled = enabled,
        onCheckedChange = { ColorLyricBridge.setBooleanPref(ColorLyricBridge.Keys.CAMERA_WORD_AVOIDANCE, it) }
    )

    CustomizeChipSelector(
        label = if (isVi) "Căn lề lời bài hát" else "Lyric Alignment",
        options = listOf(
            "LEFT" to (if (isVi) "Căn trái" else "Left"),
            "CENTER" to (if (isVi) "Căn giữa" else "Center")
        ),
        selectedKey = state.lyricAlignment,
        enabled = enabled,
        onSelect = { ColorLyricBridge.setStringPref(ColorLyricBridge.Keys.LYRIC_ALIGNMENT, it) }
    )

    HorizontalDivider(color = AquamorphicTheme.colors.cardBorder, thickness = 1.dp)

    CustomizeSliderRow(
        label = if (isVi) "Cỡ chữ dòng 1" else "Primary Row Size",
        value = state.firstRowSize,
        valueLabel = "${state.firstRowSize} sp",
        range = 9..14,
        enabled = enabled,
        onValueChange = { ColorLyricBridge.setIntPref(ColorLyricBridge.Keys.FIRST_ROW_SIZE, it) }
    )
    CustomizeSliderRow(
        label = if (isVi) "Cỡ chữ dòng 2" else "Secondary Row Size",
        value = state.secondRowSize,
        valueLabel = "${state.secondRowSize} sp",
        range = 7..11,
        enabled = enabled && state.doubleLine,
        onValueChange = { ColorLyricBridge.setIntPref(ColorLyricBridge.Keys.SECOND_ROW_SIZE, it) }
    )
    CustomizeSliderRow(
        label = if (isVi) "Độ rộng Fluid Cloud" else "Capsule Width",
        value = state.islandWidth,
        valueLabel = "${state.islandWidth} dp",
        range = 156..202,
        enabled = enabled,
        onValueChange = { ColorLyricBridge.setIntPref(ColorLyricBridge.Keys.ISLAND_WIDTH, it) }
    )
    CustomizeSliderRow(
        label = if (isVi) "Độ lệch thời gian lời" else "Lyric Timing Offset",
        value = state.lyricDelayMs,
        valueLabel = "${if (state.lyricDelayMs > 0) "+" else ""}${state.lyricDelayMs} ms",
        range = -3000..3000,
        enabled = enabled,
        onValueChange = { ColorLyricBridge.setIntPref(ColorLyricBridge.Keys.LYRIC_DELAY, it) }
    )
}

@Composable
private fun EffectsSettingsSection(
    isVi: Boolean,
    enabled: Boolean,
    state: FluidLyricsUiState
) {
    CustomizeToggleRow(
        title = if (isVi) "Nền ảnh bìa mờ (Artwork)" else "Blurred Album Artwork",
        subtitle = if (isVi) "Đổ nền mờ từ ảnh bìa bài hát vào Fluid Cloud" else "Render blurred cover art behind capsule lyrics",
        checked = state.artwork,
        enabled = enabled,
        onCheckedChange = { ColorLyricBridge.setBooleanPref(ColorLyricBridge.Keys.ARTWORK, it) }
    )
    if (state.artwork) {
        CustomizeSliderRow(
            label = if (isVi) "Độ mờ ảnh bìa" else "Artwork Blur",
            value = state.artworkBlur,
            valueLabel = "${state.artworkBlur}",
            range = 0..10,
            enabled = enabled,
            onValueChange = { ColorLyricBridge.setIntPref(ColorLyricBridge.Keys.BLUR, it) }
        )
        CustomizeSliderRow(
            label = if (isVi) "Độ tối nền" else "Background Dim",
            value = state.artworkDim,
            valueLabel = "${state.artworkDim}%",
            range = 0..80,
            enabled = enabled,
            onValueChange = { ColorLyricBridge.setIntPref(ColorLyricBridge.Keys.ARTWORK_DIM, it) }
        )
    }

    HorizontalDivider(color = AquamorphicTheme.colors.cardBorder, thickness = 1.dp)

    CustomizeToggleRow(
        title = if (isVi) "Nhuộm màu chữ theo ảnh bìa" else "Dynamic Album Color Tint",
        subtitle = if (isVi) "Tự trích xuất bảng màu hài hòa từ ảnh bìa" else "Extract perceptual accent colors from cover art",
        checked = state.lyricTintEnabled,
        enabled = enabled,
        onCheckedChange = { ColorLyricBridge.setBooleanPref(ColorLyricBridge.Keys.LYRIC_TINT_ENABLED, it) }
    )
    if (state.lyricTintEnabled) {
        CustomizeChipSelector(
            label = if (isVi) "Chế độ phối màu" else "Tint Mode",
            options = listOf(
                "GRADIENT" to "Gradient",
                "OKLCH" to "OKLCH",
                "TEXTURE" to "Texture"
            ),
            selectedKey = state.lyricTintMode,
            enabled = enabled,
            onSelect = { ColorLyricBridge.setStringPref(ColorLyricBridge.Keys.LYRIC_TINT_MODE, it) }
        )
        CustomizeSliderRow(
            label = if (isVi) "Cường độ màu" else "Tint Strength",
            value = state.tintStrength,
            valueLabel = "${state.tintStrength}%",
            range = 25..100,
            enabled = enabled,
            onValueChange = { ColorLyricBridge.setIntPref(ColorLyricBridge.Keys.TINT_STRENGTH, it) }
        )
    }

    HorizontalDivider(color = AquamorphicTheme.colors.cardBorder, thickness = 1.dp)

    CustomizeToggleRow(
        title = if (isVi) "Hiện ảnh bìa thu nhỏ" else "Show Album Cover",
        subtitle = if (isVi) "Hiển thị biểu tượng ảnh bìa bên trái capsule" else "Display mini cover thumbnail on the left",
        checked = state.showCover,
        enabled = enabled,
        onCheckedChange = { ColorLyricBridge.setBooleanPref(ColorLyricBridge.Keys.SHOW_COVER, it) }
    )
    CustomizeToggleRow(
        title = if (isVi) "Hiện sóng nhạc" else "Show Audio Waveform",
        subtitle = if (isVi) "Hiển thị thanh sóng nhạc bên phải capsule" else "Display live waveform indicator on the right",
        checked = state.showWaveform,
        enabled = enabled,
        onCheckedChange = { ColorLyricBridge.setBooleanPref(ColorLyricBridge.Keys.SHOW_WAVEFORM, it) }
    )
    CustomizeToggleRow(
        title = if (isVi) "Viền tiến độ Capsule" else "Capsule Border Progress",
        subtitle = if (isVi) "Vẽ thanh tiến độ bài hát chạy quanh viền Fluid Cloud" else "Draw song progress glow along capsule border",
        checked = state.borderProgress,
        enabled = enabled,
        onCheckedChange = { ColorLyricBridge.setBooleanPref(ColorLyricBridge.Keys.BORDER_PROGRESS, it) }
    )
    if (state.borderProgress) {
        CustomizeToggleRow(
            title = if (isVi) "Viền theo màu ảnh bìa" else "Border Follows Album Tint",
            subtitle = if (isVi) "Đồng bộ màu viền với ảnh bìa bài hát" else "Match border color with cover palette",
            checked = state.borderProgressFollowTint,
            enabled = enabled,
            onCheckedChange = { ColorLyricBridge.setBooleanPref(ColorLyricBridge.Keys.BORDER_PROGRESS_FOLLOW_TINT, it) }
        )
        CustomizeSliderRow(
            label = if (isVi) "Độ sáng viền" else "Border Brightness",
            value = state.borderProgressBrightness,
            valueLabel = "${state.borderProgressBrightness}%",
            range = 0..100,
            enabled = enabled,
            onValueChange = { ColorLyricBridge.setIntPref(ColorLyricBridge.Keys.BORDER_PROGRESS_BRIGHTNESS, it) }
        )
    }

    HorizontalDivider(color = AquamorphicTheme.colors.cardBorder, thickness = 1.dp)

    CustomizeToggleRow(
        title = if (isVi) "Tăng sáng HDR lời bài hát" else "HDR Lyric Highlight",
        subtitle = if (isVi) "Tận dụng độ sáng HDR màn hình làm nổi bật lời đang hát" else "Boost active lyric luminance using display HDR headroom",
        checked = state.hdrLyricHighlight,
        enabled = enabled,
        onCheckedChange = { ColorLyricBridge.setBooleanPref(ColorLyricBridge.Keys.HDR_LYRIC_HIGHLIGHT, it) }
    )
    if (state.hdrLyricHighlight) {
        CustomizeSliderRow(
            label = if (isVi) "Cường độ HDR" else "HDR Brightness",
            value = state.hdrBrightness,
            valueLabel = "${state.hdrBrightness}%",
            range = 100..400,
            enabled = enabled,
            onValueChange = { ColorLyricBridge.setIntPref(ColorLyricBridge.Keys.HDR_LYRIC_BRIGHTNESS, it) }
        )
    }

    CustomizeToggleRow(
        title = if (isVi) "Lời bài hát trên màn hình chờ (AOD)" else "AOD Lyrics Overlay (ColorOS 16/17)",
        subtitle = if (isVi) "Hiển thị lời bài hát ngay trên Always-On Display" else "Show live lyrics on Always-On Display",
        checked = state.cos16AodLyrics,
        enabled = enabled,
        onCheckedChange = { ColorLyricBridge.setBooleanPref(ColorLyricBridge.Keys.COS16_AOD_LYRICS, it) }
    )
}

@Composable
private fun SourcesAndBehaviorSection(
    isVi: Boolean,
    enabled: Boolean,
    state: FluidLyricsUiState,
    onOpenPlayers: () -> Unit,
    onOpenSourceOrder: () -> Unit,
    onOpenAiConfig: () -> Unit,
    onResetDefaults: () -> Unit
) {
    val colors = AquamorphicTheme.colors
    CustomizeChipSelector(
        label = if (isVi) "Nguồn lấy lời bài hát" else "Lyrics Source Mode",
        options = listOf(
            "builtin" to (if (isVi) "Online sẵn" else "Built-in"),
            "super_lyric" to "SuperLyric",
            "lyric_info" to "LyricInfo",
            "lyricon" to "Lyricon"
        ),
        selectedKey = state.providerMode,
        enabled = true,
        onSelect = { ColorLyricBridge.setProviderMode(it) }
    )

    CustomizeActionRow(
        icon = Icons.Rounded.MusicNote,
        title = if (isVi) "Ứng dụng nghe nhạc áp dụng" else "Bound Music Players",
        subtitle = if (isVi) "Đã chọn ${state.boundPlayers.size} ứng dụng" else "${state.boundPlayers.size} player(s) selected",
        onClick = onOpenPlayers
    )

    CustomizeActionRow(
        icon = Icons.AutoMirrored.Rounded.Sort,
        title = if (isVi) "Thứ tự ưu tiên nguồn lời" else "Lyrics Source Priority",
        subtitle = "${state.enabledSources.size}/${state.allSources.size} · ${state.enabledSources.take(3).joinToString(" → ") { ColorLyricBridge.formatSourceNameEn(it) }}",
        onClick = onOpenSourceOrder
    )

    CustomizeToggleRow(
        title = if (isVi) "Tự tìm lời online dự phòng" else "Online Fallback for External Sources",
        subtitle = if (isVi) "Khi SuperLyric/Lyricon không có lời sẽ tự tìm trên mạng" else "Search online automatically if external source has no lyrics",
        checked = state.externalNetworkFallback,
        enabled = state.providerMode != "builtin",
        onCheckedChange = { ColorLyricBridge.setExternalNetworkFallback(it) }
    )

    HorizontalDivider(color = colors.cardBorder, thickness = 1.dp)

    CustomizeToggleRow(
        title = if (isVi) "Tự động dịch lời bài hát" else "Auto-Translate Lyrics",
        subtitle = if (state.aiReady) {
            if (isVi) "Đang dùng AI API: ${state.aiModel}" else "Using AI API: ${state.aiModel}"
        } else {
            if (isVi) "Mặc định dùng Google Translate miễn phí" else "Defaults to free Google Translate"
        },
        checked = state.autoTranslate,
        enabled = true,
        onCheckedChange = { ColorLyricBridge.setAutoTranslate(it) }
    )

    if (state.autoTranslate) {
        CustomizeChipSelector(
            label = if (isVi) "Ngôn ngữ dịch" else "Target Language",
            options = listOf(
                "vi" to "Tiếng Việt",
                "en" to "English",
                "auto" to (if (isVi) "Tự động" else "Auto")
            ),
            selectedKey = state.autoTranslateLang,
            enabled = true,
            onSelect = { ColorLyricBridge.setAutoTranslate(true, it) }
        )
        CustomizeActionRow(
            icon = Icons.Rounded.Key,
            title = if (isVi) "Cấu hình API dịch AI (DeepSeek / OpenAI)" else "AI Translation API Config",
            subtitle = if (state.aiReady) "${state.aiModel} · ${state.aiBaseUrl.removePrefix("https://")}"
            else (if (isVi) "Đang dùng Google Translate miễn phí" else "Using free Google Translate"),
            onClick = onOpenAiConfig
        )
    }

    HorizontalDivider(color = colors.cardBorder, thickness = 1.dp)

    CustomizeChipSelector(
        label = if (isVi) "Hiệu ứng chuyển dòng" else "Line Transition Motion",
        options = listOf(
            "UP" to (if (isVi) "Trượt lên" else "Slide Up"),
            "FADE" to (if (isVi) "Mờ dần" else "Fade"),
            "NONE" to (if (isVi) "Tắt" else "None")
        ),
        selectedKey = state.lineMotion,
        enabled = enabled,
        onSelect = { ColorLyricBridge.setStringPref(ColorLyricBridge.Keys.MOTION, it) }
    )

    CustomizeChipSelector(
        label = if (isVi) "Khi bài hát không có lời" else "When No Lyrics Found",
        options = listOf(
            "TRACK" to (if (isVi) "Tên bài" else "Track Info"),
            "NATIVE" to (if (isVi) "Về gốc" else "Native"),
            "EMPTY" to (if (isVi) "Trống" else "Empty")
        ),
        selectedKey = state.noLyricsMode,
        enabled = enabled,
        onSelect = { ColorLyricBridge.setStringPref(ColorLyricBridge.Keys.NO_LYRICS, it) }
    )

    CustomizeChipSelector(
        label = if (isVi) "Khi tạm dừng phát nhạc" else "When Playback Paused",
        options = listOf(
            "KEEP_CURRENT" to (if (isVi) "Giữ câu hiện tại" else "Keep Current"),
            "RESTORE_NATIVE" to (if (isVi) "Về giao diện gốc" else "Restore Native")
        ),
        selectedKey = state.pauseBehavior,
        enabled = enabled,
        onSelect = { ColorLyricBridge.setStringPref(ColorLyricBridge.Keys.PAUSE_BEHAVIOR, it) }
    )

    Spacer(modifier = Modifier.height(4.dp))

    OutlinedButton(
        onClick = onResetDefaults,
        enabled = enabled,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, colors.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
    ) {
        Text(
            text = if (isVi) "Khôi phục cài đặt mặc định" else "Reset Lyrics Settings to Default",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.textPrimary,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun CustomizeActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val colors = AquamorphicTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.secondarySurface.copy(alpha = 0.72f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(colors.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(17.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(18.dp)
        )
    }
}

private fun formatDurationMmSs(durationMs: Long): String {
    if (durationMs <= 0L) return ""
    val totalSec = durationMs / 1000L
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format("%d:%02d", min, sec)
}

@Composable
private fun CandidateArtworkThumb(artworkUrl: String) {
    val colors = AquamorphicTheme.colors
    var bitmap by remember(artworkUrl) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(artworkUrl) {
        if (artworkUrl.isNotBlank()) {
            bitmap = ColorLyricBridge.loadArtworkThumbnail(artworkUrl)
        }
    }

    Box(
        modifier = Modifier
            .size(46.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.linearGradient(
                    listOf(colors.primary.copy(alpha = 0.20f), colors.primaryContainer)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        val loaded = bitmap
        if (loaded != null && !loaded.isRecycled) {
            Image(
                bitmap = loaded.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ManualLyricsSearchBottomSheet(
    isVi: Boolean,
    state: FluidLyricsUiState,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = AquamorphicTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val nowPlayingQuery = remember(state.nowPlayingTitle, state.nowPlayingArtist) {
        listOf(state.nowPlayingTitle, state.nowPlayingArtist).filter { it.isNotBlank() }.joinToString(" ")
    }
    var query by rememberSaveable { mutableStateOf(nowPlayingQuery) }
    var userEdited by remember { mutableStateOf(false) }
    var applyingId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        ColorLyricBridge.requestNowPlayingSnapshot()
    }
    LaunchedEffect(nowPlayingQuery) {
        if (!userEdited && nowPlayingQuery.isNotBlank()) {
            query = nowPlayingQuery
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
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
            Text(
                text = if (isVi) "Tìm lời bài hát thủ công" else "Manual Lyrics Search",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )

            if (state.nowPlayingTitle.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.primaryContainer.copy(alpha = 0.55f))
                        .clickable {
                            query = nowPlayingQuery
                            userEdited = false
                            ColorLyricBridge.searchLyricsManually(nowPlayingQuery)
                        }
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = colors.primary, modifier = Modifier.size(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = (if (isVi) "Đang phát: " else "Now playing: ") + state.nowPlayingTitle,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (state.nowPlayingArtist.isNotBlank()) {
                            Text(
                                text = state.nowPlayingArtist,
                                fontSize = 11.sp,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Text(
                        text = if (isVi) "Tìm ngay" else "Search",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.primary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = {
                        query = it
                        userEdited = true
                    },
                    placeholder = {
                        Text(if (isVi) "Tên bài hát, ca sĩ..." else "Song title, artist...", fontSize = 13.sp)
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = { ColorLyricBridge.searchLyricsManually(query) },
                    enabled = query.isNotBlank() && !state.isSearchingManualLyrics,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    if (state.isSearchingManualLyrics) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                    } else {
                        Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            }

            if (state.manualSearchResults.isEmpty() && !state.isSearchingManualLyrics) {
                Text(
                    text = if (isVi) "Nhập tên bài hát rồi bấm tìm kiếm. Chạm vào kết quả để gắn lời cho bài đang phát."
                    else "Enter a song name and search. Tap any result to bind lyrics to the active track.",
                    fontSize = 12.sp,
                    color = colors.textSecondary
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 390.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(state.manualSearchResults, key = { "${it.source}_${it.id}" }) { cand: ManualLyricCandidate ->
                        val isApplying = applyingId == "${cand.source}_${cand.id}"
                        val durText = formatDurationMmSs(cand.durationMs)
                        val metaLine = listOf(cand.artist, cand.album, durText)
                            .filter { it.isNotBlank() }
                            .joinToString(" · ")

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.secondarySurface)
                                .clickable(enabled = applyingId == null) {
                                    applyingId = "${cand.source}_${cand.id}"
                                    ColorLyricBridge.applyManualCandidate(cand) { ok ->
                                        applyingId = null
                                        onShowMessage(
                                            if (ok) {
                                                if (isVi) "Đã gắn lời bài hát: ${cand.title}" else "Applied lyrics: ${cand.title}"
                                            } else {
                                                if (isVi) "Bản ghi này không có lời đồng bộ." else "No synced lyrics available for this entry."
                                            }
                                        )
                                        if (ok) onDismiss()
                                    }
                                }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CandidateArtworkThumb(cand.artworkUrl)

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = cand.title,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (metaLine.isNotBlank()) {
                                    Text(
                                        text = metaLine,
                                        fontSize = 11.sp,
                                        color = colors.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Surface(shape = RoundedCornerShape(50), color = colors.primaryContainer) {
                                    Text(
                                        text = ColorLyricBridge.formatSourceNameEn(cand.source),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.primary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            if (isApplying) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = colors.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LyricsSourceOrderBottomSheet(
    isVi: Boolean,
    enabledSources: List<String>,
    allSources: List<String>,
    onDismiss: () -> Unit
) {
    val colors = AquamorphicTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val orderedDisplay = remember(enabledSources, allSources) {
        enabledSources + allSources.filterNot { it in enabledSources }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = colors.cardSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isVi) "Thứ tự ưu tiên nguồn lời" else "Lyrics Source Priority Order",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )
            Text(
                text = if (isVi) "Tick chọn các nguồn muốn dùng và nhấn mũi tên để thay đổi thứ tự ưu tiên."
                else "Enable sources and use arrows to arrange their search priority.",
                fontSize = 12.sp,
                color = colors.textSecondary
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(orderedDisplay, key = { it }) { srcId ->
                    val isEnabled = srcId in enabledSources
                    val rank = enabledSources.indexOf(srcId)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isEnabled) colors.primaryContainer.copy(alpha = 0.45f) else colors.secondarySurface)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = isEnabled,
                            onCheckedChange = { ColorLyricBridge.toggleLyricsSource(srcId, it) },
                            colors = CheckboxDefaults.colors(checkedColor = colors.primary)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = ColorLyricBridge.formatSourceNameEn(srcId),
                                fontSize = 14.sp,
                                fontWeight = if (isEnabled) FontWeight.Bold else FontWeight.Medium,
                                color = colors.textPrimary
                            )
                            Text(
                                text = if (isEnabled) (if (isVi) "Ưu tiên #${rank + 1}" else "Priority #${rank + 1}")
                                else (if (isVi) "Đang tắt" else "Disabled"),
                                fontSize = 11.sp,
                                color = if (isEnabled) colors.primary else colors.textSecondary
                            )
                        }
                        if (isEnabled) {
                            IconButton(
                                onClick = { ColorLyricBridge.moveLyricsSource(srcId, -1) },
                                enabled = rank > 0,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = { ColorLyricBridge.moveLyricsSource(srcId, +1) },
                                enabled = rank < enabledSources.lastIndex,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AiTranslationConfigBottomSheet(
    isVi: Boolean,
    state: FluidLyricsUiState,
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = AquamorphicTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var baseUrl by rememberSaveable(state.aiBaseUrl) { mutableStateOf(state.aiBaseUrl) }
    var apiKey by rememberSaveable(state.aiApiKey) { mutableStateOf(state.aiApiKey) }
    var model by rememberSaveable(state.aiModel) { mutableStateOf(state.aiModel) }
    var prompt by rememberSaveable(state.aiPrompt) { mutableStateOf(state.aiPrompt) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = colors.cardSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (isVi) "Cấu hình API dịch AI" else "AI Translation API Config",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )
            Text(
                text = if (isVi) {
                    "Hỗ trợ DeepSeek và mọi API tương thích chuẩn OpenAI (/chat/completions). Nếu bỏ trống API Key, app sẽ dùng Google Translate miễn phí."
                } else {
                    "Supports DeepSeek and any OpenAI-compatible (/chat/completions) endpoint. Leave API Key empty to use free Google Translate."
                },
                fontSize = 12.sp,
                color = colors.textSecondary,
                lineHeight = 17.sp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val presets = listOf(
                    Triple("DeepSeek", "https://api.deepseek.com", "deepseek-chat"),
                    Triple("OpenAI", "https://api.openai.com/v1", "gpt-4o-mini"),
                    Triple("OpenRouter", "https://openrouter.ai/api/v1", "google/gemini-2.5-flash")
                )
                presets.forEach { (name, url, mdl) ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colors.primaryContainer,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                baseUrl = url
                                model = mdl
                            }
                    ) {
                        Text(
                            text = name,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.primary,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp)
                        )
                    }
                }
            }

            OutlinedTextField(
                value = baseUrl,
                onValueChange = { baseUrl = it },
                label = { Text("API Base URL (HTTPS)", fontSize = 12.sp) },
                placeholder = { Text("https://api.deepseek.com", fontSize = 12.sp) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = apiKey,
                onValueChange = { apiKey = it },
                label = { Text("API Key", fontSize = 12.sp) },
                placeholder = { Text("sk-...", fontSize = 12.sp) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = model,
                onValueChange = { model = it },
                label = { Text("Model", fontSize = 12.sp) },
                placeholder = { Text("deepseek-chat", fontSize = 12.sp) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                label = { Text(if (isVi) "System Prompt tùy chỉnh (tùy chọn)" else "Custom Prompt (optional)", fontSize = 12.sp) },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        ColorLyricBridge.clearAiTranslationConfig()
                        onShowMessage(
                            if (isVi) "Đã xóa AI API — chuyển về Google Translate miễn phí."
                            else "Cleared AI API — switched back to free Google Translate."
                        )
                        onDismiss()
                    },
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, colors.cardBorder),
                    modifier = Modifier
                        .weight(0.95f)
                        .height(48.dp)
                ) {
                    Text(
                        text = if (isVi) "Dùng Google" else "Use Google",
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                Button(
                    onClick = {
                        ColorLyricBridge.saveAiTranslationConfig(baseUrl, apiKey, model, prompt)
                        onShowMessage(
                            if (isVi) "Đã lưu cấu hình AI dịch lời ($model)."
                            else "Saved AI translation config ($model)."
                        )
                        onDismiss()
                    },
                    enabled = baseUrl.startsWith("https://", ignoreCase = true) && apiKey.isNotBlank() && model.isNotBlank(),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.primary, contentColor = Color.White),
                    modifier = Modifier
                        .weight(1.35f)
                        .height(48.dp)
                ) {
                    Text(
                        text = if (isVi) "Lưu cấu hình AI" else "Save AI Config",
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MusicPlayersBottomSheet(
    isVi: Boolean,
    state: FluidLyricsUiState,
    onDismiss: () -> Unit
) {
    val colors = AquamorphicTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var filter by rememberSaveable { mutableStateOf("") }
    val filtered = remember(state.installedPlayers, filter) {
        val q = filter.trim().lowercase()
        if (q.isBlank()) state.installedPlayers
        else state.installedPlayers.filter {
            it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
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
            Text(
                text = if (isVi) "Ứng dụng nghe nhạc áp dụng" else "Bound Music Players",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )
            Text(
                text = if (isVi) "Chọn các ứng dụng nghe nhạc để hệ thống tự tìm lời và cho phép gắn lời thủ công."
                else "Select music apps to enable automatic lyrics fetching and manual lyrics binding.",
                fontSize = 12.sp,
                color = colors.textSecondary
            )

            OutlinedTextField(
                value = filter,
                onValueChange = { filter = it },
                placeholder = { Text(if (isVi) "Tìm ứng dụng (YouTube Music, Spotify, Zing MP3...)" else "Search apps (YouTube Music, Spotify...)", fontSize = 12.sp) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (state.installedPlayers.isEmpty()) {
                        CircularProgressIndicator(color = colors.primary)
                    } else {
                        Text(
                            text = if (isVi) "Không tìm thấy ứng dụng phù hợp." else "No matching apps found.",
                            fontSize = 13.sp,
                            color = colors.textSecondary
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered, key = { it.packageName }) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (item.isBound) colors.primaryContainer.copy(alpha = 0.45f) else colors.secondarySurface)
                                .clickable { ColorLyricBridge.toggleBoundPlayer(item.packageName, !item.isBound) }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = item.isBound,
                                onCheckedChange = { ColorLyricBridge.toggleBoundPlayer(item.packageName, it) },
                                colors = CheckboxDefaults.colors(checkedColor = colors.primary)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.label,
                                    fontSize = 14.sp,
                                    fontWeight = if (item.isBound) FontWeight.Bold else FontWeight.Medium,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.packageName,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomizeToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = AquamorphicTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) colors.textPrimary else colors.textSecondary
            )
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = colors.textSecondary,
                lineHeight = 14.sp
            )
        }
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = colors.primary
            )
        )
    }
}

@Composable
private fun CustomizeChipSelector(
    label: String,
    options: List<Pair<String, String>>,
    selectedKey: String,
    enabled: Boolean,
    onSelect: (String) -> Unit
) {
    val colors = AquamorphicTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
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
            options.forEach { (key, title) ->
                val selected = selectedKey.equals(key, ignoreCase = true)
                val bg by animateColorAsState(
                    if (selected) colors.cardSurface else Color.Transparent,
                    label = "chip_bg"
                )
                val txt by animateColorAsState(
                    if (selected) colors.primary else colors.textSecondary,
                    label = "chip_txt"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(50))
                        .background(bg)
                        .clickable(enabled = enabled) { onSelect(key) }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        fontSize = 11.sp,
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
}

@Composable
private fun CustomizeSliderRow(
    label: String,
    value: Int,
    valueLabel: String,
    range: IntRange,
    enabled: Boolean,
    onValueChange: (Int) -> Unit
) {
    val colors = AquamorphicTheme.colors
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = if (enabled) colors.textPrimary else colors.textSecondary
            )
            Text(
                text = valueLabel,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                color = colors.primary
            )
        }
        Slider(
            value = value.toFloat().coerceIn(range.first.toFloat(), range.last.toFloat()),
            onValueChange = { onValueChange(it.roundToInt()) },
            valueRange = range.first.toFloat()..range.last.toFloat(),
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = colors.primary,
                activeTrackColor = colors.primary,
                inactiveTrackColor = colors.secondarySurface
            )
        )
    }
}
