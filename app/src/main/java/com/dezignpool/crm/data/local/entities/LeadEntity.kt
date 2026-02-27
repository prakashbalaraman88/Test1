package com.dezignpool.crm.data.local.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.dezignpool.crm.domain.models.*

@Entity(
    tableName = "leads",
    indices = [
        Index(value = ["status"]),
        Index(value = ["score"]),
        Index(value = ["createdAt"]),
        Index(value = ["metaLeadId"], unique = true)
    ]
)
data class LeadEntity(
    @PrimaryKey val id: String,
    val name: String,
    val phone: String,
    val email: String,
    val source: String, // LeadSource.name()
    val campaign: String,
    val adId: String,
    val projectType: String, // ProjectType.name()
    val budgetMin: Long,
    val budgetMax: Long,
    val budgetCurrency: String,
    val location: String,
    val status: String, // LeadStatus.name()
    val score: String, // LeadScore.name()
    val priority: String, // Priority.name()
    val notes: String,
    val metaLeadId: String,
    val createdAt: Long,
    val updatedAt: Long,
    val lastContactedAt: Long?,
    val followUpScheduledAt: Long?,
    val whatsappMessageCount: Int,
    val callCount: Int,
    val avatarColor: Int
) {
    fun toDomain(): Lead = Lead(
        id = id,
        name = name,
        phone = phone,
        email = email,
        source = LeadSource.valueOf(source),
        campaign = campaign,
        adId = adId,
        projectType = ProjectType.valueOf(projectType),
        budget = Budget(budgetMin, budgetMax, budgetCurrency),
        location = location,
        status = LeadStatus.valueOf(status),
        score = LeadScore.valueOf(score),
        priority = Priority.valueOf(priority),
        notes = notes,
        metaLeadId = metaLeadId,
        createdAt = createdAt,
        updatedAt = updatedAt,
        lastContactedAt = lastContactedAt,
        followUpScheduledAt = followUpScheduledAt,
        whatsappMessageCount = whatsappMessageCount,
        callCount = callCount,
        avatarColor = avatarColor
    )

    companion object {
        fun fromDomain(lead: Lead): LeadEntity = LeadEntity(
            id = lead.id,
            name = lead.name,
            phone = lead.phone,
            email = lead.email,
            source = lead.source.name,
            campaign = lead.campaign,
            adId = lead.adId,
            projectType = lead.projectType.name,
            budgetMin = lead.budget.min,
            budgetMax = lead.budget.max,
            budgetCurrency = lead.budget.currency,
            location = lead.location,
            status = lead.status.name,
            score = lead.score.name,
            priority = lead.priority.name,
            notes = lead.notes,
            metaLeadId = lead.metaLeadId,
            createdAt = lead.createdAt,
            updatedAt = lead.updatedAt,
            lastContactedAt = lead.lastContactedAt,
            followUpScheduledAt = lead.followUpScheduledAt,
            whatsappMessageCount = lead.whatsappMessageCount,
            callCount = lead.callCount,
            avatarColor = lead.avatarColor
        )
    }
}
