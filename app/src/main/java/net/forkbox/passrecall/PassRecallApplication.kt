package net.forkbox.passrecall

import android.app.Application
import net.forkbox.passrecall.data.AppDatabase
import net.forkbox.passrecall.data.PasswordRepository
import net.forkbox.passrecall.notification.NotificationHelper

class PassRecallApplication : Application() {

    val database by lazy { AppDatabase.getInstance(this) }
    val repository by lazy { PasswordRepository(database.passwordCardDao(), this) }

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createNotificationChannel(this)
    }
}
