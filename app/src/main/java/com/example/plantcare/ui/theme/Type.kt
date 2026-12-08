package com.example.plantcare.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/** The base Material typography (left at defaults). The app's own styles are in [PlantText]. */
val Typography = Typography()

/**
 * The text styles taken from index.css, one per CSS rule. System font for now; DM Sans and Manrope
 * can be swapped in later.
 */
object PlantText {
    val Eyebrow = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.16.em, color = TextEyebrow)
    val PageTitle = TextStyle(fontSize = 34.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.04).em, color = TitleGreen)
    val Subtitle = TextStyle(fontSize = 15.sp, color = TextSubtitle)
    val SectionTitle = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold, color = SectionGreen)
    val Button = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold)
    val TipTitle = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = com.example.plantcare.ui.theme.TipTitle)
    val TipBody = TextStyle(fontSize = 11.sp, color = com.example.plantcare.ui.theme.TipBody)
    val CardName = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = CardNameGreen)
    val CardLocation = TextStyle(fontSize = 11.sp, color = TextMuted)
    val StatLabel = TextStyle(fontSize = 10.sp, color = TextMuted)
    val StatValue = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CardNameGreen)
    val ReadingLabel = TextStyle(fontSize = 11.sp, color = TextLabel)
    val ReadingValue = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold, color = HeadingGreen)
    val PreferenceTitle = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold, color = HeadingGreen)
    val PreferenceDesc = TextStyle(fontSize = 12.sp, color = TextDesc)
    val PreferenceValue = TextStyle(fontSize = 27.sp, fontWeight = FontWeight.Bold, color = PrimaryDark)
    val RangeLabel = TextStyle(fontSize = 10.sp, color = TextRange)
    val Note = TextStyle(fontSize = 11.sp, color = TextNote)
}