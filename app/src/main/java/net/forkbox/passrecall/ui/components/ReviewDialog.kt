package net.forkbox.passrecall.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingFlat
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import net.forkbox.passrecall.model.MemoryEngine
import net.forkbox.passrecall.model.PasswordCard
import net.forkbox.passrecall.ui.theme.PassRecallTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewDialog(
    card: PasswordCard,
    onConfirmReview: (recalledChars: Int) -> Unit,
    onConfirmMasteredReview: (remembered: Boolean, newLengthIfForgotten: Int?) -> Unit = { _, _ -> },
    onSnooze: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var currentTime by remember(card.id) { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(card.id, card.nextReviewDue) {
        currentTime = System.currentTimeMillis()
        while (currentTime < card.nextReviewDue) {
            val remaining = (card.nextReviewDue - currentTime).coerceAtLeast(0L)
            delay(minOf(1000L, remaining + 50L))
            currentTime = System.currentTimeMillis()
        }
    }

    val isEarlyReview = currentTime < card.nextReviewDue
    val remainingMillis = (card.nextReviewDue - currentTime).coerceAtLeast(0L)

    val colors = PassRecallTheme.colors

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.slateSurface,
        contentColor = colors.textPrimary,
        dragHandle = null,
        modifier = modifier.testTag("review_dialog_sheet")
    ) {
        if (card.isLengthDropped) {
            MasteredReviewContent(
                card = card,
                isEarlyReview = isEarlyReview,
                remainingMillis = remainingMillis,
                onConfirmMasteredReview = onConfirmMasteredReview,
                onSnooze = onSnooze,
                onDismiss = onDismiss
            )
        } else {
            StandardReviewContent(
                card = card,
                isEarlyReview = isEarlyReview,
                remainingMillis = remainingMillis,
                onConfirmReview = onConfirmReview,
                onSnooze = onSnooze,
                onDismiss = onDismiss
            )
        }
    }
}

@Composable
private fun EarlyReviewBanner(
    visible: Boolean,
    remainingMillis: Long
) {
    val colors = PassRecallTheme.colors
    AnimatedVisibility(visible = visible) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = colors.tintSurface(colors.cyanAccent, standardAlpha = 0.10f),
            border = CardDefaults.outlinedCardBorder().copy(
                brush = SolidColor(colors.accentBorder(colors.cyanAccent, standardAlpha = 0.5f)),
                width = colors.borderWidth
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
                .testTag("early_review_banner")
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    tint = colors.cyanAccent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Early Review · Due in ${MemoryEngine.formatCountdown(remainingMillis, includeSeconds = true)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.cyanAccent,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "This target isn't due yet. Reviewing now still updates your next practice time.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun MasteredReviewContent(
    card: PasswordCard,
    isEarlyReview: Boolean,
    remainingMillis: Long,
    onConfirmMasteredReview: (remembered: Boolean, newLengthIfForgotten: Int?) -> Unit,
    onSnooze: () -> Unit,
    onDismiss: () -> Unit
) {
    var isForgottenStep by remember { mutableStateOf(false) }
    var forgottenTotalChars by remember { mutableIntStateOf(16) }
    val colors = PassRecallTheme.colors

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        // Header: Prominent Password Target Name & Subtitle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when {
                        isForgottenStep -> "RESET TRAINING BASELINE"
                        isEarlyReview -> "EARLY REVIEW · MASTERED TARGET"
                        else -> "MASTERED TARGET · DUE NOW"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        isForgottenStep -> colors.coralRegressed
                        isEarlyReview -> colors.cyanAccent
                        else -> colors.emeraldPrimary
                    },
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = card.label,
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close",
                    tint = colors.textSecondary
                )
            }
        }

        if (!isForgottenStep) {
            EarlyReviewBanner(
                visible = isEarlyReview,
                remainingMillis = remainingMillis
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Primary Question Prompt (replaces oversized non-interactive checkmark card)
            Text(
                text = "Do you still remember this password?",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.testTag("mastered_question_prompt")
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = colors.emeraldPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Mastered (10/10) · Stage ${card.currentStageIndex} · ${MemoryEngine.formatInterval(card.currentIntervalMinutes)} interval",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "10 consecutive full recalls achieved — stored length was purged for privacy.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary
            )

            AnimatedVisibility(visible = card.hint.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (colors.isHighContrast) colors.slateContainer else colors.slateContainer.copy(alpha = 0.5f),
                    border = if (colors.isHighContrast) BorderStroke(colors.borderWidth, colors.borderOutline) else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lightbulb,
                            contentDescription = null,
                            tint = colors.cyanAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Hint: ${card.hint}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onConfirmMasteredReview(true, null) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("mastered_pass_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.emeraldPrimary,
                        contentColor = colors.onAccent
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "I Remembered (Pass)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }

                OutlinedButton(
                    onClick = { isForgottenStep = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("mastered_forgot_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(colors.borderWidth, colors.coralRegressed),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = colors.coralRegressed
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Error,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = colors.coralRegressed
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "I Forgot",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                }

                OutlinedButton(
                    onClick = onSnooze,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("unsure_snooze_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(colors.borderWidth, colors.borderOutline)
                ) {
                    Icon(
                        imageVector = Icons.Default.Alarm,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Unsure / Ask Later (Snooze 1h)",
                        color = colors.textSecondary,
                        fontSize = 14.sp
                    )
                }
            }
        } else {
            // Password Forgotten Step: Prominently ask how long the full password is,
            // using the exact same stepper widget as the original AddEditCardDialog.
            Spacer(modifier = Modifier.height(12.dp))
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "How long is the full password?",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Enter character count to rebuild your memory hysteresis curve. PassRecall never asks for or stores the password text.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Stepper Widget (exact same component from AddEditCardDialog)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.slateContainer,
                border = CardDefaults.outlinedCardBorder().copy(
                    brush = SolidColor(colors.borderOutline),
                    width = colors.borderWidth
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "$forgottenTotalChars chars",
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
                            onClick = { if (forgottenTotalChars > 4) forgottenTotalChars-- },
                            shape = RoundedCornerShape(8.dp),
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = colors.slateSurface),
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("decrement_chars_button")
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "Decrease", tint = colors.textPrimary)
                        }

                        FilledIconButton(
                            onClick = { if (forgottenTotalChars < 128) forgottenTotalChars++ },
                            shape = RoundedCornerShape(8.dp),
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = colors.slateSurface),
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("increment_chars_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Increase", tint = colors.textPrimary)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { onConfirmMasteredReview(false, forgottenTotalChars) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("confirm_restart_training_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.coralRegressed,
                        contentColor = colors.onAccent
                    )
                ) {
                    Text(
                        text = "Restart Training ($forgottenTotalChars chars)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }

                OutlinedButton(
                    onClick = { isForgottenStep = false },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("cancel_forgot_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(colors.borderWidth, colors.borderOutline)
                ) {
                    Text(
                        text = "Back",
                        color = colors.textSecondary,
                        fontSize = 14.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun StandardReviewContent(
    card: PasswordCard,
    isEarlyReview: Boolean,
    remainingMillis: Long,
    onConfirmReview: (recalledChars: Int) -> Unit,
    onSnooze: () -> Unit,
    onDismiss: () -> Unit
) {
    // Initial slider value set to previous recalled count or 0
    var sliderValue by remember(card) {
        mutableFloatStateOf(card.lastRecalledChars.toFloat().coerceIn(0f, card.totalCharacters.toFloat()))
    }
    val currentRecalled = sliderValue.toInt()
    val previousRecalled = card.lastRecalledChars
    val delta = currentRecalled - previousRecalled
    val isNeutralZero = previousRecalled == 0 && currentRecalled == 0
    val colors = PassRecallTheme.colors

    val previewEval = remember(currentRecalled, card) {
        MemoryEngine.evaluateRecall(
            recalledChars = currentRecalled,
            previousRecalled = card.lastRecalledChars,
            totalChars = card.totalCharacters,
            currentIntervalMinutes = card.currentIntervalMinutes,
            currentStageIndex = card.currentStageIndex
        )
    }

    val statusColor by animateColorAsState(
        targetValue = if (isNeutralZero) {
            colors.textSecondary
        } else {
            when (previewEval.outcome) {
                MemoryEngine.RecallOutcome.FULL_RECALL -> colors.emeraldPrimary
                MemoryEngine.RecallOutcome.IMPROVED_PARTIAL -> colors.cyanAccent
                MemoryEngine.RecallOutcome.STABLE_PARTIAL -> colors.emeraldPrimary
                MemoryEngine.RecallOutcome.REGRESSIVE -> colors.coralRegressed
            }
        },
        label = "statusColor"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        // Header: Prominent Password Target Name & Subtitle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isEarlyReview) "EARLY REVIEW" else "REVIEW · DUE NOW",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isEarlyReview) colors.cyanAccent else colors.amberDue,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = card.label,
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close",
                    tint = colors.textSecondary
                )
            }
        }

        EarlyReviewBanner(
            visible = isEarlyReview,
            remainingMillis = remainingMillis
        )

        AnimatedVisibility(visible = card.hint.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (colors.isHighContrast) colors.slateContainer else colors.slateContainer.copy(alpha = 0.5f),
                border = if (colors.isHighContrast) BorderStroke(colors.borderWidth, colors.borderOutline) else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Lightbulb,
                        contentDescription = null,
                        tint = colors.cyanAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Hint: ${card.hint}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }
        }

        // Mastery progression tracker if streak is active (1 to 9)
        if (card.consecutiveFullRecalls in 1..9) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = colors.tintSurface(colors.emeraldPrimary, standardAlpha = 0.1f),
                border = CardDefaults.outlinedCardBorder().copy(
                    brush = SolidColor(colors.accentBorder(colors.emeraldPrimary, standardAlpha = 0.4f)),
                    width = colors.borderWidth
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = null,
                        tint = colors.emeraldPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Full Recall Streak: ${card.consecutiveFullRecalls}/10 · Purges stored length at 10",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.emeraldPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Persistent question prompt and short slider instruction
        Text(
            text = "How many characters do you remember?",
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.testTag("recall_question_prompt")
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Try to remember this password, then drag the slider below.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Character Count Display & Slider
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = colors.slateContainer),
            border = if (colors.isHighContrast) {
                CardDefaults.outlinedCardBorder().copy(
                    brush = SolidColor(colors.borderOutline),
                    width = colors.borderWidth
                )
            } else {
                null
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "$currentRecalled",
                    fontSize = 48.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = statusColor
                )
                Text(
                    text = "of ${card.totalCharacters} characters recalled",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )

                Spacer(modifier = Modifier.height(12.dp))

                Slider(
                    value = sliderValue,
                    onValueChange = { sliderValue = it },
                    valueRange = 0f..card.totalCharacters.toFloat(),
                    steps = (card.totalCharacters - 1).coerceAtLeast(0),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("recall_characters_slider"),
                    colors = SliderDefaults.colors(
                        thumbColor = statusColor,
                        activeTrackColor = statusColor,
                        inactiveTrackColor = if (colors.isHighContrast) colors.slateContainerHigh else colors.slateSurface,
                        activeTickColor = colors.onAccent,
                        inactiveTickColor = colors.borderOutline
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "0 chars", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                    Text(
                        text = "Baseline: ${card.lastRecalledChars} chars",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.cyanAccent,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(text = "${card.totalCharacters} chars", style = MaterialTheme.typography.labelSmall, color = colors.textSecondary)
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Live Hysteresis Feedback Box (neutral muted when starting at 0/0)
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (isNeutralZero) colors.slateContainer else colors.tintSurface(statusColor, standardAlpha = 0.12f),
            border = CardDefaults.outlinedCardBorder().copy(
                brush = SolidColor(
                    if (isNeutralZero) colors.borderOutline else colors.accentBorder(statusColor, standardAlpha = 0.5f)
                ),
                width = colors.borderWidth
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("review_feedback_card")
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val icon = if (isNeutralZero) {
                    Icons.AutoMirrored.Filled.TrendingFlat
                } else {
                    when (previewEval.outcome) {
                        MemoryEngine.RecallOutcome.FULL_RECALL -> Icons.Default.CheckCircle
                        MemoryEngine.RecallOutcome.IMPROVED_PARTIAL -> Icons.AutoMirrored.Filled.TrendingUp
                        MemoryEngine.RecallOutcome.STABLE_PARTIAL -> Icons.AutoMirrored.Filled.TrendingFlat
                        MemoryEngine.RecallOutcome.REGRESSIVE -> Icons.AutoMirrored.Filled.TrendingDown
                    }
                }
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = if (isNeutralZero) {
                            "No characters recalled yet"
                        } else {
                            when (previewEval.outcome) {
                                MemoryEngine.RecallOutcome.FULL_RECALL -> "Full Mastery"
                                MemoryEngine.RecallOutcome.IMPROVED_PARTIAL -> "Improvement (+$delta chars)"
                                MemoryEngine.RecallOutcome.STABLE_PARTIAL -> "Stable Chunk (0 delta)"
                                MemoryEngine.RecallOutcome.REGRESSIVE -> "Memory Regression ($delta delta)"
                            }
                        },
                        fontWeight = FontWeight.Bold,
                        color = if (isNeutralZero) colors.textPrimary else statusColor,
                        fontSize = 14.sp
                    )
                    Text(
                        text = if (isNeutralZero) {
                            "Move the slider if you remembered any, or confirm 0 to practice again in 2 min."
                        } else {
                            previewEval.explanation
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isNeutralZero) colors.textSecondary else colors.textPrimary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Quick Preset Chips
        Text(
            text = "Quick Presets",
            style = MaterialTheme.typography.labelMedium,
            color = colors.textSecondary
        )
        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = currentRecalled == card.totalCharacters,
                onClick = { sliderValue = card.totalCharacters.toFloat() },
                label = { Text("100% (${card.totalCharacters})") },
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = currentRecalled == card.totalCharacters,
                    borderColor = colors.borderOutline,
                    selectedBorderColor = colors.emeraldPrimary,
                    borderWidth = colors.borderWidth,
                    selectedBorderWidth = if (colors.isHighContrast) 2.dp else 1.dp
                ),
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = colors.slateContainer,
                    labelColor = colors.textPrimary,
                    selectedContainerColor = colors.tintSurface(colors.emeraldPrimary, standardAlpha = 0.2f),
                    selectedLabelColor = colors.emeraldPrimary
                )
            )

            if (card.lastRecalledChars in 1 until card.totalCharacters) {
                FilterChip(
                    selected = currentRecalled == card.lastRecalledChars,
                    onClick = { sliderValue = card.lastRecalledChars.toFloat() },
                    label = { Text("Same (${card.lastRecalledChars})") },
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = currentRecalled == card.lastRecalledChars,
                        borderColor = colors.borderOutline,
                        selectedBorderColor = colors.cyanAccent,
                        borderWidth = colors.borderWidth,
                        selectedBorderWidth = if (colors.isHighContrast) 2.dp else 1.dp
                    ),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = colors.slateContainer,
                        labelColor = colors.textPrimary,
                        selectedContainerColor = colors.tintSurface(colors.cyanAccent, standardAlpha = 0.2f),
                        selectedLabelColor = colors.cyanAccent
                    )
                )
            }

            FilterChip(
                selected = currentRecalled == 0,
                onClick = { sliderValue = 0f },
                label = { Text("Forgot (0)") },
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = currentRecalled == 0,
                    borderColor = colors.borderOutline,
                    selectedBorderColor = if (isNeutralZero) colors.borderOutline else colors.coralRegressed,
                    borderWidth = colors.borderWidth,
                    selectedBorderWidth = if (colors.isHighContrast) 2.dp else 1.dp
                ),
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = colors.slateContainer,
                    labelColor = colors.textPrimary,
                    selectedContainerColor = if (isNeutralZero) colors.slateContainerHigh else colors.tintSurface(colors.coralRegressed, standardAlpha = 0.2f),
                    selectedLabelColor = if (isNeutralZero) colors.textPrimary else colors.coralRegressed
                )
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Action Buttons: Confirm & Ask Later
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = { onConfirmReview(currentRecalled) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("confirm_review_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isNeutralZero) colors.slateContainerHigh else statusColor,
                    contentColor = if (isNeutralZero) colors.textPrimary else colors.onAccent
                )
            ) {
                Text(
                    text = if (isNeutralZero) "Confirm 0 Characters" else "Confirm & Advance",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }

            OutlinedButton(
                onClick = onSnooze,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("unsure_snooze_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(colors.borderWidth, colors.borderOutline)
            ) {
                Icon(
                    imageVector = Icons.Default.Alarm,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Unsure / Ask Later (Snooze 1h)",
                    color = colors.textSecondary,
                    fontSize = 14.sp
                )
            }
        }
    }
}
