package com.dezignpool.crm.data.repository

import com.dezignpool.crm.data.local.database.LeadDao
import com.dezignpool.crm.data.local.entities.ActivityEntity
import com.dezignpool.crm.data.local.entities.LeadEntity
import com.dezignpool.crm.data.local.database.ActivityDao
import com.dezignpool.crm.data.remote.api.MetaApiService
import com.dezignpool.crm.data.remote.models.ParsedMetaLead
import com.dezignpool.crm.domain.models.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

@Singleton
class MetaRepository @Inject constructor(
    private val metaApiService: MetaApiService,
    private val leadDao: LeadDao,
    private val activityDao: ActivityDao
) {
    private val avatarColors = listOf(
        0xFF8B5CF6.toInt(), // purple
        0xFF14B8A6.toInt(), // teal
        0xFF6366F1.toInt(), // indigo
        0xFF3B82F6.toInt(), // blue
        0xFFF59E0B.toInt(), // amber
        0xFF10B981.toInt(), // emerald
        0xFFF97316.toInt()  // orange
    )

    /**
     * Fetch new leads from all Meta lead forms and save to database
     * Returns count of new leads found
     */
    suspend fun syncLeadsFromMeta(
        pageId: String,
        accessToken: String
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val forms = metaApiService.getLeadForms(pageId, accessToken)
            var newLeadCount = 0

            forms.data.forEach { form ->
                form.leads?.data?.forEach { leadData ->
                    val existing = leadDao.getLeadByMetaId(leadData.id)
                    if (existing == null) {
                        val parsed = ParsedMetaLead.fromMetaData(leadData, form.name)
                        val lead = mapParsedLeadToEntity(parsed)
                        leadDao.insertLead(lead)

                        // Log creation activity
                        activityDao.insertActivity(
                            ActivityEntity(
                                id = UUID.randomUUID().toString(),
                                leadId = lead.id,
                                type = ActivityType.LEAD_CREATED.name,
                                description = "Lead captured from ${form.name}",
                                timestamp = System.currentTimeMillis(),
                                metadata = null
                            )
                        )
                        newLeadCount++
                    }
                }
            }
            newLeadCount
        }
    }

    /**
     * Import a single lead from Meta by lead ID
     */
    suspend fun importLeadById(
        leadId: String,
        accessToken: String,
        campaignName: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val existing = leadDao.getLeadByMetaId(leadId)
            if (existing != null) return@runCatching existing.id

            val leadData = metaApiService.getLeadById(leadId, accessToken)
            val parsed = ParsedMetaLead.fromMetaData(leadData, campaignName)
            val entity = mapParsedLeadToEntity(parsed)
            leadDao.insertLead(entity)
            entity.id
        }
    }

    private fun mapParsedLeadToEntity(parsed: ParsedMetaLead): LeadEntity {
        val projectType = when {
            parsed.projectType.contains("residential", true) -> ProjectType.RESIDENTIAL
            parsed.projectType.contains("commercial", true) -> ProjectType.COMMERCIAL
            parsed.projectType.contains("office", true) -> ProjectType.OFFICE
            parsed.projectType.contains("renovation", true) -> ProjectType.RENOVATION
            else -> ProjectType.RESIDENTIAL
        }

        val budgetValues = parseBudget(parsed.budget)
        val score = calculateScore(budgetValues.first)

        return LeadEntity(
            id = UUID.randomUUID().toString(),
            name = parsed.name.ifEmpty { "Unknown" },
            phone = parsed.phone.filter { it.isDigit() || it == '+' },
            email = parsed.email,
            source = LeadSource.FACEBOOK_AD.name,
            campaign = parsed.campaign,
            adId = "",
            projectType = projectType.name,
            budgetMin = budgetValues.first,
            budgetMax = budgetValues.second,
            budgetCurrency = "INR",
            location = parsed.location,
            status = LeadStatus.NEW.name,
            score = score.name,
            priority = if (score == LeadScore.HOT) Priority.HIGH.name else Priority.MEDIUM.name,
            notes = "",
            metaLeadId = parsed.metaLeadId,
            createdAt = parseMetaTimestamp(parsed.createdTime),
            updatedAt = System.currentTimeMillis(),
            lastContactedAt = null,
            followUpScheduledAt = null,
            whatsappMessageCount = 0,
            callCount = 0,
            avatarColor = avatarColors[Random.nextInt(avatarColors.size)]
        )
    }

    private fun parseBudget(budgetStr: String): Pair<Long, Long> {
        val cleaned = budgetStr.replace(",", "").replace("₹", "").trim()
        val lakhPattern = Regex("(\\d+)\\s*L", RegexOption.IGNORE_CASE)
        val crorePattern = Regex("(\\d+)\\s*Cr", RegexOption.IGNORE_CASE)

        return when {
            crorePattern.containsMatchIn(cleaned) -> {
                val value = crorePattern.find(cleaned)?.groupValues?.get(1)?.toLongOrNull() ?: 1
                Pair(value * 10_000_000, (value + 1) * 10_000_000)
            }
            lakhPattern.containsMatchIn(cleaned) -> {
                val value = lakhPattern.find(cleaned)?.groupValues?.get(1)?.toLongOrNull() ?: 5
                Pair(value * 100_000, (value + 5) * 100_000)
            }
            cleaned.isNotEmpty() -> {
                val num = cleaned.toLongOrNull() ?: 500_000
                Pair(num, num + 200_000)
            }
            else -> Pair(500_000L, 1_000_000L)
        }
    }

    private fun calculateScore(budgetMin: Long): LeadScore = when {
        budgetMin >= 5_000_000 -> LeadScore.HOT   // 50L+
        budgetMin >= 1_000_000 -> LeadScore.WARM   // 10L+
        else -> LeadScore.COLD
    }

    private fun parseMetaTimestamp(timestamp: String): Long {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", Locale.US)
            sdf.parse(timestamp)?.time ?: System.currentTimeMillis()
        } catch (e: Exception) {
            System.currentTimeMillis()
        }
    }
}
