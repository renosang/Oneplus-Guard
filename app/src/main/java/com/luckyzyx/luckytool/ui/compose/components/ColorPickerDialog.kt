package com.luckyzyx.luckytool.ui.compose.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.toColorInt
import com.oneplusguard.app.ui.theme.AquamorphicTheme
import kotlin.math.roundToInt

@Composable
fun ColorPickerDialog(
    initialHex: String?,
    onDismiss: () -> Unit,
    onColorSelected: (Int, String) -> Unit,
) {
    val c = AquamorphicTheme.colors
    val initialColor = remember(initialHex) {
        try {
            initialHex?.toColorInt() ?: android.graphics.Color.WHITE
        } catch (_: IllegalArgumentException) {
            android.graphics.Color.WHITE
        }
    }
    var colorInt by remember(initialColor) { mutableIntStateOf(initialColor) }
    var hexText by remember(initialColor) { mutableStateOf(String.format("#%08X", initialColor)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.cardSurface,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text("Color Picker", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = c.textPrimary)
                Box(
                    modifier = Modifier
                        .height(28.dp)
                        .fillMaxWidth(0.35f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(colorInt))
                        .border(1.dp, c.cardBorder, RoundedCornerShape(10.dp))
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = hexText,
                    onValueChange = { raw ->
                        val filtered = filterHexInput(raw)
                        hexText = filtered
                        parseHex(filtered)?.let { colorInt = it }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                listOf(
                    Triple("A", 24, Color.Gray),
                    Triple("R", 16, Color(0xFFFF3B30)),
                    Triple("G", 8, Color(0xFF34C759)),
                    Triple("B", 0, c.primary),
                ).forEach { (label, shift, tint) ->
                    val ch = (colorInt ushr shift) and 0xFF
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = tint, fontFamily = FontFamily.Monospace)
                        Slider(
                            value = ch.toFloat(),
                            onValueChange = { v ->
                                colorInt = withChannel(colorInt, shift, v.roundToInt())
                                hexText = String.format("#%08X", colorInt)
                            },
                            valueRange = 0f..255f,
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(thumbColor = tint, activeTrackColor = tint),
                        )
                        Text(ch.toString().padStart(3), fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = c.textSecondary)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val hex = String.format("#%08X", colorInt)
                    onColorSelected(colorInt, hex)
                    onDismiss()
                },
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

private fun isHexDigit(ch: Char): Boolean = ch in '0'..'9' || ch in 'a'..'f' || ch in 'A'..'F'

internal fun parseHex(text: String): Int? {
    val body = text.trim().removePrefix("#")
    if (body.length != 6 && body.length != 8) return null
    if (!body.all(::isHexDigit)) return null
    val value = body.toLongOrNull(16) ?: return null
    return if (body.length == 6) (0xFF shl 24) or value.toInt() else value.toInt()
}

internal fun filterHexInput(raw: String): String {
    val builder = StringBuilder()
    raw.forEach { char ->
        if (isHexDigit(char)) builder.append(char)
        else if (char == '#' && builder.isEmpty()) builder.append(char)
    }
    return builder.toString().take(9)
}

internal fun withChannel(color: Int, shift: Int, value: Int): Int =
    (color and (0xFF shl shift).inv()) or (value.coerceIn(0, 255) shl shift)
