package com.dezignpool.crm.utils

object Constants {
    // Meta Graph API
    const val META_GRAPH_API_BASE = "https://graph.facebook.com/v18.0/"
    const val META_LEADS_FIELDS = "id,created_time,field_data,ad_id,adset_id,campaign_id,form_id"

    // WhatsApp Business Cloud API
    const val WHATSAPP_API_BASE = "https://graph.facebook.com/v18.0/"

    // WorkManager tags
    const val WORK_LEAD_SYNC = "lead_sync"
    const val WORK_DAILY_DIGEST = "daily_digest"
    const val WORK_FOLLOWUP_REMINDER = "followup_reminder"

    // DataStore keys
    const val PREF_META_PAGE_ID = "meta_page_id"
    const val PREF_META_ACCESS_TOKEN = "meta_access_token"
    const val PREF_WHATSAPP_TOKEN = "whatsapp_token"
    const val PREF_WHATSAPP_PHONE_ID = "whatsapp_phone_id"
    const val PREF_AUTO_SYNC_ENABLED = "auto_sync_enabled"
    const val PREF_AUTO_WHATSAPP_ENABLED = "auto_whatsapp_enabled"
    const val PREF_DAILY_DIGEST_ENABLED = "daily_digest_enabled"
    const val PREF_FIREBASE_TOKEN = "firebase_token"

    // Notification request codes
    const val RC_NEW_LEAD = 1001
    const val RC_FOLLOW_UP = 1002
    const val RC_DIGEST = 1003

    // Auto-message delays (ms)
    val WELCOME_MESSAGE_DELAY_MS = 30_000L // 30 seconds
    val FOLLOW_UP_D1_DELAY_MS = 86_400_000L // 1 day
    val FOLLOW_UP_D3_DELAY_MS = 259_200_000L // 3 days
    val FOLLOW_UP_D7_DELAY_MS = 604_800_000L // 7 days
    val FOLLOW_UP_D14_DELAY_MS = 1_209_600_000L // 14 days
}
