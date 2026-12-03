package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Calm, Refined Light Palette (Warm Stone & Crisp White)
val StoneCanvas = Color(0xFFF6F5F2)
val StoneSurfaceVariant = Color(0xFFECEAE4)
val CrispWhiteCard = Color(0xFFFFFFFF)
val CharcoalInk = Color(0xFF1C1B19)
val SlateMutedInk = Color(0xFF63605B)
val HairlineOutline = Color(0xFFE0DDD6)
val StrongOutline = Color(0xFFC9C4BA)

// Subtle, Modern Accent Colors
val WarmAmber = Color(0xFFD97706)
val WarmAmberTint = Color(0xFFFEF3C7)
val SageGreen = Color(0xFF3F6B35)
val SageGreenTint = Color(0xFFEAF3E6)
val TerracottaEarth = Color(0xFF9A4E33)
val TerracottaTint = Color(0xFFF8EAE4)
val SlateBlue = Color(0xFF2D5DA1)
val SlateBlueTint = Color(0xFFE8F0FA)
val DeepTeal = Color(0xFF147A74)
val DeepTealTint = Color(0xFFE4F4F2)
val PlumAccent = Color(0xFF7A4495)
val PlumTint = Color(0xFFF3EAF8)

// Calm Dark Mode Palette
val DarkStoneCanvas = Color(0xFF141413)
val DarkStoneSurface = Color(0xFF1F1E1C)
val DarkStoneSurfaceHigh = Color(0xFF2B2926)
val DarkInkText = Color(0xFFF4F2ED)
val DarkMutedInk = Color(0xFFA8A39B)
val DarkHairline = Color(0xFF34312D)

data class TileColorSpec(
    val key: String,
    val label: String,
    val badgeBgLight: Color,
    val badgeBgDark: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSoftLight: Color,
    val accentSoftDark: Color
)

val SituationColorPalette: List<TileColorSpec> = listOf(
    TileColorSpec(
        key = "meadow",
        label = "Salbei",
        badgeBgLight = SageGreenTint,
        badgeBgDark = Color(0xFF23331F),
        accent = SageGreen,
        onAccent = Color.White,
        accentSoftLight = Color(0xFF2B4D24),
        accentSoftDark = Color(0xFFB5DDA8)
    ),
    TileColorSpec(
        key = "earth",
        label = "Terrakotta",
        badgeBgLight = TerracottaTint,
        badgeBgDark = Color(0xFF38221B),
        accent = TerracottaEarth,
        onAccent = Color.White,
        accentSoftLight = Color(0xFF743620),
        accentSoftDark = Color(0xFFF0BCA9)
    ),
    TileColorSpec(
        key = "amber",
        label = "Bernstein",
        badgeBgLight = WarmAmberTint,
        badgeBgDark = Color(0xFF382A0E),
        accent = WarmAmber,
        onAccent = Color.White,
        accentSoftLight = Color(0xFF92400E),
        accentSoftDark = Color(0xFFFCD34D)
    ),
    TileColorSpec(
        key = "cobalt",
        label = "Schieferblau",
        badgeBgLight = SlateBlueTint,
        badgeBgDark = Color(0xFF1B2B42),
        accent = SlateBlue,
        onAccent = Color.White,
        accentSoftLight = Color(0xFF1E447A),
        accentSoftDark = Color(0xFFB3CEF5)
    ),
    TileColorSpec(
        key = "teal",
        label = "Petrol",
        badgeBgLight = DeepTealTint,
        badgeBgDark = Color(0xFF153230),
        accent = DeepTeal,
        onAccent = Color.White,
        accentSoftLight = Color(0xFF0E5C57),
        accentSoftDark = Color(0xFFA6E3DE)
    ),
    TileColorSpec(
        key = "berry",
        label = "Pflaume",
        badgeBgLight = PlumTint,
        badgeBgDark = Color(0xFF2E1E38),
        accent = PlumAccent,
        onAccent = Color.White,
        accentSoftLight = Color(0xFF5D2F75),
        accentSoftDark = Color(0xFFDABCEB)
    )
)

fun tileColorForKey(key: String): TileColorSpec {
    // Backwards compatibility with earlier "coral" key
    val resolvedKey = if (key == "coral") "earth" else key
    return SituationColorPalette.firstOrNull { it.key == resolvedKey } ?: SituationColorPalette.first()
}
