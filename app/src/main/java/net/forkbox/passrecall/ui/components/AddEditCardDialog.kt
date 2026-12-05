package net.forkbox.passrecall.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import net.forkbox.passrecall.model.MemoryEngine
import net.forkbox.passrecall.model.PasswordCard
import net.forkbox.passrecall.ui.theme.PassRecallTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditCardDialog(
    cardToEdit: PasswordCard?,
    existingLabels: Set<String> = emptySet(),
    onSave: (id: Long?, label: String, totalChars: Int, hint: String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onReviewEarly: ((PasswordCard) -> Unit)? = null,
    onDelete: ((PasswordCard) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val colors = PassRecallTheme.colors

    var label by remember(cardToEdit) { mutableStateOf(cardToEdit?.label ?: "") }
    var totalChars by remember(cardToEdit) { mutableIntStateOf(cardToEdit?.totalCharacters ?: 16) }
    var hint by remember(cardToEdit) { mutableStateOf(cardToEdit?.hint ?: "") }
    var labelError by remember { mutableStateOf<String?>(null) }

    var currentTime by remember(cardToEdit?.id) { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(cardToEdit?.id, cardToEdit?.nextReviewDue) {
        if (cardToEdit != null) {
            currentTime = System.currentTimeMillis()
            while (currentTime < cardToEdit.nextReviewDue) {
                delay(1000L)
                currentTime = System.currentTimeMillis()
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = colors.slateSurface,
        contentColor = colors.textPrimary,
        dragHandle = null,
        modifier = modifier.testTag("add_edit_card_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (cardToEdit == null) "New Password Target" else "Target Details & Edit",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
                IconButton(
                    onClick = {
                        focusManager.clearFocus(force = true)
                        keyboardController?.hide()
                        onDismiss()
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = colors.textSecondary
                    )
                }
            }

            if (cardToEdit != null) {
                val isDue = currentTime >= cardToEdit.nextReviewDue
                val remainingMillis = (cardToEdit.nextReviewDue - currentTime).coerceAtLeast(0L)
                val intervalLabel = MemoryEngine.formatInterval(cardToEdit.currentIntervalMinutes)

                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isDue) colors.tintSurface(colors.amberDue, 0.12f) else colors.slateContainer,
                    border = CardDefaults.outlinedCardBorder().copy(
                        brush = androidx.compose.ui.graphics.SolidColor(
                            if (isDue) colors.accentBorder(colors.amberDue, 0.55f) else colors.borderOutline
                        ),
                        width = colors.borderWidth
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = if (isDue) colors.amberDue else colors.cyanAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (isDue) {
                                    "Due Now · Stage ${cardToEdit.currentStageIndex} ($intervalLabel interval)"
                                } else {
                                    "Due in ${MemoryEngine.formatCountdown(remainingMillis, includeSeconds = true)} · Stage ${cardToEdit.currentStageIndex} ($intervalLabel)"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isDue) colors.amberDue else colors.textPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        if (onReviewEarly != null) {
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedButton(
                                onClick = {
                                    focusManager.clearFocus(force = true)
                                    keyboardController?.hide()
                                    onReviewEarly(cardToEdit)
                                },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    colors.borderWidth,
                                    if (isDue) colors.accentBorder(colors.amberDue, 0.7f) else colors.borderOutline
                                ),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (isDue) colors.tintSurface(colors.amberDue, 0.14f) else colors.slateSurface,
                                    contentColor = if (isDue) colors.amberDue else colors.textPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("edit_sheet_review_early_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PlayCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isDue) "Review Now" else "Review Early",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Zero-Knowledge Banner
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.slateContainer,
                border = CardDefaults.outlinedCardBorder().copy(
                    brush = androidx.compose.ui.graphics.SolidColor(colors.borderOutline),
                    width = colors.borderWidth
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
                        tint = colors.emeraldPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "PassRecall never asks for or stores the password text. Only character count and mnemonic hints are kept.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Label Field
            OutlinedTextField(
                value = label,
                onValueChange = {
                    label = it
                    val trimmed = it.trim()
                    labelError = if (trimmed.isNotEmpty() && trimmed in existingLabels) {
                        "A target with this label already exists"
                    } else {
                        null
                    }
                },
                label = { Text("Account or Purpose Label") },
                placeholder = { Text("e.g., Vault Master Key, LUKS Disk, Proton") },
                isError = labelError != null,
                supportingText = labelError?.let { err ->
                    { Text(err, color = MaterialTheme.colorScheme.error) }
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("label_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.emeraldPrimary,
                    unfocusedBorderColor = colors.borderOutline,
                    focusedLabelColor = colors.emeraldPrimary,
                    unfocusedLabelColor = colors.textSecondary,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary,
                    cursorColor = colors.emeraldPrimary,
                    focusedPlaceholderColor = colors.textSecondary,
                    unfocusedPlaceholderColor = colors.textSecondary
                )
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Total Characters Stepper (hidden when length has been purged in Mastered mode)
            if (cardToEdit?.isLengthDropped == true) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.slateContainer,
                    border = CardDefaults.outlinedCardBorder().copy(
                        brush = androidx.compose.ui.graphics.SolidColor(colors.borderOutline),
                        width = colors.borderWidth
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = null,
                            tint = colors.emeraldPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Mastered · Stored length purged (you can still edit label or hint).",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
            } else {
                Text(
                    text = "Total Characters Length",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary
                )
                Spacer(modifier = Modifier.height(6.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.slateContainer,
                    border = CardDefaults.outlinedCardBorder().copy(
                        brush = androidx.compose.ui.graphics.SolidColor(colors.borderOutline),
                        width = colors.borderWidth
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "$totalChars chars",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.emeraldPrimary
                            )
                            Text(
                                text = "Target to recall",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilledIconButton(
                                onClick = { if (totalChars > 4) totalChars-- },
                                shape = RoundedCornerShape(8.dp),
                                colors = IconButtonDefaults.filledIconButtonColors(containerColor = colors.slateSurface),
                                modifier = Modifier.size(36.dp).testTag("decrement_chars_button")
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Decrease", tint = colors.textPrimary)
                            }

                            FilledIconButton(
                                onClick = { if (totalChars < 128) totalChars++ },
                                shape = RoundedCornerShape(8.dp),
                                colors = IconButtonDefaults.filledIconButtonColors(containerColor = colors.slateSurface),
                                modifier = Modifier.size(36.dp).testTag("increment_chars_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Increase", tint = colors.textPrimary)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Hint Field
            OutlinedTextField(
                value = hint,
                onValueChange = { hint = it },
                label = { Text("Structural Hint (Optional)") },
                placeholder = { Text("e.g., 4 diceware words, ends with punctuation") },
                maxLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hint_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.emeraldPrimary,
                    unfocusedBorderColor = colors.borderOutline,
                    focusedLabelColor = colors.emeraldPrimary,
                    unfocusedLabelColor = colors.textSecondary,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary,
                    cursorColor = colors.emeraldPrimary,
                    focusedPlaceholderColor = colors.textSecondary,
                    unfocusedPlaceholderColor = colors.textSecondary
                )
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Submit Button
            Button(
                onClick = {
                    val trimmed = label.trim()
                    when {
                        trimmed.isBlank() -> {
                            labelError = "Label is required"
                        }
                        trimmed in existingLabels -> {
                            labelError = "A target with this label already exists"
                        }
                        else -> {
                            focusManager.clearFocus(force = true)
                            keyboardController?.hide()
                            onSave(cardToEdit?.id, trimmed, totalChars, hint)
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_card_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.emeraldPrimary,
                    contentColor = colors.onAccent
                )
            ) {
                Text(
                    text = if (cardToEdit == null) "Start Memorizing Target" else "Update Target",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }

            if (cardToEdit != null && onDelete != null) {
                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = colors.borderOutline)
                Spacer(modifier = Modifier.height(12.dp))
                TextButton(
                    onClick = {
                        focusManager.clearFocus(force = true)
                        keyboardController?.hide()
                        onDelete(cardToEdit)
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = colors.coralRegressed),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("edit_sheet_delete_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Delete Target",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }
}
