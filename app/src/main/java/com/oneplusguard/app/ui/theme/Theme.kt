package com.oneplusguard.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class AquamorphicColors(
    val background: Color,
    val cardSurface: Color,
    val secondarySurface: Color,
    val cardBorder: Color,
    val primary: Color,
    val primaryContainer: Color,
    val highlightBorder: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val terminalBg: Color
)

private val LightAquamorphicColors = AquamorphicColors(
    background = Color(0xFFF6F7F9),
    cardSurface = Color(0xFFFFFFFF),
    secondarySurface = Color(0xFFEEF0F4),
    cardBorder = Color(0xFFE5E7EB),
    primary = Color(0xFF0066FF),
    primaryContainer = Color(0xFFE6F0FF),
    highlightBorder = Color(0xFF0066FF).copy(alpha = 0.35f),
    success = Color(0xFF34C759),
    warning = Color(0xFFFF9500),
    danger = Color(0xFFFF3B30),
    textPrimary = Color(0xFF111827),
    textSecondary = Color(0xFF6B7280),
    terminalBg = Color(0xFF121212)
)

private val DarkAquamorphicColors = AquamorphicColors(
    background = Color(0xFF000000),
    cardSurface = Color(0xFF1C1C1E),
    secondarySurface = Color(0xFF2C2C2E),
    cardBorder = Color(0xFF2C2C2E),
    primary = Color(0xFF0A84FF),
    primaryContainer = Color(0xFF0D2545),
    highlightBorder = Color(0xFF0A84FF).copy(alpha = 0.45f),
    success = Color(0xFF30D158),
    warning = Color(0xFFFF9F0A),
    danger = Color(0xFFFF453A),
    textPrimary = Color(0xFFF5F5F7),
    textSecondary = Color(0xFF9CA3AF),
    terminalBg = Color(0xFF0D0D0F)
)

private val AmoledAquamorphicColors = DarkAquamorphicColors.copy(
    background = Color(0xFF000000),
    cardSurface = Color(0xFF0E0E10),
    secondarySurface = Color(0xFF1A1A1E),
    cardBorder = Color(0xFF222226)
)

val LocalAquamorphicColors = staticCompositionLocalOf { LightAquamorphicColors }

object AquamorphicTheme {
    val colors: AquamorphicColors
        @Composable get() = LocalAquamorphicColors.current
}

@Composable
fun OneplusGuardTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    amoledDark: Boolean = false,
    content: @Composable () -> Unit
) {
    val aquaColors = when {
        darkTheme && amoledDark -> AmoledAquamorphicColors
        darkTheme -> DarkAquamorphicColors
        else -> LightAquamorphicColors
    }

    val materialScheme = if (darkTheme) {
        darkColorScheme(
            primary = aquaColors.primary,
            onPrimary = Color.White,
            primaryContainer = aquaColors.primaryContainer,
            onPrimaryContainer = aquaColors.primary,
            background = aquaColors.background,
            onBackground = aquaColors.textPrimary,
            surface = aquaColors.cardSurface,
            onSurface = aquaColors.textPrimary,
            surfaceVariant = aquaColors.secondarySurface,
            onSurfaceVariant = aquaColors.textSecondary,
            error = aquaColors.danger,
            outline = aquaColors.cardBorder
        )
    } else {
        lightColorScheme(
            primary = aquaColors.primary,
            onPrimary = Color.White,
            primaryContainer = aquaColors.primaryContainer,
            onPrimaryContainer = aquaColors.primary,
            background = aquaColors.background,
            onBackground = aquaColors.textPrimary,
            surface = aquaColors.cardSurface,
            onSurface = aquaColors.textPrimary,
            surfaceVariant = aquaColors.secondarySurface,
            onSurfaceVariant = aquaColors.textSecondary,
            error = aquaColors.danger,
            outline = aquaColors.cardBorder
        )
    }

    CompositionLocalProvider(LocalAquamorphicColors provides aquaColors) {
        MaterialTheme(
            colorScheme = materialScheme,
            content = content
        )
    }
}

