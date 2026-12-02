package net.forkbox.passrecall.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import net.forkbox.passrecall.data.AppDatabase
import net.forkbox.passrecall.notification.AlarmScheduler

class NotificationDismissedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = AppDatabase.getInstance(context)
                val dao = db.passwordCardDao()
                val now = System.currentTimeMillis()

                // Check if any cards are still due for review
                val dueCards = dao.getCardsDueBefore(now)
                if (dueCards.isNotEmpty()) {
                    // Accidental dismissal: resurface notification in 5 minutes
                    val resurfaceTime = now + (5 * 60 * 1000L)
                    AlarmScheduler.scheduleNextAlarm(context, resurfaceTime)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
