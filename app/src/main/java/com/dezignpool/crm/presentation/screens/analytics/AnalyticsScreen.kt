package com.dezignpool.crm.presentation.screens.analytics

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dezignpool.crm.domain.models.*
import com.dezignpool.crm.presentation.components.*
import com.dezignpool.crm.presentation.theme.*
import kotlin.math.*

@Composable
fun AnalyticsScreen(
    viewModel: AnalyticsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgPrimary)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 52.dp, start = 20.dp, end = 20.dp, bottom = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Analytics",
                style = MaterialTheme.typography.headlineMedium.copy(color = TextPrimary)
            )
            Icon(
                Icons.Filled.BarChart,
                contentDescription = null,
                tint = PurpleAccent,
                modifier = Modifier.size(28.dp)
            )
        }

        // Period filter
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TimePeriod.values().forEach { period ->
                FilterChip(
                    text = period.name.replace("_", " ").lowercase()
                        .split(" ")
                        .joinToString(" ") { it.replaceFirstChar { c -> c.uppercase() } },
                    selected = uiState.selectedPeriod == period,
                    onClick = { viewModel.selectPeriod(period) }
                )
            }
        }

        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = PurpleAccent)
            }
        } else {
            val data = uiState.data

            // Summary stats
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SummaryStatBox(
                    label = "Total Leads",
                    value = data.totalLeads.toString(),
                    color = PurpleAccent,
                    modifier = Modifier.weight(1f)
                )
                SummaryStatBox(
                    label = "Active",
                    value = data.activeLeads.toString(),
                    color = TealAccent,
                    modifier = Modifier.weight(1f)
                )
                SummaryStatBox(
                    label = "Won",
                    value = data.wonLeads.toString(),
                    color = StatusWon,
                    modifier = Modifier.weight(1f)
                )
                SummaryStatBox(
                    label = "Lost",
                    value = data.lostLeads.toString(),
                    color = StatusLost,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Conversion rate
            ConversionRateCard(conversionRate = data.conversionRate)

            Spacer(modifier = Modifier.height(20.dp))

            // Pipeline donut chart
            if (data.statusBreakdown.isNotEmpty()) {
                SectionHeader(
                    title = "Pipeline Breakdown",
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                PipelineDonutChart(statusBreakdown = data.statusBreakdown)
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Lead score breakdown
            if (data.scoreBreakdown.isNotEmpty()) {
                SectionHeader(
                    title = "Lead Quality",
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                ScoreBreakdownChart(scoreBreakdown = data.scoreBreakdown, total = data.totalLeads)
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Source breakdown
            if (data.sourceBreakdown.isNotEmpty()) {
                SectionHeader(
                    title = "Lead Sources",
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                SourceBreakdownChart(sourceBreakdown = data.sourceBreakdown, total = data.totalLeads)
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Project type breakdown
            if (data.projectTypeBreakdown.isNotEmpty()) {
                SectionHeader(
                    title = "Project Types",
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                ProjectTypeChart(projectTypeBreakdown = data.projectTypeBreakdown)
            }

            Spacer(modifier = Modifier.height(100.dp))
        }
    }
}

@Composable
private fun SummaryStatBox(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    GlassCard(modifier = modifier, showGradientBorder = false) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = color
                )
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun ConversionRateCard(conversionRate: Float) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Conversion Rate",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                Text(
                    "${conversionRate.toInt()}%",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        color = PurpleAccent
                    )
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            // Progress bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(BgElevated)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction = (conversionRate / 100f).coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            Brush.horizontalGradient(listOf(PurpleAccent, TealAccent))
                        )
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "Leads won out of total leads",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun PipelineDonutChart(statusBreakdown: Map<LeadStatus, Int>) {
    val total = statusBreakdown.values.sum().toFloat()
    if (total == 0f) return

    val statusColors = mapOf(
        LeadStatus.NEW to StatusNew,
        LeadStatus.CONTACTED to StatusContacted,
        LeadStatus.QUALIFIED to StatusQualified,
        LeadStatus.PROPOSAL_SENT to StatusProposal,
        LeadStatus.NEGOTIATION to StatusNegotiation,
        LeadStatus.WON to StatusWon,
        LeadStatus.LOST to StatusLost
    )

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Simple donut chart using Canvas
            SimpleDonutChart(
                segments = statusBreakdown.entries.map { (status, count) ->
                    DonutSegment(
                        color = statusColors[status] ?: PurpleAccent,
                        value = count.toFloat(),
                        label = status.displayName()
                    )
                },
                modifier = Modifier.size(120.dp)
            )

            // Legend
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                statusBreakdown.entries.sortedByDescending { it.value }.forEach { (status, count) ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(statusColors[status] ?: PurpleAccent)
                        )
                        Text(
                            text = "${status.displayName()} ($count)",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}

data class DonutSegment(val color: Color, val value: Float, val label: String)

@Composable
private fun SimpleDonutChart(segments: List<DonutSegment>, modifier: Modifier = Modifier) {
    val total = segments.sumOf { it.value.toDouble() }.toFloat()
    if (total == 0f) return

    val sweepAngles = segments.map { (it.value / total) * 360f }

    androidx.compose.foundation.Canvas(modifier = modifier) {
        val strokeWidth = size.minDimension * 0.18f
        val radius = (size.minDimension / 2f) - strokeWidth / 2f
        var startAngle = -90f

        segments.zip(sweepAngles).forEach { (segment, sweep) ->
            drawArc(
                color = segment.color,
                startAngle = startAngle,
                sweepAngle = sweep - 2f, // Gap between segments
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                topLeft = androidx.compose.ui.geometry.Offset(
                    x = center.x - radius,
                    y = center.y - radius
                ),
                size = androidx.compose.ui.geometry.Size(radius * 2, radius * 2)
            )
            startAngle += sweep
        }
    }
}

@Composable
private fun ScoreBreakdownChart(scoreBreakdown: Map<LeadScore, Int>, total: Int) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            val scoreColors = mapOf(
                LeadScore.HOT to ScoreHot,
                LeadScore.WARM to ScoreWarm,
                LeadScore.COLD to ScoreCold
            )
            val scoreEmojis = mapOf(
                LeadScore.HOT to "🔥",
                LeadScore.WARM to "☀️",
                LeadScore.COLD to "❄️"
            )
            LeadScore.values().forEach { score ->
                val count = scoreBreakdown[score] ?: 0
                val fraction = if (total > 0) count.toFloat() / total else 0f
                val color = scoreColors[score] ?: PurpleAccent

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "${scoreEmojis[score]} ${score.displayName()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        modifier = Modifier.width(80.dp)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(BgElevated)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction = fraction)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(4.dp))
                                .background(color)
                        )
                    }
                    Text(
                        count.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        color = color,
                        modifier = Modifier.width(30.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SourceBreakdownChart(sourceBreakdown: Map<LeadSource, Int>, total: Int) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            sourceBreakdown.entries.sortedByDescending { it.value }.forEach { (source, count) ->
                val fraction = if (total > 0) count.toFloat() / total else 0f
                val color = when (source) {
                    LeadSource.FACEBOOK_AD -> Color(0xFF1877F2)
                    LeadSource.INSTAGRAM_AD -> Color(0xFFE4405F)
                    LeadSource.WEBSITE -> TealAccent
                    LeadSource.REFERRAL -> PurpleAccent
                    LeadSource.WHATSAPP -> Color(0xFF25D366)
                    LeadSource.WALK_IN -> ScoreWarm
                    LeadSource.OTHER -> TextSecondary
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        source.displayName(),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        modifier = Modifier.width(100.dp)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(BgElevated)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction = fraction)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(4.dp))
                                .background(color)
                        )
                    }
                    Text(
                        "$count (${(fraction * 100).toInt()}%)",
                        style = MaterialTheme.typography.labelSmall,
                        color = color,
                        modifier = Modifier.width(50.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ProjectTypeChart(projectTypeBreakdown: Map<ProjectType, Int>) {
    val total = projectTypeBreakdown.values.sum()
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            projectTypeBreakdown.entries.sortedByDescending { it.value }.take(5).forEach { (type, count) ->
                val fraction = if (total > 0) count.toFloat() / total else 0f
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        type.displayName(),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        modifier = Modifier.width(100.dp)
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(BgElevated)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction = fraction)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    Brush.horizontalGradient(listOf(PurpleAccent, TealAccent))
                                )
                        )
                    }
                    Text(
                        count.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = PurpleAccent,
                        modifier = Modifier.width(30.dp)
                    )
                }
            }
        }
    }
}
