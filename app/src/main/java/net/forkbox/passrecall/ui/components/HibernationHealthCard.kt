package net.forkbox.passrecall.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.forkbox.passrecall.notification.HibernationHelper
import net.forkbox.passrecall.ui.theme.PassRecallTheme

/**
 * Preventative home-screen card warning users with >1-day review intervals about Android's
 * App Hibernation ("Manage app if unused"), which revokes notification permissions
 * after ~90 days of inactivity.
 *
 * Design note: Intentionally non-dismissible so users do not silence the prompt at Day 3 and
 * lose long-horizon reminders months later. Trade-off: some OEM ROMs (e.g., aggressive MIUI or
 * ColorOS forks) bury or replace the standard AOSP toggle with vendor battery/auto-launch menus;
 * if PackageManagerCompat still reports restrictions active after a vendor workaround on those
 * devices, adding a dismiss option later may be warranted.
 */
@Composable
fun HibernationHealthCard(
    onKeepAppActive: () -> Unit,
    modifier: Modifier = Modifier
) {
    val toggleLabel = remember { HibernationHelper.getUnusedToggleLabel() }
    val colors = PassRecallTheme.colors
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.tintSurface(colors.cyanAccent, standardAlpha = 0.10f),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = SolidColor(colors.accentBorder(colors.cyanAccent, standardAlpha = 0.65f)),
            width = colors.borderWidth
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("hibernation_warning_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Shield,
                    contentDescription = null,
                    tint = colors.cyanAccent,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Keep notifications working",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.cyanAccent
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "If it gets long enough between reviews, Android may stop sending notifications! Turn off \"$toggleLabel\" to keep getting notified.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textPrimary,
                lineHeight = 18.sp
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onKeepAppActive,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.cyanAccent,
                    contentColor = colors.onAccent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("keep_app_active_button")
            ) {
                Icon(
                    imageVector = Icons.Default.VerifiedUser,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Keep App Active",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        }
    }
}
