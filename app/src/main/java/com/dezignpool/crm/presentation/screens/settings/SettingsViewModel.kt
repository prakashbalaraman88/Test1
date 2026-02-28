package com.dezignpool.crm.presentation.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dezignpool.crm.data.preferences.AppSettings
import com.dezignpool.crm.data.preferences.PreferencesRepository
import com.dezignpool.crm.services.BootReceiver
import dagger.hilt.android.lifecycle.HiltViewModel
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val isLoading: Boolean = true,
    val savedMessage: String? = null,
    val error: String? = null,
    // UI-only - track which field is being edited
    val editingField: String? = null
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesRepository: PreferencesRepository,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            preferencesRepository.settings
                .catch { e -> _uiState.update { it.copy(error = e.message, isLoading = false) } }
                .collect { settings ->
                    _uiState.update { it.copy(settings = settings, isLoading = false) }
                }
        }
    }

    fun saveMetaCredentials(pageId: String, accessToken: String) {
        viewModelScope.launch {
            try {
                preferencesRepository.saveMetaCredentials(pageId.trim(), accessToken.trim())
                _uiState.update { it.copy(savedMessage = "Meta credentials saved!") }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.message) }
            }
        }
    }

    fun saveWhatsAppCredentials(token: String, phoneId: String) {
        viewModelScope.launch {
            try {
                preferencesRepository.saveWhatsAppCredentials(token.trim(), phoneId.trim())
                _uiState.update { it.copy(savedMessage = "WhatsApp credentials saved!") }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.message) }
            }
        }
    }

    fun saveBusinessInfo(name: String, phone: String) {
        viewModelScope.launch {
            try {
                preferencesRepository.saveBusinessInfo(name.trim(), phone.trim())
                _uiState.update { it.copy(savedMessage = "Business info saved!") }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.message) }
            }
        }
    }

    fun toggleAutoSync(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAutoSync(enabled)
            if (enabled) {
                BootReceiver.schedulePeriodicSync(context)
                _uiState.update { it.copy(savedMessage = "Auto-sync enabled") }
            }
        }
    }

    fun toggleAutoWhatsApp(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAutoWhatsApp(enabled)
        }
    }

    fun toggleDailyDigest(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setDailyDigest(enabled)
        }
    }

    fun setSyncInterval(minutes: Int) {
        viewModelScope.launch {
            preferencesRepository.setSyncInterval(minutes)
        }
    }

    fun setAccentColor(color: String) {
        viewModelScope.launch {
            preferencesRepository.setAccentColor(color)
        }
    }

    fun dismissMessages() = _uiState.update { it.copy(savedMessage = null, error = null) }
}
