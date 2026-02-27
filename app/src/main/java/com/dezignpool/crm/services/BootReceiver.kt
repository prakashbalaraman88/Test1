package com.dezignpool.crm.services

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            schedulePeriodicSync(context)
        }
    }

    companion object {
        fun schedulePeriodicSync(context: Context) {
            // Schedule lead sync every 30 minutes
            val syncRequest = PeriodicWorkRequestBuilder<LeadSyncWorker>(
                repeatInterval = 30,
                repeatIntervalTimeUnit = TimeUnit.MINUTES
            ).build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "lead_sync",
                ExistingPeriodicWorkPolicy.KEEP,
                syncRequest
            )

            // Schedule daily digest at 9 AM
            val digestRequest = PeriodicWorkRequestBuilder<DailyDigestWorker>(
                repeatInterval = 24,
                repeatIntervalTimeUnit = TimeUnit.HOURS
            ).build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "daily_digest",
                ExistingPeriodicWorkPolicy.KEEP,
                digestRequest
            )
        }
    }
}
