package net.forkbox.passrecall.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import net.forkbox.passrecall.data.AppDatabase
import net.forkbox.passrecall.model.MemoryEngine
import net.forkbox.passrecall.notification.AlarmScheduler
import net.forkbox.passrecall.notification.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class SnoozeReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val cardId = intent?.getLongExtra(NotificationHelper.EXTRA_CARD_ID, -1L) ?: -1L
        NotificationHelper.dismissNotification(context)

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AppDatabase.getInstance(context)
                val dao = db.passwordCardDao()
                val now = System.currentTimeMillis()

                val card = if (cardId != -1L) dao.getCardById(cardId) else dao.getEarliestDueCard()
                if (card != null) {
                    val snoozeMillis = MemoryEngine.SNOOZE_DURATION_MINUTES * 60 * 1000L
                    val updated = card.copy(
                        nextReviewDue = now + snoozeMillis,
                        notificationState = net.forkbox.passrecall.model.PasswordCard.STATE_SNOOZED
                    )
                    dao.updateCard(updated)
                }

                // Reschedule for next strictly future card
                val nextFuture = dao.getNextFutureDueCard(now)
                if (nextFuture != null) {
                    AlarmScheduler.scheduleNextAlarm(context, nextFuture.nextReviewDue)
                } else {
                    AlarmScheduler.cancelAlarm(context)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
