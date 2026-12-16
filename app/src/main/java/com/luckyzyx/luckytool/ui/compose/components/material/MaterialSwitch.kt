package com.luckyzyx.luckytool.ui.compose.components.material

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.oneplusguard.app.ui.theme.AquamorphicTheme

/** ColorOS 17 Aquamorphic Switch matching OnePlus Guard's CustomizeTab styling. */
@Composable
fun MaterialSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    thumbContent: (@Composable () -> Unit)? = null,
    enabled: Boolean = true,
    colors: SwitchColors = materialSwitchColors(),
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    showThumbIcon: Boolean = false,
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        thumbContent = thumbContent,
        enabled = enabled,
        colors = colors,
        interactionSource = interactionSource,
    )
}

@Composable
fun materialSwitchColors(): SwitchColors {
    val c = AquamorphicTheme.colors
    return SwitchDefaults.colors(
        checkedThumbColor = Color.White,
        checkedTrackColor = c.primary,
        checkedBorderColor = Color.Transparent,
        uncheckedThumbColor = Color.White,
        uncheckedTrackColor = c.secondarySurface,
        uncheckedBorderColor = c.cardBorder,
        disabledCheckedThumbColor = Color.White.copy(alpha = 0.6f),
        disabledCheckedTrackColor = c.primary.copy(alpha = 0.35f),
        disabledUncheckedThumbColor = Color.White.copy(alpha = 0.5f),
        disabledUncheckedTrackColor = c.secondarySurface.copy(alpha = 0.5f),
        disabledUncheckedBorderColor = c.cardBorder.copy(alpha = 0.4f),
    )
}
