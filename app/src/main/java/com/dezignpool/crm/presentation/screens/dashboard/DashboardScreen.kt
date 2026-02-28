package com.dezignpool.crm.presentation.screens.dashboard

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dezignpool.crm.domain.models.*
import com.dezignpool.crm.presentation.components.*
import com.dezignpool.crm.presentation.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun DashboardScreen(
    onLeadClick: (String) -> Unit,
    onViewAllLeads: () -> Unit,
    onAddLead: () -> Unit,
    onFollowUpsClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgPrimary)
    ) {
        if (uiState.isLoading) {
            DashboardSkeleton()
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 100.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                // Header
                item {
                    DashboardHeader(onAddLead = onAddLead, onSettings = onSettingsClick)
                }

                // Stats cards
                item {
                    StatsSection(stats = uiState.stats)
                }

                // Hot leads section
                if (uiState.hotLeads.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(24.dp))
                        SectionHeader(
                            title = "🔥 Hot Leads",
                            actionText = "View all",
                            onActionClick = onViewAllLeads,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(uiState.hotLeads, key = { it.id }) { lead ->
                                HotLeadCard(lead = lead, onClick = { onLeadClick(lead.id) })
                            }
                        }
                    }
                }

                // Pending follow-ups
                if (uiState.pendingFollowUps.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(24.dp))
                        SectionHeader(
                            title = "⏰ Pending Follow-ups",
                            actionText = "See all",
                            onActionClick = onFollowUpsClick,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                    items(uiState.pendingFollowUps, key = { it.id }) { followUp ->
                        FollowUpItem(
                            followUp = followUp,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                        )
                    }
                }

                // Recent activity
                if (uiState.recentActivities.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(24.dp))
                        SectionHeader(
                            title = "Recent Activity",
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                    items(uiState.recentActivities.take(8), key = { it.id }) { activity ->
                        ActivityItem(
                            activity = activity,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp)
                        )
                    }
                }

                // Empty state
                if (uiState.stats.totalLeads == 0) {
                    item {
                        EmptyDashboard(onAddLead = onAddLead)
                    }
                }
            }
        }

        // Error snackbar
        uiState.error?.let { error ->
            Snackbar(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp),
                action = {
                    TextButton(onClick = viewModel::dismissError) {
                        Text("Dismiss", color = PurpleAccent)
                    }
                },
                containerColor = BgElevated
            ) {
                Text(error, color = TextPrimary)
            }
        }
    }
}

@Composable
private fun DashboardHeader(onAddLead: () -> Unit, onSettings: () -> Unit = {}) {
    val greeting = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
        in 0..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        else -> "Good evening"
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        PurpleAccent.copy(alpha = 0.08f),
                        BgPrimary
                    )
                )
            )
            .padding(top = 56.dp, bottom = 24.dp, start = 20.dp, end = 20.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = greeting + " 👋",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Text(
                        text = "DezignPool CRM",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            brush = Brush.horizontalGradient(
                                listOf(PurpleAccent, TealAccent)
                            )
                        )
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // Settings button
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(BgCard)
                            .border(1.dp, Divider, RoundedCornerShape(12.dp))
                            .clickable(onClick = onSettings),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = "Settings",
                            tint = TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    // Add lead button
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.linearGradient(listOf(PurpleAccent, PurpleDark)))
                            .clickable(onClick = onAddLead),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Add Lead",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatsSection(stats: DashboardStats) {
    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
        Text(
            text = "Overview",
            style = MaterialTheme.typography.titleSmall,
            color = TextSecondary,
            modifier = Modifier.padding(bottom = 12.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard(
                title = "Total Leads",
                value = stats.totalLeads.toString(),
                subtitle = "+${stats.newLeadsToday} today",
                gradientColors = listOf(PurpleAccent, PurpleDark),
                modifier = Modifier.weight(1f)
            )
            StatCard(
                title = "Hot Leads",
                value = stats.hotLeads.toString(),
                subtitle = "Need attention",
                gradientColors = listOf(ScoreHot, Color(0xFFB91C1C)),
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatCard(
                title = "Won This Month",
                value = stats.wonThisMonth.toString(),
                subtitle = "Closed deals",
                gradientColors = listOf(StatusWon, Color(0xFF047857)),
                modifier = Modifier.weight(1f)
            )
            StatCard(
                title = "Conversion",
                value = "${stats.conversionRate.toInt()}%",
                subtitle = "${stats.pendingFollowUps} follow-ups due",
                gradientColors = listOf(TealAccent, Color(0xFF0D9488)),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun HotLeadCard(lead: Lead, onClick: () -> Unit) {
    GlassCard(
        modifier = Modifier.width(200.dp),
        onClick = onClick
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                LeadAvatar(lead = lead, size = 36.dp)
                ScoreBadge(score = lead.score)
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = lead.name,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = TextPrimary,
                maxLines = 1
            )
            Text(
                text = lead.projectType.displayName(),
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = lead.budget.displayString(),
                style = MaterialTheme.typography.labelMedium,
                color = PurpleAccent
            )
            Spacer(modifier = Modifier.height(8.dp))
            StatusPill(status = lead.status)
        }
    }
}

@Composable
private fun FollowUpItem(followUp: FollowUp, modifier: Modifier = Modifier) {
    GlassCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(PurpleAccent.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (followUp.type) {
                        FollowUpType.WHATSAPP -> Icons.Filled.Message
                        FollowUpType.CALL -> Icons.Filled.Call
                        else -> Icons.Filled.Event
                    },
                    contentDescription = null,
                    tint = PurpleAccent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = followUp.leadName,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                Text(
                    text = "${followUp.type.displayName()} • ${formatFollowUpTime(followUp.scheduledAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = TextTertiary
            )
        }
    }
}

@Composable
private fun ActivityItem(activity: Activity, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(TealAccent.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = activityIcon(activity.type),
                contentDescription = null,
                tint = TealAccent,
                modifier = Modifier.size(16.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = activity.description,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                maxLines = 1
            )
            Text(
                text = formatTimestamp(activity.timestamp),
                style = MaterialTheme.typography.labelSmall,
                color = TextTertiary
            )
        }
    }
    Divider(color = Divider, thickness = 0.5.dp)
}

@Composable
private fun EmptyDashboard(onAddLead: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(text = "🏠", fontSize = 56.sp)
        Text(
            text = "Welcome to DezignPool",
            style = MaterialTheme.typography.headlineSmall,
            color = TextPrimary
        )
        Text(
            text = "Start by adding your first lead or sync from Meta Ads",
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
        PurpleGradientButton(
            text = "Add First Lead",
            onClick = onAddLead,
            leadingIcon = {
                Icon(
                    Icons.Filled.Add, contentDescription = null,
                    tint = Color.White, modifier = Modifier.size(16.dp)
                )
            }
        )
    }
}

@Composable
private fun DashboardSkeleton() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Spacer(modifier = Modifier.height(56.dp))
        ShimmerBox(modifier = Modifier.fillMaxWidth().height(60.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ShimmerBox(modifier = Modifier.weight(1f).height(90.dp))
            ShimmerBox(modifier = Modifier.weight(1f).height(90.dp))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ShimmerBox(modifier = Modifier.weight(1f).height(90.dp))
            ShimmerBox(modifier = Modifier.weight(1f).height(90.dp))
        }
        repeat(4) {
            ShimmerBox(modifier = Modifier.fillMaxWidth().height(70.dp))
        }
    }
}

private fun activityIcon(type: ActivityType) = when (type) {
    ActivityType.WHATSAPP_SENT, ActivityType.WHATSAPP_DELIVERED,
    ActivityType.WHATSAPP_READ, ActivityType.WHATSAPP_REPLIED -> Icons.Filled.Message
    ActivityType.CALL_MADE, ActivityType.CALL_RECEIVED, ActivityType.CALL_MISSED -> Icons.Filled.Call
    ActivityType.NOTE_ADDED -> Icons.Filled.StickyNote2
    ActivityType.STATUS_CHANGED -> Icons.Filled.SwapHoriz
    ActivityType.MEETING_SCHEDULED, ActivityType.MEETING_COMPLETED -> Icons.Filled.Event
    ActivityType.PROPOSAL_SENT -> Icons.Filled.Description
    ActivityType.LEAD_CREATED -> Icons.Filled.PersonAdd
    ActivityType.FOLLOW_UP_SCHEDULED, ActivityType.FOLLOW_UP_COMPLETED -> Icons.Filled.Alarm
}

private fun formatFollowUpTime(timestamp: Long): String {
    val now = System.currentTimeMillis()
    val diff = timestamp - now
    return when {
        diff < 0 -> "Overdue!"
        diff < 3_600_000 -> "In ${diff / 60_000}m"
        diff < 86_400_000 -> "In ${diff / 3_600_000}h"
        else -> SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(timestamp))
    }
}
