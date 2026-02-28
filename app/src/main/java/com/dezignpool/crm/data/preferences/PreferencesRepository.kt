package com.dezignpool.crm.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.dezignpool.crm.utils.Constants
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "dezignpool_prefs")

data class AppSettings(
    val metaPageId: String = "",
    val metaAccessToken: String = "",
    val whatsAppToken: String = "",
    val whatsAppPhoneId: String = "",
    val businessName: String = "DezignPool",
    val businessPhone: String = "",
    val autoSyncEnabled: Boolean = true,
    val autoWhatsAppEnabled: Boolean = true,
    val dailyDigestEnabled: Boolean = true,
    val syncIntervalMinutes: Int = 30,
    val onboardingCompleted: Boolean = false,
    val darkTheme: Boolean = true,
    val accentColor: String = "purple" // "purple" or "teal"
)

@Singleton
class PreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val dataStore = context.dataStore

    private object Keys {
        val META_PAGE_ID = stringPreferencesKey(Constants.PREF_META_PAGE_ID)
        val META_ACCESS_TOKEN = stringPreferencesKey(Constants.PREF_META_ACCESS_TOKEN)
        val WHATSAPP_TOKEN = stringPreferencesKey(Constants.PREF_WHATSAPP_TOKEN)
        val WHATSAPP_PHONE_ID = stringPreferencesKey(Constants.PREF_WHATSAPP_PHONE_ID)
        val BUSINESS_NAME = stringPreferencesKey("business_name")
        val BUSINESS_PHONE = stringPreferencesKey("business_phone")
        val AUTO_SYNC = booleanPreferencesKey(Constants.PREF_AUTO_SYNC_ENABLED)
        val AUTO_WHATSAPP = booleanPreferencesKey(Constants.PREF_AUTO_WHATSAPP_ENABLED)
        val DAILY_DIGEST = booleanPreferencesKey(Constants.PREF_DAILY_DIGEST_ENABLED)
        val SYNC_INTERVAL = intPreferencesKey("sync_interval_minutes")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val ACCENT_COLOR = stringPreferencesKey("accent_color")
    }

    val settings: Flow<AppSettings> = dataStore.data
        .catch { emit(emptyPreferences()) }
        .map { prefs ->
            AppSettings(
                metaPageId = prefs[Keys.META_PAGE_ID] ?: "",
                metaAccessToken = prefs[Keys.META_ACCESS_TOKEN] ?: "",
                whatsAppToken = prefs[Keys.WHATSAPP_TOKEN] ?: "",
                whatsAppPhoneId = prefs[Keys.WHATSAPP_PHONE_ID] ?: "",
                businessName = prefs[Keys.BUSINESS_NAME] ?: "DezignPool",
                businessPhone = prefs[Keys.BUSINESS_PHONE] ?: "",
                autoSyncEnabled = prefs[Keys.AUTO_SYNC] ?: true,
                autoWhatsAppEnabled = prefs[Keys.AUTO_WHATSAPP] ?: true,
                dailyDigestEnabled = prefs[Keys.DAILY_DIGEST] ?: true,
                syncIntervalMinutes = prefs[Keys.SYNC_INTERVAL] ?: 30,
                onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
                darkTheme = prefs[Keys.DARK_THEME] ?: true,
                accentColor = prefs[Keys.ACCENT_COLOR] ?: "purple"
            )
        }

    suspend fun saveMetaCredentials(pageId: String, accessToken: String) {
        dataStore.edit { prefs ->
            prefs[Keys.META_PAGE_ID] = pageId
            prefs[Keys.META_ACCESS_TOKEN] = accessToken
        }
    }

    suspend fun saveWhatsAppCredentials(token: String, phoneId: String) {
        dataStore.edit { prefs ->
            prefs[Keys.WHATSAPP_TOKEN] = token
            prefs[Keys.WHATSAPP_PHONE_ID] = phoneId
        }
    }

    suspend fun saveBusinessInfo(name: String, phone: String) {
        dataStore.edit { prefs ->
            prefs[Keys.BUSINESS_NAME] = name
            prefs[Keys.BUSINESS_PHONE] = phone
        }
    }

    suspend fun setAutoSync(enabled: Boolean) {
        dataStore.edit { it[Keys.AUTO_SYNC] = enabled }
    }

    suspend fun setAutoWhatsApp(enabled: Boolean) {
        dataStore.edit { it[Keys.AUTO_WHATSAPP] = enabled }
    }

    suspend fun setDailyDigest(enabled: Boolean) {
        dataStore.edit { it[Keys.DAILY_DIGEST] = enabled }
    }

    suspend fun setSyncInterval(minutes: Int) {
        dataStore.edit { it[Keys.SYNC_INTERVAL] = minutes }
    }

    suspend fun completeOnboarding() {
        dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = true }
    }

    suspend fun setAccentColor(color: String) {
        dataStore.edit { it[Keys.ACCENT_COLOR] = color }
    }
}
