package com.dezignpool.crm.presentation.screens.followups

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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dezignpool.crm.domain.models.*
import com.dezignpool.crm.presentation.components.*
import com.dezignpool.crm.presentation.theme.*

@Composable
fun FollowUpsScreen(
    onLeadClick: (String) -> Unit,
    onBack: () -> Unit,
    viewModel: FollowUpsViewModel = hiltViewModel()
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
                    .padding(top = 52.dp, start = 8.dp, end = 20.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Filled.ArrowBack, null, tint = TextPrimary)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Follow-ups",
                        style = MaterialTheme.typography.headlineMedium.copy(color = TextPrimary)
                    )
                    Text(
                        "${uiState.filteredFollowUps.size} pending",
                        style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
                    )
                }
                // Pending count badge
                if (uiState.followUps.any { it.scheduledAt < System.currentTimeMillis() }) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(StatusLost.copy(alpha = 0.15f))
                            .border(1.dp, StatusLost.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            "${uiState.followUps.count { it.scheduledAt < System.currentTimeMillis() }} overdue",
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusLost
                        )
                    }
                }
            }

            // Swipe hint
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(BgCard)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.SwipeLeft, null, tint = ScoreWarm, modifier = Modifier.size(18.dp))
                Text("Swipe right to complete", style = MaterialTheme.typography.bodySmall, color = TextSecondary, modifier = Modifier.weight(1f))
                Icon(Icons.Filled.SwipeRight, null, tint = PurpleAccent, modifier = Modifier.size(18.dp))
                Text("Swipe left to snooze", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Filter tabs
            FilterTabRow(
                selectedFilter = uiState.selectedFilter,
                overdueCnt = uiState.followUps.count { it.scheduledAt < System.currentTimeMillis() },
                todayCnt = uiState.followUps.count {
                    it.scheduledAt in System.currentTimeMillis()..System.currentTimeMillis() + 86_400_000
                },
                onSelect = viewModel::setFilter
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (uiState.isLoading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = PurpleAccent)
                }
            } else if (uiState.filteredFollowUps.isEmpty()) {
                EmptyFollowUps(filter = uiState.selectedFilter)
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(
                        start = 16.dp, end = 16.dp,
                        top = 4.dp, bottom = 100.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(
                        uiState.filteredFollowUps,
                        key = { it.id }
                    ) { followUp ->
                        SwipeableFollowUpCard(
                            followUp = followUp,
                            onClick = { onLeadClick(followUp.leadId) },
                            onComplete = { viewModel.completeFollowUp(followUp) },
                            onSnooze = { time -> viewModel.snoozeFollowUp(followUp, time) }
                        )
                    }
                }
            }
        }

        // Toast
        AnimatedVisibility(
            visible = uiState.successMessage != null || uiState.error != null,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            val isError = uiState.error != null
            val msg = uiState.successMessage ?: uiState.error ?: ""
            Snackbar(
                modifier = Modifier.padding(16.dp),
                containerColor = if (isError) StatusLost else StatusWon,
                action = {
                    TextButton(onClick = viewModel::dismissMessages) {
                        Text("OK", color = Color.White)
                    }
                }
            ) { Text(msg, color = Color.White) }
        }
    }
}

@Composable
private fun FilterTabRow(
    selectedFilter: FollowUpFilter,
    overdueCnt: Int,
    todayCnt: Int,
    onSelect: (FollowUpFilter) -> Unit
) {
    val filters = listOf(
        FollowUpFilter.ALL to "All",
        FollowUpFilter.TODAY to "Today ($todayCnt)",
        FollowUpFilter.OVERDUE to "Overdue ($overdueCnt)",
        FollowUpFilter.THIS_WEEK to "This Week"
    )
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(filters) { (filter, label) ->
            val isOverdue = filter == FollowUpFilter.OVERDUE
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(
                        when {
                            selectedFilter == filter && isOverdue -> StatusLost.copy(alpha = 0.2f)
                            selectedFilter == filter -> PurpleAccent.copy(alpha = 0.2f)
                            else -> BgCard
                        }
                    )
                    .border(
                        1.dp,
                        when {
                            selectedFilter == filter && isOverdue -> StatusLost.copy(alpha = 0.5f)
                            selectedFilter == filter -> PurpleAccent
                            else -> Divider
                        },
                        RoundedCornerShape(50)
                    )
                    .clickable { onSelect(filter) }
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = when {
                        selectedFilter == filter && isOverdue -> StatusLost
                        selectedFilter == filter -> PurpleAccent
                        else -> TextSecondary
                    }
                )
            }
        }
    }
}

@Composable
private fun EmptyFollowUps(filter: FollowUpFilter) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = when (filter) {
                FollowUpFilter.OVERDUE -> "🎉"
                else -> "✅"
            },
            fontSize = 48.sp
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = when (filter) {
                FollowUpFilter.OVERDUE -> "No overdue follow-ups!"
                FollowUpFilter.TODAY -> "Nothing due today"
                FollowUpFilter.THIS_WEEK -> "Clear for the week"
                FollowUpFilter.ALL -> "No pending follow-ups"
            },
            style = MaterialTheme.typography.titleMedium,
            color = TextPrimary,
            textAlign = TextAlign.Center
        )
        Text(
            text = "You're all caught up 🚀",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary,
            textAlign = TextAlign.Center
        )
    }
}
