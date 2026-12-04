package net.forkbox.passrecall.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import net.forkbox.passrecall.model.MemoryEngine
import net.forkbox.passrecall.model.PasswordCard
import net.forkbox.passrecall.ui.theme.BorderOutline
import net.forkbox.passrecall.ui.theme.EmeraldPrimary
import net.forkbox.passrecall.ui.theme.SlateSurface
import net.forkbox.passrecall.ui.theme.TextPrimary
import net.forkbox.passrecall.ui.theme.TextSecondary

@Composable
fun AllCaughtUpCard(
    soonestCard: PasswordCard?,
    upcomingCount: Int,
    celebrate: Boolean,
    modifier: Modifier = Modifier
) {
    val badgeScale = remember { Animatable(1f) }
    LaunchedEffect(celebrate) {
        if (celebrate) {
            badgeScale.snapTo(0.4f)
            badgeScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }

    var currentTimeMillis by remember(soonestCard?.id, soonestCard?.nextReviewDue) {
        mutableLongStateOf(System.currentTimeMillis())
    }
    LaunchedEffect(soonestCard?.id, soonestCard?.nextReviewDue) {
        if (soonestCard != null) {
            currentTimeMillis = System.currentTimeMillis()
            while (true) {
                delay(1000L)
                currentTimeMillis = System.currentTimeMillis()
            }
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("all_caught_up_card"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = SlateSurface),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = Brush.verticalGradient(
                colors = listOf(
                    EmeraldPrimary.copy(alpha = 0.55f),
                    BorderOutline
                )
            ),
            width = 1.5.dp
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .graphicsLayer {
                        scaleX = badgeScale.value
                        scaleY = badgeScale.value
                    }
                    .clip(CircleShape)
                    .background(EmeraldPrimary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "All caught up",
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "All caught up!",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                val subtitle = if (soonestCard != null) {
                    val waitText = MemoryEngine.formatCountdown(
                        soonestCard.nextReviewDue - currentTimeMillis,
                        includeSeconds = true
                    )
                    val targetWord = if (upcomingCount == 1) "1 target" else "$upcomingCount targets"
                    "Nothing due right now across $targetWord.\nNext: ${soonestCard.label} in $waitText."
                } else {
                    // Likely dead code right now, as this card shouldn't be shown then.
                    // Keeping as defense in depth anyway.
                    "Nothing due right now.\nYou'll be notified when your next review comes up."
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
    }
}
