package com.dezignpool.crm.data.local.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.dezignpool.crm.domain.models.FollowUp
import com.dezignpool.crm.domain.models.FollowUpStatus
import com.dezignpool.crm.domain.models.FollowUpType
import com.dezignpool.crm.domain.models.WhatsAppTemplate
import com.dezignpool.crm.domain.models.TemplateType

@Entity(
    tableName = "follow_ups",
    indices = [
        Index(value = ["leadId"]),
        Index(value = ["scheduledAt"]),
        Index(value = ["status"])
    ],
    foreignKeys = [
        ForeignKey(
            entity = LeadEntity::class,
            parentColumns = ["id"],
            childColumns = ["leadId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class FollowUpEntity(
    @PrimaryKey val id: String,
    val leadId: String,
    val leadName: String,
    val scheduledAt: Long,
    val type: String, // FollowUpType.name()
    val status: String, // FollowUpStatus.name()
    val notes: String,
    val completedAt: Long?,
    val outcome: String?
) {
    fun toDomain(): FollowUp = FollowUp(
        id = id,
        leadId = leadId,
        leadName = leadName,
        scheduledAt = scheduledAt,
        type = FollowUpType.valueOf(type),
        status = FollowUpStatus.valueOf(status),
        notes = notes,
        completedAt = completedAt,
        outcome = outcome
    )

    companion object {
        fun fromDomain(followUp: FollowUp): FollowUpEntity = FollowUpEntity(
            id = followUp.id,
            leadId = followUp.leadId,
            leadName = followUp.leadName,
            scheduledAt = followUp.scheduledAt,
            type = followUp.type.name,
            status = followUp.status.name,
            notes = followUp.notes,
            completedAt = followUp.completedAt,
            outcome = followUp.outcome
        )
    }
}

@Entity(tableName = "whatsapp_templates")
data class WhatsAppTemplateEntity(
    @PrimaryKey val id: String,
    val name: String,
    val content: String,
    val type: String,
    val variables: String, // JSON array
    val isActive: Boolean,
    val sendAfterDays: Int,
    val createdAt: Long,
    val usageCount: Int
) {
    fun toDomain(variableList: List<String>): WhatsAppTemplate = WhatsAppTemplate(
        id = id,
        name = name,
        content = content,
        type = TemplateType.valueOf(type),
        variables = variableList,
        isActive = isActive,
        sendAfterDays = sendAfterDays,
        createdAt = createdAt,
        usageCount = usageCount
    )

    companion object {
        fun fromDomain(template: WhatsAppTemplate): WhatsAppTemplateEntity =
            WhatsAppTemplateEntity(
                id = template.id,
                name = template.name,
                content = template.content,
                type = template.type.name,
                variables = template.variables.joinToString(","),
                isActive = template.isActive,
                sendAfterDays = template.sendAfterDays,
                createdAt = template.createdAt,
                usageCount = template.usageCount
            )
    }
}
