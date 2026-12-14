package com.touristplus.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

/** Marge gauche et droite des écrans. */
val kScreenPadding = 20.dp

/** Schéma Material clair du dossier de passation. */
private val kLightScheme = lightColorScheme(
	primary = kBrandStrong,
	onPrimary = Color.White,
	primaryContainer = kBrandTint,
	onPrimaryContainer = kBrandStrong,
	secondary = kBrand,
	onSecondary = Color.White,
	secondaryContainer = kBrandTint2,
	onSecondaryContainer = kInk,
	tertiary = kTramYellow,
	onTertiary = kInk,
	background = kBackground,
	onBackground = kInk,
	surface = kSurface,
	onSurface = kInk,
	surfaceVariant = kBackground,
	onSurfaceVariant = kMuted,
	surfaceContainerLowest = kSurface,
	surfaceContainerLow = kSurface,
	surfaceContainer = kSurface,
	surfaceContainerHigh = kSurface,
	surfaceContainerHighest = kBackground,
	outline = kBorder,
	outlineVariant = kDivider,
)

/** Schéma Material sombre « bleu nuit » (esquisse de la section 10 du dossier). */
private val kDarkScheme = darkColorScheme(
	primary = kNightBrandStrong,
	onPrimary = kNightBackground,
	primaryContainer = kNightBrandTint,
	onPrimaryContainer = kNightBrandStrong,
	secondary = kBrand,
	onSecondary = Color.White,
	secondaryContainer = kNightBrandTint,
	onSecondaryContainer = kNightInk,
	tertiary = kTramYellow,
	onTertiary = kInk,
	background = kNightBackground,
	onBackground = kNightInk,
	surface = kNightSurface,
	onSurface = kNightInk,
	surfaceVariant = kNightBackground,
	onSurfaceVariant = kNightMuted,
	surfaceContainerLowest = kNightSurface,
	surfaceContainerLow = kNightSurface,
	surfaceContainer = kNightSurface,
	surfaceContainerHigh = kNightSurface,
	surfaceContainerHighest = kNightBackground,
	outline = kNightBorder,
	outlineVariant = kNightBorder,
)

/**
 * Couleurs propres à TouristPlus, dans le thème courant (clair ou « bleu nuit »).
 *
 * @property background fond « pierre » des écrans.
 * @property surface cartes, barre du bas, champs.
 * @property border bordures de champs et de puces.
 * @property divider séparateurs dans les listes.
 * @property ink texte principal.
 * @property muted texte secondaire, icônes inactives.
 * @property brand bleu de marque pour les surfaces et graphismes (pas de petit texte blanc dessus).
 * @property brandStrong bleu pour le texte, les boutons pleins, les liens, l'onglet actif.
 * @property brandStrongPressed état pressé de [brandStrong].
 * @property onBrandStrong texte et icônes sur [brandStrong].
 * @property brandTint fonds teintés (boutons secondaires, pastilles).
 * @property brandTint2 teinte plus soutenue.
 * @property brandHill colline de l'illustration par défaut.
 * @property sun soleil de l'illustration par défaut.
 * @property heroWatermark icône en filigrane de l'en-tête de fiche lieu.
 * @property ticketBg fond du badge et des vignettes de billet.
 * @property ticketFg texte et icône des billets.
 * @property ticketViewerBg fond de la visionneuse de billet.
 * @property dashedBorder bordure pointillée du bouton « Joindre ».
 * @property tagEyelet œillet des étiquettes de jour non choisies.
 * @property sheetHandle poignée des panneaux.
 * @property mapLand terre de la carte stylisée.
 * @property mapPark parcs de la carte stylisée.
 * @property mapWater eau de la carte stylisée.
 */
@Immutable
data class TouristColors(
	val background: Color,
	val surface: Color,
	val border: Color,
	val divider: Color,
	val ink: Color,
	val muted: Color,
	val brand: Color,
	val brandStrong: Color,
	val brandStrongPressed: Color,
	val onBrandStrong: Color,
	val brandTint: Color,
	val brandTint2: Color,
	val brandHill: Color,
	val sun: Color,
	val heroWatermark: Color,
	val ticketBg: Color,
	val ticketFg: Color,
	val ticketViewerBg: Color,
	val dashedBorder: Color,
	val tagEyelet: Color,
	val sheetHandle: Color,
	val mapLand: Color,
	val mapPark: Color,
	val mapWater: Color,
)

/** Couleurs claires (maquettes). */
private val kLightColors = TouristColors(
	background = kBackground,
	surface = kSurface,
	border = kBorder,
	divider = kDivider,
	ink = kInk,
	muted = kMuted,
	brand = kBrand,
	brandStrong = kBrandStrong,
	brandStrongPressed = kBrandStrongPressed,
	onBrandStrong = Color.White,
	brandTint = kBrandTint,
	brandTint2 = kBrandTint2,
	brandHill = kBrandHill,
	sun = kSun,
	heroWatermark = kHeroWatermark,
	ticketBg = kTicketBg,
	ticketFg = kTicketFg,
	ticketViewerBg = kTicketViewerBg,
	dashedBorder = kDashedBorder,
	tagEyelet = kTagEyelet,
	sheetHandle = kSheetHandle,
	mapLand = kMapLand,
	mapPark = kMapPark,
	mapWater = kMapWater,
)

/** Couleurs sombres « bleu nuit ». */
private val kDarkColors = TouristColors(
	background = kNightBackground,
	surface = kNightSurface,
	border = kNightBorder,
	divider = kNightBorder,
	ink = kNightInk,
	muted = kNightMuted,
	brand = kBrand,
	brandStrong = kNightBrandStrong,
	brandStrongPressed = kBrandTint2,
	onBrandStrong = kNightBackground,
	brandTint = kNightBrandTint,
	brandTint2 = Color(0xFF34496A),
	brandHill = kBrandHill,
	sun = kSun,
	heroWatermark = kHeroWatermark,
	ticketBg = Color(0xFF4A2F1C),
	ticketFg = Color(0xFFF6C9A4),
	ticketViewerBg = Color(0xFF0D121A),
	dashedBorder = Color(0xFF4B6386),
	tagEyelet = Color(0xFF4A5466),
	sheetHandle = Color(0xFF3A4556),
	mapLand = Color(0xFF1A212C),
	mapPark = Color(0xFF1E3326),
	mapWater = Color(0xFF16303A),
)

/**
 * Accent de la destination du voyage courant (jaune tram par défaut).
 *
 * @property color couleur d'accent (étiquette « Cap sur… », jour choisi, station en cours, vignette).
 * @property onColor texte et icônes posés sur [color] (Ink sur un accent clair, blanc sur un accent foncé).
 * @property onColorSubtle texte discret sur [color].
 * @property ring œillet ou anneau sur [color].
 */
@Immutable
data class TripAccent(
	val color: Color = kTramYellow,
	val onColor: Color = kInk,
	val onColorSubtle: Color = kTramYellowOnSubtle,
	val ring: Color = kTramYellowRing,
)

/** Couleurs courantes. */
val LocalTouristColors = staticCompositionLocalOf { kLightColors }

/** Accent du voyage courant. */
val LocalTripAccent = staticCompositionLocalOf { TripAccent() }

/** Accents proposés pour les destinations (ARGB), le premier étant le jaune tram par défaut. */
val kCityAccents: List<Long> = listOf(0xFFF4C430, 0xFF9B4A3A, 0xFFB5532F, 0xFF2E7D6B, 0xFF7A4E9C, 0xFF3F6A98)

/**
 * Accent de destination de la couleur [inArgb] : texte Ink sur un accent clair, blanc sur un accent foncé.
 */
fun tripAccentOf(inArgb: Long): TripAccent {
	val vColor = Color(inArgb.toInt())
	if (inArgb == 0xFFF4C430) return TripAccent()
	val vLight = vColor.luminance() > 0.45f
	return TripAccent(
		color = vColor,
		onColor = if (vLight) kInk else Color.White,
		onColorSubtle = if (vLight) kInk.copy(alpha = 0.8f) else Color.White.copy(alpha = 0.85f),
		ring = if (vLight) vColor.copy(red = vColor.red * 0.75f, green = vColor.green * 0.75f, blue = vColor.blue * 0.75f) else Color.White.copy(alpha = 0.7f),
	)
}

/**
 * Accès court aux couleurs de TouristPlus et à l'accent du voyage courant.
 */
object Tourist {
	/** Couleurs courantes. */
	val colors: TouristColors
		@Composable
		@ReadOnlyComposable
		get() = LocalTouristColors.current

	/** Accent du voyage courant. */
	val accent: TripAccent
		@Composable
		@ReadOnlyComposable
		get() = LocalTripAccent.current
}

/**
 * Thème de TouristPlus : clair (maquettes) ou « bleu nuit » selon le téléphone. Pas de couleur
 * dynamique : l'identité reste la même partout.
 */
@Composable
fun TouristPlusTheme(
	inDark: Boolean = isSystemInDarkTheme(),
	inContent: @Composable () -> Unit,
) {
	CompositionLocalProvider(LocalTouristColors provides if (inDark) kDarkColors else kLightColors) {
		MaterialTheme(
			colorScheme = if (inDark) kDarkScheme else kLightScheme,
			typography = kTouristTypography,
			shapes = kTouristShapes,
			content = inContent,
		)
	}
}

/**
 * Applique l'accent de destination [inAccent] au contenu (écrans d'un voyage).
 */
@Composable
fun ProvideTripAccent(
	inAccent: TripAccent,
	inContent: @Composable () -> Unit,
) {
	CompositionLocalProvider(LocalTripAccent provides inAccent, content = inContent)
}
