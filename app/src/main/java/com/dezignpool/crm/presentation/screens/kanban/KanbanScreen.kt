package com.dezignpool.crm.presentation.screens.kanban

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dezignpool.crm.domain.models.*
import com.dezignpool.crm.presentation.components.*
import com.dezignpool.crm.presentation.theme.*

@Composable
fun KanbanScreen(
    onLeadClick: (String) -> Unit,
    viewModel: KanbanViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val pipelineStatuses = listOf(
        LeadStatus.NEW,
        LeadStatus.CONTACTED,
        LeadStatus.QUALIFIED,
        LeadStatus.PROPOSAL_SENT,
        LeadStatus.NEGOTIATION,
        LeadStatus.WON,
        LeadStatus.LOST
    )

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
                        text = "Pipeline",
                        style = MaterialTheme.typography.headlineMedium.copy(color = TextPrimary)
                    )
                    Text(
                        text = "${uiState.columns.values.sumOf { it.size }} active leads",
                        style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
                    )
                }
                Icon(
                    Icons.Filled.ViewKanban,
                    contentDescription = null,
                    tint = PurpleAccent,
                    modifier = Modifier.size(28.dp)
                )
            }

            if (uiState.isLoading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = PurpleAccent)
                }
            } else {
                // Horizontal scrolling kanban board
                LazyRow(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(pipelineStatuses) { status ->
                        KanbanColumn(
                            status = status,
                            leads = uiState.columns[status] ?: emptyList(),
                            onLeadClick = onLeadClick,
                            onMoveLead = { lead, targetStatus ->
                                viewModel.moveLead(lead, targetStatus)
                            },
                            allStatuses = pipelineStatuses
                        )
                    }
                }
            }
        }

        // Move success toast
        AnimatedVisibility(
            visible = uiState.moveSuccess != null,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            uiState.moveSuccess?.let { msg ->
                Snackbar(
                    modifier = Modifier.padding(16.dp),
                    containerColor = StatusWon,
                    action = {
                        TextButton(onClick = viewModel::dismissMessages) {
                            Text("OK", color = Color.White)
                        }
                    }
                ) { Text(msg, color = Color.White) }
            }
        }
    }
}

@Composable
private fun KanbanColumn(
    status: LeadStatus,
    leads: List<Lead>,
    onLeadClick: (String) -> Unit,
    onMoveLead: (Lead, LeadStatus) -> Unit,
    allStatuses: List<LeadStatus>
) {
    val statusColor = when (status) {
        LeadStatus.NEW -> StatusNew
        LeadStatus.CONTACTED -> StatusContacted
        LeadStatus.QUALIFIED -> StatusQualified
        LeadStatus.PROPOSAL_SENT -> StatusProposal
        LeadStatus.NEGOTIATION -> StatusNegotiation
        LeadStatus.WON -> StatusWon
        LeadStatus.LOST -> StatusLost
    }

    Column(
        modifier = Modifier
            .width(220.dp)
            .fillMaxHeight()
    ) {
        // Column header
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            showGradientBorder = false
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(statusColor)
                    )
                    Text(
                        text = status.displayName(),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                        maxLines = 1
                    )
                }
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(statusColor.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = leads.size.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Lead cards
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 100.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (leads.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(80.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(BgCard.copy(alpha = 0.5f))
                            .border(1.dp, Divider, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "No leads",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextTertiary
                        )
                    }
                }
            }
            items(leads, key = { it.id }) { lead ->
                KanbanLeadCard(
                    lead = lead,
                    statusColor = statusColor,
                    onClick = { onLeadClick(lead.id) },
                    onMove = { targetStatus -> onMoveLead(lead, targetStatus) },
                    availableStatuses = allStatuses.filter { it != status }
                )
            }
        }
    }
}

@Composable
private fun KanbanLeadCard(
    lead: Lead,
    statusColor: Color,
    onClick: () -> Unit,
    onMove: (LeadStatus) -> Unit,
    availableStatuses: List<LeadStatus>
) {
    var showMoveMenu by remember { mutableStateOf(false) }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                LeadAvatar(lead = lead, size = 32.dp)
                Box {
                    IconButton(
                        onClick = { showMoveMenu = true },
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            Icons.Filled.MoreVert,
                            contentDescription = "Move",
                            tint = TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showMoveMenu,
                        onDismissRequest = { showMoveMenu = false },
                        modifier = Modifier.background(BgElevated)
                    ) {
                        Text(
                            "Move to…",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                        availableStatuses.forEach { targetStatus ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        targetStatus.displayName(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary
                                    )
                                },
                                onClick = {
                                    showMoveMenu = false
                                    onMove(targetStatus)
                                },
                                modifier = Modifier.background(Color.Transparent)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = lead.name,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = lead.projectType.displayName(),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = lead.budget.displayString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = PurpleAccent
                )
                ScoreBadge(score = lead.score)
            }

            if (lead.location.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "📍 ${lead.location}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Bottom accent line
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(statusColor.copy(alpha = 0.4f))
            )
        }
    }
}
