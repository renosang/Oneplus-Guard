package com.luckyzyx.luckytool.ui.compose.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import com.oneplusguard.app.ui.theme.AquamorphicTheme

class TopBarOverflowItem(
    val label: String,
    val onClick: () -> Unit,
)

@Composable
fun TopBarActionButton(
    onClick: () -> Unit,
    contentDescription: String?,
    painter: Painter,
    modifier: Modifier = Modifier,
) {
    IconButton(onClick = onClick, modifier = modifier) {
        Icon(painter = painter, contentDescription = contentDescription, tint = AquamorphicTheme.colors.textPrimary)
    }
}

@Composable
fun TopBarActionButton(
    onClick: () -> Unit,
    contentDescription: String?,
    materialIcon: ImageVector,
    miuixIcon: ImageVector = materialIcon,
    modifier: Modifier = Modifier,
) {
    IconButton(onClick = onClick, modifier = modifier) {
        Icon(imageVector = materialIcon, contentDescription = contentDescription, tint = AquamorphicTheme.colors.textPrimary)
    }
}

@Composable
fun TopBarOverflowMenu(
    items: List<TopBarOverflowItem>,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    val c = AquamorphicTheme.colors
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Filled.MoreVert, contentDescription = contentDescription, tint = c.textPrimary)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = c.cardSurface,
        ) {
            items.forEach { item ->
                DropdownMenuItem(
                    text = { Text(item.label, color = c.textPrimary) },
                    onClick = {
                        expanded = false
                        item.onClick()
                    },
                )
            }
        }
    }
}
