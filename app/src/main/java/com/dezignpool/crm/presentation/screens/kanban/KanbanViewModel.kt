package com.dezignpool.crm.presentation.screens.kanban

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dezignpool.crm.data.repository.LeadRepository
import com.dezignpool.crm.domain.models.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class KanbanUiState(
    val isLoading: Boolean = true,
    val columns: Map<LeadStatus, List<Lead>> = emptyMap(),
    val error: String? = null,
    val moveSuccess: String? = null
)

@HiltViewModel
class KanbanViewModel @Inject constructor(
    private val leadRepository: LeadRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(KanbanUiState())
    val uiState: StateFlow<KanbanUiState> = _uiState.asStateFlow()

    init {
        observeLeads()
    }

    private fun observeLeads() {
        viewModelScope.launch {
            leadRepository.getAllLeads()
                .catch { e -> _uiState.update { it.copy(error = e.message, isLoading = false) } }
                .collect { leads ->
                    val columns = LeadStatus.values().associateWith { status ->
                        leads.filter { it.status == status }
                            .sortedByDescending { it.score.ordinal } // Hot first
                    }
                    _uiState.update { it.copy(columns = columns, isLoading = false) }
                }
        }
    }

    fun moveLead(lead: Lead, newStatus: LeadStatus) {
        if (lead.status == newStatus) return
        viewModelScope.launch {
            try {
                leadRepository.updateLeadStatus(lead, newStatus)
                _uiState.update {
                    it.copy(moveSuccess = "${lead.name} → ${newStatus.displayName()}")
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.message) }
            }
        }
    }

    fun dismissMessages() = _uiState.update { it.copy(error = null, moveSuccess = null) }
}
