package com.dezignpool.crm

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class DezignPoolApp : Application(), Configuration.Provider {

    @Inject lateinit var workerFactory: HiltWorkerFactory

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager =
                getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            // New Leads Channel
            NotificationChannel(
                CHANNEL_NEW_LEADS,
                getString(R.string.notif_channel_leads),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications for new leads from Meta Ads"
                enableLights(true)
                enableVibration(true)
                notificationManager.createNotificationChannel(this)
            }

            // Follow-up Reminders Channel
            NotificationChannel(
                CHANNEL_FOLLOWUPS,
                getString(R.string.notif_channel_followups),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Reminders for scheduled follow-ups"
                notificationManager.createNotificationChannel(this)
            }

            // Daily Digest Channel
            NotificationChannel(
                CHANNEL_DIGEST,
                getString(R.string.notif_channel_digest),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Daily summary of lead activity"
                notificationManager.createNotificationChannel(this)
            }
        }
    }

    companion object {
        const val CHANNEL_NEW_LEADS = "channel_new_leads"
        const val CHANNEL_FOLLOWUPS = "channel_followups"
        const val CHANNEL_DIGEST = "channel_digest"
    }
}
