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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.TrendingFlat
import androidx.compose.material.icons.filled.TrendingUp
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import net.forkbox.passrecall.model.MemoryEngine
import net.forkbox.passrecall.model.PasswordCard
import net.forkbox.passrecall.ui.theme.AmberDue
import net.forkbox.passrecall.ui.theme.BorderOutline
import net.forkbox.passrecall.ui.theme.CoralRegressed
import net.forkbox.passrecall.ui.theme.CyanAccent
import net.forkbox.passrecall.ui.theme.EmeraldPrimary
import net.forkbox.passrecall.ui.theme.SlateContainer
import net.forkbox.passrecall.ui.theme.SlateContainerHigh
import net.forkbox.passrecall.ui.theme.SlateSurface
import net.forkbox.passrecall.ui.theme.TextPrimary
import net.forkbox.passrecall.ui.theme.TextSecondary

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
            delay(1000L)
            currentTime = System.currentTimeMillis()
        }
    }

    val isEarlyReview = currentTime < card.nextReviewDue
    val remainingMillis = (card.nextReviewDue - currentTime).coerceAtLeast(0L)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SlateSurface,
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
private fun ReviewTimingBanner(
    isEarlyReview: Boolean,
    remainingMillis: Long
) {
    if (isEarlyReview) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = CyanAccent.copy(alpha = 0.10f),
            border = CardDefaults.outlinedCardBorder().copy(
                brush = androidx.compose.ui.graphics.SolidColor(CyanAccent.copy(alpha = 0.5f))
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("early_review_banner")
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    tint = CyanAccent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Early Review · Due in ${MemoryEngine.formatCountdown(remainingMillis, includeSeconds = true)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = CyanAccent,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "This target isn't due yet. Reviewing now still updates your next practice time.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }
    } else {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = AmberDue.copy(alpha = 0.12f),
            border = CardDefaults.outlinedCardBorder().copy(
                brush = androidx.compose.ui.graphics.SolidColor(AmberDue.copy(alpha = 0.5f))
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("due_now_banner")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    tint = AmberDue,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Due Now · Ready for scheduled recall",
                    style = MaterialTheme.typography.labelMedium,
                    color = AmberDue,
                    fontWeight = FontWeight.Bold
                )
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
                        else -> "MASTERED TARGET CHECK"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        isForgottenStep -> CoralRegressed
                        isEarlyReview -> CyanAccent
                        else -> EmeraldPrimary
                    },
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = card.label,
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close",
                    tint = TextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (!isForgottenStep) {
            ReviewTimingBanner(
                isEarlyReview = isEarlyReview,
                remainingMillis = remainingMillis
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Primary Question Prompt (replaces oversized non-interactive checkmark card)
            Text(
                text = "Do you still remember this password?",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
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
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Mastered (10/10) · Stage ${card.currentStageIndex} · ${MemoryEngine.formatInterval(card.currentIntervalMinutes)} interval",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "10 consecutive full recalls achieved — stored length was purged for privacy.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            AnimatedVisibility(visible = card.hint.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SlateContainer.copy(alpha = 0.5f),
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
                            tint = CyanAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Hint: ${card.hint}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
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
                        containerColor = EmeraldPrimary,
                        contentColor = Color(0xFF0F141C)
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
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = CoralRegressed
                    )
                ) {
                    Icon(
                        imageVector = Icons.Default.Error,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = CoralRegressed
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
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Alarm,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Unsure / Ask Later (Snooze 1h)",
                        color = TextSecondary,
                        fontSize = 14.sp
                    )
                }
            }
        } else {
            // Password Forgotten Step: Prominently ask how long the full password is,
            // using the exact same stepper widget as the original AddEditCardDialog.
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "How long is the full password?",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Enter character count to rebuild your memory hysteresis curve. PassRecall never asks for or stores the password text.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Stepper Widget (exact same component from AddEditCardDialog)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SlateContainer,
                border = CardDefaults.outlinedCardBorder().copy(
                    brush = androidx.compose.ui.graphics.SolidColor(BorderOutline)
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
                            color = EmeraldPrimary
                        )
                        Text(
                            text = "Target to recall",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledIconButton(
                            onClick = { if (forgottenTotalChars > 4) forgottenTotalChars-- },
                            shape = RoundedCornerShape(8.dp),
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = SlateSurface),
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("decrement_chars_button")
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "Decrease", tint = TextPrimary)
                        }

                        FilledIconButton(
                            onClick = { if (forgottenTotalChars < 128) forgottenTotalChars++ },
                            shape = RoundedCornerShape(8.dp),
                            colors = IconButtonDefaults.filledIconButtonColors(containerColor = SlateSurface),
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("increment_chars_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Increase", tint = TextPrimary)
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
                        containerColor = CoralRegressed,
                        contentColor = Color(0xFF0F141C)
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
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "Back",
                        color = TextSecondary,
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
            TextSecondary
        } else {
            when (previewEval.outcome) {
                MemoryEngine.RecallOutcome.FULL_RECALL -> EmeraldPrimary
                MemoryEngine.RecallOutcome.IMPROVED_PARTIAL -> CyanAccent
                MemoryEngine.RecallOutcome.STABLE_PARTIAL -> EmeraldPrimary
                MemoryEngine.RecallOutcome.REGRESSIVE -> CoralRegressed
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
                    text = if (isEarlyReview) "EARLY REVIEW" else "DUE REVIEW",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isEarlyReview) CyanAccent else AmberDue,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = card.label,
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close",
                    tint = TextSecondary
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        ReviewTimingBanner(
            isEarlyReview = isEarlyReview,
            remainingMillis = remainingMillis
        )

        AnimatedVisibility(visible = card.hint.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = SlateContainer.copy(alpha = 0.5f),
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
                        tint = CyanAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Hint: ${card.hint}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }

        // Mastery progression tracker if streak is active (1 to 9)
        if (card.consecutiveFullRecalls in 1..9) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = EmeraldPrimary.copy(alpha = 0.1f),
                border = CardDefaults.outlinedCardBorder().copy(
                    brush = androidx.compose.ui.graphics.SolidColor(EmeraldPrimary.copy(alpha = 0.4f))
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
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Full Recall Streak: ${card.consecutiveFullRecalls}/10 · Purges stored length at 10",
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldPrimary,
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
            color = TextPrimary,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.testTag("recall_question_prompt")
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Try to remember this password, then drag the slider below.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Character Count Display & Slider
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = SlateContainer),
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
                    color = TextSecondary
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
                        inactiveTrackColor = SlateSurface
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = "0 chars", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Text(
                        text = "Baseline: ${card.lastRecalledChars} chars",
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanAccent,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(text = "${card.totalCharacters} chars", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Live Hysteresis Feedback Box (neutral muted when starting at 0/0)
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (isNeutralZero) SlateContainer else statusColor.copy(alpha = 0.12f),
            border = CardDefaults.outlinedCardBorder().copy(
                brush = androidx.compose.ui.graphics.SolidColor(
                    if (isNeutralZero) BorderOutline else statusColor.copy(alpha = 0.5f)
                )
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
                    Icons.Default.TrendingFlat
                } else {
                    when (previewEval.outcome) {
                        MemoryEngine.RecallOutcome.FULL_RECALL -> Icons.Default.CheckCircle
                        MemoryEngine.RecallOutcome.IMPROVED_PARTIAL -> Icons.Default.TrendingUp
                        MemoryEngine.RecallOutcome.STABLE_PARTIAL -> Icons.Default.TrendingFlat
                        MemoryEngine.RecallOutcome.REGRESSIVE -> Icons.Default.TrendingDown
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
                        color = if (isNeutralZero) TextPrimary else statusColor,
                        fontSize = 14.sp
                    )
                    Text(
                        text = if (isNeutralZero) {
                            "Move the slider if you remembered any, or confirm 0 to practice again in 2 min."
                        } else {
                            previewEval.explanation
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isNeutralZero) TextSecondary else TextPrimary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Quick Preset Chips
        Text(
            text = "Quick Presets",
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary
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
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = EmeraldPrimary.copy(alpha = 0.2f),
                    selectedLabelColor = EmeraldPrimary
                )
            )

            if (card.lastRecalledChars in 1 until card.totalCharacters) {
                FilterChip(
                    selected = currentRecalled == card.lastRecalledChars,
                    onClick = { sliderValue = card.lastRecalledChars.toFloat() },
                    label = { Text("Same (${card.lastRecalledChars})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = CyanAccent.copy(alpha = 0.2f),
                        selectedLabelColor = CyanAccent
                    )
                )
            }

            FilterChip(
                selected = currentRecalled == 0,
                onClick = { sliderValue = 0f },
                label = { Text("Forgot (0)") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = if (isNeutralZero) SlateContainerHigh else CoralRegressed.copy(alpha = 0.2f),
                    selectedLabelColor = if (isNeutralZero) TextPrimary else CoralRegressed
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
                    containerColor = if (isNeutralZero) SlateContainerHigh else statusColor,
                    contentColor = if (isNeutralZero) TextPrimary else Color(0xFF0F141C)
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
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Alarm,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Unsure / Ask Later (Snooze 1h)",
                    color = TextSecondary,
                    fontSize = 14.sp
                )
            }
        }
    }
}
