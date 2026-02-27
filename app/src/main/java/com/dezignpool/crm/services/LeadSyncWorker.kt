package com.dezignpool.crm.services

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.hilt.work.HiltWorker
import androidx.work.*
import com.dezignpool.crm.DezignPoolApp
import com.dezignpool.crm.MainActivity
import com.dezignpool.crm.R
import com.dezignpool.crm.data.repository.LeadRepository
import com.dezignpool.crm.data.repository.MetaRepository
import com.dezignpool.crm.data.repository.WhatsAppRepository
import com.dezignpool.crm.domain.models.*
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import android.app.PendingIntent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * Background worker that syncs leads from Meta Ads
 * and sends automated WhatsApp follow-ups
 */
@HiltWorker
class LeadSyncWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val metaRepository: MetaRepository,
    private val leadRepository: LeadRepository,
    private val whatsAppRepository: WhatsAppRepository
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            // Get credentials from DataStore/prefs (placeholder)
            val pageId = inputData.getString("page_id") ?: return@withContext Result.success()
            val accessToken = inputData.getString("access_token") ?: return@withContext Result.success()
            val whatsAppToken = inputData.getString("whatsapp_token") ?: ""
            val phoneNumberId = inputData.getString("phone_number_id") ?: ""

            // Sync from Meta
            val syncResult = metaRepository.syncLeadsFromMeta(pageId, accessToken)
            val newLeadCount = syncResult.getOrElse { 0 }

            if (newLeadCount > 0) {
                showNewLeadNotification(newLeadCount)
            }

            // Auto-send WhatsApp messages to new leads
            if (whatsAppToken.isNotEmpty() && phoneNumberId.isNotEmpty()) {
                sendAutoWhatsAppMessages(whatsAppToken, phoneNumberId)
            }

            Result.success()
        } catch (e: Exception) {
            if (runAttemptCount < 3) Result.retry() else Result.failure()
        }
    }

    private suspend fun sendAutoWhatsAppMessages(whatsAppToken: String, phoneNumberId: String) {
        val newLeads = leadRepository.getLeadsByStatus(LeadStatus.NEW).first()
        val activeTemplates = whatsAppRepository.getActiveTemplates().first()

        val welcomeTemplate = activeTemplates.firstOrNull { it.type == TemplateType.WELCOME }
            ?: return

        newLeads.filter { lead ->
            lead.whatsappMessageCount == 0 &&
            System.currentTimeMillis() - lead.createdAt < 3_600_000 // Within 1 hour of creation
        }.take(10).forEach { lead ->
            val message = whatsAppRepository.fillTemplateVariables(welcomeTemplate, lead)
            whatsAppRepository.sendMessage(lead, message, phoneNumberId, whatsAppToken)
        }

        // Day 1 follow-ups
        val day1Template = activeTemplates.firstOrNull { it.type == TemplateType.FOLLOW_UP_D1 }
        day1Template?.let { template ->
            val day1Leads = leadRepository.getLeadsByStatus(LeadStatus.CONTACTED).first()
            day1Leads.filter { lead ->
                val hoursSinceCreation = (System.currentTimeMillis() - lead.createdAt) / 3_600_000
                hoursSinceCreation in 20..28 // ~Day 1
            }.take(20).forEach { lead ->
                val message = whatsAppRepository.fillTemplateVariables(template, lead)
                whatsAppRepository.sendMessage(lead, message, phoneNumberId, whatsAppToken)
            }
        }
    }

    private fun showNewLeadNotification(count: Int) {
        val intent = android.content.Intent(applicationContext, MainActivity::class.java)
        val pendingIntent = android.app.PendingIntent.getActivity(
            applicationContext, 0, intent,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(applicationContext, DezignPoolApp.CHANNEL_NEW_LEADS)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("🎯 $count New Lead${if (count > 1) "s" else ""}!")
            .setContentText("New leads synced from Meta Ads")
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(System.currentTimeMillis().toInt(), notification)
    }
}

/**
 * Worker for sending daily digest notifications
 */
@HiltWorker
class DailyDigestWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val leadRepository: LeadRepository
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            val stats = leadRepository.getDashboardStats()

            val notification = NotificationCompat.Builder(
                applicationContext,
                DezignPoolApp.CHANNEL_DIGEST
            )
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle("📊 DezignPool Daily Summary")
                .setContentText(
                    "${stats.newLeadsToday} new leads • ${stats.hotLeads} hot • " +
                    "${stats.pendingFollowUps} follow-ups due"
                )
                .setStyle(
                    NotificationCompat.BigTextStyle().bigText(
                        """
                        📈 Today's Overview:
                        • New leads today: ${stats.newLeadsToday}
                        • Total hot leads: ${stats.hotLeads}
                        • Won this month: ${stats.wonThisMonth}
                        • Pending follow-ups: ${stats.pendingFollowUps}
                        • Conversion rate: ${stats.conversionRate.toInt()}%
                        """.trimIndent()
                    )
                )
                .setAutoCancel(true)
                .build()

            val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.notify(DezignPoolApp.CHANNEL_DIGEST.hashCode(), notification)
            Result.success()
        } catch (e: Exception) {
            Result.failure()
        }
    }
}
