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

class ReviewReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AppDatabase.getInstance(context)
                val dao = db.passwordCardDao()
                val now = System.currentTimeMillis()

                val dueCards = dao.getCardsDueBefore(now)
                if (dueCards.isNotEmpty()) {
                    dao.markDueCardsAsDelivered(now)

                    // Prioritize spotlight card if due, otherwise first due card
                    val primaryCard = dueCards.firstOrNull { it.isSpotlight } ?: dueCards.firstOrNull()
                    if (primaryCard != null) {
                        val otherCount = (dueCards.size - 1).coerceAtLeast(0)
                        NotificationHelper.showReviewNotification(
                            context = context,
                            cardId = primaryCard.id,
                            cardLabel = primaryCard.label,
                            totalChars = primaryCard.totalCharacters,
                            otherDueCount = otherCount
                        )
                    }
                }

                // CRITICAL FIX: Only schedule next alarm for cards that are strictly in the FUTURE.
                // Never schedule an alarm for an already-due card, which caused an infinite 1-second loop.
                val nextFutureCard = dao.getNextFutureDueCard(now)
                if (nextFutureCard != null) {
                    AlarmScheduler.scheduleNextAlarm(context, nextFutureCard.nextReviewDue)
                } else {
                    AlarmScheduler.cancelAlarm(context)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
