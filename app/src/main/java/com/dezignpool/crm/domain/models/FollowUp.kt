package com.dezignpool.crm.domain.models

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class FollowUp(
    val id: String,
    val leadId: String,
    val leadName: String,
    val scheduledAt: Long,
    val type: FollowUpType,
    val status: FollowUpStatus,
    val notes: String,
    val completedAt: Long? = null,
    val outcome: String? = null
) : Parcelable

@Parcelize
enum class FollowUpType : Parcelable {
    WHATSAPP, CALL, EMAIL, MEETING, SEND_PROPOSAL;

    fun displayName(): String = when (this) {
        WHATSAPP -> "WhatsApp"
        CALL -> "Phone Call"
        EMAIL -> "Email"
        MEETING -> "Meeting"
        SEND_PROPOSAL -> "Send Proposal"
    }
}

@Parcelize
enum class FollowUpStatus : Parcelable {
    PENDING, COMPLETED, SNOOZED, CANCELLED
}

@Parcelize
data class WhatsAppTemplate(
    val id: String,
    val name: String,
    val content: String,
    val type: TemplateType,
    val variables: List<String>, // e.g. ["name", "project_type", "budget"]
    val isActive: Boolean,
    val sendAfterDays: Int, // 0 = immediate, 1 = Day 1, 3 = Day 3, etc.
    val createdAt: Long,
    val usageCount: Int
) : Parcelable

@Parcelize
enum class TemplateType : Parcelable {
    WELCOME,
    FOLLOW_UP_D1,
    FOLLOW_UP_D3,
    FOLLOW_UP_D7,
    FOLLOW_UP_D14,
    PROPOSAL,
    QUOTE,
    MEETING_REMINDER,
    CUSTOM;

    fun displayName(): String = when (this) {
        WELCOME -> "Welcome"
        FOLLOW_UP_D1 -> "Day 1 Follow-up"
        FOLLOW_UP_D3 -> "Day 3 Follow-up"
        FOLLOW_UP_D7 -> "Day 7 Follow-up"
        FOLLOW_UP_D14 -> "Day 14 Follow-up"
        PROPOSAL -> "Proposal"
        QUOTE -> "Quotation"
        MEETING_REMINDER -> "Meeting Reminder"
        CUSTOM -> "Custom"
    }
}

@Parcelize
data class DashboardStats(
    val totalLeads: Int,
    val hotLeads: Int,
    val wonThisMonth: Int,
    val conversionRate: Float,
    val pendingFollowUps: Int,
    val newLeadsToday: Int,
    val revenueThisMonth: Long
) : Parcelable
