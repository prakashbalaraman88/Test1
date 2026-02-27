package com.dezignpool.crm.data.local.database

import androidx.room.*
import com.dezignpool.crm.data.local.entities.FollowUpEntity
import com.dezignpool.crm.data.local.entities.WhatsAppTemplateEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FollowUpDao {

    @Query("SELECT * FROM follow_ups WHERE status = 'PENDING' ORDER BY scheduledAt ASC")
    fun getPendingFollowUps(): Flow<List<FollowUpEntity>>

    @Query("SELECT * FROM follow_ups WHERE leadId = :leadId ORDER BY scheduledAt DESC")
    fun getFollowUpsForLead(leadId: String): Flow<List<FollowUpEntity>>

    @Query("SELECT * FROM follow_ups WHERE scheduledAt BETWEEN :start AND :end AND status = 'PENDING'")
    suspend fun getFollowUpsBetween(start: Long, end: Long): List<FollowUpEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFollowUp(followUp: FollowUpEntity)

    @Update
    suspend fun updateFollowUp(followUp: FollowUpEntity)

    @Delete
    suspend fun deleteFollowUp(followUp: FollowUpEntity)

    @Query("UPDATE follow_ups SET status = 'COMPLETED', completedAt = :timestamp, outcome = :outcome WHERE id = :id")
    suspend fun markCompleted(id: String, timestamp: Long, outcome: String?)

    @Query("UPDATE follow_ups SET status = 'SNOOZED', scheduledAt = :newTime WHERE id = :id")
    suspend fun snoozeFollowUp(id: String, newTime: Long)

    @Query("SELECT COUNT(*) FROM follow_ups WHERE status = 'PENDING'")
    suspend fun getPendingCount(): Int
}

@Dao
interface WhatsAppTemplateDao {

    @Query("SELECT * FROM whatsapp_templates ORDER BY type ASC, createdAt DESC")
    fun getAllTemplates(): Flow<List<WhatsAppTemplateEntity>>

    @Query("SELECT * FROM whatsapp_templates WHERE isActive = 1 ORDER BY sendAfterDays ASC")
    fun getActiveTemplates(): Flow<List<WhatsAppTemplateEntity>>

    @Query("SELECT * FROM whatsapp_templates WHERE id = :id LIMIT 1")
    suspend fun getTemplateById(id: String): WhatsAppTemplateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplate(template: WhatsAppTemplateEntity)

    @Update
    suspend fun updateTemplate(template: WhatsAppTemplateEntity)

    @Delete
    suspend fun deleteTemplate(template: WhatsAppTemplateEntity)

    @Query("UPDATE whatsapp_templates SET usageCount = usageCount + 1 WHERE id = :id")
    suspend fun incrementUsageCount(id: String)

    @Query("SELECT COUNT(*) FROM whatsapp_templates")
    suspend fun getTemplateCount(): Int
}
