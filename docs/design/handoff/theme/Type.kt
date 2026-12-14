package com.example.touristplus.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.touristplus.R

// Polices à placer dans res/font/ (Google Fonts, licence OFL)
val Fraunces = FontFamily(
    Font(R.font.fraunces_semibold, FontWeight.SemiBold),
    Font(R.font.fraunces_bold, FontWeight.Bold),
)

val PlusJakartaSans = FontFamily(
    Font(R.font.plus_jakarta_sans_regular, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans_medium, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans_semibold, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans_bold, FontWeight.Bold),
    Font(R.font.plus_jakarta_sans_extrabold, FontWeight.ExtraBold),
)

private fun serif(size: Int, line: Int) = TextStyle(
    fontFamily = Fraunces,
    fontWeight = FontWeight.Bold,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = (-0.4).sp,
)

private fun sans(size: Float, line: Int, weight: FontWeight, tracking: Float = 0f) = TextStyle(
    fontFamily = PlusJakartaSans,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = tracking.sp,
)

val TouristTypography = Typography(
    headlineLarge = serif(30, 38),   // « Mes voyages »
    headlineMedium = serif(28, 34),  // titre de ville, « Conseils pratiques »
    headlineSmall = serif(26, 32),   // nom d'un lieu
    titleLarge = serif(20, 26),      // barre supérieure, panneau de carte
    titleMedium = serif(18, 24),     // titres de section
    titleSmall = sans(15f, 20, FontWeight.Bold),      // titre de carte / d'étape
    bodyLarge = sans(16f, 22, FontWeight.Medium),     // texte de champ
    bodyMedium = sans(14f, 20, FontWeight.Normal),
    bodySmall = sans(13f, 18, FontWeight.Normal),
    labelLarge = sans(15f, 20, FontWeight.Bold),      // boutons
    labelMedium = sans(12f, 16, FontWeight.SemiBold), // barre du bas
    labelSmall = sans(11f, 14, FontWeight.Bold, 0.2f), // badges
)
