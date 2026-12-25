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

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldLightContainer,
    onPrimaryContainer = EmeraldOnContainer,
    secondary = SaffronSecondary,
    onSecondary = Color.White,
    secondaryContainer = SaffronLightContainer,
    onSecondaryContainer = SaffronOnContainer,
    tertiary = TealTertiary,
    onTertiary = Color.White,
    tertiaryContainer = TealLightContainer,
    onTertiaryContainer = TealOnContainer,
    background = IvoryBackground,
    onBackground = InkPrimary,
    surface = WhiteSurface,
    onSurface = InkPrimary,
    surfaceVariant = SoftCreamVariant,
    onSurfaceVariant = InkSecondary,
    outline = OutlineSubtle,
    outlineVariant = OutlineLight,
    error = AlertRed,
    onError = Color.White,
    errorContainer = AlertRedContainer,
    onErrorContainer = AlertRed
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkEmeraldPrimary,
    onPrimary = Color(0xFF042D1D),
    primaryContainer = DarkEmeraldContainer,
    onPrimaryContainer = Color(0xFFBDF7DB),
    secondary = DarkSaffronSecondary,
    onSecondary = Color(0xFF3E2200),
    secondaryContainer = DarkSaffronContainer,
    onSecondaryContainer = Color(0xFFFDE68A),
    tertiary = Color(0xFF5EEAD4),
    onTertiary = Color(0xFF042F2E),
    background = DarkBackground,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkInkMuted,
    outline = DarkOutline,
    outlineVariant = Color(0xFF213128),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF4B1414),
    onErrorContainer = Color(0xFFFECACA)
)

@Immutable
data class SemanticColors(
    val danger: Color,
    val dangerContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val success: Color,
    val successContainer: Color,
    val info: Color,
    val infoContainer: Color
)

private val LightSemanticColors = SemanticColors(
    danger = AlertRed,
    dangerContainer = AlertRedContainer,
    warning = AlertOrange,
    warningContainer = AlertOrangeContainer,
    success = SuccessGreen,
    successContainer = SuccessGreenContainer,
    info = InfoBlue,
    infoContainer = InfoBlueContainer
)

private val DarkSemanticColors = SemanticColors(
    danger = Color(0xFFF87171),
    dangerContainer = Color(0xFF4A1818),
    warning = Color(0xFFFB923C),
    warningContainer = Color(0xFF4A2508),
    success = Color(0xFF4ADE80),
    successContainer = Color(0xFF0F3B22),
    info = Color(0xFF60A5FA),
    infoContainer = Color(0xFF152C52)
)

val LocalSemanticColors = staticCompositionLocalOf { LightSemanticColors }

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KiranaProTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    isHindi: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors
    val typography = buildTypography(isHindi)

    CompositionLocalProvider(LocalSemanticColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = AppShapes,
            content = content
        )
    }
}

// Keep template alias harmlessly in case anything references it
@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) = KiranaProTheme(darkTheme = darkTheme, content = content)
