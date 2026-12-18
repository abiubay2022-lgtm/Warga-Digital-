package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.core.model.ThemeAccent

val WargaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

private fun buildLightScheme(accent: ThemeAccent): ColorScheme {
    val (primary, primaryContainer, onPrimaryContainer, secondary) = when (accent) {
        ThemeAccent.GREEN -> Quad(EmeraldPrimary, EmeraldContainerLight, Color(0xFF065F46), TealSecondary)
        ThemeAccent.BLUE -> Quad(BlueAccent, BlueContainerLight, Color(0xFF1E40AF), EmeraldPrimary)
        ThemeAccent.PURPLE -> Quad(PurpleAccent, PurpleContainerLight, Color(0xFF5B21B6), TealSecondary)
        ThemeAccent.RED -> Quad(RedAccent, RedContainerLight, Color(0xFF991B1B), AmberWarning)
    }
    return lightColorScheme(
        primary = primary,
        onPrimary = Color.White,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = Color.White,
        secondaryContainer = LightSurfaceVariant,
        onSecondaryContainer = SlateTextPrimary,
        tertiary = AmberWarning,
        onTertiary = Color.White,
        tertiaryContainer = AmberContainerLight,
        onTertiaryContainer = Color(0xFF92400E),
        background = LightBg,
        onBackground = SlateTextPrimary,
        surface = LightSurface,
        onSurface = SlateTextPrimary,
        surfaceVariant = LightSurfaceVariant,
        onSurfaceVariant = SlateTextSecondary,
        outline = LightOutline,
        error = RedAccent,
        onError = Color.White,
        errorContainer = RedContainerLight,
        onErrorContainer = Color(0xFF991B1B)
    )
}

private fun buildDarkScheme(accent: ThemeAccent): ColorScheme {
    val (primary, primaryContainer, onPrimaryContainer, secondary) = when (accent) {
        ThemeAccent.GREEN -> Quad(EmeraldPrimary, EmeraldContainerDark, EmeraldContainerLight, TealSecondary)
        ThemeAccent.BLUE -> Quad(Color(0xFF60A5FA), BlueContainerDark, BlueContainerLight, EmeraldPrimary)
        ThemeAccent.PURPLE -> Quad(Color(0xFFA78BFA), PurpleContainerDark, PurpleContainerLight, TealSecondary)
        ThemeAccent.RED -> Quad(Color(0xFFF87171), RedContainerDark, RedContainerLight, AmberWarning)
    }
    return darkColorScheme(
        primary = primary,
        onPrimary = SlateDarkBg,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = SlateDarkBg,
        secondaryContainer = SlateDarkSurfaceVariant,
        onSecondaryContainer = Color(0xFFE2E8F0),
        tertiary = AmberWarning,
        onTertiary = SlateDarkBg,
        tertiaryContainer = AmberContainerDark,
        onTertiaryContainer = AmberContainerLight,
        background = SlateDarkBg,
        onBackground = Color(0xFFF8FAFC),
        surface = SlateDarkSurface,
        onSurface = Color(0xFFF8FAFC),
        surfaceVariant = SlateDarkSurfaceVariant,
        onSurfaceVariant = Color(0xFFCBD5E1),
        outline = Color(0xFF475569),
        error = Color(0xFFF87171),
        onError = SlateDarkBg,
        errorContainer = RedContainerDark,
        onErrorContainer = RedContainerLight
    )
}

private data class Quad(
    val primary: Color,
    val container: Color,
    val onContainer: Color,
    val secondary: Color
)

@Composable
fun WargaDigitalTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    accent: ThemeAccent = ThemeAccent.GREEN,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) buildDarkScheme(accent) else buildLightScheme(accent)
    MaterialTheme(
        colorScheme = colorScheme,
        typography = WargaTypography,
        shapes = WargaShapes,
        content = content
    )
}
