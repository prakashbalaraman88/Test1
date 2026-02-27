package com.dezignpool.crm.domain.models

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class Activity(
    val id: String,
    val leadId: String,
    val type: ActivityType,
    val description: String,
    val timestamp: Long,
    val metadata: String? = null // JSON for extra data like message content
) : Parcelable

@Parcelize
enum class ActivityType : Parcelable {
    WHATSAPP_SENT,
    WHATSAPP_DELIVERED,
    WHATSAPP_READ,
    WHATSAPP_REPLIED,
    CALL_MADE,
    CALL_RECEIVED,
    CALL_MISSED,
    NOTE_ADDED,
    STATUS_CHANGED,
    MEETING_SCHEDULED,
    MEETING_COMPLETED,
    PROPOSAL_SENT,
    LEAD_CREATED,
    FOLLOW_UP_SCHEDULED,
    FOLLOW_UP_COMPLETED;

    fun displayName(): String = when (this) {
        WHATSAPP_SENT -> "WhatsApp Sent"
        WHATSAPP_DELIVERED -> "WhatsApp Delivered"
        WHATSAPP_READ -> "WhatsApp Read"
        WHATSAPP_REPLIED -> "WhatsApp Replied"
        CALL_MADE -> "Call Made"
        CALL_RECEIVED -> "Call Received"
        CALL_MISSED -> "Missed Call"
        NOTE_ADDED -> "Note Added"
        STATUS_CHANGED -> "Status Changed"
        MEETING_SCHEDULED -> "Meeting Scheduled"
        MEETING_COMPLETED -> "Meeting Completed"
        PROPOSAL_SENT -> "Proposal Sent"
        LEAD_CREATED -> "Lead Created"
        FOLLOW_UP_SCHEDULED -> "Follow-up Scheduled"
        FOLLOW_UP_COMPLETED -> "Follow-up Completed"
    }

    fun iconResName(): String = when (this) {
        WHATSAPP_SENT, WHATSAPP_DELIVERED, WHATSAPP_READ, WHATSAPP_REPLIED -> "whatsapp"
        CALL_MADE, CALL_RECEIVED, CALL_MISSED -> "call"
        NOTE_ADDED -> "note"
        STATUS_CHANGED -> "status"
        MEETING_SCHEDULED, MEETING_COMPLETED -> "meeting"
        PROPOSAL_SENT -> "proposal"
        LEAD_CREATED -> "lead"
        FOLLOW_UP_SCHEDULED, FOLLOW_UP_COMPLETED -> "followup"
    }
}
