package net.forkbox.passrecall.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import net.forkbox.passrecall.data.AppDatabase
import net.forkbox.passrecall.notification.AlarmScheduler
import net.forkbox.passrecall.notification.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED ||
            intent?.action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val db = AppDatabase.getInstance(context)
                    val dao = db.passwordCardDao()
                    val now = System.currentTimeMillis()

                    val dueCards = dao.getCardsDueBefore(now)
                    if (dueCards.isNotEmpty()) {
                        val primary = dueCards.firstOrNull { it.isSpotlight } ?: dueCards.firstOrNull()
                        if (primary != null) {
                            NotificationHelper.showReviewNotification(
                                context = context,
                                cardId = primary.id,
                                cardLabel = primary.label,
                                totalChars = primary.totalCharacters,
                                otherDueCount = (dueCards.size - 1).coerceAtLeast(0)
                            )
                        }
                    }

                    val nextFuture = dao.getNextFutureDueCard(now)
                    if (nextFuture != null) {
                        AlarmScheduler.scheduleNextAlarm(context, nextFuture.nextReviewDue)
                    } else {
                        AlarmScheduler.cancelAlarm(context)
                    }
                } finally {
                    pendingResult?.finish()
                }
            }
        }
    }
}
