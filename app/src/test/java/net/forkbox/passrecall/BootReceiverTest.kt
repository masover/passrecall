package net.forkbox.passrecall

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import net.forkbox.passrecall.data.AppDatabase
import net.forkbox.passrecall.model.PasswordCard
import net.forkbox.passrecall.receiver.BootReceiver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BootReceiverTest {

    @Test
    fun `boot receiver restores notifications for due cards and schedules alarm for future cards`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getInstance(context)
        val dao = db.passwordCardDao()

        val now = System.currentTimeMillis()
        val pastDueCard = PasswordCard(
            label = "RebootTestDue",
            totalCharacters = 12,
            currentStageIndex = 0,
            nextReviewDue = now - 10000L,
            isSpotlight = true
        )
        dao.insertCard(pastDueCard)

        val futureCard = PasswordCard(
            label = "RebootTestFuture",
            totalCharacters = 16,
            currentStageIndex = 1,
            nextReviewDue = now + 600000L,
            isSpotlight = false
        )
        dao.insertCard(futureCard)

        val receiver = BootReceiver()
        val intent = Intent(Intent.ACTION_BOOT_COMPLETED)
        receiver.onReceive(context, intent)

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val shadowNotificationManager = Shadows.shadowOf(notificationManager)

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val shadowAlarmManager = Shadows.shadowOf(alarmManager)

        // Wait up to 3 seconds for the async coroutine in BootReceiver to complete
        var scheduledAlarm: Any? = null
        for (i in 1..30) {
            val hasNotification = shadowNotificationManager.allNotifications.isNotEmpty()
            val alarms = shadowAlarmManager.scheduledAlarms
            if (hasNotification && alarms.isNotEmpty()) {
                scheduledAlarm = alarms.firstOrNull()
                break
            }
            delay(100)
        }

        assertNotNull("BootReceiver should have posted notification and scheduled alarm", scheduledAlarm)
        assertTrue("Notification should be posted for due card", shadowNotificationManager.allNotifications.isNotEmpty())
        val alarm = shadowAlarmManager.scheduledAlarms.firstOrNull()
        assertNotNull(alarm)
        assertEquals(futureCard.nextReviewDue, alarm!!.triggerAtTime)
    }
}
