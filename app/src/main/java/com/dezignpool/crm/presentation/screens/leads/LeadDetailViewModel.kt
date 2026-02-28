package com.dezignpool.crm.presentation.screens.leads

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dezignpool.crm.data.preferences.PreferencesRepository
import com.dezignpool.crm.data.repository.LeadRepository
import com.dezignpool.crm.data.repository.WhatsAppRepository
import com.dezignpool.crm.domain.models.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class LeadDetailUiState(
    val isLoading: Boolean = true,
    val lead: Lead? = null,
    val activities: List<Activity> = emptyList(),
    val followUps: List<FollowUp> = emptyList(),
    val templates: List<WhatsAppTemplate> = emptyList(),
    val isSendingWhatsApp: Boolean = false,
    val successMessage: String? = null,
    val error: String? = null
)

@HiltViewModel
class LeadDetailViewModel @Inject constructor(
    private val leadRepository: LeadRepository,
    private val whatsAppRepository: WhatsAppRepository,
    private val preferencesRepository: PreferencesRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val leadId: String = savedStateHandle.get<String>("leadId") ?: ""

    private val _uiState = MutableStateFlow(LeadDetailUiState())
    val uiState: StateFlow<LeadDetailUiState> = _uiState.asStateFlow()

    init {
        if (leadId.isNotEmpty()) {
            observeLead()
            observeActivities()
            loadTemplates()
        }
    }

    private fun observeLead() {
        viewModelScope.launch {
            leadRepository.getLeadById(leadId)
                .catch { e -> _uiState.update { it.copy(error = e.message, isLoading = false) } }
                .collect { lead ->
                    _uiState.update { it.copy(lead = lead, isLoading = false) }
                }
        }
    }

    private fun observeActivities() {
        viewModelScope.launch {
            leadRepository.getActivitiesForLead(leadId)
                .catch { e -> _uiState.update { it.copy(error = e.message) } }
                .collect { activities ->
                    _uiState.update { it.copy(activities = activities) }
                }
        }
    }

    private fun loadTemplates() {
        viewModelScope.launch {
            whatsAppRepository.getActiveTemplates()
                .catch { e -> _uiState.update { it.copy(error = e.message) } }
                .collect { templates ->
                    _uiState.update { it.copy(templates = templates) }
                }
        }
    }

    fun updateStatus(newStatus: LeadStatus) {
        viewModelScope.launch {
            val lead = _uiState.value.lead ?: return@launch
            try {
                leadRepository.updateLeadStatus(lead, newStatus)
                _uiState.update { it.copy(successMessage = "Status updated to ${newStatus.displayName()}") }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.message) }
            }
        }
    }

    fun updateScore(score: LeadScore) {
        viewModelScope.launch {
            val lead = _uiState.value.lead ?: return@launch
            try {
                leadRepository.updateLead(
                    lead.copy(
                        score = score,
                        updatedAt = System.currentTimeMillis()
                    )
                )
                _uiState.update { it.copy(successMessage = "Lead scored as ${score.displayName()}") }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.message) }
            }
        }
    }

    fun addNote(note: String) {
        viewModelScope.launch {
            try {
                leadRepository.addNote(leadId, note)
                _uiState.update { it.copy(successMessage = "Note added") }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.message) }
            }
        }
    }

    fun logCall(outcome: String) {
        viewModelScope.launch {
            try {
                leadRepository.logCall(leadId, outcome.ifEmpty { "Call made" })
                _uiState.update { it.copy(successMessage = "Call logged") }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.message) }
            }
        }
    }

    fun sendWhatsApp(message: String) {
        viewModelScope.launch {
            val lead = _uiState.value.lead ?: return@launch
            val settings = preferencesRepository.settings.first()
            if (settings.whatsAppPhoneId.isBlank() || settings.whatsAppToken.isBlank()) {
                _uiState.update { it.copy(error = "WhatsApp credentials not configured. Go to Settings to add them.") }
                return@launch
            }
            _uiState.update { it.copy(isSendingWhatsApp = true) }
            whatsAppRepository.sendMessage(lead, message, settings.whatsAppPhoneId, settings.whatsAppToken)
                .onSuccess {
                    _uiState.update {
                        it.copy(isSendingWhatsApp = false, successMessage = "WhatsApp sent!")
                    }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(isSendingWhatsApp = false, error = "Failed: ${e.message}")
                    }
                }
        }
    }

    fun scheduleFollowUp(
        scheduledAt: Long,
        type: FollowUpType,
        notes: String
    ) {
        viewModelScope.launch {
            val lead = _uiState.value.lead ?: return@launch
            try {
                val followUp = FollowUp(
                    id = UUID.randomUUID().toString(),
                    leadId = lead.id,
                    leadName = lead.name,
                    scheduledAt = scheduledAt,
                    type = type,
                    status = FollowUpStatus.PENDING,
                    notes = notes
                )
                leadRepository.scheduleFollowUp(followUp)
                _uiState.update { it.copy(successMessage = "Follow-up scheduled!") }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.message) }
            }
        }
    }

    fun fillTemplate(template: WhatsAppTemplate): String {
        val lead = _uiState.value.lead ?: return template.content
        return whatsAppRepository.fillTemplateVariables(template, lead)
    }

    fun dismissMessages() {
        _uiState.update { it.copy(successMessage = null, error = null) }
    }
}
