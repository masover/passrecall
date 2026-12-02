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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import net.forkbox.passrecall.model.MemoryEngine
import net.forkbox.passrecall.model.PasswordCard
import net.forkbox.passrecall.ui.theme.AmberDue
import net.forkbox.passrecall.ui.theme.BorderOutline
import net.forkbox.passrecall.ui.theme.CyanAccent
import net.forkbox.passrecall.ui.theme.EmeraldPrimary
import net.forkbox.passrecall.ui.theme.SlateContainer
import net.forkbox.passrecall.ui.theme.SlateSurface
import net.forkbox.passrecall.ui.theme.TextPrimary
import net.forkbox.passrecall.ui.theme.TextSecondary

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

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        cards.forEach { card ->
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

@Composable
private fun SecondaryCardItem(
    card: PasswordCard,
    onReviewCard: () -> Unit,
    onEditCard: () -> Unit,
    onDeleteCard: () -> Unit,
    modifier: Modifier = Modifier
) {
    var currentTime by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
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

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("secondary_card_${card.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SlateSurface),
        border = CardDefaults.outlinedCardBorder().copy(brush = SolidColor(BorderOutline))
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
                    .background(SlateContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Key,
                    contentDescription = null,
                    tint = if (isDue) AmberDue else CyanAccent,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = card.label,
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (card.isLengthDropped) "Mastered (10/10)" else "${card.lastRecalledChars}/${card.totalCharacters} chars",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (card.isLengthDropped) EmeraldPrimary else TextSecondary,
                        fontWeight = if (card.isLengthDropped) FontWeight.SemiBold else FontWeight.Normal
                    )
                    Text(
                        text = " · Due $dueStr",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isDue) AmberDue else EmeraldPrimary,
                        fontWeight = if (isDue) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onReviewCard,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("review_early_${card.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "Review Early",
                        tint = if (isDue) AmberDue else EmeraldPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = onEditCard,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("edit_card_${card.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit target",
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = onDeleteCard,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("delete_card_${card.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Delete",
                        tint = TextSecondary.copy(alpha = 0.6f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
