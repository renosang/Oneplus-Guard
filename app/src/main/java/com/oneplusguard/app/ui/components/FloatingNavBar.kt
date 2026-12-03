package com.oneplusguard.app.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.oneplusguard.app.data.MainTab
import com.oneplusguard.app.ui.theme.AquamorphicTheme

data class FloatingNavTabItem(
    val tab: MainTab,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector = icon
)

private object NavMotion {
    val EnterSpringSize = spring<IntSize>(dampingRatio = 0.76f, stiffness = 420f)
    val ExitSpringSize = spring<IntSize>(dampingRatio = 0.88f, stiffness = 550f)
    val PaddingSpringDp = spring<Dp>(dampingRatio = 0.78f, stiffness = 450f)
    val IconBounceSpring = spring<Float>(dampingRatio = 0.55f, stiffness = 450f)
    val PressSpring = spring<Float>(dampingRatio = 0.7f, stiffness = 800f)
    val ReleaseSpring = spring<Float>(dampingRatio = 0.65f, stiffness = 500f)
}

/**
 * Floating animated pill navigation bar inspired by OTA-Pulse,
 * styled in ColorOS 17 Aquamorphic Design.
 */
@Composable
fun AquamorphicFloatingNavBar(
    items: List<FloatingNavTabItem>,
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = AquamorphicTheme.colors
    val navBarsBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val pillShape = CircleShape

    Box(
        modifier = modifier
            .padding(
                start = 14.dp,
                end = 14.dp,
                top = 4.dp,
                bottom = navBarsBottom + 12.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .shadow(
                    elevation = 10.dp,
                    shape = pillShape,
                    spotColor = colors.primary.copy(alpha = 0.18f),
                    ambientColor = Color.Black.copy(alpha = 0.10f)
                )
                .clip(pillShape)
                .background(colors.cardSurface.copy(alpha = 0.95f))
                .border(
                    width = 1.dp,
                    color = colors.cardBorder.copy(alpha = 0.8f),
                    shape = pillShape
                )
        ) {
            Row(
                modifier = Modifier
                    .animateContentSize(animationSpec = NavMotion.EnterSpringSize)
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    val isSelected = selectedTab == item.tab
                    FloatingNavBarItem(
                        item = item,
                        selected = isSelected,
                        onClick = { onSelectTab(item.tab) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FloatingNavBarItem(
    item: FloatingNavTabItem,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = AquamorphicTheme.colors
    val view = LocalView.current
    val itemShape = CircleShape

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = if (isPressed) NavMotion.PressSpring else NavMotion.ReleaseSpring,
        label = "nav_item_press_scale"
    )

    val horizontalPadding by animateDpAsState(
        targetValue = if (selected) 14.dp else 11.dp,
        animationSpec = NavMotion.PaddingSpringDp,
        label = "nav_item_padding"
    )

    val containerColor by animateColorAsState(
        targetValue = if (selected) colors.primaryContainer else Color.Transparent,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "nav_item_container_color"
    )

    val contentColor by animateColorAsState(
        targetValue = if (selected) colors.primary else colors.textSecondary,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "nav_item_content_color"
    )

    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.08f else 1.0f,
        animationSpec = NavMotion.IconBounceSpring,
        label = "nav_item_icon_scale"
    )

    Box(
        modifier = Modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(itemShape)
            .background(color = containerColor)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = contentColor),
                role = Role.Tab,
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onClick()
                }
            )
            .padding(horizontal = horizontalPadding, vertical = 10.dp)
            .semantics {
                this.role = Role.Tab
                this.selected = selected
                this.contentDescription = item.label
            },
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Crossfade(
                targetState = selected,
                animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                label = "nav_icon_crossfade"
            ) { isSel ->
                Icon(
                    imageVector = if (isSel) item.selectedIcon else item.icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier
                        .size(22.dp)
                        .graphicsLayer {
                            scaleX = iconScale
                            scaleY = iconScale
                        }
                )
            }

            AnimatedVisibility(
                visible = selected,
                enter = fadeIn(
                    animationSpec = tween(durationMillis = 200, delayMillis = 45, easing = FastOutSlowInEasing)
                ) + expandHorizontally(
                    animationSpec = NavMotion.EnterSpringSize,
                    expandFrom = Alignment.Start,
                    clip = true
                ),
                exit = fadeOut(
                    animationSpec = tween(durationMillis = 130, easing = FastOutSlowInEasing)
                ) + shrinkHorizontally(
                    animationSpec = NavMotion.ExitSpringSize,
                    shrinkTowards = Alignment.Start,
                    clip = true
                )
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = item.label,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.1.sp,
                        color = contentColor,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

