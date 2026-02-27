package com.dezignpool.crm.data.remote.models

import com.google.gson.annotations.SerializedName

// WhatsApp Cloud API request models
data class WhatsAppMessageRequest(
    @SerializedName("messaging_product") val messagingProduct: String = "whatsapp",
    @SerializedName("recipient_type") val recipientType: String = "individual",
    @SerializedName("to") val to: String,
    @SerializedName("type") val type: String,
    @SerializedName("text") val text: WhatsAppText? = null,
    @SerializedName("template") val template: WhatsAppTemplateRequest? = null
)

data class WhatsAppText(
    @SerializedName("preview_url") val previewUrl: Boolean = false,
    @SerializedName("body") val body: String
)

data class WhatsAppTemplateRequest(
    @SerializedName("name") val name: String,
    @SerializedName("language") val language: WhatsAppLanguage,
    @SerializedName("components") val components: List<WhatsAppComponent>?
)

data class WhatsAppLanguage(
    @SerializedName("code") val code: String = "en"
)

data class WhatsAppComponent(
    @SerializedName("type") val type: String, // "body", "header"
    @SerializedName("parameters") val parameters: List<WhatsAppParameter>?
)

data class WhatsAppParameter(
    @SerializedName("type") val type: String = "text",
    @SerializedName("text") val text: String
)

// WhatsApp response models
data class WhatsAppMessageResponse(
    @SerializedName("messaging_product") val messagingProduct: String,
    @SerializedName("contacts") val contacts: List<WhatsAppContact>,
    @SerializedName("messages") val messages: List<WhatsAppSentMessage>
)

data class WhatsAppContact(
    @SerializedName("input") val input: String,
    @SerializedName("wa_id") val waId: String
)

data class WhatsAppSentMessage(
    @SerializedName("id") val id: String
)

// Webhook models for delivery status
data class WhatsAppWebhookPayload(
    @SerializedName("object") val objectType: String,
    @SerializedName("entry") val entry: List<WhatsAppWebhookEntry>
)

data class WhatsAppWebhookEntry(
    @SerializedName("id") val id: String,
    @SerializedName("changes") val changes: List<WhatsAppWebhookChange>
)

data class WhatsAppWebhookChange(
    @SerializedName("value") val value: WhatsAppWebhookValue,
    @SerializedName("field") val field: String
)

data class WhatsAppWebhookValue(
    @SerializedName("messaging_product") val messagingProduct: String,
    @SerializedName("metadata") val metadata: WhatsAppMetadata,
    @SerializedName("statuses") val statuses: List<WhatsAppStatus>?,
    @SerializedName("messages") val messages: List<WhatsAppIncomingMessage>?
)

data class WhatsAppMetadata(
    @SerializedName("display_phone_number") val displayPhoneNumber: String,
    @SerializedName("phone_number_id") val phoneNumberId: String
)

data class WhatsAppStatus(
    @SerializedName("id") val id: String,
    @SerializedName("status") val status: String, // "sent", "delivered", "read"
    @SerializedName("timestamp") val timestamp: String,
    @SerializedName("recipient_id") val recipientId: String
)

data class WhatsAppIncomingMessage(
    @SerializedName("from") val from: String,
    @SerializedName("id") val id: String,
    @SerializedName("timestamp") val timestamp: String,
    @SerializedName("type") val type: String,
    @SerializedName("text") val text: WhatsAppText?
)
