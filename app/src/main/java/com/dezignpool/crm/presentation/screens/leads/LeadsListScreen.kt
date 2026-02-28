package com.dezignpool.crm.presentation.screens.leads

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dezignpool.crm.domain.models.*
import com.dezignpool.crm.presentation.components.*
import com.dezignpool.crm.presentation.components.SwipeableLeadCard
import com.dezignpool.crm.presentation.theme.*

@Composable
fun LeadsListScreen(
    onLeadClick: (String) -> Unit,
    onAddLead: () -> Unit,
    viewModel: LeadsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showAddLeadDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgPrimary)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar
            LeadsTopBar(
                totalCount = uiState.filteredLeads.size,
                isSyncing = uiState.isSyncing,
                onAddLead = { showAddLeadDialog = true },
                onSync = { viewModel.syncFromMeta() }
            )

            // Search bar
            SearchBar(
                query = uiState.searchQuery,
                onQueryChange = viewModel::onSearchQuery,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )

            // Filter chips
            FilterRow(
                selectedStatus = uiState.selectedStatus,
                selectedScore = uiState.selectedScore,
                onStatusFilter = viewModel::onStatusFilter,
                onScoreFilter = viewModel::onScoreFilter
            )

            // Leads list
            if (uiState.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = PurpleAccent)
                }
            } else if (uiState.filteredLeads.isEmpty()) {
                EmptyLeadsList(
                    hasSearch = uiState.searchQuery.isNotBlank() || uiState.selectedStatus != null,
                    onAddLead = { showAddLeadDialog = true }
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(vertical = 8.dp, bottom = 100.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(
                        uiState.filteredLeads,
                        key = { it.id }
                    ) { lead ->
                        SwipeableLeadCard(
                            lead = lead,
                            onClick = { onLeadClick(lead.id) },
                            onCall = { /* Launch phone dialer intent */ },
                            onWhatsApp = { /* Open WhatsApp via deep link */ }
                        )
                    }
                }
            }
        }

        // Sync message toast
        AnimatedVisibility(
            visible = uiState.syncMessage != null,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            uiState.syncMessage?.let { msg ->
                Snackbar(
                    modifier = Modifier.padding(16.dp),
                    containerColor = if (msg.contains("new")) StatusWon else BgElevated,
                    action = {
                        TextButton(onClick = viewModel::dismissError) {
                            Text("OK", color = Color.White)
                        }
                    }
                ) { Text(msg, color = Color.White) }
            }
        }

        // Error
        uiState.error?.let { error ->
            Snackbar(
                modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
                containerColor = BgElevated,
                action = {
                    TextButton(onClick = viewModel::dismissError) {
                        Text("Dismiss", color = PurpleAccent)
                    }
                }
            ) { Text(error, color = TextPrimary) }
        }
    }

    if (showAddLeadDialog) {
        AddLeadDialog(
            onDismiss = { showAddLeadDialog = false },
            onSave = { lead ->
                viewModel.addManualLead(lead)
                showAddLeadDialog = false
            }
        )
    }
}

@Composable
private fun LeadsTopBar(
    totalCount: Int,
    isSyncing: Boolean,
    onAddLead: () -> Unit,
    onSync: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 52.dp, start = 20.dp, end = 20.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "Leads",
                style = MaterialTheme.typography.headlineMedium.copy(color = TextPrimary)
            )
            Text(
                text = "$totalCount leads",
                style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // Sync button
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(BgCard)
                    .clickable(onClick = onSync, enabled = !isSyncing),
                contentAlignment = Alignment.Center
            ) {
                if (isSyncing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = TealAccent,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        Icons.Filled.Sync,
                        contentDescription = "Sync",
                        tint = TealAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            // Add button
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Brush.linearGradient(listOf(PurpleAccent, PurpleDark)))
                    .clickable(onClick = onAddLead),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.Add,
                    contentDescription = "Add Lead",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun SearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.fillMaxWidth(),
        placeholder = {
            Text("Search by name, phone, email…", color = TextTertiary)
        },
        leadingIcon = {
            Icon(Icons.Filled.Search, contentDescription = null, tint = TextSecondary)
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Filled.Close, contentDescription = "Clear", tint = TextSecondary)
                }
            }
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = PurpleAccent,
            unfocusedBorderColor = Divider,
            focusedContainerColor = BgCard,
            unfocusedContainerColor = BgCard,
            cursorColor = PurpleAccent,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary
        )
    )
}

@Composable
private fun FilterRow(
    selectedStatus: LeadStatus?,
    selectedScore: LeadScore?,
    onStatusFilter: (LeadStatus?) -> Unit,
    onScoreFilter: (LeadScore?) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            FilterChip(
                text = "All",
                selected = selectedStatus == null && selectedScore == null,
                onClick = { onStatusFilter(null); onScoreFilter(null) }
            )
        }
        items(LeadStatus.values()) { status ->
            FilterChip(
                text = status.displayName(),
                selected = selectedStatus == status,
                onClick = { onStatusFilter(if (selectedStatus == status) null else status) }
            )
        }
        item { Spacer(Modifier.width(4.dp)) }
        items(LeadScore.values()) { score ->
            FilterChip(
                text = "🔥 ${score.displayName()}".let {
                    when (score) {
                        LeadScore.HOT -> "🔥 Hot"
                        LeadScore.WARM -> "☀️ Warm"
                        LeadScore.COLD -> "❄️ Cold"
                    }
                },
                selected = selectedScore == score,
                onClick = { onScoreFilter(if (selectedScore == score) null else score) }
            )
        }
    }
}

@Composable
private fun EmptyLeadsList(hasSearch: Boolean, onAddLead: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = if (hasSearch) "🔍" else "📋",
            fontSize = 48.sp
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = if (hasSearch) "No leads match your search" else "No leads yet",
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            textAlign = TextAlign.Center
        )
        Text(
            text = if (hasSearch) "Try different filters" else "Add leads manually or sync from Meta Ads",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            textAlign = TextAlign.Center
        )
        if (!hasSearch) {
            Spacer(modifier = Modifier.height(24.dp))
            PurpleGradientButton(text = "Add Lead", onClick = onAddLead)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddLeadDialog(
    onDismiss: () -> Unit,
    onSave: (Lead) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var selectedProject by remember { mutableStateOf(ProjectType.RESIDENTIAL) }
    var budgetMin by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = BgSecondary,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .size(40.dp, 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Divider)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Add New Lead",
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
                value = name, onValueChange = { name = it },
                label = { Text("Full Name *", color = TextSecondary) },
                modifier = Modifier.fillMaxWidth(),
                colors = fieldColors, shape = fieldShape, singleLine = true
            )
            OutlinedTextField(
                value = phone, onValueChange = { phone = it },
                label = { Text("Phone Number *", color = TextSecondary) },
                modifier = Modifier.fillMaxWidth(),
                colors = fieldColors, shape = fieldShape, singleLine = true
            )
            OutlinedTextField(
                value = email, onValueChange = { email = it },
                label = { Text("Email", color = TextSecondary) },
                modifier = Modifier.fillMaxWidth(),
                colors = fieldColors, shape = fieldShape, singleLine = true
            )
            OutlinedTextField(
                value = location, onValueChange = { location = it },
                label = { Text("Location", color = TextSecondary) },
                modifier = Modifier.fillMaxWidth(),
                colors = fieldColors, shape = fieldShape, singleLine = true
            )
            OutlinedTextField(
                value = budgetMin, onValueChange = { budgetMin = it },
                label = { Text("Budget (₹)", color = TextSecondary) },
                modifier = Modifier.fillMaxWidth(),
                colors = fieldColors, shape = fieldShape, singleLine = true
            )

            Spacer(modifier = Modifier.height(8.dp))
            PurpleGradientButton(
                text = "Save Lead",
                onClick = {
                    if (name.isNotBlank() && phone.isNotBlank()) {
                        val budget = budgetMin.toLongOrNull() ?: 500_000L
                        onSave(
                            Lead(
                                id = java.util.UUID.randomUUID().toString(),
                                name = name,
                                phone = phone,
                                email = email,
                                source = LeadSource.OTHER,
                                campaign = "",
                                adId = "",
                                projectType = selectedProject,
                                budget = Budget(budget, budget + 200_000),
                                location = location,
                                status = LeadStatus.NEW,
                                score = LeadScore.WARM,
                                priority = Priority.MEDIUM,
                                notes = "",
                                metaLeadId = "",
                                createdAt = System.currentTimeMillis(),
                                updatedAt = System.currentTimeMillis(),
                                lastContactedAt = null,
                                followUpScheduledAt = null,
                                whatsappMessageCount = 0,
                                callCount = 0,
                                avatarColor = 0xFF8B5CF6.toInt()
                            )
                        )
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
