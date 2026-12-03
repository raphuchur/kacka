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
    primary = HopAmberDeep,
    onPrimary = Color.White,
    primaryContainer = HopAmberContainer,
    onPrimaryContainer = Color(0xFF291C07),
    secondary = MeadowGreen,
    onSecondary = Color.White,
    secondaryContainer = MeadowGreenContainer,
    onSecondaryContainer = Color(0xFF1B2E0D),
    tertiary = CoralPop,
    onTertiary = Color.White,
    tertiaryContainer = CoralContainer,
    onTertiaryContainer = Color(0xFF3B0A19),
    background = CreamCanvas,
    onBackground = EspressoInk,
    surface = PureWhiteCard,
    onSurface = EspressoInk,
    surfaceVariant = CreamSurfaceVariant,
    onSurfaceVariant = MutedInk,
    outline = SubtleOutline,
    outlineVariant = Color(0xFFDAD0C3),
    error = Color(0xFFDC2626),
    onError = Color.White
)

private val KackaDarkColorScheme = darkColorScheme(
    primary = HopAmber,
    onPrimary = Color(0xFF291C07),
    primaryContainer = Color(0xFF4A3306),
    onPrimaryContainer = HopAmberContainer,
    secondary = Color(0xFF8CC85B),
    onSecondary = Color(0xFF142407),
    secondaryContainer = Color(0xFF243518),
    onSecondaryContainer = MeadowGreenContainer,
    tertiary = Color(0xFFFF85A1),
    onTertiary = Color(0xFF3E0A19),
    tertiaryContainer = Color(0xFF4E1729),
    onTertiaryContainer = CoralContainer,
    background = DarkEspressoCanvas,
    onBackground = DarkCreamText,
    surface = DarkEspressoSurface,
    onSurface = DarkCreamText,
    surfaceVariant = DarkEspressoSurfaceHigh,
    onSurfaceVariant = DarkMutedText,
    outline = DarkOutline,
    outlineVariant = Color(0xFF3D342E),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A)
)

val KackaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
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
