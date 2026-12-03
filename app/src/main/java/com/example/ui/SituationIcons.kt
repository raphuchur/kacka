package com.example.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.SportsBar
import androidx.compose.ui.graphics.vector.ImageVector

data class SituationIconSpec(
    val key: String,
    val label: String,
    val icon: ImageVector
)

val SituationIconCatalog: List<SituationIconSpec> = listOf(
    SituationIconSpec("dog", "Hund", Icons.Rounded.Pets),
    SituationIconSpec("beer", "Bier", Icons.Rounded.SportsBar),
    SituationIconSpec("coffee", "Kaffee", Icons.Rounded.LocalCafe),
    SituationIconSpec("location", "Treffpunkt", Icons.Rounded.LocationOn),
    SituationIconSpec("car", "Unterwegs", Icons.Rounded.DirectionsCar),
    SituationIconSpec("home", "Zuhause", Icons.Rounded.Home),
    SituationIconSpec("group", "Freunde", Icons.Rounded.Group),
    SituationIconSpec("alert", "Ping", Icons.Rounded.NotificationsActive)
)

fun situationIconForKey(key: String): SituationIconSpec =
    SituationIconCatalog.firstOrNull { it.key == key } ?: SituationIconCatalog.last()
