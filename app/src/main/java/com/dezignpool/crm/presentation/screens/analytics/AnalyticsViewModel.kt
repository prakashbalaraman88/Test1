package com.dezignpool.crm.presentation.screens.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dezignpool.crm.data.repository.LeadRepository
import com.dezignpool.crm.domain.models.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AnalyticsData(
    val statusBreakdown: Map<LeadStatus, Int> = emptyMap(),
    val scoreBreakdown: Map<LeadScore, Int> = emptyMap(),
    val sourceBreakdown: Map<LeadSource, Int> = emptyMap(),
    val projectTypeBreakdown: Map<ProjectType, Int> = emptyMap(),
    val conversionRate: Float = 0f,
    val avgDaysToConvert: Float = 0f,
    val totalLeads: Int = 0,
    val activeLeads: Int = 0,
    val wonLeads: Int = 0,
    val lostLeads: Int = 0
)

data class AnalyticsUiState(
    val isLoading: Boolean = true,
    val data: AnalyticsData = AnalyticsData(),
    val selectedPeriod: TimePeriod = TimePeriod.ALL_TIME,
    val error: String? = null
)

enum class TimePeriod { TODAY, THIS_WEEK, THIS_MONTH, ALL_TIME }

@HiltViewModel
class AnalyticsViewModel @Inject constructor(
    private val leadRepository: LeadRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AnalyticsUiState())
    val uiState: StateFlow<AnalyticsUiState> = _uiState.asStateFlow()

    init {
        observeLeadsForAnalytics()
    }

    private fun observeLeadsForAnalytics() {
        viewModelScope.launch {
            leadRepository.getAllLeads()
                .catch { e -> _uiState.update { it.copy(error = e.message, isLoading = false) } }
                .collect { leads ->
                    val data = computeAnalytics(leads)
                    _uiState.update { it.copy(data = data, isLoading = false) }
                }
        }
    }

    private fun computeAnalytics(leads: List<Lead>): AnalyticsData {
        val statusBreakdown = leads.groupBy { it.status }.mapValues { it.value.size }
        val scoreBreakdown = leads.groupBy { it.score }.mapValues { it.value.size }
        val sourceBreakdown = leads.groupBy { it.source }.mapValues { it.value.size }
        val projectTypeBreakdown = leads.groupBy { it.projectType }.mapValues { it.value.size }

        val total = leads.size
        val won = statusBreakdown[LeadStatus.WON] ?: 0
        val lost = statusBreakdown[LeadStatus.LOST] ?: 0
        val active = leads.count { it.status !in listOf(LeadStatus.WON, LeadStatus.LOST) }
        val conversionRate = if (total > 0) (won.toFloat() / total) * 100 else 0f

        return AnalyticsData(
            statusBreakdown = statusBreakdown,
            scoreBreakdown = scoreBreakdown,
            sourceBreakdown = sourceBreakdown,
            projectTypeBreakdown = projectTypeBreakdown,
            conversionRate = conversionRate,
            avgDaysToConvert = 0f,
            totalLeads = total,
            activeLeads = active,
            wonLeads = won,
            lostLeads = lost
        )
    }

    fun selectPeriod(period: TimePeriod) {
        _uiState.update { it.copy(selectedPeriod = period) }
    }
}
