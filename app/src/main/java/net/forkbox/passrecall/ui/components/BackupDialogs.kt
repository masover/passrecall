package net.forkbox.passrecall.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.forkbox.passrecall.data.BackupPayload
import net.forkbox.passrecall.data.ImportMode
import net.forkbox.passrecall.ui.theme.AmberDue
import net.forkbox.passrecall.ui.theme.BorderOutline
import net.forkbox.passrecall.ui.theme.CyanAccent
import net.forkbox.passrecall.ui.theme.EmeraldPrimary
import net.forkbox.passrecall.ui.theme.SlateContainer
import net.forkbox.passrecall.ui.theme.SlateSurface
import net.forkbox.passrecall.ui.theme.TextPrimary
import net.forkbox.passrecall.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupRestoreDialog(
    cardCount: Int,
    logCount: Int,
    onShareBackup: () -> Unit,
    onSaveToFile: () -> Unit,
    onPickImportFile: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val hasDataToExport = cardCount > 0 || logCount > 0

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SlateSurface,
        dragHandle = null,
        modifier = modifier.testTag("backup_restore_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Backup & Restore",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_backup_sheet_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SlateContainer,
                border = CardDefaults.outlinedCardBorder().copy(
                    brush = SolidColor(BorderOutline)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Backups save a readable .passrecall.json file with your targets, schedules, hints, and recent review logs. Passwords are never included.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "Export Backup",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (hasDataToExport) {
                    "Ready to export $cardCount target(s) and $logCount review log(s)."
                } else {
                    "Add at least one password target before exporting."
                },
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = onShareBackup,
                enabled = hasDataToExport,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = Color(0xFF0F141C)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("share_backup_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Share,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Share Backup",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = onSaveToFile,
                enabled = hasDataToExport,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, BorderOutline),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = CyanAccent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("save_backup_file_button")
            ) {
                Icon(
                    imageVector = Icons.Default.SaveAlt,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Save to File / Downloads",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider(color = BorderOutline)
            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "Restore Backup",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Pick a .passrecall.json file from your device or Google Drive, or share/open one directly into PassRecall.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedButton(
                onClick = onPickImportFile,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CyanAccent.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = CyanAccent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("import_backup_button")
            ) {
                Icon(
                    imageVector = Icons.Default.FileOpen,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Choose Backup File to Import",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImportConfirmDialog(
    payload: BackupPayload,
    existingLabels: Set<String>,
    onConfirm: (ImportMode) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedMode by remember(payload) { mutableStateOf(ImportMode.REPLACE_ALL) }
    val existingCount = existingLabels.size
    val trimmedExisting = remember(existingLabels) {
        existingLabels.mapTo(mutableSetOf()) { it.trim() }
    }
    val overlapCount = remember(payload, trimmedExisting) {
        payload.cards.count { it.label.trim() in trimmedExisting }
    }
    val dateFormatter = remember { SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SlateSurface,
        dragHandle = null,
        modifier = modifier.testTag("import_confirm_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Import PassRecall Backup",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_import_sheet_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = TextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Backup summary card
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SlateContainer,
                border = CardDefaults.outlinedCardBorder().copy(
                    brush = SolidColor(BorderOutline)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "${payload.cards.size} target(s) · ${payload.reviewLogs.size} review log(s)",
                        style = MaterialTheme.typography.titleSmall,
                        color = CyanAccent,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (payload.migratedFromVersion != null) {
                            "Exported ${dateFormatter.format(Date(payload.exportedAt))} (migrated from v${payload.migratedFromVersion} to v${payload.schemaVersion})"
                        } else {
                            "Exported ${dateFormatter.format(Date(payload.exportedAt))} (schema v${payload.schemaVersion})"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    if (payload.renamedDuplicateCount > 0) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${payload.renamedDuplicateCount} duplicate label(s) in this older backup were renamed (e.g. \"Name (2)\") before checking conflicts.",
                            style = MaterialTheme.typography.bodySmall,
                            color = CyanAccent
                        )
                    }
                    if (existingCount > 0) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (overlapCount > 0) {
                                "$overlapCount matching label(s) found among your $existingCount existing target(s)."
                            } else {
                                "No label overlap with your $existingCount existing target(s)."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (overlapCount > 0) AmberDue else EmeraldPrimary
                        )
                    }
                }
            }

            if (existingCount > 0) {
                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "How should existing data be handled?",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(10.dp))

                ImportModeOptionCard(
                    title = "Replace all existing data (Default)",
                    description = "Deletes your $existingCount current target(s) and logs, then restores this backup cleanly.",
                    selected = selectedMode == ImportMode.REPLACE_ALL,
                    isDestructive = true,
                    onClick = { selectedMode = ImportMode.REPLACE_ALL },
                    testTag = "import_mode_replace_all"
                )

                Spacer(modifier = Modifier.height(8.dp))

                ImportModeOptionCard(
                    title = "Merge — overwrite matching labels",
                    description = "Keeps non-matching existing targets untouched, imports new targets, and replaces any existing target whose label matches.",
                    selected = selectedMode == ImportMode.MERGE_OVERWRITE_MATCHING,
                    isDestructive = false,
                    onClick = { selectedMode = ImportMode.MERGE_OVERWRITE_MATCHING },
                    testTag = "import_mode_merge_overwrite"
                )

                Spacer(modifier = Modifier.height(8.dp))

                ImportModeOptionCard(
                    title = "Merge — keep existing on conflict",
                    description = "Imports only new targets whose labels aren't already in your list; existing targets and schedules stay untouched.",
                    selected = selectedMode == ImportMode.MERGE_KEEP_EXISTING,
                    isDestructive = false,
                    onClick = { selectedMode = ImportMode.MERGE_KEEP_EXISTING },
                    testTag = "import_mode_merge_keep"
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            val confirmLabel = when {
                existingCount == 0 -> "Restore Backup"
                selectedMode == ImportMode.REPLACE_ALL -> "Replace & Restore"
                else -> "Merge Backup"
            }
            val confirmBg = if (existingCount > 0 && selectedMode == ImportMode.REPLACE_ALL) {
                AmberDue
            } else {
                EmeraldPrimary
            }

            Button(
                onClick = { onConfirm(selectedMode) },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = confirmBg,
                    contentColor = Color(0xFF0F141C)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("confirm_import_button")
            ) {
                if (existingCount > 0 && selectedMode == ImportMode.REPLACE_ALL) {
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = confirmLabel,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            TextButton(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("cancel_import_button")
            ) {
                Text(
                    text = "Cancel",
                    color = TextSecondary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun ImportModeOptionCard(
    title: String,
    description: String,
    selected: Boolean,
    isDestructive: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val activeColor = if (isDestructive) AmberDue else EmeraldPrimary
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) activeColor.copy(alpha = 0.08f) else SlateContainer,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) activeColor else BorderOutline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top
        ) {
            RadioButton(
                selected = selected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(
                    selectedColor = activeColor,
                    unselectedColor = TextSecondary
                ),
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (selected) activeColor else TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
fun ImportErrorDialog(
    errorMessage: String,
    onChooseAnotherFile: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SlateSurface,
        icon = {
            Icon(
                imageVector = Icons.Default.ErrorOutline,
                contentDescription = null,
                tint = AmberDue,
                modifier = Modifier.size(28.dp)
            )
        },
        title = {
            Text(
                text = "Could Not Import Backup",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                modifier = Modifier.testTag("import_error_message")
            )
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = Color(0xFF0F141C)
                ),
                modifier = Modifier.testTag("dismiss_import_error_button")
            ) {
                Text(
                    text = "OK",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onChooseAnotherFile,
                modifier = Modifier.testTag("retry_import_file_button")
            ) {
                Text(
                    text = "Choose Another File",
                    color = CyanAccent,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        modifier = Modifier.testTag("import_error_dialog")
    )
}

