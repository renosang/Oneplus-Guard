package com.luckyzyx.luckytool.ui.compose.components.material

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luckyzyx.luckytool.ui.theme.DesignTokens
import com.oneplusguard.app.ui.theme.AquamorphicTheme

@DslMarker
annotation class MaterialGroupDsl

data class AquamorphicItemSlot(
    val shape: Shape,
    val showTopDivider: Boolean = false,
)

val LocalAquamorphicItemSlot = compositionLocalOf<AquamorphicItemSlot?> { null }

@Composable
fun materialBottomInset(): Dp = 12.dp

@Composable
fun materialGroupColors(
    containerColor: Color = AquamorphicTheme.colors.cardSurface,
): ListItemColors {
    val c = AquamorphicTheme.colors
    return ListItemDefaults.colors(
        containerColor = containerColor,
        headlineColor = c.textPrimary,
        supportingColor = c.textSecondary,
        leadingIconColor = c.primary,
        trailingIconColor = c.textSecondary,
        disabledHeadlineColor = c.textSecondary.copy(alpha = 0.5f),
        disabledLeadingIconColor = c.textSecondary.copy(alpha = 0.4f),
        disabledTrailingIconColor = c.textSecondary.copy(alpha = 0.4f),
    )
}

fun aquamorphicSegmentShape(index: Int, count: Int): Shape {
    val outer = DesignTokens.CardRadius
    val inner = 0.dp
    return if (count <= 1) {
        RoundedCornerShape(outer)
    } else {
        RoundedCornerShape(
            topStart = if (index <= 0) outer else inner,
            topEnd = if (index <= 0) outer else inner,
            bottomStart = if (index >= count - 1) outer else inner,
            bottomEnd = if (index >= count - 1) outer else inner,
        )
    }
}

@Composable
fun MaterialItemContainer(
    index: Int = 0,
    count: Int = 1,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val slot = remember(index, count) {
        AquamorphicItemSlot(
            shape = aquamorphicSegmentShape(index, count),
            showTopDivider = index > 0,
        )
    }
    CompositionLocalProvider(LocalAquamorphicItemSlot provides slot) {
        Box(modifier = modifier.fillMaxWidth()) {
            content()
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MaterialListItem(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    colors: ListItemColors = materialGroupColors(),
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    supportingContent: (@Composable () -> Unit)? = null,
    index: Int? = null,
    count: Int? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    headlineContent: (@Composable () -> Unit)? = null,
    content: (@Composable () -> Unit)? = null,
) {
    val c = AquamorphicTheme.colors
    val slot = if (index != null && count != null) {
        AquamorphicItemSlot(
            shape = aquamorphicSegmentShape(index, count),
            showTopDivider = index > 0,
        )
    } else {
        LocalAquamorphicItemSlot.current
    }
    val shape = slot?.shape ?: RoundedCornerShape(DesignTokens.CardRadius)
    val bg = colors.containerColor

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bg)
    ) {
        if (slot?.showTopDivider == true) {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                thickness = 0.5.dp,
                color = c.cardBorder.copy(alpha = 0.7f),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    enabled = enabled,
                    onClick = onClick,
                    onLongClick = onLongClick,
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                )
                .alpha(if (enabled) 1f else 0.5f)
                .padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (leadingContent != null) {
                Box(contentAlignment = Alignment.Center) { leadingContent() }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                (headlineContent ?: content)?.invoke()
                if (supportingContent != null) {
                    supportingContent()
                }
            }
            if (trailingContent != null) {
                Box(contentAlignment = Alignment.CenterEnd) { trailingContent() }
            }
        }
    }
}

@Composable
fun MaterialListItem(
    headlineContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    supportingContent: (@Composable () -> Unit)? = null,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    colors: ListItemColors = materialGroupColors(),
    index: Int? = null,
    count: Int? = null,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit = {},
) {
    MaterialListItem(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        onLongClick = onLongClick,
        colors = colors,
        leadingContent = leadingContent,
        trailingContent = trailingContent,
        supportingContent = supportingContent,
        index = index,
        count = count,
        interactionSource = interactionSource,
        headlineContent = headlineContent,
    )
}

@Composable
fun MaterialItem(
    title: String,
    modifier: Modifier = Modifier,
    summary: String? = null,
    enabled: Boolean = true,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    colors: ListItemColors = materialGroupColors(),
    onLongClick: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    val c = AquamorphicTheme.colors
    MaterialListItem(
        onClick = { onClick?.invoke() },
        onLongClick = onLongClick,
        modifier = modifier,
        enabled = enabled && (onClick != null || onLongClick != null),
        colors = colors,
        leadingContent = leadingContent,
        trailingContent = trailingContent,
        supportingContent = if (!summary.isNullOrBlank()) {
            {
                Text(
                    text = summary,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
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
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun MaterialSwitchItem(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    enabled: Boolean = true,
    leadingContent: (@Composable () -> Unit)? = null,
    colors: ListItemColors = materialGroupColors(),
) {
    MaterialItem(
        title = title,
        summary = summary,
        modifier = modifier,
        enabled = enabled,
        leadingContent = leadingContent,
        colors = colors,
        onClick = { onCheckedChange(!checked) },
        trailingContent = {
            MaterialSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = enabled,
            )
        },
    )
}

@Composable
fun MaterialRadioItem(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    enabled: Boolean = true,
    leadingContent: (@Composable () -> Unit)? = null,
    colors: ListItemColors = materialGroupColors(),
) {
    val c = AquamorphicTheme.colors
    MaterialItem(
        title = title,
        summary = summary,
        modifier = modifier,
        enabled = enabled,
        leadingContent = leadingContent,
        colors = colors,
        onClick = onClick,
        trailingContent = {
            RadioButton(
                selected = selected,
                onClick = onClick,
                enabled = enabled,
                colors = RadioButtonDefaults.colors(
                    selectedColor = c.primary,
                    unselectedColor = c.textSecondary,
                ),
            )
        },
    )
}

@Composable
fun MaterialDropdownItem(
    title: String,
    entries: Array<String>,
    selectedIndex: Int,
    onSelectedIndexChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    enabled: Boolean = true,
    leadingContent: (@Composable () -> Unit)? = null,
    colors: ListItemColors = materialGroupColors(),
) {
    val c = AquamorphicTheme.colors
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = entries.getOrNull(selectedIndex).orEmpty()

    Box(modifier = modifier.fillMaxWidth()) {
        MaterialItem(
            title = title,
            summary = summary,
            enabled = enabled,
            leadingContent = leadingContent,
            colors = colors,
            onClick = { expanded = true },
            trailingContent = {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = c.secondarySurface,
                ) {
                    Text(
                        text = selectedLabel.ifBlank { "—" },
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = c.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            },
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = c.cardSurface,
        ) {
            entries.forEachIndexed { idx, label ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = label,
                            fontSize = 14.sp,
                            fontWeight = if (idx == selectedIndex) FontWeight.Bold else FontWeight.Normal,
                            color = if (idx == selectedIndex) c.primary else c.textPrimary,
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelectedIndexChange(idx)
                    },
                )
            }
        }
    }
}

@MaterialGroupDsl
class MaterialGroupScope internal constructor() {
    internal data class Entry(val key: Any?, val visible: Boolean, val content: @Composable () -> Unit)
    internal val entries = mutableListOf<Entry>()

    fun item(key: Any? = null, visible: Boolean = true, content: @Composable () -> Unit) {
        entries.add(Entry(key, visible, content))
    }
}

@Composable
fun MaterialGroup(
    modifier: Modifier = Modifier,
    title: String = "",
    content: MaterialGroupScope.() -> Unit,
) {
    val c = AquamorphicTheme.colors
    val scope = MaterialGroupScope().apply(content)
    val visibleEntries = scope.entries.filter { it.visible }
    if (visibleEntries.isEmpty()) return

    Column(modifier = modifier.fillMaxWidth()) {
        if (title.isNotBlank()) {
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = c.primary,
                modifier = Modifier.padding(start = 8.dp, bottom = 6.dp, top = 4.dp),
            )
        }
        Surface(
            shape = RoundedCornerShape(DesignTokens.CardRadius),
            color = c.cardSurface,
            border = BorderStroke(1.dp, c.cardBorder),
            shadowElevation = 0.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                visibleEntries.forEachIndexed { idx, entry ->
                    MaterialItemContainer(index = idx, count = visibleEntries.size) {
                        entry.content()
                    }
                }
            }
        }
    }
}
