package com.dezignpool.crm.presentation.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.dezignpool.crm.domain.models.*
import com.dezignpool.crm.presentation.theme.*
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.abs

@Composable
fun LeadCard(
    lead: Lead,
    onClick: () -> Unit,
    onCallClick: () -> Unit,
    onWhatsAppClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Avatar with initials
            LeadAvatar(lead = lead, size = 48.dp)

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = lead.name,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    ScoreBadge(score = lead.score)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = lead.projectType.displayName() + " • " + lead.budget.displayString(),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusPill(status = lead.status)
                    if (lead.location.isNotEmpty()) {
                        Text(
                            text = "📍 ${lead.location}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Quick action buttons
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                QuickActionButton(
                    icon = Icons.Filled.Call,
                    tint = TealAccent,
                    onClick = onCallClick
                )
                QuickActionButton(
                    icon = Icons.Filled.Message,
                    tint = PurpleAccent,
                    onClick = onWhatsAppClick
                )
            }
        }
    }
}

@Composable
fun LeadAvatar(lead: Lead, size: Dp = 48.dp) {
    val initials = lead.name.split(" ")
        .take(2)
        .mapNotNull { it.firstOrNull()?.toString() }
        .joinToString("")
        .uppercase()
        .take(2)
        .ifEmpty { "?" }

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(Color(lead.avatarColor).copy(alpha = 0.2f))
            .border(1.dp, Color(lead.avatarColor).copy(alpha = 0.5f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                color = Color(lead.avatarColor),
                fontSize = (size.value * 0.35).sp
            )
        )
    }
}

@Composable
fun StatusPill(status: LeadStatus, modifier: Modifier = Modifier) {
    val color = when (status) {
        LeadStatus.NEW -> StatusNew
        LeadStatus.CONTACTED -> StatusContacted
        LeadStatus.QUALIFIED -> StatusQualified
        LeadStatus.PROPOSAL_SENT -> StatusProposal
        LeadStatus.NEGOTIATION -> StatusNegotiation
        LeadStatus.WON -> StatusWon
        LeadStatus.LOST -> StatusLost
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.15f))
            .border(1.dp, color.copy(alpha = 0.4f), RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = status.displayName(),
            style = MaterialTheme.typography.labelSmall,
            color = color
        )
    }
}

@Composable
fun ScoreBadge(score: LeadScore, modifier: Modifier = Modifier) {
    val (color, emoji) = when (score) {
        LeadScore.HOT -> Pair(ScoreHot, "🔥")
        LeadScore.WARM -> Pair(ScoreWarm, "☀️")
        LeadScore.COLD -> Pair(ScoreCold, "❄️")
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.15f))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "$emoji ${score.displayName()}",
            style = MaterialTheme.typography.labelSmall,
            color = color
        )
    }
}

@Composable
fun QuickActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(tint.copy(alpha = 0.12f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
fun SourceChip(source: LeadSource, modifier: Modifier = Modifier) {
    val (color, label) = when (source) {
        LeadSource.FACEBOOK_AD -> Pair(Color(0xFF1877F2), "Facebook")
        LeadSource.INSTAGRAM_AD -> Pair(Color(0xFFE4405F), "Instagram")
        LeadSource.WEBSITE -> Pair(TealAccent, "Website")
        LeadSource.REFERRAL -> Pair(PurpleAccent, "Referral")
        LeadSource.WHATSAPP -> Pair(Color(0xFF25D366), "WhatsApp")
        LeadSource.WALK_IN -> Pair(ScoreWarm, "Walk-in")
        LeadSource.OTHER -> Pair(TextSecondary, "Other")
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.12f))
            .border(1.dp, color.copy(alpha = 0.3f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color
        )
    }
}

fun formatTimestamp(timestamp: Long): String {
    val now = System.currentTimeMillis()
    val diff = now - timestamp
    return when {
        diff < 60_000 -> "Just now"
        diff < 3_600_000 -> "${diff / 60_000}m ago"
        diff < 86_400_000 -> "${diff / 3_600_000}h ago"
        diff < 604_800_000 -> "${diff / 86_400_000}d ago"
        else -> SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(timestamp))
    }
}
