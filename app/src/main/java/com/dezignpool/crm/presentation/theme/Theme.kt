package com.dezignpool.crm.presentation.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class DezignPoolColors(
    val backgroundPrimary: Color = BgPrimary,
    val backgroundSecondary: Color = BgSecondary,
    val backgroundCard: Color = BgCard,
    val backgroundElevated: Color = BgElevated,
    val accentPurple: Color = PurpleAccent,
    val accentPurpleLight: Color = PurpleLight,
    val accentPurpleDark: Color = PurpleDark,
    val accentTeal: Color = TealAccent,
    val accentTealLight: Color = TealLight,
    val textPrimary: Color = TextPrimary,
    val textSecondary: Color = TextSecondary,
    val textTertiary: Color = TextTertiary,
    val textDisabled: Color = TextDisabled,
    val glassSurface: Color = GlassSurface,
    val divider: Color = Divider,
    val statusNew: Color = StatusNew,
    val statusContacted: Color = StatusContacted,
    val statusQualified: Color = StatusQualified,
    val statusProposal: Color = StatusProposal,
    val statusNegotiation: Color = StatusNegotiation,
    val statusWon: Color = StatusWon,
    val statusLost: Color = StatusLost,
    val scoreHot: Color = ScoreHot,
    val scoreWarm: Color = ScoreWarm,
    val scoreCold: Color = ScoreCold
)

private val DarkColorScheme = darkColorScheme(
    primary = PurpleAccent,
    onPrimary = TextPrimary,
    primaryContainer = PurpleDark,
    onPrimaryContainer = PurpleLight,
    secondary = TealAccent,
    onSecondary = TextPrimary,
    secondaryContainer = Color(0xFF0D3D38),
    onSecondaryContainer = TealLight,
    tertiary = PurpleLight,
    background = BgPrimary,
    onBackground = TextPrimary,
    surface = BgCard,
    onSurface = TextPrimary,
    surfaceVariant = BgElevated,
    onSurfaceVariant = TextSecondary,
    outline = Divider,
    error = StatusLost,
    onError = TextPrimary
)

val LocalDezignPoolColors = staticCompositionLocalOf { DezignPoolColors() }

object DezignPoolTheme {
    val colors: DezignPoolColors
        @Composable get() = LocalDezignPoolColors.current
}

@Composable
fun DezignPoolTheme(content: @Composable () -> Unit) {
    val colors = DezignPoolColors()

    CompositionLocalProvider(
        LocalDezignPoolColors provides colors
    ) {
        MaterialTheme(
            colorScheme = DarkColorScheme,
            typography = DezignPoolTypography,
            content = content
        )
    }
}
