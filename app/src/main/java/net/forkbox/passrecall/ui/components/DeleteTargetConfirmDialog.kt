package net.forkbox.passrecall.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import net.forkbox.passrecall.model.PasswordCard
import net.forkbox.passrecall.ui.theme.PassRecallTheme

@Composable
fun DeleteTargetConfirmDialog(
    card: PasswordCard,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = PassRecallTheme.colors

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.slateSurface,
        icon = {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
                tint = colors.coralRegressed,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = "Delete Target?",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = "Delete \"${card.label}\"? This permanently removes the target, its hint, and its reminder schedule.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.coralRegressed,
                    contentColor = colors.onAccent
                ),
                modifier = Modifier.testTag("confirm_delete_button")
            ) {
                Text(
                    text = "Delete",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_delete_button")
            ) {
                Text(
                    text = "Cancel",
                    color = colors.textSecondary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        modifier = Modifier.testTag("delete_confirm_dialog")
    )
}
