package com.dezignpool.crm.data.local.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.dezignpool.crm.domain.models.Activity
import com.dezignpool.crm.domain.models.ActivityType

@Entity(
    tableName = "activities",
    indices = [
        Index(value = ["leadId"]),
        Index(value = ["timestamp"])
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
data class ActivityEntity(
    @PrimaryKey val id: String,
    val leadId: String,
    val type: String, // ActivityType.name()
    val description: String,
    val timestamp: Long,
    val metadata: String?
) {
    fun toDomain(): Activity = Activity(
        id = id,
        leadId = leadId,
        type = ActivityType.valueOf(type),
        description = description,
        timestamp = timestamp,
        metadata = metadata
    )

    companion object {
        fun fromDomain(activity: Activity): ActivityEntity = ActivityEntity(
            id = activity.id,
            leadId = activity.leadId,
            type = activity.type.name,
            description = activity.description,
            timestamp = activity.timestamp,
            metadata = activity.metadata
        )
    }
}
