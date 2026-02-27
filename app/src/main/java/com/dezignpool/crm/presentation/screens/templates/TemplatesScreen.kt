package com.dezignpool.crm.presentation.screens.templates

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dezignpool.crm.domain.models.*
import com.dezignpool.crm.presentation.components.*
import com.dezignpool.crm.presentation.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplatesScreen(
    viewModel: TemplatesViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgPrimary)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 52.dp, start = 20.dp, end = 20.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "Templates",
                        style = MaterialTheme.typography.headlineMedium.copy(color = TextPrimary)
                    )
                    Text(
                        "${uiState.templates.size} templates",
                        style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Brush.linearGradient(listOf(PurpleAccent, PurpleDark)))
                        .clickable { viewModel.startEditing() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.Add, null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (uiState.isLoading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = PurpleAccent)
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, bottom = 100.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Auto-send section
                    item {
                        Text(
                            "Auto-send Sequence",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                    val autoTemplates = uiState.templates.filter { it.sendAfterDays >= 0 && it.type != TemplateType.CUSTOM }
                        .sortedBy { it.sendAfterDays }
                    items(autoTemplates, key = { it.id }) { template ->
                        TemplateCard(
                            template = template,
                            onEdit = { viewModel.startEditing(template) },
                            onDelete = { viewModel.deleteTemplate(template) },
                            onToggle = { viewModel.toggleTemplateActive(template) }
                        )
                    }

                    // Custom templates
                    val customTemplates = uiState.templates.filter { it.type == TemplateType.CUSTOM }
                    if (customTemplates.isNotEmpty()) {
                        item {
                            Text(
                                "Custom Templates",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextSecondary,
                                modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
                            )
                        }
                        items(customTemplates, key = { it.id }) { template ->
                            TemplateCard(
                                template = template,
                                onEdit = { viewModel.startEditing(template) },
                                onDelete = { viewModel.deleteTemplate(template) },
                                onToggle = { viewModel.toggleTemplateActive(template) }
                            )
                        }
                    }
                }
            }
        }

        // Success/error messages
        AnimatedVisibility(
            visible = uiState.successMessage != null || uiState.error != null,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            val msg = uiState.successMessage ?: uiState.error ?: ""
            Snackbar(
                modifier = Modifier.padding(16.dp),
                containerColor = if (uiState.error != null) StatusLost else StatusWon,
                action = {
                    TextButton(onClick = viewModel::dismissMessages) {
                        Text("OK", color = Color.White)
                    }
                }
            ) { Text(msg, color = Color.White) }
        }
    }

    // Template editor sheet
    uiState.editingTemplate?.let { template ->
        TemplateEditorSheet(
            template = template,
            onDismiss = viewModel::cancelEditing,
            onSave = { name, content, type, days ->
                viewModel.saveTemplate(name, content, type, days)
            }
        )
    }
}

@Composable
private fun TemplateCard(
    template: WhatsAppTemplate,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggle: () -> Unit
) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = template.name,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                color = TextPrimary
                            )
                        )
                        if (template.sendAfterDays == 0) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(TealAccent.copy(alpha = 0.15f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    "Instant",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TealAccent
                                )
                            }
                        } else if (template.sendAfterDays > 0) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(PurpleAccent.copy(alpha = 0.15f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    "Day ${template.sendAfterDays}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PurpleAccent
                                )
                            }
                        }
                    }
                    Text(
                        text = template.type.displayName(),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Switch(
                        checked = template.isActive,
                        onCheckedChange = { onToggle() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = PurpleAccent,
                            uncheckedThumbColor = TextSecondary,
                            uncheckedTrackColor = BgElevated
                        )
                    )
                    IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.Edit, null, tint = PurpleAccent, modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = { showDeleteDialog = true }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.Delete, null, tint = StatusLost.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Preview with variable highlighting
            AnnotatedTemplatePreview(
                content = template.content,
                maxLines = if (expanded) Int.MAX_VALUE else 2,
                modifier = Modifier.clickable { expanded = !expanded }
            )

            if (template.variables.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    template.variables.forEach { variable ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(TealAccent.copy(alpha = 0.1f))
                                .border(1.dp, TealAccent.copy(alpha = 0.3f), RoundedCornerShape(4.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                "{{$variable}}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TealAccent
                            )
                        }
                    }
                }
            }

            if (template.usageCount > 0) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Used ${template.usageCount} times",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiary
                )
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = BgSecondary,
            title = { Text("Delete Template?", color = TextPrimary) },
            text = { Text("This will permanently delete '${template.name}'.", color = TextSecondary) },
            confirmButton = {
                TextButton(onClick = { onDelete(); showDeleteDialog = false }) {
                    Text("Delete", color = StatusLost)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun AnnotatedTemplatePreview(
    content: String,
    maxLines: Int,
    modifier: Modifier = Modifier
) {
    val annotated = buildAnnotatedString {
        val variableRegex = Regex("\\{\\{(\\w+)\\}\\}")
        var lastEnd = 0
        variableRegex.findAll(content).forEach { match ->
            if (match.range.first > lastEnd) {
                withStyle(SpanStyle(color = TextSecondary)) {
                    append(content.substring(lastEnd, match.range.first))
                }
            }
            withStyle(SpanStyle(color = TealAccent, fontWeight = FontWeight.Medium)) {
                append(match.value)
            }
            lastEnd = match.range.last + 1
        }
        if (lastEnd < content.length) {
            withStyle(SpanStyle(color = TextSecondary)) {
                append(content.substring(lastEnd))
            }
        }
    }
    Text(
        text = annotated,
        style = MaterialTheme.typography.bodySmall,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TemplateEditorSheet(
    template: WhatsAppTemplate,
    onDismiss: () -> Unit,
    onSave: (String, String, TemplateType, Int) -> Unit
) {
    var name by remember { mutableStateOf(template.name) }
    var content by remember { mutableStateOf(template.content) }
    var selectedType by remember { mutableStateOf(template.type) }
    var sendAfterDays by remember { mutableStateOf(template.sendAfterDays.toString()) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = BgSecondary,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                if (template.name.isEmpty()) "New Template" else "Edit Template",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )

            val fieldColors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = PurpleAccent,
                unfocusedBorderColor = Divider,
                focusedContainerColor = BgCard,
                unfocusedContainerColor = BgCard,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                cursorColor = PurpleAccent
            )
            val fieldShape = RoundedCornerShape(12.dp)

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Template Name", color = TextSecondary) },
                modifier = Modifier.fillMaxWidth(),
                colors = fieldColors, shape = fieldShape, singleLine = true
            )

            // Type selector
            Text("Type", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(TemplateType.values()) { type ->
                    FilterChip(
                        text = type.displayName(),
                        selected = selectedType == type,
                        onClick = { selectedType = type }
                    )
                }
            }

            OutlinedTextField(
                value = sendAfterDays,
                onValueChange = { sendAfterDays = it.filter { c -> c.isDigit() } },
                label = { Text("Send after N days (0 = instant)", color = TextSecondary) },
                modifier = Modifier.fillMaxWidth(),
                colors = fieldColors, shape = fieldShape, singleLine = true
            )

            // Variable helper
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("{{name}}", "{{project_type}}", "{{budget}}", "{{location}}").forEach { variable ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(TealAccent.copy(alpha = 0.1f))
                            .border(1.dp, TealAccent.copy(alpha = 0.3f), RoundedCornerShape(6.dp))
                            .clickable { content += variable }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            variable,
                            style = MaterialTheme.typography.labelSmall,
                            color = TealAccent
                        )
                    }
                }
            }

            OutlinedTextField(
                value = content,
                onValueChange = { content = it },
                label = { Text("Message Content", color = TextSecondary) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 160.dp),
                colors = fieldColors, shape = fieldShape
            )

            PurpleGradientButton(
                text = "Save Template",
                onClick = {
                    if (name.isNotBlank() && content.isNotBlank()) {
                        onSave(name, content, selectedType, sendAfterDays.toIntOrNull() ?: 0)
                    }
                },
                enabled = name.isNotBlank() && content.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
