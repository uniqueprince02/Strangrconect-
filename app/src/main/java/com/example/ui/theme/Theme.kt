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
data class StrangrGlassTokens(
    val isDark: Boolean,
    val bgStart: Color,
    val bgEnd: Color,
    val glassSurface: Color,
    val glassBorder: Color,
    val incomingBubble: Color,
    val outgoingBubble: Color,
    val incomingText: Color,
    val outgoingText: Color,
    val accent: Color,
    val festivalId: String? = null,
    val festivalBannerText: String? = null,
    val festivalKannadaText: String? = null,
    val animationIntensity: String = "medium",
    val decorationDensity: String = "balanced",
    val reducedMotion: Boolean = false
)

val LocalStrangrGlass = staticCompositionLocalOf {
    StrangrGlassTokens(
        isDark = false,
        bgStart = LightBgStart,
        bgEnd = LightBgEnd,
        glassSurface = LightGlassSurface,
        glassBorder = LightGlassBorder,
        incomingBubble = IncomingBubbleLight,
        outgoingBubble = OutgoingBubbleLight,
        incomingText = LightOnSurface,
        outgoingText = Color.White,
        accent = LavenderPrimary
    )
}

private val StrangrShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun StrangrConnectTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    activeFestival: ActiveFestivalTheme? = null,
    reducedMotion: Boolean = false,
    content: @Composable () -> Unit
) {
    val primary = activeFestival?.primaryColor ?: if (darkTheme) LavenderPrimaryBright else LavenderPrimary
    val secondary = activeFestival?.secondaryColor ?: LavenderSoft
    val accent = activeFestival?.accentColor ?: if (darkTheme) LavenderSoft else LavenderDeep

    val bgStart = activeFestival?.bgColor?.let {
        if (darkTheme) it.copy(alpha = 1f).darken(0.72f) else it
    } ?: if (darkTheme) DarkBgStart else LightBgStart

    val bgEnd = activeFestival?.secondaryColor?.let {
        if (darkTheme) DarkBgEnd else it.copy(alpha = 0.22f)
    } ?: if (darkTheme) DarkBgEnd else LightBgEnd

    val glassSurface = activeFestival?.cardColor?.let {
        if (darkTheme) DarkGlassSurface else it.copy(alpha = 0.86f)
    } ?: if (darkTheme) DarkGlassSurface else LightGlassSurface

    val glassBorder = activeFestival?.accentColor?.copy(alpha = if (darkTheme) 0.40f else 0.36f)
        ?: if (darkTheme) DarkGlassBorder else LightGlassBorder

    val incomingBubble = activeFestival?.incomingBubbleColor
        ?: if (darkTheme) IncomingBubbleDark else IncomingBubbleLight
    val outgoingBubble = activeFestival?.outgoingBubbleColor
        ?: if (darkTheme) OutgoingBubbleDark else OutgoingBubbleLight

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = primary,
            onPrimary = Color.White,
            primaryContainer = primary.copy(alpha = 0.25f),
            onPrimaryContainer = LavenderGlow,
            secondary = secondary,
            onSecondary = Color(0xFF1A1333),
            tertiary = accent,
            background = bgStart,
            onBackground = DarkOnSurface,
            surface = Color(0xFF191330),
            onSurface = DarkOnSurface,
            surfaceVariant = Color(0xFF282048),
            onSurfaceVariant = DarkOnSurfaceMuted,
            outline = glassBorder,
            error = DangerRose
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = Color.White,
            primaryContainer = LavenderGlow,
            onPrimaryContainer = Color(0xFF24175E),
            secondary = secondary,
            onSecondary = Color(0xFF1F1642),
            tertiary = accent,
            background = bgStart,
            onBackground = LightOnSurface,
            surface = Color(0xFFFAF8FF),
            onSurface = LightOnSurface,
            surfaceVariant = Color(0xFFEDE7FF),
            onSurfaceVariant = LightOnSurfaceMuted,
            outline = glassBorder,
            error = DangerRose
        )
    }

    val tokens = StrangrGlassTokens(
        isDark = darkTheme,
        bgStart = bgStart,
        bgEnd = bgEnd,
        glassSurface = glassSurface,
        glassBorder = glassBorder,
        incomingBubble = incomingBubble,
        outgoingBubble = outgoingBubble,
        incomingText = if (darkTheme) DarkOnSurface else LightOnSurface,
        outgoingText = Color.White,
        accent = primary,
        festivalId = activeFestival?.festivalId,
        festivalBannerText = activeFestival?.bannerLabel,
        festivalKannadaText = activeFestival?.kannadaTitle,
        animationIntensity = activeFestival?.animationIntensity ?: "medium",
        decorationDensity = activeFestival?.decorationDensity ?: "balanced",
        reducedMotion = reducedMotion
    )

    CompositionLocalProvider(LocalStrangrGlass provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = StrangrShapes,
            content = content
        )
    }
}

data class ActiveFestivalTheme(
    val festivalId: String,
    val displayName: String,
    val bannerLabel: String,
    val kannadaTitle: String? = null,
    val primaryColor: Color,
    val secondaryColor: Color,
    val accentColor: Color,
    val bgColor: Color? = null,
    val cardColor: Color? = null,
    val incomingBubbleColor: Color? = null,
    val outgoingBubbleColor: Color? = null,
    val animationIntensity: String = "medium",
    val decorationDensity: String = "balanced"
)

private fun Color.darken(factor: Float): Color {
    return Color(
        red = (red * (1f - factor)).coerceIn(0f, 1f),
        green = (green * (1f - factor)).coerceIn(0f, 1f),
        blue = (blue * (1f - factor)).coerceIn(0f, 1f),
        alpha = alpha
    )
}
