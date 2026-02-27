package com.dezignpool.crm.data.repository

import com.dezignpool.crm.data.local.database.ActivityDao
import com.dezignpool.crm.data.local.database.FollowUpDao
import com.dezignpool.crm.data.local.database.LeadDao
import com.dezignpool.crm.data.local.entities.ActivityEntity
import com.dezignpool.crm.data.local.entities.FollowUpEntity
import com.dezignpool.crm.data.local.entities.LeadEntity
import com.dezignpool.crm.domain.models.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Calendar
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LeadRepository @Inject constructor(
    private val leadDao: LeadDao,
    private val activityDao: ActivityDao,
    private val followUpDao: FollowUpDao
) {

    fun getAllLeads(): Flow<List<Lead>> =
        leadDao.getAllLeads().map { it.map(LeadEntity::toDomain) }

    fun getLeadsByStatus(status: LeadStatus): Flow<List<Lead>> =
        leadDao.getLeadsByStatus(status.name).map { it.map(LeadEntity::toDomain) }

    fun getActiveLeads(): Flow<List<Lead>> =
        leadDao.getActiveLeads().map { it.map(LeadEntity::toDomain) }

    fun getLeadById(id: String): Flow<Lead?> =
        leadDao.getLeadById(id).map { it?.toDomain() }

    fun searchLeads(query: String): Flow<List<Lead>> =
        leadDao.searchLeads(query).map { it.map(LeadEntity::toDomain) }

    fun getActivitiesForLead(leadId: String): Flow<List<Activity>> =
        activityDao.getActivitiesForLead(leadId).map { it.map(ActivityEntity::toDomain) }

    fun getRecentActivities(limit: Int = 20): Flow<List<Activity>> =
        activityDao.getRecentActivities(limit).map { it.map(ActivityEntity::toDomain) }

    fun getPendingFollowUps(): Flow<List<FollowUp>> =
        followUpDao.getPendingFollowUps().map { it.map(FollowUpEntity::toDomain) }

    suspend fun saveLead(lead: Lead) {
        leadDao.insertLead(LeadEntity.fromDomain(lead))
    }

    suspend fun updateLead(lead: Lead) {
        leadDao.updateLead(LeadEntity.fromDomain(lead.copy(updatedAt = System.currentTimeMillis())))
    }

    suspend fun updateLeadStatus(lead: Lead, newStatus: LeadStatus) {
        val timestamp = System.currentTimeMillis()
        leadDao.updateLeadStatus(lead.id, newStatus.name, timestamp)
        val activity = ActivityEntity(
            id = UUID.randomUUID().toString(),
            leadId = lead.id,
            type = ActivityType.STATUS_CHANGED.name,
            description = "Status changed from ${lead.status.displayName()} to ${newStatus.displayName()}",
            timestamp = timestamp,
            metadata = null
        )
        activityDao.insertActivity(activity)
    }

    suspend fun addNote(leadId: String, note: String) {
        val activity = ActivityEntity(
            id = UUID.randomUUID().toString(),
            leadId = leadId,
            type = ActivityType.NOTE_ADDED.name,
            description = note,
            timestamp = System.currentTimeMillis(),
            metadata = null
        )
        activityDao.insertActivity(activity)
    }

    suspend fun logCall(leadId: String, outcome: String) {
        val timestamp = System.currentTimeMillis()
        leadDao.incrementCallCount(leadId, timestamp)
        val activity = ActivityEntity(
            id = UUID.randomUUID().toString(),
            leadId = leadId,
            type = ActivityType.CALL_MADE.name,
            description = outcome,
            timestamp = timestamp,
            metadata = null
        )
        activityDao.insertActivity(activity)
    }

    suspend fun scheduleFollowUp(followUp: FollowUp) {
        followUpDao.insertFollowUp(FollowUpEntity.fromDomain(followUp))
        val activity = ActivityEntity(
            id = UUID.randomUUID().toString(),
            leadId = followUp.leadId,
            type = ActivityType.FOLLOW_UP_SCHEDULED.name,
            description = "Follow-up scheduled: ${followUp.type.displayName()}",
            timestamp = System.currentTimeMillis(),
            metadata = null
        )
        activityDao.insertActivity(activity)
    }

    suspend fun completeFollowUp(followUpId: String, outcome: String?) {
        followUpDao.markCompleted(followUpId, System.currentTimeMillis(), outcome)
    }

    suspend fun snoozeFollowUp(followUpId: String, snoozeUntil: Long) {
        followUpDao.snoozeFollowUp(followUpId, snoozeUntil)
    }

    suspend fun getDashboardStats(): DashboardStats {
        val calendar = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
        }
        val startOfMonth = calendar.timeInMillis
        val startOfDay = System.currentTimeMillis() - 86_400_000L

        return DashboardStats(
            totalLeads = leadDao.getTotalLeadsCount(),
            hotLeads = leadDao.getHotLeadsCount(),
            wonThisMonth = leadDao.getWonThisMonthCount(startOfMonth),
            conversionRate = leadDao.getConversionRate(),
            pendingFollowUps = followUpDao.getPendingCount(),
            newLeadsToday = leadDao.getNewTodayCount(startOfDay),
            revenueThisMonth = 0L // TODO: calculate from won leads
        )
    }

    suspend fun deleteLead(lead: Lead) {
        leadDao.deleteLead(LeadEntity.fromDomain(lead))
    }
}
