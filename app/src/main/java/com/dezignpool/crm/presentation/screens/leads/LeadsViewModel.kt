package com.dezignpool.crm.presentation.screens.leads

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dezignpool.crm.data.preferences.PreferencesRepository
import com.dezignpool.crm.data.repository.LeadRepository
import com.dezignpool.crm.data.repository.MetaRepository
import com.dezignpool.crm.data.repository.WhatsAppRepository
import com.dezignpool.crm.domain.models.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlinx.coroutines.flow.first

data class LeadsUiState(
    val isLoading: Boolean = true,
    val leads: List<Lead> = emptyList(),
    val filteredLeads: List<Lead> = emptyList(),
    val searchQuery: String = "",
    val selectedStatus: LeadStatus? = null,
    val selectedScore: LeadScore? = null,
    val isSyncing: Boolean = false,
    val syncMessage: String? = null,
    val error: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
@HiltViewModel
class LeadsViewModel @Inject constructor(
    private val leadRepository: LeadRepository,
    private val metaRepository: MetaRepository,
    private val whatsAppRepository: WhatsAppRepository,
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(LeadsUiState())
    val uiState: StateFlow<LeadsUiState> = _uiState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    private val _statusFilter = MutableStateFlow<LeadStatus?>(null)
    private val _scoreFilter = MutableStateFlow<LeadScore?>(null)

    init {
        observeLeads()
    }

    private fun observeLeads() {
        viewModelScope.launch {
            combine(
                leadRepository.getAllLeads(),
                _searchQuery.debounce(300),
                _statusFilter,
                _scoreFilter
            ) { leads, query, status, score ->
                var filtered = leads
                if (query.isNotBlank()) {
                    filtered = filtered.filter { lead ->
                        lead.name.contains(query, ignoreCase = true) ||
                        lead.phone.contains(query) ||
                        lead.email.contains(query, ignoreCase = true) ||
                        lead.location.contains(query, ignoreCase = true)
                    }
                }
                if (status != null) {
                    filtered = filtered.filter { it.status == status }
                }
                if (score != null) {
                    filtered = filtered.filter { it.score == score }
                }
                Pair(leads, filtered)
            }
            .catch { e -> _uiState.update { it.copy(error = e.message, isLoading = false) } }
            .collect { (all, filtered) ->
                _uiState.update { it.copy(leads = all, filteredLeads = filtered, isLoading = false) }
            }
        }
    }

    fun onSearchQuery(query: String) {
        _searchQuery.value = query
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun onStatusFilter(status: LeadStatus?) {
        _statusFilter.value = status
        _uiState.update { it.copy(selectedStatus = status) }
    }

    fun onScoreFilter(score: LeadScore?) {
        _scoreFilter.value = score
        _uiState.update { it.copy(selectedScore = score) }
    }

    fun updateLeadStatus(lead: Lead, newStatus: LeadStatus) {
        viewModelScope.launch {
            try {
                leadRepository.updateLeadStatus(lead, newStatus)
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.message) }
            }
        }
    }

    fun sendWhatsApp(lead: Lead, message: String, phoneNumberId: String, token: String) {
        viewModelScope.launch {
            whatsAppRepository.sendMessage(lead, message, phoneNumberId, token)
                .onFailure { e -> _uiState.update { it.copy(error = e.message) } }
        }
    }

    fun syncFromMeta() {
        viewModelScope.launch {
            val settings = preferencesRepository.settings.first()
            if (settings.metaPageId.isBlank() || settings.metaAccessToken.isBlank()) {
                _uiState.update { it.copy(error = "Meta credentials not configured. Go to Settings to add them.") }
                return@launch
            }
            _uiState.update { it.copy(isSyncing = true, syncMessage = null) }
            metaRepository.syncLeadsFromMeta(settings.metaPageId, settings.metaAccessToken)
                .onSuccess { count ->
                    _uiState.update {
                        it.copy(
                            isSyncing = false,
                            syncMessage = if (count > 0) "$count new leads synced!" else "No new leads found"
                        )
                    }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(isSyncing = false, error = "Sync failed: ${e.message}")
                    }
                }
        }
    }

    fun dismissError() = _uiState.update { it.copy(error = null, syncMessage = null) }

    fun addManualLead(lead: Lead) {
        viewModelScope.launch {
            try {
                leadRepository.saveLead(lead)
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.message) }
            }
        }
    }
}
