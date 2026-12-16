package com.luckyzyx.luckytool.ui.compose.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckyzyx.luckytool.ui.compose.components.material.MaterialItem
import com.luckyzyx.luckytool.ui.compose.components.material.MaterialListItem
import com.luckyzyx.luckytool.ui.compose.components.material.MaterialPrefCardScope
import com.luckyzyx.luckytool.ui.compose.components.material.MaterialSwitchItem
import com.luckyzyx.luckytool.ui.theme.DesignTokens
import com.oneplusguard.app.ui.theme.AquamorphicTheme

@Composable
fun PrefGroup(
    modifier: Modifier = Modifier,
    title: String = "",
    content: PrefCardScope.() -> Unit,
) {
    val scope = MaterialPrefCardScope(title).apply(content)
    scope.render(preferMiuix = false, modifier = modifier)
}

@Composable
fun PrefRow(
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    enabled: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    MaterialItem(
        title = title,
        summary = summary,
        modifier = modifier,
        enabled = enabled,
        leadingContent = leading,
        trailingContent = trailing,
        onLongClick = onLongClick,
        onClick = onClick,
    )
}

@Composable
fun PrefIcon(icon: ImageVector) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        tint = AquamorphicTheme.colors.primary,
        modifier = Modifier.size(22.dp),
    )
}

@Composable
fun PrefColorPreview(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(24.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(color)
            .border(1.dp, AquamorphicTheme.colors.cardBorder, RoundedCornerShape(8.dp))
    )
}

@Composable
fun PrefSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    enabled: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
) {
    MaterialSwitchItem(
        title = title,
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        summary = summary,
        enabled = enabled,
        leadingContent = leading,
    )
}

@Composable
fun PrefRowInset(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(modifier = modifier.fillMaxWidth(), content = content)
}

@Composable
fun PrefCard(
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    enabled: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    val c = AquamorphicTheme.colors
    Surface(
        shape = RoundedCornerShape(DesignTokens.CardRadius),
        color = c.cardSurface,
        border = BorderStroke(1.dp, c.cardBorder),
        shadowElevation = 0.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        MaterialListItem(
            onClick = { onClick?.invoke() },
            onLongClick = onLongClick,
            enabled = enabled && (onClick != null || onLongClick != null),
            leadingContent = leading,
            trailingContent = trailing?.let { t ->
                {
                    androidx.compose.foundation.layout.Row { t() }
                }
            },
            supportingContent = if (!summary.isNullOrBlank()) {
                {
                    Text(
                        text = summary,
                        fontSize = 12.sp,
                        color = c.textSecondary,
                    )
                }
            } else null,
        ) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = c.textPrimary,
            )
        }
    }
}

@Composable
fun PrefSwitchCard(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    enabled: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
) {
    val c = AquamorphicTheme.colors
    Surface(
        shape = RoundedCornerShape(DesignTokens.CardRadius),
        color = c.cardSurface,
        border = BorderStroke(1.dp, c.cardBorder),
        shadowElevation = 0.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        MaterialSwitchItem(
            title = title,
            checked = checked,
            onCheckedChange = onCheckedChange,
            summary = summary,
            enabled = enabled,
            leadingContent = leading,
        )
    }
}
