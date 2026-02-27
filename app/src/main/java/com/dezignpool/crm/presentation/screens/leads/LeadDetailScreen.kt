package com.dezignpool.crm.presentation.screens.leads

import androidx.compose.animation.*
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeadDetailScreen(
    leadId: String,
    onBack: () -> Unit,
    viewModel: LeadDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var showNoteDialog by remember { mutableStateOf(false) }
    var showWhatsAppDialog by remember { mutableStateOf(false) }
    var showFollowUpDialog by remember { mutableStateOf(false) }
    var showStatusDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgPrimary)
    ) {
        if (uiState.isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = PurpleAccent)
            }
            return@Box
        }

        val lead = uiState.lead
        if (lead == null) {
            Column(
                Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Lead not found", color = TextSecondary)
                TextButton(onClick = onBack) { Text("Go back") }
            }
            return@Box
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 100.dp)
        ) {
            // Hero section
            item {
                LeadHeroSection(
                    lead = lead,
                    onBack = onBack,
                    onStatusChange = { showStatusDialog = true }
                )
            }

            // Quick actions
            item {
                QuickActionsRow(
                    lead = lead,
                    onCall = { /* launch dialer */ },
                    onWhatsApp = { showWhatsAppDialog = true },
                    onNote = { showNoteDialog = true },
                    onSchedule = { showFollowUpDialog = true }
                )
            }

            // Lead info
            item {
                LeadInfoSection(lead = lead)
            }

            // Pipeline progress
            item {
                PipelineProgressSection(
                    currentStatus = lead.status,
                    onStatusClick = { showStatusDialog = true }
                )
            }

            // Activity timeline
            if (uiState.activities.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(20.dp))
                    SectionHeader(
                        title = "Activity Timeline",
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
                items(uiState.activities, key = { it.id }) { activity ->
                    ActivityTimelineItem(activity = activity)
                }
            }
        }

        // Success snackbar
        uiState.successMessage?.let { msg ->
            Snackbar(
                modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
                containerColor = StatusWon,
                action = {
                    TextButton(onClick = viewModel::dismissMessages) {
                        Text("OK", color = Color.White)
                    }
                }
            ) { Text(msg, color = Color.White) }
        }
    }

    // Dialogs
    if (showNoteDialog) {
        NoteDialog(
            onDismiss = { showNoteDialog = false },
            onSave = { note ->
                viewModel.addNote(note)
                showNoteDialog = false
            }
        )
    }

    if (showWhatsAppDialog && uiState.lead != null) {
        WhatsAppDialog(
            lead = uiState.lead!!,
            templates = uiState.templates,
            onDismiss = { showWhatsAppDialog = false },
            onSend = { message ->
                viewModel.sendWhatsApp(message, "PHONE_NUMBER_ID", "API_TOKEN")
                showWhatsAppDialog = false
            },
            fillTemplate = viewModel::fillTemplate
        )
    }

    if (showFollowUpDialog) {
        FollowUpDialog(
            onDismiss = { showFollowUpDialog = false },
            onSchedule = { scheduledAt, type, notes ->
                viewModel.scheduleFollowUp(scheduledAt, type, notes)
                showFollowUpDialog = false
            }
        )
    }

    if (showStatusDialog && uiState.lead != null) {
        StatusDialog(
            currentStatus = uiState.lead!!.status,
            onDismiss = { showStatusDialog = false },
            onSelect = { status ->
                viewModel.updateStatus(status)
                showStatusDialog = false
            }
        )
    }
}

@Composable
private fun LeadHeroSection(
    lead: Lead,
    onBack: () -> Unit,
    onStatusChange: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(lead.avatarColor).copy(alpha = 0.15f),
                        BgPrimary
                    )
                )
            )
            .padding(top = 52.dp, bottom = 24.dp)
    ) {
        Column {
            // Back button
            IconButton(
                onClick = onBack,
                modifier = Modifier.padding(horizontal = 8.dp)
            ) {
                Icon(
                    Icons.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = TextPrimary
                )
            }

            // Avatar and name
            Row(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                LeadAvatar(lead = lead, size = 72.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = lead.name,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                    )
                    Text(
                        text = lead.phone,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusPill(status = lead.status)
                        ScoreBadge(score = lead.score)
                    }
                }
                IconButton(onClick = onStatusChange) {
                    Icon(
                        Icons.Filled.Edit,
                        contentDescription = "Change Status",
                        tint = PurpleAccent
                    )
                }
            }

            // Source chip
            Row(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SourceChip(source = lead.source)
                if (lead.campaign.isNotEmpty()) {
                    Text(
                        text = "📢 ${lead.campaign}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextTertiary,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickActionsRow(
    lead: Lead,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit,
    onNote: () -> Unit,
    onSchedule: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ActionButton(
            icon = Icons.Filled.Call,
            label = "Call",
            tint = TealAccent,
            modifier = Modifier.weight(1f),
            onClick = onCall
        )
        ActionButton(
            icon = Icons.Filled.Message,
            label = "WhatsApp",
            tint = Color(0xFF25D366),
            modifier = Modifier.weight(1f),
            onClick = onWhatsApp
        )
        ActionButton(
            icon = Icons.Filled.StickyNote2,
            label = "Note",
            tint = PurpleAccent,
            modifier = Modifier.weight(1f),
            onClick = onNote
        )
        ActionButton(
            icon = Icons.Filled.Alarm,
            label = "Schedule",
            tint = ScoreWarm,
            modifier = Modifier.weight(1f),
            onClick = onSchedule
        )
    }
}

@Composable
private fun ActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(tint.copy(alpha = 0.1f))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = tint)
    }
}

@Composable
private fun LeadInfoSection(lead: Lead) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                "Lead Details",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(16.dp))
            InfoRow(label = "📧 Email", value = lead.email.ifEmpty { "—" })
            InfoRow(label = "📍 Location", value = lead.location.ifEmpty { "—" })
            InfoRow(label = "🏠 Project", value = lead.projectType.displayName())
            InfoRow(label = "💰 Budget", value = lead.budget.displayString())
            InfoRow(
                label = "📅 Added",
                value = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
                    .format(Date(lead.createdAt))
            )
            if (lead.lastContactedAt != null) {
                InfoRow(
                    label = "📞 Last Contact",
                    value = formatTimestamp(lead.lastContactedAt)
                )
            }
            InfoRow(
                label = "💬 WhatsApp",
                value = "${lead.whatsappMessageCount} messages sent"
            )
            InfoRow(
                label = "📱 Calls",
                value = "${lead.callCount} calls made"
            )
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Text(value, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
    }
    Divider(color = Divider, thickness = 0.5.dp)
}

@Composable
private fun PipelineProgressSection(
    currentStatus: LeadStatus,
    onStatusClick: () -> Unit
) {
    val stages = listOf(
        LeadStatus.NEW,
        LeadStatus.CONTACTED,
        LeadStatus.QUALIFIED,
        LeadStatus.PROPOSAL_SENT,
        LeadStatus.NEGOTIATION,
        LeadStatus.WON
    )
    val currentIndex = stages.indexOf(currentStatus).coerceAtLeast(0)

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        onClick = onStatusClick
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                "Pipeline",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                stages.forEachIndexed { index, status ->
                    val isActive = index <= currentIndex
                    val isCurrent = index == currentIndex
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (isCurrent) 14.dp else 10.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        isCurrent -> PurpleAccent
                                        isActive -> TealAccent
                                        else -> BgElevated
                                    }
                                )
                        )
                        if (index < stages.size - 1) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(2.dp)
                                    .background(
                                        if (index < currentIndex) TealAccent else Divider
                                    )
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = currentStatus.displayName(),
                style = MaterialTheme.typography.labelMedium,
                color = PurpleAccent
            )
            if (currentStatus == LeadStatus.WON) {
                Text("🎉 Deal Won!", style = MaterialTheme.typography.bodySmall, color = StatusWon)
            }
        }
    }
}

@Composable
private fun ActivityTimelineItem(activity: Activity) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Timeline indicator
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(
                        when (activity.type) {
                            ActivityType.WHATSAPP_SENT,
                            ActivityType.WHATSAPP_DELIVERED,
                            ActivityType.WHATSAPP_READ -> Color(0xFF25D366).copy(alpha = 0.15f)
                            ActivityType.CALL_MADE -> TealAccent.copy(alpha = 0.15f)
                            ActivityType.STATUS_CHANGED -> PurpleAccent.copy(alpha = 0.15f)
                            else -> BgCard
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (activity.type) {
                        ActivityType.WHATSAPP_SENT, ActivityType.WHATSAPP_DELIVERED,
                        ActivityType.WHATSAPP_READ, ActivityType.WHATSAPP_REPLIED -> Icons.Filled.Message
                        ActivityType.CALL_MADE, ActivityType.CALL_RECEIVED,
                        ActivityType.CALL_MISSED -> Icons.Filled.Call
                        ActivityType.NOTE_ADDED -> Icons.Filled.StickyNote2
                        ActivityType.STATUS_CHANGED -> Icons.Filled.SwapHoriz
                        ActivityType.MEETING_SCHEDULED, ActivityType.MEETING_COMPLETED -> Icons.Filled.Event
                        ActivityType.LEAD_CREATED -> Icons.Filled.PersonAdd
                        else -> Icons.Filled.Alarm
                    },
                    contentDescription = null,
                    tint = when (activity.type) {
                        ActivityType.WHATSAPP_SENT, ActivityType.WHATSAPP_DELIVERED,
                        ActivityType.WHATSAPP_READ -> Color(0xFF25D366)
                        ActivityType.CALL_MADE -> TealAccent
                        ActivityType.STATUS_CHANGED -> PurpleAccent
                        else -> TextSecondary
                    },
                    modifier = Modifier.size(16.dp)
                )
            }
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height(24.dp)
                    .background(Divider)
            )
        }

        Column(modifier = Modifier.weight(1f).padding(top = 6.dp)) {
            Text(
                text = activity.type.displayName(),
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary
            )
            if (activity.description.isNotEmpty()) {
                Text(
                    text = activity.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            Text(
                text = formatTimestamp(activity.timestamp),
                style = MaterialTheme.typography.labelSmall,
                color = TextTertiary
            )
        }
    }
}

// --- Dialogs ---

@Composable
private fun NoteDialog(onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BgSecondary,
        title = { Text("Add Note", color = TextPrimary) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier.fillMaxWidth().heightIn(min = 100.dp),
                placeholder = { Text("Enter your note…", color = TextTertiary) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PurpleAccent,
                    unfocusedBorderColor = Divider,
                    focusedContainerColor = BgCard,
                    unfocusedContainerColor = BgCard,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                )
            )
        },
        confirmButton = {
            PurpleGradientButton(
                text = "Save",
                onClick = { if (text.isNotBlank()) onSave(text) },
                enabled = text.isNotBlank()
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WhatsAppDialog(
    lead: Lead,
    templates: List<WhatsAppTemplate>,
    onDismiss: () -> Unit,
    onSend: (String) -> Unit,
    fillTemplate: (WhatsAppTemplate) -> String
) {
    var message by remember { mutableStateOf("Hi ${lead.name.split(" ").first()}! ") }
    var selectedTemplate by remember { mutableStateOf<WhatsAppTemplate?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = BgSecondary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Send WhatsApp to ${lead.name}",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )

            // Template picker
            if (templates.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(templates) { template ->
                        FilterChip(
                            text = template.name,
                            selected = selectedTemplate?.id == template.id,
                            onClick = {
                                selectedTemplate = template
                                message = fillTemplate(template)
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = message,
                onValueChange = { message = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp),
                placeholder = { Text("Type your message…", color = TextTertiary) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = PurpleAccent,
                    unfocusedBorderColor = Divider,
                    focusedContainerColor = BgCard,
                    unfocusedContainerColor = BgCard,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                shape = RoundedCornerShape(12.dp)
            )

            PurpleGradientButton(
                text = "Send Message",
                onClick = { onSend(message) },
                enabled = message.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = {
                    Icon(
                        Icons.Filled.Send, null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            )
        }
    }
}

@Composable
private fun FollowUpDialog(
    onDismiss: () -> Unit,
    onSchedule: (Long, FollowUpType, String) -> Unit
) {
    var selectedType by remember { mutableStateOf(FollowUpType.WHATSAPP) }
    var notes by remember { mutableStateOf("") }
    var scheduledTime by remember { mutableStateOf(System.currentTimeMillis() + 86_400_000) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BgSecondary,
        title = { Text("Schedule Follow-up", color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Type", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FollowUpType.values().take(3).forEach { type ->
                        FilterChip(
                            text = type.displayName(),
                            selected = selectedType == type,
                            onClick = { selectedType = type }
                        )
                    }
                }
                Text(
                    "Quick schedule",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "1h" to 3_600_000L,
                        "3h" to 10_800_000L,
                        "Tomorrow" to 86_400_000L,
                        "3 days" to 259_200_000L
                    ).forEach { (label, offset) ->
                        FilterChip(
                            text = label,
                            selected = false,
                            onClick = { scheduledTime = System.currentTimeMillis() + offset }
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    placeholder = { Text("Notes (optional)", color = TextTertiary) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PurpleAccent,
                        unfocusedBorderColor = Divider,
                        focusedContainerColor = BgCard,
                        unfocusedContainerColor = BgCard,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    )
                )
            }
        },
        confirmButton = {
            PurpleGradientButton(
                text = "Schedule",
                onClick = { onSchedule(scheduledTime, selectedType, notes) }
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StatusDialog(
    currentStatus: LeadStatus,
    onDismiss: () -> Unit,
    onSelect: (LeadStatus) -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = BgSecondary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 40.dp)
        ) {
            Text(
                "Update Status",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
                modifier = Modifier.padding(bottom = 16.dp)
            )
            LeadStatus.values().forEach { status ->
                val color = when (status) {
                    LeadStatus.NEW -> StatusNew
                    LeadStatus.CONTACTED -> StatusContacted
                    LeadStatus.QUALIFIED -> StatusQualified
                    LeadStatus.PROPOSAL_SENT -> StatusProposal
                    LeadStatus.NEGOTIATION -> StatusNegotiation
                    LeadStatus.WON -> StatusWon
                    LeadStatus.LOST -> StatusLost
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (status == currentStatus) color.copy(alpha = 0.15f) else Color.Transparent)
                        .clickable { onSelect(status) }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(color)
                        )
                        Text(
                            text = status.displayName(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (status == currentStatus) color else TextPrimary
                        )
                    }
                    if (status == currentStatus) {
                        Icon(Icons.Filled.Check, null, tint = color, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}
