package com.dezignpool.crm.presentation.screens.followups

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dezignpool.crm.data.repository.LeadRepository
import com.dezignpool.crm.domain.models.FollowUp
import com.dezignpool.crm.domain.models.FollowUpStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class FollowUpFilter { ALL, TODAY, OVERDUE, THIS_WEEK }

data class FollowUpsUiState(
    val isLoading: Boolean = true,
    val followUps: List<FollowUp> = emptyList(),
    val filteredFollowUps: List<FollowUp> = emptyList(),
    val selectedFilter: FollowUpFilter = FollowUpFilter.ALL,
    val successMessage: String? = null,
    val error: String? = null
)

@HiltViewModel
class FollowUpsViewModel @Inject constructor(
    private val leadRepository: LeadRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(FollowUpsUiState())
    val uiState: StateFlow<FollowUpsUiState> = _uiState.asStateFlow()
    private val _filter = MutableStateFlow(FollowUpFilter.ALL)

    init {
        viewModelScope.launch {
            combine(
                leadRepository.getPendingFollowUps(),
                _filter
            ) { followUps, filter ->
                val now = System.currentTimeMillis()
                val dayEnd = now + 86_400_000
                val weekEnd = now + 7 * 86_400_000
                val filtered = when (filter) {
                    FollowUpFilter.ALL -> followUps
                    FollowUpFilter.TODAY -> followUps.filter { it.scheduledAt <= dayEnd }
                    FollowUpFilter.OVERDUE -> followUps.filter { it.scheduledAt < now }
                    FollowUpFilter.THIS_WEEK -> followUps.filter {
                        it.scheduledAt in now..weekEnd
                    }
                }
                Pair(followUps, filtered.sortedBy { it.scheduledAt })
            }
                .catch { e -> _uiState.update { it.copy(error = e.message, isLoading = false) } }
                .collect { (all, filtered) ->
                    _uiState.update {
                        it.copy(followUps = all, filteredFollowUps = filtered, isLoading = false)
                    }
                }
        }
    }

    fun setFilter(filter: FollowUpFilter) {
        _filter.value = filter
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    fun completeFollowUp(followUp: FollowUp, outcome: String = "") {
        viewModelScope.launch {
            try {
                leadRepository.completeFollowUp(followUp.id, outcome.ifEmpty { null })
                _uiState.update { it.copy(successMessage = "Follow-up completed ✓") }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.message) }
            }
        }
    }

    fun snoozeFollowUp(followUp: FollowUp, snoozeUntil: Long) {
        viewModelScope.launch {
            try {
                leadRepository.snoozeFollowUp(followUp.id, snoozeUntil)
                _uiState.update { it.copy(successMessage = "Snoozed") }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.message) }
            }
        }
    }

    fun dismissMessages() = _uiState.update { it.copy(successMessage = null, error = null) }
}
