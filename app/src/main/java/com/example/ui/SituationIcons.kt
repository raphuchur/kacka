package com.example.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.SportsBar
import androidx.compose.material.icons.rounded.Wc
import androidx.compose.ui.graphics.vector.ImageVector

data class SituationIconSpec(
    val key: String,
    val label: String,
    val emoji: String,
    val icon: ImageVector
)

val SituationIconCatalog: List<SituationIconSpec> = listOf(
    SituationIconSpec("dog", "Hund", "\uD83D\uDC15", Icons.Rounded.Pets),
    SituationIconSpec("poop", "Häufchen", "\uD83D\uDCA9", Icons.Rounded.Wc),
    SituationIconSpec("beer", "Bier", "\uD83C\uDF7A", Icons.Rounded.SportsBar),
    SituationIconSpec("coffee", "Kaffee", "\u2615", Icons.Rounded.LocalCafe),
    SituationIconSpec("location", "Treffpunkt", "\uD83D\uDCCD", Icons.Rounded.LocationOn),
    SituationIconSpec("car", "Unterwegs", "\uD83D\uDE97", Icons.Rounded.DirectionsCar),
    SituationIconSpec("home", "Zuhause", "\uD83C\uDFE0", Icons.Rounded.Home),
    SituationIconSpec("party", "Feiern", "\uD83C\uDF89", Icons.Rounded.Celebration),
    SituationIconSpec("group", "Freunde", "\uD83D\uDC65", Icons.Rounded.Group),
    SituationIconSpec("alert", "Ping", "\uD83D\uDD14", Icons.Rounded.NotificationsActive)
)

fun situationIconForKey(key: String): SituationIconSpec =
    SituationIconCatalog.firstOrNull { it.key == key } ?: SituationIconCatalog.last()
