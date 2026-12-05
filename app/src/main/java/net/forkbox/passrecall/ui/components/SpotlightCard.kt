package net.forkbox.passrecall.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.forkbox.passrecall.model.MemoryEngine
import net.forkbox.passrecall.model.PasswordCard
import net.forkbox.passrecall.ui.theme.PassRecallTheme
import kotlinx.coroutines.delay

@Composable
fun SpotlightCard(
    card: PasswordCard,
    onStartReview: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    onSnooze: (() -> Unit)? = null,
    testTag: String = "spotlight_card"
) {
    var currentTime by remember(card.id, card.nextReviewDue) {
        mutableLongStateOf(System.currentTimeMillis())
    }

    LaunchedEffect(card.id, card.nextReviewDue) {
        currentTime = System.currentTimeMillis()
        while (currentTime < card.nextReviewDue) {
            delay(1000L)
            currentTime = System.currentTimeMillis()
        }
    }

    val isDue = currentTime >= card.nextReviewDue
    val diffMillis = card.nextReviewDue - currentTime
    val countdownText = remember(currentTime, card.nextReviewDue) {
        if (isDue) {
            "Due Now"
        } else {
            "Due in ${MemoryEngine.formatCountdown(diffMillis, includeSeconds = true)}"
        }
    }

    val progress = if (card.totalCharacters > 0) {
        (card.lastRecalledChars.toFloat() / card.totalCharacters.toFloat()).coerceIn(0f, 1f)
    } else {
        1f
    }

    val currentIntervalStr = MemoryEngine.formatInterval(card.currentIntervalMinutes)
    val colors = PassRecallTheme.colors

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = colors.slateSurface
        ),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = Brush.verticalGradient(
                colors = listOf(
                    if (isDue) colors.accentBorder(colors.amberDue, 0.8f) else colors.accentBorder(colors.emeraldPrimary, 0.5f),
                    colors.borderOutline
                )
            ),
            width = 1.5.dp
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            // Header Row: Badge & Action icons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isDue) colors.tintSurface(colors.amberDue, 0.15f) else colors.tintSurface(colors.emeraldPrimary, 0.12f),
                    border = CardDefaults.outlinedCardBorder().copy(
                        brush = Brush.horizontalGradient(
                            listOf(
                                if (isDue) colors.accentBorder(colors.amberDue, 0.6f) else colors.accentBorder(colors.emeraldPrimary, 0.5f),
                                if (colors.isHighContrast) colors.borderOutline else Color.Transparent
                            )
                        ),
                        width = colors.borderWidth
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (isDue) colors.amberDue else colors.emeraldPrimary)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = countdownText,
                            color = if (isDue) colors.amberDue else colors.emeraldPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("edit_card_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit target",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_card_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete target",
                            tint = if (colors.isHighContrast) colors.coralRegressed else colors.coralRegressed.copy(alpha = 0.8f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Title & Key Length
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.slateContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Key,
                        contentDescription = null,
                        tint = colors.emeraldPrimary,
                        modifier = Modifier.size(26.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = card.label,
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (card.isLengthDropped) "Mastered · Length Purged (Zero-Knowledge)" else "${card.totalCharacters} characters target",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (card.isLengthDropped) colors.emeraldPrimary else colors.textSecondary,
                        fontWeight = if (card.isLengthDropped) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }

            // Optional structural hint
            AnimatedVisibility(visible = card.hint.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (colors.isHighContrast) colors.slateContainer else colors.slateContainer.copy(alpha = 0.7f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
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
                            text = card.hint,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Recall Progress Bar / Zero-Knowledge Indicator
            Column(modifier = Modifier.fillMaxWidth()) {
                if (card.isLengthDropped) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Zero-Knowledge State",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary
                        )
                        Text(
                            text = "10/10 Full Recalls (Mastered)",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.emeraldPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { 1f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = colors.emeraldPrimary,
                        trackColor = colors.slateContainer
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Last Recalled",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary
                        )
                        Text(
                            text = "${card.lastRecalledChars} of ${card.totalCharacters} chars (${(progress * 100).toInt()}%)",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (progress >= 1f) colors.emeraldPrimary else colors.cyanAccent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = if (progress >= 1f) colors.emeraldPrimary else colors.cyanAccent,
                        trackColor = colors.slateContainer
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Stage info chip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.slateContainer)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Stage ${card.currentStageIndex}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }

                Text(
                    text = "$currentIntervalStr interval",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.emeraldPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Primary Full-Width Review Action
            Button(
                onClick = onStartReview,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("review_action_button"),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isDue) colors.amberDue else colors.emeraldPrimary,
                    contentColor = colors.onAccent
                )
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isDue) "Review Now" else "Review Early",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
            }
        }
    }
}
