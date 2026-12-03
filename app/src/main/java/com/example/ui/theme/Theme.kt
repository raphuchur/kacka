package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val KackaLightColorScheme = lightColorScheme(
    primary = CharcoalInk,
    onPrimary = Color.White,
    primaryContainer = WarmAmberTint,
    onPrimaryContainer = Color(0xFF452405),
    secondary = SageGreen,
    onSecondary = Color.White,
    secondaryContainer = SageGreenTint,
    onSecondaryContainer = Color(0xFF1D3518),
    tertiary = TerracottaEarth,
    onTertiary = Color.White,
    tertiaryContainer = TerracottaTint,
    onTertiaryContainer = Color(0xFF4A2011),
    background = StoneCanvas,
    onBackground = CharcoalInk,
    surface = CrispWhiteCard,
    onSurface = CharcoalInk,
    surfaceVariant = StoneSurfaceVariant,
    onSurfaceVariant = SlateMutedInk,
    outline = StrongOutline,
    outlineVariant = HairlineOutline,
    error = Color(0xFFC53030),
    onError = Color.White,
    errorContainer = Color(0xFFFDE8E8),
    onErrorContainer = Color(0xFF741A1A)
)

private val KackaDarkColorScheme = darkColorScheme(
    primary = Color(0xFFE7E2D8),
    onPrimary = DarkStoneCanvas,
    primaryContainer = Color(0xFF3A2C12),
    onPrimaryContainer = WarmAmberTint,
    secondary = Color(0xFF8CC47E),
    onSecondary = Color(0xFF142411),
    secondaryContainer = Color(0xFF23331F),
    onSecondaryContainer = SageGreenTint,
    tertiary = Color(0xFFE3A18B),
    onTertiary = Color(0xFF36170C),
    tertiaryContainer = Color(0xFF38221B),
    onTertiaryContainer = TerracottaTint,
    background = DarkStoneCanvas,
    onBackground = DarkInkText,
    surface = DarkStoneSurface,
    onSurface = DarkInkText,
    surfaceVariant = DarkStoneSurfaceHigh,
    onSurfaceVariant = DarkMutedInk,
    outline = Color(0xFF4B4741),
    outlineVariant = DarkHairline,
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF421919),
    onErrorContainer = Color(0xFFFECACA)
)

val KackaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun KackaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) KackaDarkColorScheme else KackaLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = KackaTypography,
        shapes = KackaShapes,
        content = content
    )
}
