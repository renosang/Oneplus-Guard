package com.oneplusguard.app.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.highcapable.yukihookapi.YukiHook
import com.luckyzyx.luckytool.ui.compose.FunctionPageData
import com.luckyzyx.luckytool.ui.compose.SearchEntry
import com.luckyzyx.luckytool.ui.compose.TreeRow
import com.luckyzyx.luckytool.ui.compose.categoryBadges
import com.luckyzyx.luckytool.ui.compose.components.ScrollTarget
import com.luckyzyx.luckytool.ui.compose.components.TopBarOverflowItem
import com.luckyzyx.luckytool.ui.compose.components.TopBarOverflowMenu
import com.luckyzyx.luckytool.ui.compose.components.rememberAppIconPainter
import com.luckyzyx.luckytool.ui.compose.pageTitle
import com.luckyzyx.luckytool.ui.compose.scopes.ScopePageContent
import com.luckyzyx.luckytool.ui.compose.scopes.ScopePageRegistry
import com.luckyzyx.luckytool.ui.service.XposedServiceBridge
import com.luckyzyx.luckytool.ui.theme.LocalUiMode
import com.luckyzyx.luckytool.ui.theme.UiMode
import com.luckyzyx.luckytool.utils.AppIconCache
import com.luckyzyx.luckytool.utils.ModulePrefs
import com.luckyzyx.luckytool.utils.PrefState
import com.luckyzyx.luckytool.utils.sendPrefsValue
import com.oneplusguard.app.data.AppLanguage
import com.oneplusguard.app.ui.theme.AquamorphicTheme
import com.topjohnwu.superuser.Shell
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class TweaksNavEntry(
    val pageKey: String,
    val titleOverride: String? = null,
    val scrollTarget: ScrollTarget? = null,
)

private enum class TweakCategory(val labelVi: String, val labelEn: String) {
    ALL("Tất cả", "All"),
    SYSTEM("Hệ thống", "System"),
    SYSTEMUI("SystemUI", "SystemUI"),
    LAUNCHER("Launcher", "Launcher"),
    APPS("Ứng dụng", "ColorOS Apps"),
    TOOLS("Công cụ", "Tools"),
}

private val systemPageKeys = setOf(
    "android_related", "corepatch", "sound", "dialog", "application", "miscellaneous"
)
private val systemUiPageKeys = setOf(
    "statusbar", "statusbar_clock", "statusbar_icon", "statusbar_icon_order",
    "statusbar_network_speed", "statusbar_battery", "statusbar_control_center",
    "statusbar_tiles", "statusbar_notify", "statusbar_notify_removal",
    "statusbar_layout", "aod", "lock_screen", "fingerprint"
)
private val launcherPageKeys = setOf("launcher", "launcher_backup")
private val specialToolKeys = setOf(
    "force_fps", "dark_mode", "multi_app", "zoom_window", "memc_config",
    "extra_dim", "app_permission", "quick_entry", "battery_info",
    "hide_app_intent", "extractOTAFragment"
)

private fun classifyPage(pageKey: String): TweakCategory = when (pageKey) {
    in systemPageKeys -> TweakCategory.SYSTEM
    in systemUiPageKeys -> TweakCategory.SYSTEMUI
    in launcherPageKeys -> TweakCategory.LAUNCHER
    in specialToolKeys -> TweakCategory.TOOLS
    else -> TweakCategory.APPS
}

/**
 * Full ColorOS 17 Aquamorphic Tweaks Hub hosting all 65+ LuckyTool-Reborn pages & 342 hooks
 * cleanly inside the viewport above OnePlus Guard's FloatingNavBar.
 */
@Composable
fun AquamorphicTweaksHub(
    language: AppLanguage,
    isRooted: Boolean,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val baseContext = LocalContext.current
    val context = remember(baseContext, language) {
        val targetLocale = if (language == AppLanguage.VI) java.util.Locale("vi", "VN") else java.util.Locale.ENGLISH
        val config = android.content.res.Configuration(baseContext.resources.configuration).apply {
            setLocale(targetLocale)
        }
        baseContext.createConfigurationContext(config)
    }
    val colors = AquamorphicTheme.colors
    val isVi = language == AppLanguage.VI
    val coroutineScope = rememberCoroutineScope()

    val isModuleActive by XposedServiceBridge.isModuleActive.collectAsStateWithLifecycle()
    val snapshot by FunctionPageData.snapshot.collectAsStateWithLifecycle()

    val iconSizePx = with(androidx.compose.ui.platform.LocalDensity.current) { 38.dp.roundToPx() }
    LaunchedEffect(context, language) {
        FunctionPageData.revalidate(context, iconSizePx)
    }

    val navStack = remember { mutableStateListOf<TweaksNavEntry>() }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategoryIdx by rememberSaveable { mutableIntStateOf(0) }
    var showQuickRestartMenu by remember { mutableStateOf(false) }

    val activeEntry = navStack.lastOrNull()
    BackHandler(enabled = activeEntry != null) {
        if (navStack.isNotEmpty()) navStack.removeAt(navStack.lastIndex)
    }

    fun restartPackage(pkg: String, label: String) {
        if (!isRooted) {
            onShowMessage(if (isVi) "Cần quyền Root để khởi động lại $label" else "Root required to restart $label")
            return
        }
        coroutineScope.launch {
            val ok = withContext(Dispatchers.IO) {
                val cmd = if (pkg == "com.android.systemui") {
                    "killall com.android.systemui || pkill -f com.android.systemui"
                } else {
                    "am force-stop '$pkg'"
                }
                Shell.cmd(cmd).exec().isSuccess
            }
            onShowMessage(
                if (ok) {
                    if (isVi) "Đã khởi động lại $label" else "Restarted $label"
                } else {
                    if (isVi) "Không thể khởi động lại $label" else "Failed to restart $label"
                }
            )
        }
    }

    CompositionLocalProvider(LocalContext provides context, LocalUiMode provides UiMode.Material) {
        if (activeEntry != null) {
            val resolvedKey = ScopePageRegistry.pageTargetMap[activeEntry.pageKey] ?: activeEntry.pageKey
            val spec = ScopePageRegistry[resolvedKey]
            if (spec == null) {
                LaunchedEffect(activeEntry) {
                    if (navStack.isNotEmpty()) navStack.removeAt(navStack.lastIndex)
                }
                return@CompositionLocalProvider
            }

            val pageState = remember(spec.prefsName, baseContext) {
                PrefState.of(baseContext.applicationContext, spec.prefsName)
            }
            val title = activeEntry.titleOverride ?: remember(spec.pageKey, context, language) {
                pageTitle(context, spec)
            }

            Column(
                modifier = modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Pinned Aquamorphic Sub-Page Header
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.cardSurface,
                    border = BorderStroke(1.dp, colors.cardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = colors.secondarySurface,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .clickable {
                                    if (navStack.isNotEmpty()) navStack.removeAt(navStack.lastIndex)
                                }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = null,
                                    tint = colors.textPrimary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val targetPkg = spec.displayPackName ?: spec.packName
                            if (targetPkg.isNotBlank()) {
                                Text(
                                    text = targetPkg,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    color = colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        if (spec.restartEnabled && spec.packName.isNotBlank() && spec.packName != "android") {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isRooted) colors.primaryContainer else colors.secondarySurface,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable(enabled = isRooted) {
                                        restartPackage(spec.packName, title)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.RestartAlt,
                                        contentDescription = null,
                                        tint = if (isRooted) colors.primary else colors.textSecondary,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = if (isVi) "Khởi động lại" else "Restart",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isRooted) colors.primary else colors.textSecondary,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }

                        val handler = spec.actionHandler
                        if (spec.topActions.isNotEmpty() && handler != null) {
                            val items = spec.topActions.map { act ->
                                TopBarOverflowItem(
                                    label = context.getString(act.labelRes),
                                    onClick = { handler.invoke(act.key) }
                                )
                            }
                            TopBarOverflowMenu(items = items, contentDescription = null)
                        }
                    }
                }

                // Sub-Page Body pinned above FloatingNavBar
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    ScopePageContent(
                        spec = spec,
                        state = pageState,
                        modifier = Modifier.fillMaxSize(),
                        sendValue = { key, value ->
                            val targetPkg = spec.packName.ifBlank { "system" }
                            runCatching { baseContext.sendPrefsValue(targetPkg, key, value) }
                        },
                        scrollTarget = activeEntry.scrollTarget,
                        onNavigate = { targetKey, targetTitle ->
                            val nextKey = ScopePageRegistry.pageTargetMap[targetKey] ?: targetKey
                            if (ScopePageRegistry[nextKey] != null) {
                                navStack.add(TweaksNavEntry(pageKey = nextKey, titleOverride = targetTitle))
                            }
                        },
                    )
                }
            }
        } else {
            // HUB ROOT VIEW (pinned above FloatingNavBar)
            val statusColor = if (isModuleActive) colors.success else colors.warning
            val scopeCount = remember(isModuleActive) {
                XposedServiceBridge.activeScopePackages().size
            }
            val apiVer = remember(isModuleActive) {
                XposedServiceBridge.frameworkApiVersion.takeIf { it > 0 }
                    ?: runCatching { YukiHook.Status.Executor.apiVersion }.getOrDefault(0)
            }
            val hasRemotePrefs = remember(isModuleActive) {
                XposedServiceBridge.preferences(ModulePrefs) != null
            }
            val statusLabel = if (isModuleActive) {
                val prefsBadge = if (hasRemotePrefs) "RemotePrefs ✓" else "Local ⚠"
                "LSPosed API $apiVer · $scopeCount scopes · $prefsBadge"
            } else {
                if (isVi) "Chưa kích hoạt trong LSPosed" else "Inactive in LSPosed"
            }

            Column(
                modifier = modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // 1. Pinned Compact Control & Global Search Card
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = colors.cardSurface,
                    border = BorderStroke(1.dp, if (isModuleActive) colors.highlightBorder else colors.cardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = statusColor.copy(alpha = 0.12f),
                                modifier = Modifier.weight(1f, fill = false),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(statusColor)
                                    )
                                    Text(
                                        text = statusLabel,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = statusColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            Box {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (isRooted) colors.primaryContainer else colors.secondarySurface,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable(enabled = isRooted) { showQuickRestartMenu = true }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.RestartAlt,
                                            contentDescription = null,
                                            tint = if (isRooted) colors.primary else colors.textSecondary,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = if (isVi) "Khởi động lại" else "Restart",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isRooted) colors.primary else colors.textSecondary,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }

                                DropdownMenu(
                                    expanded = showQuickRestartMenu,
                                    onDismissRequest = { showQuickRestartMenu = false },
                                    containerColor = colors.cardSurface,
                                ) {
                                    listOf(
                                        "com.android.systemui" to "SystemUI",
                                        "com.android.launcher" to "Launcher",
                                        "com.android.settings" to "Settings",
                                        "com.android.packageinstaller" to "Package Installer",
                                        "com.oplus.ota" to "Software Update (OTA)",
                                    ).forEach { (pkg, name) ->
                                        DropdownMenuItem(
                                            text = { Text(name, color = colors.textPrimary, fontSize = 13.sp) },
                                            onClick = {
                                                showQuickRestartMenu = false
                                                restartPackage(pkg, name)
                                            },
                                        )
                                    }
                                }
                            }
                        }

                        // Instant Search Pill across ALL 300+ switches & 65+ pages
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = colors.secondarySurface,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(17.dp),
                                )
                                Box(modifier = Modifier.weight(1f)) {
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            text = if (isVi) "Tìm nhanh trong 300+ tùy biến ColorOS..." else "Search 300+ ColorOS tweaks...",
                                            fontSize = 13.sp,
                                            color = colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    BasicTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        singleLine = true,
                                        textStyle = TextStyle(
                                            color = colors.textPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                        ),
                                        cursorBrush = SolidColor(colors.primary),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                                if (searchQuery.isNotEmpty()) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = null,
                                        tint = colors.textSecondary,
                                        modifier = Modifier
                                            .size(17.dp)
                                            .clickable { searchQuery = "" },
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Category Filter Pills (hidden while typing search query)
                if (searchQuery.isBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        TweakCategory.entries.forEachIndexed { idx, cat ->
                            val selected = selectedCategoryIdx == idx
                            val bg by animateColorAsState(
                                if (selected) colors.primary else colors.cardSurface,
                                label = "cat_bg_$idx",
                            )
                            val txt by animateColorAsState(
                                if (selected) Color.White else colors.textSecondary,
                                label = "cat_txt_$idx",
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = bg,
                                border = if (selected) null else BorderStroke(1.dp, colors.cardBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable { selectedCategoryIdx = idx },
                            ) {
                                Text(
                                    text = if (isVi) cat.labelVi else cat.labelEn,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = txt,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                )
                            }
                        }
                    }
                }

                // 3. Scrollable Content Area (pinned cleanly above FloatingNavBar)
                val snap = snapshot
                if (snap == null) {
                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = colors.primary)
                    }
                } else if (searchQuery.isNotBlank()) {
                    val q = searchQuery.trim().lowercase()
                    val hits = remember(snap, q) {
                        snap.searchEntries.filter { entry ->
                            entry.item.title?.lowercase()?.contains(q) == true ||
                                entry.item.summary?.lowercase()?.contains(q) == true ||
                                entry.pageTitle.lowercase().contains(q) ||
                                entry.item.key.lowercase().contains(q)
                        }.take(80)
                    }

                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (hits.isEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(22.dp),
                                    color = colors.cardSurface,
                                    border = BorderStroke(1.dp, colors.cardBorder),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = if (isVi) "Không tìm thấy tùy biến phù hợp." else "No matching tweaks found.",
                                        fontSize = 13.sp,
                                        color = colors.textSecondary,
                                        modifier = Modifier.padding(18.dp),
                                    )
                                }
                            }
                        } else {
                            items(hits, key = { "${it.pageKey}_${it.item.key}_${it.item.slot}" }) { hit ->
                                SearchResultCard(
                                    entry = hit,
                                    onClick = {
                                        val targetPage = hit.item.pageTarget ?: hit.pageKey
                                        val scroll = if (hit.item.pageTarget == null) {
                                            ScrollTarget(hit.item.key, hit.item.slot)
                                        } else null
                                        navStack.add(
                                            TweaksNavEntry(
                                                pageKey = targetPage,
                                                titleOverride = if (hit.item.pageTarget != null) hit.item.title else hit.pageTitle,
                                                scrollTarget = scroll,
                                            )
                                        )
                                    },
                                )
                            }
                        }
                    }
                } else {
                    val selectedCat = TweakCategory.entries.getOrElse(selectedCategoryIdx) { TweakCategory.ALL }
                    val filteredRows = remember(snap, selectedCat) {
                        if (selectedCat == TweakCategory.ALL) snap.rows
                        else snap.rows.filter { classifyPage(it.pageKey) == selectedCat }
                    }

                    LazyColumn(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        contentPadding = PaddingValues(bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(filteredRows, key = { it.pageKey }) { row ->
                            TweakModuleCard(
                                row = row,
                                onClick = {
                                    navStack.add(
                                        TweaksNavEntry(
                                            pageKey = row.pageKey,
                                            titleOverride = row.title,
                                        )
                                    )
                                },
                            )
                        }
                        item(key = "gpl_credit_footer") {
                            Text(
                                text = if (isVi) {
                                    "Tích hợp từ LuckyTool-Reborn (luckyzyx / Zechariah0825) · GNU GPL-3.0"
                                } else {
                                    "Powered by LuckyTool-Reborn (luckyzyx / Zechariah0825) · GNU GPL-3.0"
                                },
                                fontSize = 11.sp,
                                color = colors.textSecondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TweakModuleCard(
    row: TreeRow,
    onClick: () -> Unit,
) {
    val colors = AquamorphicTheme.colors
    val context = LocalContext.current
    val badge = categoryBadges[row.pageKey]
    val iconSizePx = with(androidx.compose.ui.platform.LocalDensity.current) { 38.dp.roundToPx() }
    val appIconBitmap = row.packName?.let { pkg ->
        AppIconCache.state(context, pkg, iconSizePx).value
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.cardSurface,
        border = BorderStroke(1.dp, colors.cardBorder),
        shadowElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (badge != null) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(badge.color.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = badge.icon,
                        contentDescription = null,
                        tint = badge.color,
                        modifier = Modifier.size(20.dp),
                    )
                }
            } else if (appIconBitmap != null) {
                Image(
                    bitmap = appIconBitmap,
                    contentDescription = null,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(11.dp)),
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = row.title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!row.summary.isNullOrBlank()) {
                    Text(
                        text = row.summary,
                        fontSize = 11.sp,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun SearchResultCard(
    entry: SearchEntry,
    onClick: () -> Unit,
) {
    val colors = AquamorphicTheme.colors
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.cardSurface,
        border = BorderStroke(1.dp, colors.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = entry.item.title.orEmpty(),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!entry.item.summary.isNullOrBlank()) {
                    Text(
                        text = entry.item.summary,
                        fontSize = 11.sp,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.primaryContainer,
                ) {
                    Text(
                        text = entry.pageTitle,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
