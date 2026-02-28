package com.dezignpool.crm.presentation.screens.onboarding

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dezignpool.crm.data.preferences.PreferencesRepository
import com.dezignpool.crm.presentation.components.PurpleGradientButton
import com.dezignpool.crm.presentation.theme.*
import kotlinx.coroutines.launch

data class OnboardingPage(
    val emoji: String,
    val title: String,
    val subtitle: String,
    val gradientColors: List<Color>
)

private val pages = listOf(
    OnboardingPage(
        emoji = "🏠",
        title = "Welcome to DezignPool",
        subtitle = "Your intelligent CRM for growing your interior design business",
        gradientColors = listOf(PurpleAccent, PurpleDark)
    ),
    OnboardingPage(
        emoji = "📊",
        title = "Capture Every Lead",
        subtitle = "Automatically import leads from Facebook & Instagram ads. Never miss a potential client.",
        gradientColors = listOf(Color(0xFF1877F2), Color(0xFF6366F1))
    ),
    OnboardingPage(
        emoji = "💬",
        title = "Automate Follow-ups",
        subtitle = "Send WhatsApp messages instantly and schedule the perfect follow-up sequence.",
        gradientColors = listOf(Color(0xFF25D366), TealAccent)
    ),
    OnboardingPage(
        emoji = "🎯",
        title = "Close More Deals",
        subtitle = "Visual pipeline, lead scoring, and analytics to hit your revenue targets.",
        gradientColors = listOf(StatusWon, TealAccent)
    )
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OnboardingScreen(
    onComplete: () -> Unit,
    preferencesRepository: PreferencesRepository
) {
    val pagerState = rememberPagerState(pageCount = { pages.size + 2 }) // +2 for setup pages
    val coroutineScope = rememberCoroutineScope()
    var businessName by remember { mutableStateOf("") }
    var metaPageId by remember { mutableStateOf("") }
    var metaToken by remember { mutableStateOf("") }
    var waToken by remember { mutableStateOf("") }
    var waPhoneId by remember { mutableStateOf("") }
    var showWaToken by remember { mutableStateOf(false) }
    var showMetaToken by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BgPrimary)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Skip button (for intro pages only)
            if (pagerState.currentPage < pages.size) {
                TextButton(
                    onClick = {
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(pages.size)
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.End)
                        .padding(top = 52.dp, end = 16.dp)
                ) {
                    Text("Skip setup", color = TextSecondary)
                }
            } else {
                Spacer(modifier = Modifier.height(52.dp))
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f)
            ) { pageIndex ->
                when {
                    pageIndex < pages.size -> IntroPage(page = pages[pageIndex])
                    pageIndex == pages.size -> SetupPage(
                        businessName = businessName,
                        metaPageId = metaPageId,
                        metaToken = metaToken,
                        showMetaToken = showMetaToken,
                        onBusinessNameChange = { businessName = it },
                        onMetaPageIdChange = { metaPageId = it },
                        onMetaTokenChange = { metaToken = it },
                        onToggleMetaToken = { showMetaToken = !showMetaToken }
                    )
                    else -> WhatsAppSetupPage(
                        waPhoneId = waPhoneId,
                        waToken = waToken,
                        showToken = showWaToken,
                        onPhoneIdChange = { waPhoneId = it },
                        onTokenChange = { waToken = it },
                        onToggleToken = { showWaToken = !showWaToken }
                    )
                }
            }

            // Page indicators + navigation
            OnboardingFooter(
                currentPage = pagerState.currentPage,
                totalPages = pages.size + 2,
                isLastPage = pagerState.currentPage == pages.size + 1,
                isSaving = isSaving,
                onNext = {
                    coroutineScope.launch {
                        if (pagerState.currentPage < pages.size + 1) {
                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                        }
                    }
                },
                onFinish = {
                    coroutineScope.launch {
                        isSaving = true
                        try {
                            if (businessName.isNotBlank()) {
                                preferencesRepository.saveBusinessInfo(businessName, "")
                            }
                            if (metaPageId.isNotBlank() && metaToken.isNotBlank()) {
                                preferencesRepository.saveMetaCredentials(metaPageId, metaToken)
                            }
                            if (waPhoneId.isNotBlank() && waToken.isNotBlank()) {
                                preferencesRepository.saveWhatsAppCredentials(waToken, waPhoneId)
                            }
                            preferencesRepository.completeOnboarding()
                            onComplete()
                        } finally {
                            isSaving = false
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun IntroPage(page: OnboardingPage) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Animated emoji in gradient circle
        Box(
            modifier = Modifier
                .size(140.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = page.gradientColors.map { it.copy(alpha = 0.25f) }
                    )
                )
                .border(
                    2.dp,
                    Brush.linearGradient(page.gradientColors),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(page.emoji, fontSize = 64.sp)
        }

        Spacer(modifier = Modifier.height(40.dp))

        Text(
            text = page.title,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.Bold,
                brush = Brush.horizontalGradient(page.gradientColors)
            ),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = page.subtitle,
            style = MaterialTheme.typography.bodyLarge,
            color = TextSecondary,
            textAlign = TextAlign.Center,
            lineHeight = 26.sp
        )
    }
}

@Composable
private fun SetupPage(
    businessName: String,
    metaPageId: String,
    metaToken: String,
    showMetaToken: Boolean,
    onBusinessNameChange: (String) -> Unit,
    onMetaPageIdChange: (String) -> Unit,
    onMetaTokenChange: (String) -> Unit,
    onToggleMetaToken: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        Column {
            Text("Setup Your Business", style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Bold, color = TextPrimary))
            Text("Step 1 of 2 — Business & Meta API", style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary))
        }

        SetupField(
            value = businessName,
            onValueChange = onBusinessNameChange,
            label = "Business Name",
            placeholder = "e.g. DezignPool Interior Design",
            icon = Icons.Filled.Business
        )

        Column {
            Text(
                "Meta API Credentials",
                style = MaterialTheme.typography.titleSmall.copy(color = TextPrimary),
                modifier = Modifier.padding(bottom = 4.dp)
            )
            Text(
                "Connect to automatically import leads from your Facebook & Instagram ads",
                style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
            )
        }

        SetupField(
            value = metaPageId,
            onValueChange = onMetaPageIdChange,
            label = "Facebook Page ID",
            placeholder = "123456789012345",
            icon = Icons.Filled.Facebook
        )

        SetupField(
            value = metaToken,
            onValueChange = onMetaTokenChange,
            label = "Page Access Token",
            placeholder = "EAAxxxxxxxxxxxxxxxx",
            icon = Icons.Filled.Key,
            isPassword = !showMetaToken,
            trailingIcon = {
                IconButton(onClick = onToggleMetaToken) {
                    Icon(
                        if (showMetaToken) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        null, tint = TextSecondary
                    )
                }
            }
        )

        SkipHint("You can configure these later in Settings")
        Spacer(modifier = Modifier.height(80.dp))
    }
}

@Composable
private fun WhatsAppSetupPage(
    waPhoneId: String,
    waToken: String,
    showToken: Boolean,
    onPhoneIdChange: (String) -> Unit,
    onTokenChange: (String) -> Unit,
    onToggleToken: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        Column {
            Text("WhatsApp Business API", style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.Bold, color = TextPrimary))
            Text("Step 2 of 2 — Automated messaging", style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary))
        }

        // WhatsApp info card
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF25D366).copy(alpha = 0.1f))
                .border(1.dp, Color(0xFF25D366).copy(alpha = 0.3f), RoundedCornerShape(14.dp))
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("💬", fontSize = 24.sp)
            Column {
                Text(
                    "Send instant welcome messages",
                    style = MaterialTheme.typography.labelMedium.copy(color = Color(0xFF25D366))
                )
                Text(
                    "Get credentials from Meta Developer Console → WhatsApp → API Setup",
                    style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
                )
            }
        }

        SetupField(
            value = waPhoneId,
            onValueChange = onPhoneIdChange,
            label = "Phone Number ID",
            placeholder = "1234567890",
            icon = Icons.Filled.Phone
        )

        SetupField(
            value = waToken,
            onValueChange = onTokenChange,
            label = "API Access Token",
            placeholder = "EAAxxxxxxxxxxxxxxxx",
            icon = Icons.Filled.Key,
            isPassword = !showToken,
            trailingIcon = {
                IconButton(onClick = onToggleToken) {
                    Icon(
                        if (showToken) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                        null, tint = TextSecondary
                    )
                }
            }
        )

        SkipHint("You can configure this later in Settings → WhatsApp API")
        Spacer(modifier = Modifier.height(80.dp))
    }
}

@Composable
private fun SetupField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    icon: ImageVector,
    isPassword: Boolean = false,
    trailingIcon: @Composable (() -> Unit)? = null
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, color = TextSecondary) },
        placeholder = { Text(placeholder, color = TextTertiary) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        leadingIcon = { Icon(icon, null, tint = PurpleAccent, modifier = Modifier.size(20.dp)) },
        trailingIcon = trailingIcon,
        visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = PurpleAccent,
            unfocusedBorderColor = Divider,
            focusedContainerColor = BgCard,
            unfocusedContainerColor = BgCard,
            focusedTextColor = TextPrimary,
            unfocusedTextColor = TextPrimary,
            cursorColor = PurpleAccent
        )
    )
}

@Composable
private fun SkipHint(text: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Filled.Info, null, tint = TextTertiary, modifier = Modifier.size(14.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = TextTertiary)
    }
}

@Composable
private fun ColumnScope.OnboardingFooter(
    currentPage: Int,
    totalPages: Int,
    isLastPage: Boolean,
    isSaving: Boolean,
    onNext: () -> Unit,
    onFinish: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Page dots
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(totalPages) { index ->
                Box(
                    modifier = Modifier
                        .size(if (index == currentPage) 24.dp else 8.dp, 8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            if (index == currentPage) PurpleAccent
                            else if (index < currentPage) TealAccent.copy(alpha = 0.5f)
                            else BgElevated
                        )
                        .animateContentSize()
                )
            }
        }

        // Action button
        if (isLastPage) {
            PurpleGradientButton(
                text = if (isSaving) "Setting up…" else "🚀 Start Using DezignPool",
                onClick = onFinish,
                enabled = !isSaving,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            PurpleGradientButton(
                text = "Continue",
                onClick = onNext,
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = {
                    Icon(Icons.Filled.ArrowForward, null, tint = Color.White, modifier = Modifier.size(16.dp))
                }
            )
        }
    }
}
