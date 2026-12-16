package com.luckyzyx.luckytool.ui.compose.components.material

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.oneplusguard.app.ui.theme.AquamorphicTheme

/** ColorOS 17 Aquamorphic Card (22.dp radius, 1.dp hairline border, 0.dp shadow). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MaterialTonalCard(
    modifier: Modifier = Modifier,
    containerColor: Color = AquamorphicTheme.colors.cardSurface,
    contentColor: Color = AquamorphicTheme.colors.textPrimary,
    shape: Shape = RoundedCornerShape(22.dp),
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    content: @Composable () -> Unit,
) {
    val border = BorderStroke(1.dp, AquamorphicTheme.colors.cardBorder)
    val clickMod = when {
        onLongClick != null -> Modifier
            .clip(shape)
            .combinedClickable(
                enabled = enabled,
                onClick = onClick ?: {},
                onLongClick = onLongClick,
                interactionSource = interactionSource,
                indication = LocalIndication.current,
            )
        onClick != null -> Modifier
            .clip(shape)
            .combinedClickable(
                enabled = enabled,
                onClick = onClick,
                interactionSource = interactionSource,
                indication = LocalIndication.current,
            )
        else -> Modifier
    }
    Surface(
        modifier = modifier.then(clickMod),
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
        border = border,
        shadowElevation = 0.dp,
    ) {
        content()
    }
}
