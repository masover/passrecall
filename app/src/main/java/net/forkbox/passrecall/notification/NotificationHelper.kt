package net.forkbox.passrecall.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import net.forkbox.passrecall.MainActivity
import net.forkbox.passrecall.R
import net.forkbox.passrecall.receiver.NotificationDismissedReceiver
import net.forkbox.passrecall.receiver.SnoozeReceiver

object NotificationHelper {

    const val CHANNEL_ID = "passrecall_reviews"
    const val CHANNEL_NAME = "Password Review Reminders"
    const val NOTIFICATION_ID = 1001

    const val EXTRA_OPEN_REVIEW = "extra_open_review"
    const val EXTRA_CARD_ID = "extra_card_id"

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Strict single notification for password recall intervals"
                enableLights(true)
                enableVibration(true)
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    /**
     * Checks if notifications are globally enabled AND the specific review reminder channel is enabled.
     */
    fun areNotificationsEnabled(context: Context): Boolean {
        val managerCompat = androidx.core.app.NotificationManagerCompat.from(context)
        if (!managerCompat.areNotificationsEnabled()) {
            return false
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            val channel = manager?.getNotificationChannel(CHANNEL_ID)
            if (channel != null && channel.importance == NotificationManager.IMPORTANCE_NONE) {
                return false
            }
        }
        return true
    }

    /**
     * Checks if the specific review channel was turned off even if global notifications are allowed.
     */
    fun isChannelSpecificallyDisabled(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            val channel = manager?.getNotificationChannel(CHANNEL_ID)
            return channel != null && channel.importance == NotificationManager.IMPORTANCE_NONE
        }
        return false
    }

    /**
     * Posts or replaces the single active notification.
     * Guaranteed to replace any previous notification because it uses the fixed NOTIFICATION_ID (1001).
     */
    fun showReviewNotification(
        context: Context,
        cardId: Long,
        cardLabel: String,
        totalChars: Int,
        otherDueCount: Int = 0
    ) {
        createNotificationChannel(context)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_REVIEW, true)
            putExtra(EXTRA_CARD_ID, cardId)
        }
        val openPendingIntent = PendingIntent.getActivity(
            context,
            101,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Action: Snooze / Ask Later (1 hour) directly from notification shade
        val snoozeIntent = Intent(context, SnoozeReceiver::class.java).apply {
            putExtra(EXTRA_CARD_ID, cardId)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            102,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Triggered when user swipes away / cancels the notification
        val dismissIntent = Intent(context, NotificationDismissedReceiver::class.java)
        val dismissPendingIntent = PendingIntent.getBroadcast(
            context,
            103,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (otherDueCount > 0) {
            "Review due: $cardLabel (+$otherDueCount more)"
        } else {
            "Review due: $cardLabel"
        }

        val contentText = if (totalChars > 0) {
            "$totalChars characters · Tap to review"
        } else {
            "Mastered recall · Tap to review"
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(contentText)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(openPendingIntent)
            .setDeleteIntent(dismissPendingIntent)
            .addAction(R.drawable.ic_notification, "Review Now", openPendingIntent)
            .addAction(R.drawable.ic_notification, "Ask Later (1h)", snoozePendingIntent)
            .setOnlyAlertOnce(true)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID, notification)
    }

    fun dismissNotification(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.cancel(NOTIFICATION_ID)
    }
}
