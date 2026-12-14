package com.cmt.app.ui.theme

import android.graphics.Typeface
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/**
 * Condensed grotesque for big numbers and headings. "sans-serif-condensed" is Roboto
 * Condensed on stock Android; where a phone lacks it, Android falls back to its normal sans.
 */
val Condensed: FontFamily = FontFamily(Typeface.create("sans-serif-condensed", Typeface.NORMAL))

private val base = Typography()

val Typography = base.copy(
    displayLarge = base.displayLarge.copy(fontFamily = Condensed, fontWeight = FontWeight.ExtraBold),
    displayMedium = base.displayMedium.copy(fontFamily = Condensed, fontWeight = FontWeight.ExtraBold),
    displaySmall = base.displaySmall.copy(fontFamily = Condensed, fontWeight = FontWeight.ExtraBold),
    headlineLarge = base.headlineLarge.copy(fontFamily = Condensed, fontWeight = FontWeight.ExtraBold),
    headlineMedium = base.headlineMedium.copy(fontFamily = Condensed, fontWeight = FontWeight.ExtraBold),
    headlineSmall = base.headlineSmall.copy(fontFamily = Condensed, fontWeight = FontWeight.ExtraBold),
    titleLarge = base.titleLarge.copy(fontFamily = Condensed, fontWeight = FontWeight.ExtraBold),
)

/** Big readout numbers (km, D+, finish time). */
val Numeral = TextStyle(fontFamily = Condensed, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.01).em)

/** Small spaced capitals above a value ("ΑΠΟΣΤΑΣΗ"). */
val Eyebrow = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.1.em)
