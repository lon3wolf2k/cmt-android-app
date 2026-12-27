package com.cmt.app.ui.theme

import androidx.compose.ui.graphics.Color

// "Mountain": the greens and the orange of the app icon and of corfumountaintrail.com.

// Dark: deep forest greens.
val Forest = Color(0xFF14271E)
val ForestPanel = Color(0xFF1F3A2E)
val ForestTile = Color(0xFF2B4C3D)
val ForestControl = Color(0xFF35604D)
val ForestRidge = Color(0xFF3B6651)
val Snow = Color(0xFFF3F6F0)
val Lichen = Color(0xFFB4C7B9)

// Light (for sunlight): the same layout on pale greens.
val Mist = Color(0xFFF3F7F1)
val MistPanel = Color(0xFFFFFFFF)
val MistTile = Color(0xFFDCE7DB)
val MistTileHigh = Color(0xFFCDDCCD)
val MistRidge = Color(0xFFB4CDB9)
val Moss = Color(0xFF4A6153)

/** Text on light panels and on the orange accent. */
val Ink = Forest

/** The single accent: the route ahead, live values and the main action. */
val Orange = Color(0xFFF58220)
/** Orange as text: lighter on dark green, darker on white, so both pass 4.5:1. */
val OrangeOnDark = Color(0xFFFF9A45)
val OrangeOnLight = Color(0xFFA44607)

/** Warnings (off route, postponed): yellow, so they are not mistaken for the accent. */
val WarnOnDark = Color(0xFFFFD54F)
val WarnOnLight = Color(0xFF7A5200)

/** SOS stays red everywhere, distinct from the accent. */
val SosRed = Color(0xFFD92B21)

val TorchYellow = Color(0xFFFFD54F)
