package com.cmt.app.ui.theme

import androidx.compose.ui.graphics.Color

// Dark: near-black ground, tonal panels without borders, bone-white text and one lime accent.
val Night = Color(0xFF0B0D0C)
val Panel = Color(0xFF17191A)
val PanelHigh = Color(0xFF222526)
val PanelHighest = Color(0xFF2C3031)
val Bone = Color(0xFFEDEBE4)
val Fog = Color(0xFF9EA39F)
val FogLine = Color(0xFF3A3F3D)

// Light (for sunlight): the same layout on pale panels.
val Paper = Color(0xFFF3F3EE)
val PaperPanel = Color(0xFFFFFFFF)
val PaperHigh = Color(0xFFE6E8E1)
val PaperHighest = Color(0xFFD9DCD3)
val Ink = Color(0xFF111413)
val Muted = Color(0xFF5B615D)
val Line = Color(0xFFCDD1CA)

/** The single accent: live values, the route still ahead and the main action. */
val Lime = Color(0xFFC6F24E)
/** Lime is unreadable as text on white, so light mode uses this olive for accent text. */
val Olive = Color(0xFF4A6B00)

/** Warnings (off route, postponed). Kept apart from the lime accent and the SOS red. */
val Amber = Color(0xFFF2A33A)
val AmberDark = Color(0xFF9A5200)

/** SOS stays red everywhere, distinct from the accent. */
val SosRed = Color(0xFFE5352B)

val GpsBlue = Color(0xFF1A73E8)
