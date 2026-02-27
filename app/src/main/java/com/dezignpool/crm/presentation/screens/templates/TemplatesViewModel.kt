package com.dezignpool.crm.presentation.screens.templates

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dezignpool.crm.data.repository.WhatsAppRepository
import com.dezignpool.crm.domain.models.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class TemplatesUiState(
    val isLoading: Boolean = true,
    val templates: List<WhatsAppTemplate> = emptyList(),
    val editingTemplate: WhatsAppTemplate? = null,
    val previewLead: Lead? = null,
    val successMessage: String? = null,
    val error: String? = null
)

@HiltViewModel
class TemplatesViewModel @Inject constructor(
    private val whatsAppRepository: WhatsAppRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TemplatesUiState())
    val uiState: StateFlow<TemplatesUiState> = _uiState.asStateFlow()

    init {
        observeTemplates()
    }

    private fun observeTemplates() {
        viewModelScope.launch {
            whatsAppRepository.getAllTemplates()
                .catch { e -> _uiState.update { it.copy(error = e.message, isLoading = false) } }
                .collect { templates ->
                    _uiState.update { it.copy(templates = templates, isLoading = false) }
                }
        }
    }

    fun startEditing(template: WhatsAppTemplate? = null) {
        _uiState.update {
            it.copy(
                editingTemplate = template ?: WhatsAppTemplate(
                    id = UUID.randomUUID().toString(),
                    name = "",
                    content = "",
                    type = TemplateType.CUSTOM,
                    variables = emptyList(),
                    isActive = true,
                    sendAfterDays = 0,
                    createdAt = System.currentTimeMillis(),
                    usageCount = 0
                )
            )
        }
    }

    fun cancelEditing() {
        _uiState.update { it.copy(editingTemplate = null) }
    }

    fun saveTemplate(name: String, content: String, type: TemplateType, sendAfterDays: Int) {
        viewModelScope.launch {
            val editing = _uiState.value.editingTemplate ?: return@launch
            val variables = extractVariables(content)
            val template = editing.copy(
                name = name,
                content = content,
                type = type,
                variables = variables,
                sendAfterDays = sendAfterDays
            )
            try {
                whatsAppRepository.saveTemplate(template)
                _uiState.update {
                    it.copy(editingTemplate = null, successMessage = "Template saved!")
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.message) }
            }
        }
    }

    fun deleteTemplate(template: WhatsAppTemplate) {
        viewModelScope.launch {
            try {
                whatsAppRepository.deleteTemplate(template)
                _uiState.update { it.copy(successMessage = "Template deleted") }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.message) }
            }
        }
    }

    fun toggleTemplateActive(template: WhatsAppTemplate) {
        viewModelScope.launch {
            try {
                whatsAppRepository.saveTemplate(template.copy(isActive = !template.isActive))
            } catch (e: Exception) {
                _uiState.update { it.copy(error = e.message) }
            }
        }
    }

    private fun extractVariables(content: String): List<String> {
        val regex = Regex("\\{\\{(\\w+)\\}\\}")
        return regex.findAll(content).map { it.groupValues[1] }.distinct().toList()
    }

    fun dismissMessages() = _uiState.update { it.copy(successMessage = null, error = null) }
}
