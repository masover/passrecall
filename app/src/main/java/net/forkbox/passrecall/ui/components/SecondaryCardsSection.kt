package net.forkbox.passrecall.ui.components

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import net.forkbox.passrecall.model.MemoryEngine
import net.forkbox.passrecall.model.PasswordCard
import net.forkbox.passrecall.ui.theme.PassRecallTheme

@Composable
fun SecondaryCardsSection(
    cards: List<PasswordCard>,
    onReviewCard: (PasswordCard) -> Unit,
    onEditCard: (PasswordCard) -> Unit,
    onDeleteCard: (PasswordCard) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Upcoming Reviews (${cards.size})"
) {
    if (cards.isEmpty()) return
    val colors = PassRecallTheme.colors

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        cards.forEach { card ->
            key(card.id) {
                SecondaryCardItem(
                    card = card,
                    onReviewCard = { onReviewCard(card) },
                    onEditCard = { onEditCard(card) },
                    onDeleteCard = { onDeleteCard(card) },
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun SecondaryCardItem(
    card: PasswordCard,
    onReviewCard: () -> Unit,
    onEditCard: () -> Unit,
    onDeleteCard: () -> Unit,
    modifier: Modifier = Modifier
) {
    var currentTime by remember(card.id, card.nextReviewDue) {
        mutableLongStateOf(System.currentTimeMillis())
    }

    LaunchedEffect(card.id, card.nextReviewDue) {
        currentTime = System.currentTimeMillis()
        while (currentTime < card.nextReviewDue) {
            val remaining = (card.nextReviewDue - currentTime).coerceAtLeast(0L)
            val stepDelay = when {
                remaining <= 15_000L -> remaining + 50L
                remaining <= 65_000L -> 15_000L
                else -> 30_000L
            }
            delay(stepDelay)
            currentTime = System.currentTimeMillis()
        }
    }

    val isDue = currentTime >= card.nextReviewDue
    val diffMillis = card.nextReviewDue - currentTime
    val dueStr = remember(currentTime, card.nextReviewDue) {
        if (isDue) {
            "Due Now"
        } else {
            "in ${MemoryEngine.formatCountdown(diffMillis, includeSeconds = false)}"
        }
    }

    val intervalStr = MemoryEngine.formatInterval(card.currentIntervalMinutes)

    val colors = PassRecallTheme.colors

    Card(
        onClick = onEditCard,
        modifier = modifier
            .fillMaxWidth()
            .testTag("secondary_card_${card.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colors.slateSurface),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = SolidColor(colors.borderOutline),
            width = colors.borderWidth
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.slateContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Key,
                    contentDescription = null,
                    tint = if (isDue) colors.amberDue else colors.cyanAccent,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = card.label,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (card.isLengthDropped) "Mastered (10/10)" else "${card.lastRecalledChars}/${card.totalCharacters} chars",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (card.isLengthDropped) colors.emeraldPrimary else colors.textSecondary,
                        fontWeight = if (card.isLengthDropped) FontWeight.SemiBold else FontWeight.Normal
                    )
                    Text(
                        text = " · Due $dueStr",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isDue) colors.amberDue else colors.emeraldPrimary,
                        fontWeight = if (isDue) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }

            IconButton(
                onClick = onReviewCard,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("review_early_${card.id}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.PlayCircle,
                    contentDescription = if (isDue) "Review Now" else "Review Early",
                    tint = when {
                        isDue -> colors.amberDue
                        colors.isHighContrast -> colors.textSecondary
                        else -> colors.textSecondary.copy(alpha = 0.78f)
                    },
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}
