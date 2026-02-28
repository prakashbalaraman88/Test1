package com.dezignpool.crm.presentation.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.*
import androidx.compose.ui.util.lerp
import com.dezignpool.crm.domain.models.*
import com.dezignpool.crm.presentation.theme.*
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

private const val SWIPE_THRESHOLD = 120f

/**
 * Lead card with swipe-left (call) and swipe-right (WhatsApp) reveal actions.
 * On full swipe, the action is triggered with haptic feedback.
 */
@Composable
fun SwipeableLeadCard(
    lead: Lead,
    onClick: () -> Unit,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit,
    onDelete: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val offsetX = remember { Animatable(0f) }
    var hasTriggered by remember { mutableStateOf(false) }

    // Reset trigger when card settles back
    LaunchedEffect(offsetX.value) {
        if (abs(offsetX.value) < 10f) hasTriggered = false
    }

    val swipeProgress = (offsetX.value / SWIPE_THRESHOLD).coerceIn(-1f, 1f)
    val isSwipingRight = offsetX.value > 0
    val isSwipingLeft = offsetX.value < 0

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        // Left reveal — WhatsApp (swipe right to reveal)
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF25D366).copy(alpha = if (isSwipingRight) 0.9f else 0.3f)),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                modifier = Modifier.padding(start = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Filled.Message,
                    contentDescription = "WhatsApp",
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
                if (swipeProgress > 0.5f) {
                    Text(
                        "WhatsApp",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }
            }
        }

        // Right reveal — Call (swipe left to reveal)
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(RoundedCornerShape(20.dp))
                .background(TealAccent.copy(alpha = if (isSwipingLeft) 0.9f else 0.3f)),
            contentAlignment = Alignment.CenterEnd
        ) {
            Row(
                modifier = Modifier.padding(end = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (swipeProgress < -0.5f) {
                    Text(
                        "Call",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }
                Icon(
                    Icons.Filled.Call,
                    contentDescription = "Call",
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }
        }

        // Foreground card — moves with drag
        Box(
            modifier = Modifier
                .offset { IntOffset(offsetX.value.toInt(), 0) }
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        coroutineScope.launch {
                            val newVal = (offsetX.value + delta).coerceIn(
                                -SWIPE_THRESHOLD * 1.5f,
                                SWIPE_THRESHOLD * 1.5f
                            )
                            offsetX.snapTo(newVal)

                            // Haptic at threshold
                            if (!hasTriggered && abs(newVal) >= SWIPE_THRESHOLD) {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                hasTriggered = true
                            }
                        }
                    },
                    onDragStopped = { velocity ->
                        coroutineScope.launch {
                            val target = offsetX.value
                            if (abs(target) >= SWIPE_THRESHOLD) {
                                // Trigger action based on direction
                                if (target > 0) onWhatsApp() else onCall()
                            }
                            // Spring back
                            offsetX.animateTo(
                                0f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                )
                            )
                        }
                    }
                )
        ) {
            LeadCard(
                lead = lead,
                onClick = onClick,
                onCallClick = onCall,
                onWhatsAppClick = onWhatsApp
            )
        }
    }
}

/**
 * Dismissible card for follow-ups — swipe left to dismiss/complete
 */
@Composable
fun SwipeableFollowUpCard(
    followUp: FollowUp,
    onClick: () -> Unit,
    onComplete: () -> Unit,
    onSnooze: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val offsetX = remember { Animatable(0f) }
    var hasTriggered by remember { mutableStateOf(false) }
    var showSnoozeMenu by remember { mutableStateOf(false) }

    val swipeProgress = (offsetX.value / SWIPE_THRESHOLD).coerceIn(-1f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
    ) {
        // Complete reveal (swipe right)
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(RoundedCornerShape(16.dp))
                .background(StatusWon.copy(alpha = if (swipeProgress > 0) 0.9f else 0.3f)),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(
                modifier = Modifier.padding(start = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.CheckCircle, null, tint = Color.White, modifier = Modifier.size(24.dp))
                if (swipeProgress > 0.5f) {
                    Text("Done!", style = MaterialTheme.typography.labelMedium, color = Color.White)
                }
            }
        }

        // Snooze reveal (swipe left)
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(RoundedCornerShape(16.dp))
                .background(ScoreWarm.copy(alpha = if (swipeProgress < 0) 0.9f else 0.3f)),
            contentAlignment = Alignment.CenterEnd
        ) {
            Row(
                modifier = Modifier.padding(end = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (swipeProgress < -0.5f) {
                    Text("Snooze", style = MaterialTheme.typography.labelMedium, color = Color.White)
                }
                Icon(Icons.Filled.Snooze, null, tint = Color.White, modifier = Modifier.size(24.dp))
            }
        }

        // Card
        Box(
            modifier = Modifier
                .offset { IntOffset(offsetX.value.toInt(), 0) }
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        coroutineScope.launch {
                            val newVal = (offsetX.value + delta).coerceIn(
                                -SWIPE_THRESHOLD * 1.5f,
                                SWIPE_THRESHOLD * 1.5f
                            )
                            offsetX.snapTo(newVal)
                            if (!hasTriggered && abs(newVal) >= SWIPE_THRESHOLD) {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                hasTriggered = true
                            }
                        }
                    },
                    onDragStopped = {
                        coroutineScope.launch {
                            val target = offsetX.value
                            when {
                                target >= SWIPE_THRESHOLD -> onComplete()
                                target <= -SWIPE_THRESHOLD -> showSnoozeMenu = true
                            }
                            offsetX.animateTo(
                                0f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                )
                            )
                        }
                    }
                )
                .clickable(onClick = onClick)
        ) {
            FollowUpCard(followUp = followUp)
        }

        // Snooze dropdown
        DropdownMenu(
            expanded = showSnoozeMenu,
            onDismissRequest = { showSnoozeMenu = false },
            modifier = Modifier.background(BgElevated)
        ) {
            Text(
                "Snooze until…",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
            listOf(
                "1 hour" to 3_600_000L,
                "3 hours" to 10_800_000L,
                "Tomorrow" to 86_400_000L,
                "3 days" to 259_200_000L
            ).forEach { (label, offset) ->
                DropdownMenuItem(
                    text = { Text(label, style = MaterialTheme.typography.bodySmall, color = TextPrimary) },
                    onClick = {
                        showSnoozeMenu = false
                        onSnooze(System.currentTimeMillis() + offset)
                    }
                )
            }
        }
    }
}

@Composable
fun FollowUpCard(followUp: FollowUp, modifier: Modifier = Modifier) {
    val isOverdue = followUp.scheduledAt < System.currentTimeMillis()

    GlassCard(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Type icon
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (isOverdue) StatusLost.copy(alpha = 0.15f)
                        else PurpleAccent.copy(alpha = 0.15f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (followUp.type) {
                        FollowUpType.WHATSAPP -> Icons.Filled.Message
                        FollowUpType.CALL -> Icons.Filled.Call
                        FollowUpType.EMAIL -> Icons.Filled.Email
                        FollowUpType.MEETING -> Icons.Filled.Event
                        FollowUpType.SEND_PROPOSAL -> Icons.Filled.Description
                    },
                    contentDescription = null,
                    tint = if (isOverdue) StatusLost else PurpleAccent,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    followUp.leadName,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                Text(
                    followUp.type.displayName(),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                if (followUp.notes.isNotEmpty()) {
                    Text(
                        followUp.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextTertiary,
                        maxLines = 1
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            if (isOverdue) StatusLost.copy(alpha = 0.15f)
                            else BgElevated
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = formatFollowUpTime(followUp.scheduledAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isOverdue) StatusLost else TextSecondary
                    )
                }
                if (isOverdue) {
                    Text(
                        "Overdue!",
                        style = MaterialTheme.typography.labelSmall,
                        color = StatusLost
                    )
                }
            }
        }
    }
}

private fun formatFollowUpTime(timestamp: Long): String {
    val now = System.currentTimeMillis()
    val diff = timestamp - now
    return when {
        diff < -86_400_000 -> "${abs(diff) / 86_400_000}d ago"
        diff < 0 -> "Overdue"
        diff < 3_600_000 -> "In ${diff / 60_000}m"
        diff < 86_400_000 -> "In ${diff / 3_600_000}h"
        else -> {
            val days = diff / 86_400_000
            if (days == 1L) "Tomorrow" else "In ${days}d"
        }
    }
}
