package com.microchallenge.app.ui.design

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Yes/no question in the app's dialog style (same as "Reset progress?" in Settings).
 * Tapping outside or pressing back counts as [onDismiss].
 */
@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    dismissText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmColor: Color = Palette.Wrong,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Palette.Surface2,
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirmText, color = confirmColor) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(dismissText) } },
    )
}
