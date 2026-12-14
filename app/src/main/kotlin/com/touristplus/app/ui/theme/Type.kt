package com.touristplus.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.touristplus.app.R

/** Fraunces : titres à empattements (Google Fonts, licence OFL). */
val kFraunces = FontFamily(
	Font(R.font.fraunces_semibold, FontWeight.SemiBold),
	Font(R.font.fraunces_bold, FontWeight.Bold),
)

/** Plus Jakarta Sans : interface (Google Fonts, licence OFL). */
val kPlusJakartaSans = FontFamily(
	Font(R.font.plus_jakarta_sans_regular, FontWeight.Normal),
	Font(R.font.plus_jakarta_sans_medium, FontWeight.Medium),
	Font(R.font.plus_jakarta_sans_semibold, FontWeight.SemiBold),
	Font(R.font.plus_jakarta_sans_bold, FontWeight.Bold),
	Font(R.font.plus_jakarta_sans_extrabold, FontWeight.ExtraBold),
)

/**
 * Style à empattements (Fraunces gras) de [inSize] sp sur [inLine] sp.
 */
private fun serif(inSize: Int, inLine: Int) = TextStyle(
	fontFamily = kFraunces,
	fontWeight = FontWeight.Bold,
	fontSize = inSize.sp,
	lineHeight = inLine.sp,
	letterSpacing = (-0.4).sp,
)

/**
 * Style sans empattements (Plus Jakarta Sans) de [inSize] sp sur [inLine] sp, graisse [inWeight].
 */
private fun sans(inSize: Float, inLine: Int, inWeight: FontWeight, inTracking: Float = 0f) = TextStyle(
	fontFamily = kPlusJakartaSans,
	fontWeight = inWeight,
	fontSize = inSize.sp,
	lineHeight = inLine.sp,
	letterSpacing = inTracking.sp,
)

/** Échelle typographique du dossier de passation (section 3). */
val kTouristTypography = Typography(
	headlineLarge = serif(30, 38),
	headlineMedium = serif(28, 34),
	headlineSmall = serif(26, 32),
	titleLarge = serif(20, 26),
	titleMedium = serif(18, 24),
	titleSmall = sans(15f, 20, FontWeight.Bold),
	bodyLarge = sans(16f, 22, FontWeight.Medium),
	bodyMedium = sans(14f, 20, FontWeight.Normal),
	bodySmall = sans(13f, 18, FontWeight.Normal),
	labelLarge = sans(15f, 20, FontWeight.Bold),
	labelMedium = sans(12f, 16, FontWeight.SemiBold),
	labelSmall = sans(11f, 14, FontWeight.Bold, 0.2f),
)
