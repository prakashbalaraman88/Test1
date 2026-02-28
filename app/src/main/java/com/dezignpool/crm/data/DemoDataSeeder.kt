package com.dezignpool.crm.data

import com.dezignpool.crm.data.local.database.ActivityDao
import com.dezignpool.crm.data.local.database.FollowUpDao
import com.dezignpool.crm.data.local.database.LeadDao
import com.dezignpool.crm.data.local.database.WhatsAppTemplateDao
import com.dezignpool.crm.data.local.entities.ActivityEntity
import com.dezignpool.crm.data.local.entities.FollowUpEntity
import com.dezignpool.crm.data.local.entities.LeadEntity
import com.dezignpool.crm.domain.models.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DemoDataSeeder @Inject constructor(
    private val leadDao: LeadDao,
    private val activityDao: ActivityDao,
    private val followUpDao: FollowUpDao
) {
    private val now = System.currentTimeMillis()
    private val day = 86_400_000L

    suspend fun seedIfEmpty() = withContext(Dispatchers.IO) {
        if (leadDao.getTotalLeadsCount() > 0) return@withContext
        seedDemoLeads()
    }

    private suspend fun seedDemoLeads() {
        val leads = buildDemoLeads()
        leadDao.insertLeads(leads)

        // Seed activities for each lead
        leads.forEach { lead ->
            activityDao.insertActivities(buildActivitiesForLead(lead))
        }

        // Seed follow-ups for active leads
        leads.filter { it.status !in listOf(LeadStatus.WON.name, LeadStatus.LOST.name) }
            .take(5)
            .forEach { lead ->
                followUpDao.insertFollowUp(buildFollowUp(lead))
            }
    }

    private fun buildDemoLeads(): List<LeadEntity> = listOf(
        lead(
            name = "Priya Sharma",
            phone = "9876543210",
            email = "priya.sharma@gmail.com",
            location = "Bandra, Mumbai",
            projectType = ProjectType.RESIDENTIAL,
            budgetMin = 3_500_000, budgetMax = 5_000_000,
            status = LeadStatus.NEW,
            score = LeadScore.HOT,
            source = LeadSource.INSTAGRAM_AD,
            campaign = "Mumbai Luxury Homes Q1",
            daysAgo = 0
        ),
        lead(
            name = "Rahul Mehta",
            phone = "9823456789",
            email = "rahul.mehta@techcorp.com",
            location = "Powai, Mumbai",
            projectType = ProjectType.OFFICE,
            budgetMin = 8_000_000, budgetMax = 12_000_000,
            status = LeadStatus.QUALIFIED,
            score = LeadScore.HOT,
            source = LeadSource.FACEBOOK_AD,
            campaign = "Corporate Office Interiors",
            daysAgo = 3
        ),
        lead(
            name = "Ananya Krishnan",
            phone = "9901234567",
            email = "ananya.k@gmail.com",
            location = "Koramangala, Bangalore",
            projectType = ProjectType.RESIDENTIAL,
            budgetMin = 1_500_000, budgetMax = 2_500_000,
            status = LeadStatus.CONTACTED,
            score = LeadScore.WARM,
            source = LeadSource.INSTAGRAM_AD,
            campaign = "Bangalore Apartment Interiors",
            daysAgo = 5
        ),
        lead(
            name = "Vikram Patel",
            phone = "9712345678",
            email = "vikram.patel@businessmail.com",
            location = "Nariman Point, Mumbai",
            projectType = ProjectType.COMMERCIAL,
            budgetMin = 15_000_000, budgetMax = 25_000_000,
            status = LeadStatus.PROPOSAL_SENT,
            score = LeadScore.HOT,
            source = LeadSource.REFERRAL,
            campaign = "Word of Mouth",
            daysAgo = 8
        ),
        lead(
            name = "Sneha Reddy",
            phone = "9845678901",
            email = "sneha.reddy@gmail.com",
            location = "Jubilee Hills, Hyderabad",
            projectType = ProjectType.RESIDENTIAL,
            budgetMin = 2_000_000, budgetMax = 4_000_000,
            status = LeadStatus.CONTACTED,
            score = LeadScore.WARM,
            source = LeadSource.WEBSITE,
            campaign = "Organic Search",
            daysAgo = 4
        ),
        lead(
            name = "Arjun Nair",
            phone = "9567890123",
            email = "arjun.nair@gmail.com",
            location = "Indiranagar, Bangalore",
            projectType = ProjectType.RENOVATION,
            budgetMin = 800_000, budgetMax = 1_200_000,
            status = LeadStatus.NEW,
            score = LeadScore.COLD,
            source = LeadSource.FACEBOOK_AD,
            campaign = "Home Renovation Special",
            daysAgo = 1
        ),
        lead(
            name = "Deepa Joshi",
            phone = "9312345678",
            email = "deepa.joshi@fashionhouse.in",
            location = "Linking Road, Mumbai",
            projectType = ProjectType.RETAIL,
            budgetMin = 5_000_000, budgetMax = 8_000_000,
            status = LeadStatus.NEGOTIATION,
            score = LeadScore.HOT,
            source = LeadSource.REFERRAL,
            campaign = "Retail Client Network",
            daysAgo = 14
        ),
        lead(
            name = "Kiran Agarwal",
            phone = "9654321098",
            email = "kiran.agarwal@hotmail.com",
            location = "Vasant Kunj, Delhi",
            projectType = ProjectType.RESIDENTIAL,
            budgetMin = 4_500_000, budgetMax = 7_000_000,
            status = LeadStatus.WON,
            score = LeadScore.HOT,
            source = LeadSource.INSTAGRAM_AD,
            campaign = "Delhi NCR Premium",
            daysAgo = 30
        ),
        lead(
            name = "Meera Pillai",
            phone = "9456789012",
            email = "meera.pillai@gmail.com",
            location = "Adyar, Chennai",
            projectType = ProjectType.RESIDENTIAL,
            budgetMin = 900_000, budgetMax = 1_500_000,
            status = LeadStatus.LOST,
            score = LeadScore.COLD,
            source = LeadSource.FACEBOOK_AD,
            campaign = "Chennai Homes Spring",
            daysAgo = 20
        ),
        lead(
            name = "Suresh Kumar",
            phone = "9789012345",
            email = "suresh.kumar@company.com",
            location = "Whitefield, Bangalore",
            projectType = ProjectType.OFFICE,
            budgetMin = 3_000_000, budgetMax = 5_000_000,
            status = LeadStatus.QUALIFIED,
            score = LeadScore.WARM,
            source = LeadSource.WEBSITE,
            campaign = "Bangalore IT Hub",
            daysAgo = 6
        ),
        lead(
            name = "Nidhi Sharma",
            phone = "9234567890",
            email = "nidhi.sharma@interior.com",
            location = "Banjara Hills, Hyderabad",
            projectType = ProjectType.HOSPITALITY,
            budgetMin = 20_000_000, budgetMax = 35_000_000,
            status = LeadStatus.PROPOSAL_SENT,
            score = LeadScore.HOT,
            source = LeadSource.REFERRAL,
            campaign = "Hospitality Network",
            daysAgo = 10
        ),
        lead(
            name = "Rohit Gupta",
            phone = "9087654321",
            email = "rohit.gupta@gmail.com",
            location = "Sector 57, Gurgaon",
            projectType = ProjectType.RESIDENTIAL,
            budgetMin = 600_000, budgetMax = 1_000_000,
            status = LeadStatus.NEW,
            score = LeadScore.COLD,
            source = LeadSource.FACEBOOK_AD,
            campaign = "Gurgaon Apartment Series",
            daysAgo = 0
        )
    )

    private val avatarColors = listOf(
        0xFF8B5CF6.toInt(), 0xFF14B8A6.toInt(), 0xFF6366F1.toInt(),
        0xFF3B82F6.toInt(), 0xFFF59E0B.toInt(), 0xFF10B981.toInt(),
        0xFFF97316.toInt(), 0xFFEC4899.toInt()
    )
    private var colorIndex = 0

    private fun lead(
        name: String,
        phone: String,
        email: String,
        location: String,
        projectType: ProjectType,
        budgetMin: Long,
        budgetMax: Long,
        status: LeadStatus,
        score: LeadScore,
        source: LeadSource,
        campaign: String,
        daysAgo: Int
    ): LeadEntity {
        val id = UUID.randomUUID().toString()
        val createdAt = now - (daysAgo * day)
        val msgCount = when (status) {
            LeadStatus.NEW -> if (daysAgo == 0) 0 else 1
            LeadStatus.CONTACTED -> (2..4).random()
            LeadStatus.QUALIFIED -> (3..6).random()
            LeadStatus.PROPOSAL_SENT, LeadStatus.NEGOTIATION -> (5..10).random()
            LeadStatus.WON, LeadStatus.LOST -> (8..15).random()
        }
        return LeadEntity(
            id = id,
            name = name,
            phone = phone,
            email = email,
            source = source.name,
            campaign = campaign,
            adId = if (source != LeadSource.REFERRAL && source != LeadSource.WEBSITE)
                "ad_${UUID.randomUUID().toString().take(8)}" else "",
            projectType = projectType.name,
            budgetMin = budgetMin,
            budgetMax = budgetMax,
            budgetCurrency = "INR",
            location = location,
            status = status.name,
            score = score.name,
            priority = when (score) {
                LeadScore.HOT -> Priority.HIGH.name
                LeadScore.WARM -> Priority.MEDIUM.name
                LeadScore.COLD -> Priority.LOW.name
            },
            notes = "",
            metaLeadId = if (source == LeadSource.FACEBOOK_AD || source == LeadSource.INSTAGRAM_AD)
                "meta_${UUID.randomUUID().toString().take(12)}" else "",
            createdAt = createdAt,
            updatedAt = createdAt + (day / 2),
            lastContactedAt = if (msgCount > 0) createdAt + day else null,
            followUpScheduledAt = if (status !in listOf(LeadStatus.WON, LeadStatus.LOST))
                now + day else null,
            whatsappMessageCount = msgCount,
            callCount = if (status != LeadStatus.NEW) (1..3).random() else 0,
            avatarColor = avatarColors[colorIndex++ % avatarColors.size]
        )
    }

    private fun buildActivitiesForLead(lead: LeadEntity): List<ActivityEntity> {
        val activities = mutableListOf<ActivityEntity>()
        val createdAt = lead.createdAt

        // Lead created
        activities += ActivityEntity(
            id = UUID.randomUUID().toString(),
            leadId = lead.id,
            type = ActivityType.LEAD_CREATED.name,
            description = "Lead captured from ${lead.campaign.ifEmpty { lead.source }}",
            timestamp = createdAt,
            metadata = null
        )

        val status = LeadStatus.valueOf(lead.status)

        if (status >= LeadStatus.CONTACTED) {
            // Welcome WhatsApp
            activities += ActivityEntity(
                id = UUID.randomUUID().toString(),
                leadId = lead.id,
                type = ActivityType.WHATSAPP_SENT.name,
                description = "Hi ${lead.name.split(" ").first()}! Thank you for your interest in DezignPool…",
                timestamp = createdAt + 45_000,
                metadata = null
            )
            // Call
            activities += ActivityEntity(
                id = UUID.randomUUID().toString(),
                leadId = lead.id,
                type = ActivityType.CALL_MADE.name,
                description = "Initial discovery call — Discussed project scope and timeline",
                timestamp = createdAt + day,
                metadata = null
            )
            activities += ActivityEntity(
                id = UUID.randomUUID().toString(),
                leadId = lead.id,
                type = ActivityType.STATUS_CHANGED.name,
                description = "Status changed from New Lead to Contacted",
                timestamp = createdAt + day + 3600_000,
                metadata = null
            )
        }

        if (status >= LeadStatus.QUALIFIED) {
            activities += ActivityEntity(
                id = UUID.randomUUID().toString(),
                leadId = lead.id,
                type = ActivityType.MEETING_SCHEDULED.name,
                description = "Site visit scheduled at ${lead.location}",
                timestamp = createdAt + 3 * day,
                metadata = null
            )
            activities += ActivityEntity(
                id = UUID.randomUUID().toString(),
                leadId = lead.id,
                type = ActivityType.MEETING_COMPLETED.name,
                description = "Site visit completed — Client loved our portfolio. Budget confirmed at ₹${lead.budgetMin / 100_000}L",
                timestamp = createdAt + 4 * day,
                metadata = null
            )
            activities += ActivityEntity(
                id = UUID.randomUUID().toString(),
                leadId = lead.id,
                type = ActivityType.STATUS_CHANGED.name,
                description = "Status changed from Contacted to Qualified",
                timestamp = createdAt + 4 * day + 3600_000,
                metadata = null
            )
        }

        if (status >= LeadStatus.PROPOSAL_SENT) {
            activities += ActivityEntity(
                id = UUID.randomUUID().toString(),
                leadId = lead.id,
                type = ActivityType.PROPOSAL_SENT.name,
                description = "Detailed design proposal sent via WhatsApp and email",
                timestamp = createdAt + 7 * day,
                metadata = null
            )
        }

        if (status >= LeadStatus.NEGOTIATION) {
            activities += ActivityEntity(
                id = UUID.randomUUID().toString(),
                leadId = lead.id,
                type = ActivityType.NOTE_ADDED.name,
                description = "Client requested 10% discount. Will discuss with management.",
                timestamp = createdAt + 10 * day,
                metadata = null
            )
        }

        if (status == LeadStatus.WON) {
            activities += ActivityEntity(
                id = UUID.randomUUID().toString(),
                leadId = lead.id,
                type = ActivityType.STATUS_CHANGED.name,
                description = "🎉 Deal Won! Contract signed. Project starts next week.",
                timestamp = createdAt + 14 * day,
                metadata = null
            )
        }

        return activities
    }

    private fun buildFollowUp(lead: LeadEntity): FollowUpEntity {
        val followUpType = when (LeadStatus.valueOf(lead.status)) {
            LeadStatus.NEW -> FollowUpType.WHATSAPP
            LeadStatus.CONTACTED -> FollowUpType.CALL
            LeadStatus.QUALIFIED -> FollowUpType.MEETING
            else -> FollowUpType.WHATSAPP
        }
        return FollowUpEntity(
            id = UUID.randomUUID().toString(),
            leadId = lead.id,
            leadName = lead.name,
            scheduledAt = now + day,
            type = followUpType.name,
            status = FollowUpStatus.PENDING.name,
            notes = "Check if they reviewed the design ideas",
            completedAt = null,
            outcome = null
        )
    }
}
