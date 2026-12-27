package com.cmt.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.cmt.app.R

// Sofia Sans (SIL Open Font License, see assets/licenses), bundled so that every phone
// shows the same letters, in Greek too, without internet.

/** Headings and big numbers. */
val Condensed = FontFamily(Font(R.font.sofia_sans_extra_condensed_extrabold, FontWeight.ExtraBold))

/** Everything else. */
val Body = FontFamily(
    Font(R.font.sofia_sans_regular, FontWeight.Normal),
    Font(R.font.sofia_sans_semibold, FontWeight.SemiBold),
    Font(R.font.sofia_sans_bold, FontWeight.Bold),
)

private fun heading(size: Int, line: Int) =
    TextStyle(fontFamily = Condensed, fontWeight = FontWeight.ExtraBold, fontSize = size.sp, lineHeight = line.sp)

private fun TextStyle.body(size: Int, line: Int, weight: FontWeight? = fontWeight) =
    copy(fontFamily = Body, fontSize = size.sp, lineHeight = line.sp, fontWeight = weight, letterSpacing = 0.sp)

private val base = Typography()

val Typography = Typography(
    displayLarge = heading(64, 64),
    displayMedium = heading(52, 54),
    displaySmall = heading(44, 48),
    headlineLarge = heading(40, 42),
    headlineMedium = heading(32, 34),
    headlineSmall = heading(28, 32),
    titleLarge = heading(26, 28),
    titleMedium = base.titleMedium.body(18, 24, FontWeight.Bold),
    titleSmall = base.titleSmall.body(16, 20, FontWeight.Bold),
    bodyLarge = base.bodyLarge.body(17, 24),
    bodyMedium = base.bodyMedium.body(16, 21),
    bodySmall = base.bodySmall.body(14, 19),
    labelLarge = base.labelLarge.body(16, 20, FontWeight.Bold),
    labelMedium = base.labelMedium.body(14, 18, FontWeight.SemiBold),
    labelSmall = base.labelSmall.body(13, 17, FontWeight.SemiBold),
)

/** Big readout numbers (km, D+, finish time). */
val Numeral = TextStyle(fontFamily = Condensed, fontWeight = FontWeight.ExtraBold)
