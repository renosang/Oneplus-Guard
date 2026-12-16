package com.luckyzyx.luckytool.ui.compose.components

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.oneplusguard.app.ui.theme.AquamorphicTheme

data class GateDialogSpec(
    val title: String? = null,
    val message: String,
    val neutralLabel: String? = null,
)

@Composable
fun GateDialog(
    spec: GateDialogSpec,
    onConfirm: () -> Unit,
    onNeutral: () -> Unit,
) {
    val c = AquamorphicTheme.colors
    AlertDialog(
        onDismissRequest = {},
        containerColor = c.cardSurface,
        shape = RoundedCornerShape(24.dp),
        title = spec.title?.let { t ->
            { Text(t, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = c.textPrimary) }
        },
        text = { Text(spec.message, fontSize = 14.sp, color = c.textSecondary) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = c.primary),
            ) { Text(stringResource(android.R.string.ok), color = Color.White) }
        },
        dismissButton = spec.neutralLabel?.let { label ->
            { TextButton(onClick = onNeutral) { Text(label, color = c.textSecondary) } }
        },
    )
}
