package com.dezignpool.crm.presentation.screens.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dezignpool.crm.data.DemoDataSeeder
import com.dezignpool.crm.data.preferences.PreferencesRepository
import com.dezignpool.crm.data.repository.LeadRepository
import com.dezignpool.crm.data.repository.WhatsAppRepository
import com.dezignpool.crm.domain.models.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DashboardUiState(
    val isLoading: Boolean = true,
    val stats: DashboardStats = DashboardStats(0, 0, 0, 0f, 0, 0, 0),
    val recentActivities: List<Activity> = emptyList(),
    val pendingFollowUps: List<FollowUp> = emptyList(),
    val hotLeads: List<Lead> = emptyList(),
    val error: String? = null
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val leadRepository: LeadRepository,
    private val whatsAppRepository: WhatsAppRepository,
    private val demoDataSeeder: DemoDataSeeder,
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    init {
        seedDemoData()
        loadDashboard()
        initDefaultTemplates()
    }

    private fun seedDemoData() {
        viewModelScope.launch {
            try { demoDataSeeder.seedIfEmpty() } catch (_: Exception) {}
        }
    }

    private fun loadDashboard() {
        viewModelScope.launch {
            // Load recent activities
            leadRepository.getRecentActivities(15)
                .catch { e -> _uiState.update { it.copy(error = e.message) } }
                .collect { activities ->
                    _uiState.update { it.copy(recentActivities = activities) }
                }
        }

        viewModelScope.launch {
            // Load pending follow-ups
            leadRepository.getPendingFollowUps()
                .catch { e -> _uiState.update { it.copy(error = e.message) } }
                .collect { followUps ->
                    _uiState.update { it.copy(pendingFollowUps = followUps.take(5)) }
                }
        }

        viewModelScope.launch {
            // Load hot leads
            leadRepository.getLeadsByStatus(LeadStatus.NEW)
                .combine(leadRepository.getLeadsByStatus(LeadStatus.CONTACTED)) { new, contacted ->
                    (new + contacted).filter { it.score == LeadScore.HOT }.take(5)
                }
                .catch { e -> _uiState.update { it.copy(error = e.message) } }
                .collect { hotLeads ->
                    _uiState.update { it.copy(hotLeads = hotLeads) }
                }
        }

        viewModelScope.launch {
            // Load stats
            try {
                val stats = leadRepository.getDashboardStats()
                _uiState.update { it.copy(stats = stats, isLoading = false) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.message) }
            }
        }
    }

    private fun initDefaultTemplates() {
        viewModelScope.launch {
            try {
                whatsAppRepository.initDefaultTemplates()
            } catch (e: Exception) {
                // Non-critical - ignore
            }
        }
    }

    fun refresh() {
        _uiState.update { it.copy(isLoading = true, error = null) }
        loadDashboard()
    }

    fun dismissError() {
        _uiState.update { it.copy(error = null) }
    }
}
