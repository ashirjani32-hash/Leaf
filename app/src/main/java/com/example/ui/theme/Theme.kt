package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class LeafExtraColors(
    val outgoingBubble: Color,
    val incomingBubble: Color,
    val chatCanvas: Color,
    val readTick: Color,
    val mutedText: Color,
    val headerContainer: Color,
    val onHeaderContainer: Color,
    val onlineBadge: Color,
    val missedCall: Color,
    val unreadBadge: Color,
    val navIndicator: Color,
)

private val LightExtraColors = LeafExtraColors(
    outgoingBubble = LeafOutgoingBubbleLight,
    incomingBubble = LeafIncomingBubbleLight,
    chatCanvas = LeafChatCanvasLight,
    readTick = LeafReadTickBlue,
    mutedText = LeafOnSurfaceMutedLight,
    headerContainer = LeafBackgroundLight,
    onHeaderContainer = LeafPrimary,
    onlineBadge = LeafGoldBadge,
    missedCall = LeafCallMissed,
    unreadBadge = LeafPrimaryBright,
    navIndicator = Color(0xFFD8FDD2),
)

private val DarkExtraColors = LeafExtraColors(
    outgoingBubble = LeafOutgoingBubbleDark,
    incomingBubble = LeafIncomingBubbleDark,
    chatCanvas = LeafChatCanvasDark,
    readTick = LeafReadTickBlue,
    mutedText = LeafOnSurfaceMutedDark,
    headerContainer = LeafSurfaceDark,
    onHeaderContainer = LeafOnSurfaceDark,
    onlineBadge = LeafPrimaryBright,
    missedCall = LeafCallMissed,
    unreadBadge = LeafPrimaryBright,
    navIndicator = Color(0xFF103629),
)

val LocalLeafColors = staticCompositionLocalOf { LightExtraColors }

private val DarkColorScheme = darkColorScheme(
    primary = LeafPrimaryBright,
    onPrimary = Color(0xFF002117),
    primaryContainer = LeafPrimaryDark,
    onPrimaryContainer = Color(0xFFD9FDD3),
    secondary = Color(0xFF8AB5A8),
    onSecondary = Color(0xFF0B1F19),
    secondaryContainer = LeafSurfaceVariantDark,
    onSecondaryContainer = LeafOnSurfaceDark,
    tertiary = LeafReadTickBlue,
    background = LeafBackgroundDark,
    onBackground = LeafOnSurfaceDark,
    surface = LeafSurfaceDark,
    onSurface = LeafOnSurfaceDark,
    surfaceVariant = LeafSurfaceVariantDark,
    onSurfaceVariant = LeafOnSurfaceMutedDark,
    outline = LeafOutlineDark,
    error = LeafDanger,
)

private val LightColorScheme = lightColorScheme(
    primary = LeafPrimary,
    onPrimary = Color.White,
    primaryContainer = LeafMintContainer,
    onPrimaryContainer = LeafOnMintContainer,
    secondary = LeafPrimaryBright,
    onSecondary = Color.White,
    secondaryContainer = LeafSurfaceVariantLight,
    onSecondaryContainer = LeafOnSurfaceLight,
    tertiary = LeafReadTickBlue,
    background = LeafBackgroundLight,
    onBackground = LeafOnSurfaceLight,
    surface = LeafSurfaceLight,
    onSurface = LeafOnSurfaceLight,
    surfaceVariant = LeafSurfaceVariantLight,
    onSurfaceVariant = LeafOnSurfaceMutedLight,
    outline = LeafOutlineLight,
    error = LeafDanger,
)

private val LeafShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun LeafChatTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extraColors = if (darkTheme) DarkExtraColors else LightExtraColors

    CompositionLocalProvider(LocalLeafColors provides extraColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = LeafShapes,
            content = content
        )
    }
}

object LeafTheme {
    val extraColors: LeafExtraColors
        @Composable get() = LocalLeafColors.current
}
