package com.dezignpool.crm.domain.models

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class Lead(
    val id: String,
    val name: String,
    val phone: String,
    val email: String,
    val source: LeadSource,
    val campaign: String,
    val adId: String,
    val projectType: ProjectType,
    val budget: Budget,
    val location: String,
    val status: LeadStatus,
    val score: LeadScore,
    val priority: Priority,
    val notes: String,
    val metaLeadId: String,
    val createdAt: Long,
    val updatedAt: Long,
    val lastContactedAt: Long?,
    val followUpScheduledAt: Long?,
    val whatsappMessageCount: Int,
    val callCount: Int,
    val avatarColor: Int // for generated avatar
) : Parcelable

@Parcelize
enum class LeadStatus : Parcelable {
    NEW, CONTACTED, QUALIFIED, PROPOSAL_SENT, NEGOTIATION, WON, LOST;

    fun displayName(): String = when (this) {
        NEW -> "New Lead"
        CONTACTED -> "Contacted"
        QUALIFIED -> "Qualified"
        PROPOSAL_SENT -> "Proposal Sent"
        NEGOTIATION -> "Negotiation"
        WON -> "Won"
        LOST -> "Lost"
    }

    fun next(): LeadStatus? = when (this) {
        NEW -> CONTACTED
        CONTACTED -> QUALIFIED
        QUALIFIED -> PROPOSAL_SENT
        PROPOSAL_SENT -> NEGOTIATION
        NEGOTIATION -> WON
        WON, LOST -> null
    }
}

@Parcelize
enum class LeadScore : Parcelable {
    HOT, WARM, COLD;

    fun displayName(): String = when (this) {
        HOT -> "Hot"
        WARM -> "Warm"
        COLD -> "Cold"
    }
}

@Parcelize
enum class LeadSource : Parcelable {
    FACEBOOK_AD, INSTAGRAM_AD, WEBSITE, REFERRAL, WHATSAPP, WALK_IN, OTHER;

    fun displayName(): String = when (this) {
        FACEBOOK_AD -> "Facebook Ad"
        INSTAGRAM_AD -> "Instagram Ad"
        WEBSITE -> "Website"
        REFERRAL -> "Referral"
        WHATSAPP -> "WhatsApp"
        WALK_IN -> "Walk-in"
        OTHER -> "Other"
    }
}

@Parcelize
enum class ProjectType : Parcelable {
    RESIDENTIAL, COMMERCIAL, OFFICE, RETAIL, HOSPITALITY, RENOVATION, CONSULTATION, OTHER;

    fun displayName(): String = when (this) {
        RESIDENTIAL -> "Residential"
        COMMERCIAL -> "Commercial"
        OFFICE -> "Office"
        RETAIL -> "Retail"
        HOSPITALITY -> "Hospitality"
        RENOVATION -> "Renovation"
        CONSULTATION -> "Consultation"
        OTHER -> "Other"
    }
}

@Parcelize
data class Budget(
    val min: Long,
    val max: Long,
    val currency: String = "INR"
) : Parcelable {
    fun displayString(): String {
        val formatter = { amount: Long ->
            when {
                amount >= 10_000_000 -> "${amount / 10_000_000}Cr"
                amount >= 100_000 -> "${amount / 100_000}L"
                amount >= 1_000 -> "${amount / 1_000}K"
                else -> amount.toString()
            }
        }
        return if (max > 0) "₹${formatter(min)} - ₹${formatter(max)}"
        else "₹${formatter(min)}+"
    }
}

@Parcelize
enum class Priority : Parcelable {
    HIGH, MEDIUM, LOW
}
