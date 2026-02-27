package com.dezignpool.crm.services

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.dezignpool.crm.DezignPoolApp
import com.dezignpool.crm.MainActivity
import com.dezignpool.crm.R
import com.dezignpool.crm.data.repository.LeadRepository
import com.dezignpool.crm.data.repository.MetaRepository
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class DezignPoolFirebaseMessagingService : FirebaseMessagingService() {

    @Inject lateinit var leadRepository: LeadRepository
    @Inject lateinit var metaRepository: MetaRepository

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        // TODO: Send token to server for targeted push notifications
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)

        val data = remoteMessage.data
        val notification = remoteMessage.notification

        when (data["type"]) {
            "new_lead" -> handleNewLead(data)
            "follow_up_reminder" -> handleFollowUpReminder(data)
            "daily_digest" -> handleDailyDigest(data)
            else -> {
                // Generic notification from Firebase Console
                notification?.let {
                    showNotification(
                        title = it.title ?: "DezignPool",
                        body = it.body ?: "",
                        channelId = DezignPoolApp.CHANNEL_NEW_LEADS,
                        notificationId = System.currentTimeMillis().toInt()
                    )
                }
            }
        }
    }

    private fun handleNewLead(data: Map<String, String>) {
        val leadName = data["lead_name"] ?: "New Lead"
        val source = data["source"] ?: "Meta Ads"
        val metaLeadId = data["meta_lead_id"]
        val pageId = data["page_id"]
        val accessToken = data["access_token"]

        // Show notification immediately
        showNotification(
            title = "🎯 New Lead!",
            body = "$leadName from $source",
            channelId = DezignPoolApp.CHANNEL_NEW_LEADS,
            notificationId = System.currentTimeMillis().toInt()
        )

        // Import lead from Meta if we have the IDs
        if (metaLeadId != null && pageId != null && accessToken != null) {
            serviceScope.launch {
                metaRepository.importLeadById(metaLeadId, accessToken, source)
            }
        }
    }

    private fun handleFollowUpReminder(data: Map<String, String>) {
        val leadName = data["lead_name"] ?: "Lead"
        val followUpType = data["type"] ?: "Follow-up"

        showNotification(
            title = "⏰ Follow-up Due",
            body = "$followUpType with $leadName",
            channelId = DezignPoolApp.CHANNEL_FOLLOWUPS,
            notificationId = System.currentTimeMillis().toInt()
        )
    }

    private fun handleDailyDigest(data: Map<String, String>) {
        val newLeads = data["new_leads"] ?: "0"
        val pending = data["pending_followups"] ?: "0"

        showNotification(
            title = "📊 Daily Digest - DezignPool",
            body = "$newLeads new leads today • $pending follow-ups pending",
            channelId = DezignPoolApp.CHANNEL_DIGEST,
            notificationId = DIGEST_NOTIFICATION_ID
        )
    }

    private fun showNotification(
        title: String,
        body: String,
        channelId: String,
        notificationId: Int
    ) {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(
                if (channelId == DezignPoolApp.CHANNEL_NEW_LEADS)
                    NotificationCompat.PRIORITY_HIGH
                else NotificationCompat.PRIORITY_DEFAULT
            )
            .build()

        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(notificationId, notification)
    }

    companion object {
        private const val DIGEST_NOTIFICATION_ID = 9001
    }
}
