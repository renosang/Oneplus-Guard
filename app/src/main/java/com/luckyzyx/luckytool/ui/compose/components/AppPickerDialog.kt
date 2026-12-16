package com.luckyzyx.luckytool.ui.compose.components

import android.content.pm.ApplicationInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckyzyx.luckytool.data.AppInfo
import com.oneplusguard.app.R
import com.oneplusguard.app.ui.theme.AquamorphicTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

enum class AppSortMode(@StringRes val labelRes: Int) {
    Name(R.string.appinfo_app_name),
    Package(R.string.appinfo_package_name),
    Size(R.string.appinfo_app_size),
    InstallTime(R.string.appinfo_install_time),
    LastInstallTime(R.string.appinfo_last_updated_time),
    Target(R.string.appinfo_target_sdk),
}

@Composable
fun rememberAppIconPainter(icon: Drawable?): Painter? {
    val density = LocalDensity.current.density
    return remember(icon, density) {
        icon?.let { drawable ->
            val bitmap = (drawable as? BitmapDrawable)?.bitmap ?: run {
                val fallback = (48f * density).roundToInt().coerceAtLeast(1)
                val width = drawable.intrinsicWidth.takeIf { it > 0 } ?: fallback
                val height = drawable.intrinsicHeight.takeIf { it > 0 } ?: fallback
                Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also { bmp ->
                    val canvas = Canvas(bmp)
                    drawable.setBounds(0, 0, canvas.width, canvas.height)
                    drawable.draw(canvas)
                }
            }
            BitmapPainter(bitmap.asImageBitmap())
        }
    }
}

@Composable
fun AppPickerDialog(
    title: String,
    multiMode: Boolean = false,
    showSystemApps: Boolean = false,
    enabledList: Set<String> = emptySet(),
    onDismiss: () -> Unit,
    onConfirm: (List<AppInfo>) -> Unit,
) {
    val context = LocalContext.current
    val c = AquamorphicTheme.colors
    var allApps by remember { mutableStateOf<List<AppInfo>?>(null) }
    var query by remember { mutableStateOf("") }
    var selected by remember(enabledList) { mutableStateOf(enabledList) }

    LaunchedEffect(showSystemApps) {
        allApps = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val installed = runCatching { pm.getInstalledPackages(0) }.getOrDefault(emptyList())
            installed.mapNotNull { pkg ->
                val appInfo = pkg.applicationInfo ?: return@mapNotNull null
                val isSys = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                if (!showSystemApps && isSys) return@mapNotNull null
                val apkSize = runCatching { File(appInfo.sourceDir).length() }.getOrDefault(0L)
                AppInfo(
                    name = appInfo.loadLabel(pm).toString(),
                    packageName = pkg.packageName,
                    icon = runCatching { pm.getApplicationIcon(appInfo) }.getOrNull(),
                    size = apkSize,
                    versionName = pkg.versionName.orEmpty(),
                    versionCode = pkg.longVersionCode,
                    installTime = pkg.firstInstallTime,
                    lastInstallTime = pkg.lastUpdateTime,
                    target = appInfo.targetSdkVersion,
                    isSystem = isSys,
                    isOverlay = false,
                    isEnable = appInfo.enabled,
                )
            }.sortedWith(compareByDescending<AppInfo> { it.packageName in enabledList }.thenBy { it.name.lowercase() })
        }
    }

    val filtered = remember(allApps, query) {
        val list = allApps ?: return@remember emptyList()
        val q = query.trim().lowercase()
        if (q.isEmpty()) list
        else list.filter { it.name.lowercase().contains(q) || it.packageName.lowercase().contains(q) }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.cardSurface,
        shape = RoundedCornerShape(24.dp),
        title = { Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = c.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search...", color = c.textSecondary) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (allApps == null) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        CircularProgressIndicator(color = c.primary)
                    }
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                        items(filtered, key = { it.packageName }) { app ->
                            val isChecked = app.packageName in selected
                            val painter = rememberAppIconPainter(app.icon)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (multiMode) {
                                            selected = if (isChecked) selected - app.packageName else selected + app.packageName
                                        } else {
                                            onConfirm(listOf(app))
                                            onDismiss()
                                        }
                                    }
                                    .padding(vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                if (painter != null) {
                                    Image(
                                        painter = painter,
                                        contentDescription = null,
                                        modifier = Modifier.size(34.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(app.name, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = c.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(app.packageName, fontSize = 11.sp, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                if (multiMode) {
                                    Checkbox(
                                        checked = isChecked,
                                        onCheckedChange = { checked ->
                                            selected = if (checked) selected + app.packageName else selected - app.packageName
                                        },
                                        colors = CheckboxDefaults.colors(checkedColor = c.primary),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (multiMode) {
                Button(
                    onClick = {
                        val chosen = (allApps ?: emptyList()).filter { it.packageName in selected }
                        onConfirm(chosen)
                        onDismiss()
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = c.primary),
                ) { Text(stringResource(android.R.string.ok), color = Color.White) }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.cancel), color = c.textSecondary)
            }
        },
    )
}
