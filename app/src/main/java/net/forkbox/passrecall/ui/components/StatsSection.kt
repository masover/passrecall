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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.forkbox.passrecall.model.MemoryEngine
import net.forkbox.passrecall.model.ReviewLog
import net.forkbox.passrecall.ui.theme.PassRecallTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StatsSection(
    recentLogs: List<ReviewLog>,
    modifier: Modifier = Modifier
) {
    val timeFormatter = remember { SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()) }
    val colors = PassRecallTheme.colors

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("stats_section")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.History,
                contentDescription = null,
                tint = colors.cyanAccent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (recentLogs.isNotEmpty()) "Recall History (Past 7 Days · ${recentLogs.size})" else "Recall History (Past 7 Days)",
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (recentLogs.isEmpty()) {
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = colors.slateSurface),
                border = CardDefaults.outlinedCardBorder().copy(
                    brush = SolidColor(colors.borderOutline),
                    width = colors.borderWidth
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("empty_history_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "No reviews in the past 7 days. Completed recalls will appear here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }
        } else {
            recentLogs.take(20).forEach { log ->
                key(log.id) {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = colors.slateSurface),
                        border = CardDefaults.outlinedCardBorder().copy(
                            brush = SolidColor(colors.borderOutline),
                            width = colors.borderWidth
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp)
                            .testTag("history_log_${log.id}")
                    ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val isMastered = log.totalChars == 0
                        val isMasteredPass = isMastered && log.outcomeName == MemoryEngine.RecallOutcome.FULL_RECALL.name
                        val outcomeColor = when {
                            isMasteredPass -> colors.emeraldPrimary
                            isMastered -> colors.coralRegressed
                            log.recalledChars == log.totalChars -> colors.emeraldPrimary
                            log.deltaChars > 0 -> colors.cyanAccent
                            log.deltaChars == 0 -> colors.emeraldPrimary
                            else -> colors.coralRegressed
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(outcomeColor)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = log.cardLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                val formattedDate = remember(log.reviewedAt) {
                                    timeFormatter.format(Date(log.reviewedAt))
                                }
                                Text(
                                    text = formattedDate,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (isMastered) {
                                    if (isMasteredPass) "Pass (Mastered)" else "Forgot"
                                } else {
                                    "${log.recalledChars}/${log.totalChars} chars"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = outcomeColor,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isMastered) {
                                    if (isMasteredPass) "Full Recall" else "Reset Baseline"
                                } else {
                                    if (log.deltaChars >= 0) "+${log.deltaChars} delta" else "${log.deltaChars} delta"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                    }
                }
                }
            }
        }
    }
}
