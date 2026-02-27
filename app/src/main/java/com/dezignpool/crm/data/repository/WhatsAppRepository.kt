package com.dezignpool.crm.data.repository

import com.dezignpool.crm.data.local.database.ActivityDao
import com.dezignpool.crm.data.local.database.LeadDao
import com.dezignpool.crm.data.local.database.WhatsAppTemplateDao
import com.dezignpool.crm.data.local.entities.ActivityEntity
import com.dezignpool.crm.data.local.entities.WhatsAppTemplateEntity
import com.dezignpool.crm.data.remote.api.WhatsAppApiService
import com.dezignpool.crm.data.remote.models.*
import com.dezignpool.crm.domain.models.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WhatsAppRepository @Inject constructor(
    private val whatsAppApiService: WhatsAppApiService,
    private val templateDao: WhatsAppTemplateDao,
    private val leadDao: LeadDao,
    private val activityDao: ActivityDao
) {

    fun getAllTemplates(): Flow<List<WhatsAppTemplate>> =
        templateDao.getAllTemplates().map { entities ->
            entities.map { entity ->
                entity.toDomain(entity.variables.split(",").filter { it.isNotEmpty() })
            }
        }

    fun getActiveTemplates(): Flow<List<WhatsAppTemplate>> =
        templateDao.getActiveTemplates().map { entities ->
            entities.map { entity ->
                entity.toDomain(entity.variables.split(",").filter { it.isNotEmpty() })
            }
        }

    /**
     * Send a WhatsApp text message to a lead
     */
    suspend fun sendMessage(
        lead: Lead,
        message: String,
        phoneNumberId: String,
        apiToken: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val phone = lead.phone.let {
                if (it.startsWith("+")) it.substring(1) else it
            }.let {
                if (!it.startsWith("91") && it.length == 10) "91$it" else it
            }

            val request = WhatsAppMessageRequest(
                to = phone,
                type = "text",
                text = WhatsAppText(body = message)
            )

            val response = whatsAppApiService.sendMessage(
                phoneNumberId = phoneNumberId,
                authorization = "Bearer $apiToken",
                request = request
            )

            val messageId = response.messages.firstOrNull()?.id ?: ""

            // Log in database
            leadDao.incrementWhatsAppCount(lead.id, System.currentTimeMillis())
            activityDao.insertActivity(
                ActivityEntity(
                    id = UUID.randomUUID().toString(),
                    leadId = lead.id,
                    type = ActivityType.WHATSAPP_SENT.name,
                    description = message.take(100),
                    timestamp = System.currentTimeMillis(),
                    metadata = """{"messageId":"$messageId"}"""
                )
            )
            messageId
        }
    }

    /**
     * Send a template message (for approved WhatsApp Business templates)
     */
    suspend fun sendTemplateMessage(
        lead: Lead,
        templateName: String,
        variables: Map<String, String>,
        phoneNumberId: String,
        apiToken: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val phone = formatPhone(lead.phone)
            val components = if (variables.isNotEmpty()) {
                listOf(
                    WhatsAppComponent(
                        type = "body",
                        parameters = variables.values.map { value ->
                            WhatsAppParameter(text = value)
                        }
                    )
                )
            } else null

            val request = WhatsAppMessageRequest(
                to = phone,
                type = "template",
                template = WhatsAppTemplateRequest(
                    name = templateName,
                    language = WhatsAppLanguage(code = "en"),
                    components = components
                )
            )

            val response = whatsAppApiService.sendMessage(
                phoneNumberId = phoneNumberId,
                authorization = "Bearer $apiToken",
                request = request
            )

            val messageId = response.messages.firstOrNull()?.id ?: ""
            leadDao.incrementWhatsAppCount(lead.id, System.currentTimeMillis())
            activityDao.insertActivity(
                ActivityEntity(
                    id = UUID.randomUUID().toString(),
                    leadId = lead.id,
                    type = ActivityType.WHATSAPP_SENT.name,
                    description = "Template: $templateName",
                    timestamp = System.currentTimeMillis(),
                    metadata = """{"templateName":"$templateName","messageId":"$messageId"}"""
                )
            )
            messageId
        }
    }

    /**
     * Fill template variables with lead data
     */
    fun fillTemplateVariables(template: WhatsAppTemplate, lead: Lead): String {
        var content = template.content
        content = content.replace("{{name}}", lead.name)
        content = content.replace("{{first_name}}", lead.name.split(" ").first())
        content = content.replace("{{project_type}}", lead.projectType.displayName())
        content = content.replace("{{budget}}", lead.budget.displayString())
        content = content.replace("{{location}}", lead.location)
        content = content.replace("{{phone}}", lead.phone)
        return content
    }

    suspend fun saveTemplate(template: WhatsAppTemplate) {
        templateDao.insertTemplate(WhatsAppTemplateEntity.fromDomain(template))
    }

    suspend fun deleteTemplate(template: WhatsAppTemplate) {
        templateDao.deleteTemplate(WhatsAppTemplateEntity.fromDomain(template))
    }

    suspend fun initDefaultTemplates() {
        if (templateDao.getTemplateCount() == 0) {
            val defaults = listOf(
                createTemplate(
                    name = "Welcome Message",
                    content = "Hi {{name}}! 👋\n\nThank you for your interest in DezignPool Interior Design.\n\nWe specialize in creating stunning {{project_type}} spaces. Our team would love to discuss your vision!\n\nI'll be reaching out shortly to understand your requirements.\n\nBest,\nDezignPool Team",
                    type = TemplateType.WELCOME,
                    variables = listOf("name", "project_type"),
                    sendAfterDays = 0
                ),
                createTemplate(
                    name = "Day 1 Follow-up",
                    content = "Hi {{name}},\n\nJust checking in — have you had a chance to look at our portfolio? 🏠✨\n\nWe'd love to schedule a quick 15-minute call to understand your {{project_type}} requirements better.\n\nWhen works best for you?\n\nDezignPool",
                    type = TemplateType.FOLLOW_UP_D1,
                    variables = listOf("name", "project_type"),
                    sendAfterDays = 1
                ),
                createTemplate(
                    name = "Day 3 Follow-up",
                    content = "Hi {{name}},\n\nWe've been working on some amazing {{project_type}} projects recently! Here are a few ideas that might inspire you.\n\nYour budget of {{budget}} gives us wonderful options to create something truly special.\n\nLet's connect when you're free! 🎨",
                    type = TemplateType.FOLLOW_UP_D3,
                    variables = listOf("name", "project_type", "budget"),
                    sendAfterDays = 3
                ),
                createTemplate(
                    name = "Day 7 Follow-up",
                    content = "Hi {{name}},\n\nWe have a special design consultation offer this week! A 30-min free walkthrough of your space to give you professional insights.\n\nInterested? Let me know a convenient time! 📐\n\nDezignPool",
                    type = TemplateType.FOLLOW_UP_D7,
                    variables = listOf("name"),
                    sendAfterDays = 7
                ),
                createTemplate(
                    name = "Proposal Ready",
                    content = "Hi {{name}},\n\nGreat news! Your customized design proposal for the {{project_type}} project is ready.\n\nI've put together a comprehensive plan that fits your budget of {{budget}}.\n\nCan we schedule a call to walk you through it? I'm available this week. 🏡",
                    type = TemplateType.PROPOSAL,
                    variables = listOf("name", "project_type", "budget"),
                    sendAfterDays = 0
                )
            )
            defaults.forEach { templateDao.insertTemplate(it) }
        }
    }

    private fun createTemplate(
        name: String,
        content: String,
        type: TemplateType,
        variables: List<String>,
        sendAfterDays: Int
    ): WhatsAppTemplateEntity = WhatsAppTemplateEntity(
        id = UUID.randomUUID().toString(),
        name = name,
        content = content,
        type = type.name,
        variables = variables.joinToString(","),
        isActive = true,
        sendAfterDays = sendAfterDays,
        createdAt = System.currentTimeMillis(),
        usageCount = 0
    )

    private fun formatPhone(phone: String): String {
        val digits = phone.filter { it.isDigit() || it == '+' }
        return when {
            digits.startsWith("+") -> digits.substring(1)
            digits.startsWith("0") -> "91${digits.substring(1)}"
            digits.length == 10 -> "91$digits"
            else -> digits
        }
    }
}
