package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Core Neo-Pop Warm Cream & Espresso Ink Palette
val CreamCanvas = Color(0xFFFFF8EE)
val CreamSurfaceVariant = Color(0xFFF6ECDD)
val PureWhiteCard = Color(0xFFFFFFFF)
val EspressoInk = Color(0xFF1E1B18)
val MutedInk = Color(0xFF5A524B)
val SubtleOutline = Color(0xFF2B2520)

// Primary & Secondary Brand Accents
val HopAmber = Color(0xFFF59E0B)
val HopAmberDeep = Color(0xFFB45309)
val HopAmberContainer = Color(0xFFFEF3C7)
val MeadowGreen = Color(0xFF4F772D)
val MeadowGreenContainer = Color(0xFFE9F5DB)
val ChestnutBrown = Color(0xFF6D4C41)
val CoralPop = Color(0xFFEF476F)
val CoralContainer = Color(0xFFFFE4EC)
val CobaltPop = Color(0xFF2563EB)
val CobaltContainer = Color(0xFFDBEAFE)
val TealPop = Color(0xFF0D9488)
val TealContainer = Color(0xFFCCFBF1)
val BerryPop = Color(0xFF9333EA)
val BerryContainer = Color(0xFFF3E8FF)

// Dark Mode Tokens
val DarkEspressoCanvas = Color(0xFF191614)
val DarkEspressoSurface = Color(0xFF25201D)
val DarkEspressoSurfaceHigh = Color(0xFF332C27)
val DarkCreamText = Color(0xFFFAF3E8)
val DarkMutedText = Color(0xFFC5B9AD)
val DarkOutline = Color(0xFF564B43)

data class TileColorSpec(
    val key: String,
    val label: String,
    val containerLight: Color,
    val containerDark: Color,
    val accent: Color,
    val onAccent: Color,
    val onContainerLight: Color,
    val onContainerDark: Color
)

val SituationColorPalette: List<TileColorSpec> = listOf(
    TileColorSpec(
        key = "meadow",
        label = "Wiesengrün",
        containerLight = MeadowGreenContainer,
        containerDark = Color(0xFF243518),
        accent = MeadowGreen,
        onAccent = Color.White,
        onContainerLight = Color(0xFF1B2E0D),
        onContainerDark = Color(0xFFDDF2C2)
    ),
    TileColorSpec(
        key = "amber",
        label = "Hopfengold",
        containerLight = HopAmberContainer,
        containerDark = Color(0xFF3D2A06),
        accent = HopAmber,
        onAccent = Color(0xFF291C07),
        onContainerLight = Color(0xFF291C07),
        onContainerDark = Color(0xFFFFE8A3)
    ),
    TileColorSpec(
        key = "coral",
        label = "Koralle",
        containerLight = CoralContainer,
        containerDark = Color(0xFF3E1522),
        accent = CoralPop,
        onAccent = Color.White,
        onContainerLight = Color(0xFF3B0A19),
        onContainerDark = Color(0xFFFFD1DF)
    ),
    TileColorSpec(
        key = "cobalt",
        label = "Kobalt",
        containerLight = CobaltContainer,
        containerDark = Color(0xFF15284A),
        accent = CobaltPop,
        onAccent = Color.White,
        onContainerLight = Color(0xFF0E2148),
        onContainerDark = Color(0xFFD0E3FF)
    ),
    TileColorSpec(
        key = "teal",
        label = "Türkis",
        containerLight = TealContainer,
        containerDark = Color(0xFF113532),
        accent = TealPop,
        onAccent = Color.White,
        onContainerLight = Color(0xFF0A2E2B),
        onContainerDark = Color(0xFFBDF5EE)
    ),
    TileColorSpec(
        key = "berry",
        label = "Beere",
        containerLight = BerryContainer,
        containerDark = Color(0xFF2F1747),
        accent = BerryPop,
        onAccent = Color.White,
        onContainerLight = Color(0xFF2B0D47),
        onContainerDark = Color(0xFFE9D5FF)
    )
)

fun tileColorForKey(key: String): TileColorSpec =
    SituationColorPalette.firstOrNull { it.key == key } ?: SituationColorPalette.first()
