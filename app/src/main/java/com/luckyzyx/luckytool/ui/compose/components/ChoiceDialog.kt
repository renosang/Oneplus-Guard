package com.luckyzyx.luckytool.ui.compose.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.oneplusguard.app.ui.theme.AquamorphicTheme

data class ChoiceItem(
    val key: String,
    val title: String,
    val summary: String? = null,
    val enabled: Boolean = true,
)

@Composable
fun SingleChoiceDialog(
    title: String,
    items: List<ChoiceItem>,
    selectedKey: String?,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = AquamorphicTheme.colors
    var current by remember(selectedKey) { mutableStateOf(selectedKey) }
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        containerColor = c.cardSurface,
        shape = RoundedCornerShape(24.dp),
        title = { Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = c.textPrimary) },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                items(items, key = { it.key }) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = item.enabled) { current = item.key }
                            .alpha(if (item.enabled) 1f else 0.45f)
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        RadioButton(
                            selected = current == item.key,
                            onClick = if (item.enabled) ({ current = item.key }) else null,
                            colors = RadioButtonDefaults.colors(selectedColor = c.primary, unselectedColor = c.textSecondary),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = c.textPrimary)
                            if (!item.summary.isNullOrBlank()) {
                                Text(item.summary, fontSize = 12.sp, color = c.textSecondary)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { current?.let(onConfirm); onDismiss() },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = c.primary),
            ) { Text(stringResource(android.R.string.ok), color = Color.White) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.cancel), color = c.textSecondary)
            }
        },
    )
}

@Composable
fun MultiChoiceDialog(
    title: String,
    items: List<ChoiceItem>,
    selectedKeys: Set<String>,
    onDismiss: () -> Unit,
    onConfirm: (Set<String>) -> Unit,
    modifier: Modifier = Modifier,
    itemActions: (@Composable (item: ChoiceItem) -> Unit)? = null,
    header: (@Composable () -> Unit)? = null,
    showSelectAll: Boolean = false,
) {
    val c = AquamorphicTheme.colors
    var current by remember(selectedKeys) { mutableStateOf(selectedKeys) }
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        containerColor = c.cardSurface,
        shape = RoundedCornerShape(24.dp),
        title = { Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = c.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                header?.invoke()
                LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                    items(items, key = { it.key }) { item ->
                        val checked = item.key in current
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = item.enabled) {
                                    current = if (checked) current - item.key else current + item.key
                                }
                                .alpha(if (item.enabled) 1f else 0.45f)
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = if (item.enabled) ({ isChecked ->
                                    current = if (isChecked) current + item.key else current - item.key
                                }) else null,
                                colors = CheckboxDefaults.colors(checkedColor = c.primary, uncheckedColor = c.textSecondary),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = c.textPrimary)
                                if (!item.summary.isNullOrBlank()) {
                                    Text(item.summary, fontSize = 12.sp, color = c.textSecondary)
                                }
                            }
                            itemActions?.invoke(item)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(current); onDismiss() },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = c.primary),
            ) { Text(stringResource(android.R.string.ok), color = Color.White) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.cancel), color = c.textSecondary)
            }
        },
    )
}

@Composable
fun ActionListDialog(
    title: String,
    items: List<ChoiceItem>,
    onDismiss: () -> Unit,
    onSelect: (ChoiceItem) -> Unit,
    modifier: Modifier = Modifier,
    header: (@Composable () -> Unit)? = null,
    showCancel: Boolean = true,
) {
    val c = AquamorphicTheme.colors
    AlertDialog(
        onDismissRequest = { if (showCancel) onDismiss() },
        modifier = modifier,
        containerColor = c.cardSurface,
        shape = RoundedCornerShape(24.dp),
        title = { Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = c.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                header?.invoke()
                LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                    items(items, key = { it.key }) { item ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = item.enabled) {
                                    onSelect(item)
                                    onDismiss()
                                }
                                .alpha(if (item.enabled) 1f else 0.45f)
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                        ) {
                            Text(item.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = c.textPrimary)
                            if (!item.summary.isNullOrBlank()) {
                                Text(item.summary, fontSize = 12.sp, color = c.textSecondary)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = if (showCancel) {
            {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(android.R.string.cancel), color = c.textSecondary)
                }
            }
        } else null,
    )
}
