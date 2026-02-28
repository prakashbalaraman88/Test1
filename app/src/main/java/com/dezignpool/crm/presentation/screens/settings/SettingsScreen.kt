package com.dezignpool.crm.presentation.screens.settings

import androidx.compose.animation.*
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.*
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dezignpool.crm.presentation.components.*
import com.dezignpool.crm.presentation.theme.*

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgPrimary)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 52.dp, start = 8.dp, end = 20.dp, bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Filled.ArrowBack, null, tint = TextPrimary)
                }
                Text(
                    "Settings",
                    style = MaterialTheme.typography.headlineMedium.copy(color = TextPrimary)
                )
            }

            if (uiState.isLoading) {
                Box(Modifier.fillMaxWidth().height(200.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = PurpleAccent)
                }
            } else {
                val settings = uiState.settings

                // Business Info Section
                SettingsSection(title = "🏠 Business Profile") {
                    BusinessInfoFields(
                        name = settings.businessName,
                        phone = settings.businessPhone,
                        onSave = viewModel::saveBusinessInfo
                    )
                }

                // Meta API Section
                SettingsSection(title = "📘 Meta (Facebook/Instagram) API") {
                    ApiCredentialFields(
                        label1 = "Page ID",
                        value1 = settings.metaPageId,
                        label2 = "Access Token",
                        value2 = settings.metaAccessToken,
                        isSecret2 = true,
                        placeholder1 = "e.g. 123456789",
                        placeholder2 = "EAAxxxx...",
                        helpText = "Get from Meta Business Suite → Lead Ads → Forms",
                        onSave = viewModel::saveMetaCredentials
                    )
                }

                // WhatsApp API Section
                SettingsSection(title = "💬 WhatsApp Business API") {
                    ApiCredentialFields(
                        label1 = "Phone Number ID",
                        value1 = settings.whatsAppPhoneId,
                        label2 = "API Token",
                        value2 = settings.whatsAppToken,
                        isSecret2 = true,
                        placeholder1 = "e.g. 1234567890",
                        placeholder2 = "EAAxxxx...",
                        helpText = "Get from Meta Developer → WhatsApp → API Setup",
                        onSave = { phoneId, token ->
                            viewModel.saveWhatsAppCredentials(token, phoneId)
                        }
                    )
                }

                // Automation toggles
                SettingsSection(title = "⚡ Automation") {
                    ToggleRow(
                        icon = Icons.Filled.Sync,
                        title = "Auto-sync from Meta Ads",
                        subtitle = "Fetch new leads every ${settings.syncIntervalMinutes} minutes",
                        checked = settings.autoSyncEnabled,
                        onToggle = viewModel::toggleAutoSync
                    )
                    SyncIntervalPicker(
                        currentMinutes = settings.syncIntervalMinutes,
                        enabled = settings.autoSyncEnabled,
                        onSelect = viewModel::setSyncInterval
                    )
                    HorizontalDivider(color = Divider, modifier = Modifier.padding(vertical = 4.dp))
                    ToggleRow(
                        icon = Icons.Filled.Message,
                        title = "Auto WhatsApp Welcome",
                        subtitle = "Send welcome message to new leads within 30 seconds",
                        checked = settings.autoWhatsAppEnabled,
                        onToggle = viewModel::toggleAutoWhatsApp
                    )
                    HorizontalDivider(color = Divider, modifier = Modifier.padding(vertical = 4.dp))
                    ToggleRow(
                        icon = Icons.Filled.Notifications,
                        title = "Daily Digest Notification",
                        subtitle = "Morning summary of leads and follow-ups",
                        checked = settings.dailyDigestEnabled,
                        onToggle = viewModel::toggleDailyDigest
                    )
                }

                // Theme customization
                SettingsSection(title = "🎨 Appearance") {
                    Text(
                        "Accent Color",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        AccentColorOption(
                            color = PurpleAccent,
                            label = "Purple",
                            selected = settings.accentColor == "purple",
                            onClick = { viewModel.setAccentColor("purple") }
                        )
                        AccentColorOption(
                            color = TealAccent,
                            label = "Teal",
                            selected = settings.accentColor == "teal",
                            onClick = { viewModel.setAccentColor("teal") }
                        )
                        AccentColorOption(
                            color = Color(0xFFF59E0B),
                            label = "Amber",
                            selected = settings.accentColor == "amber",
                            onClick = { viewModel.setAccentColor("amber") }
                        )
                        AccentColorOption(
                            color = Color(0xFF10B981),
                            label = "Green",
                            selected = settings.accentColor == "green",
                            onClick = { viewModel.setAccentColor("green") }
                        )
                    }
                }

                // About section
                SettingsSection(title = "ℹ️ About") {
                    InfoRow("App Version", "1.0.0")
                    InfoRow("Package", "com.dezignpool.crm")
                    InfoRow("Build", "Release")
                }

                Spacer(modifier = Modifier.height(100.dp))
            }
        }

        // Toast messages
        AnimatedVisibility(
            visible = uiState.savedMessage != null || uiState.error != null,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            val isError = uiState.error != null
            val msg = uiState.savedMessage ?: uiState.error ?: ""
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
private fun SettingsSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
        Text(
            title,
            style = MaterialTheme.typography.labelMedium.copy(color = PurpleAccent),
            modifier = Modifier.padding(bottom = 10.dp)
        )
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp),
                content = content
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun BusinessInfoFields(
    name: String,
    phone: String,
    onSave: (String, String) -> Unit
) {
    var nameState by remember(name) { mutableStateOf(name) }
    var phoneState by remember(phone) { mutableStateOf(phone) }
    var isDirty by remember { mutableStateOf(false) }

    val fieldColors = settingsFieldColors()
    val fieldShape = RoundedCornerShape(10.dp)

    OutlinedTextField(
        value = nameState,
        onValueChange = { nameState = it; isDirty = true },
        label = { Text("Business Name", color = TextSecondary) },
        modifier = Modifier.fillMaxWidth(),
        colors = fieldColors, shape = fieldShape, singleLine = true,
        leadingIcon = { Icon(Icons.Filled.Business, null, tint = PurpleAccent, modifier = Modifier.size(18.dp)) }
    )
    Spacer(modifier = Modifier.height(10.dp))
    OutlinedTextField(
        value = phoneState,
        onValueChange = { phoneState = it; isDirty = true },
        label = { Text("Business Phone", color = TextSecondary) },
        modifier = Modifier.fillMaxWidth(),
        colors = fieldColors, shape = fieldShape, singleLine = true,
        leadingIcon = { Icon(Icons.Filled.Phone, null, tint = PurpleAccent, modifier = Modifier.size(18.dp)) }
    )
    if (isDirty) {
        Spacer(modifier = Modifier.height(10.dp))
        PurpleGradientButton(
            text = "Save Business Info",
            onClick = { onSave(nameState, phoneState); isDirty = false },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ApiCredentialFields(
    label1: String,
    value1: String,
    label2: String,
    value2: String,
    isSecret2: Boolean,
    placeholder1: String,
    placeholder2: String,
    helpText: String,
    onSave: (String, String) -> Unit
) {
    var field1 by remember(value1) { mutableStateOf(value1) }
    var field2 by remember(value2) { mutableStateOf(value2) }
    var showSecret by remember { mutableStateOf(false) }
    var isDirty by remember { mutableStateOf(false) }
    val fieldColors = settingsFieldColors()
    val fieldShape = RoundedCornerShape(10.dp)

    OutlinedTextField(
        value = field1,
        onValueChange = { field1 = it; isDirty = true },
        label = { Text(label1, color = TextSecondary) },
        placeholder = { Text(placeholder1, color = TextTertiary) },
        modifier = Modifier.fillMaxWidth(),
        colors = fieldColors, shape = fieldShape, singleLine = true
    )
    Spacer(modifier = Modifier.height(10.dp))
    OutlinedTextField(
        value = field2,
        onValueChange = { field2 = it; isDirty = true },
        label = { Text(label2, color = TextSecondary) },
        placeholder = { Text(placeholder2, color = TextTertiary) },
        modifier = Modifier.fillMaxWidth(),
        colors = fieldColors, shape = fieldShape, singleLine = true,
        visualTransformation = if (isSecret2 && !showSecret) PasswordVisualTransformation() else VisualTransformation.None,
        trailingIcon = {
            if (isSecret2) {
                IconButton(onClick = { showSecret = !showSecret }) {
                    Icon(
                        if (showSecret) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        null, tint = TextSecondary, modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    )
    Spacer(modifier = Modifier.height(8.dp))
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Info, null, tint = TextTertiary, modifier = Modifier.size(14.dp))
        Text(helpText, style = MaterialTheme.typography.bodySmall, color = TextTertiary)
    }
    if (isDirty) {
        Spacer(modifier = Modifier.height(10.dp))
        PurpleGradientButton(
            text = "Save Credentials",
            onClick = { onSave(field1, field2); isDirty = false },
            enabled = field1.isNotBlank() && field2.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(PurpleAccent.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = PurpleAccent, modifier = Modifier.size(18.dp))
            }
            Column {
                Text(title, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = PurpleAccent,
                uncheckedThumbColor = TextSecondary,
                uncheckedTrackColor = BgElevated
            )
        )
    }
}

@Composable
private fun SyncIntervalPicker(
    currentMinutes: Int,
    enabled: Boolean,
    onSelect: (Int) -> Unit
) {
    val options = listOf(15 to "15 min", 30 to "30 min", 60 to "1 hour", 120 to "2 hours")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 48.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { (minutes, label) ->
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (currentMinutes == minutes && enabled) PurpleAccent.copy(alpha = 0.2f)
                        else BgElevated
                    )
                    .border(
                        1.dp,
                        if (currentMinutes == minutes && enabled) PurpleAccent else Divider,
                        RoundedCornerShape(8.dp)
                    )
                    .clickable(enabled = enabled) { onSelect(minutes) }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (currentMinutes == minutes && enabled) PurpleAccent else TextTertiary
                )
            }
        }
    }
}

@Composable
private fun AccentColorOption(
    color: Color,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(color)
                .border(
                    width = if (selected) 3.dp else 0.dp,
                    color = Color.White,
                    shape = CircleShape
                )
        ) {
            if (selected) {
                Icon(
                    Icons.Filled.Check, null,
                    tint = Color.White,
                    modifier = Modifier.align(Alignment.Center).size(20.dp)
                )
            }
        }
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Text(value, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
    }
    HorizontalDivider(color = Divider, thickness = 0.5.dp)
}

@Composable
private fun settingsFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = PurpleAccent,
    unfocusedBorderColor = Divider,
    focusedContainerColor = BgElevated,
    unfocusedContainerColor = BgElevated,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary,
    cursorColor = PurpleAccent,
    focusedLabelColor = PurpleAccent,
    unfocusedLabelColor = TextSecondary
)
