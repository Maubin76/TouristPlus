package com.touristplus.app.ui.theme

import androidx.compose.ui.graphics.Color

// Couleurs du dossier de passation de Claude Design (docs/design/handoff/theme/Color.kt).

// Marque

/** Bleu de marque, pour les surfaces et graphismes (jamais de petit texte blanc dessus). */
val kBrand = Color(0xFF5784BA)

/** Bleu de marque foncé : boutons, liens, texte bleu, onglet actif. */
val kBrandStrong = Color(0xFF3F6A98)

/** État pressé des éléments [kBrandStrong]. */
val kBrandStrongPressed = Color(0xFF2F527A)

/** Fonds teintés : boutons secondaires, pastilles, pilule de l'onglet actif. */
val kBrandTint = Color(0xFFE6EEF7)

/** Teinte plus soutenue (réserve). */
val kBrandTint2 = Color(0xFFCDDCEE)

/** Colline de l'illustration par défaut du voyage. */
val kBrandHill = Color(0xFF4B78AE)

/** Soleil de l'illustration par défaut du voyage. */
val kSun = Color(0xFFF2C48D)

/** Icône en filigrane de l'en-tête de la fiche lieu. */
val kHeroWatermark = Color(0xFF7A9FCB)

// Accent de destination (par défaut : jaune tram de Lisbonne). Texte toujours en Ink dessus.

/** Jaune tram, accent par défaut d'un voyage. */
val kTramYellow = Color(0xFFF4C430)

/** Texte discret posé sur le jaune tram. */
val kTramYellowOnSubtle = Color(0xFF3D3510)

/** Anneau (œillet) sur le jaune tram. */
val kTramYellowRing = Color(0xFFB8921A)

// Neutres

/** Fond des écrans, « pierre ». */
val kBackground = Color(0xFFF4F3F0)

/** Cartes, barre du bas, champs. */
val kSurface = Color(0xFFFFFFFF)

/** Bordures de champs et de puces, séparateur de la barre du bas. */
val kBorder = Color(0xFFE4E1DA)

/** Séparateurs dans les listes. */
val kDivider = Color(0xFFECEAE5)

/** Bordure pointillée du bouton « Joindre ». */
val kDashedBorder = Color(0xFFA9BCD6)

/** Œillet des étiquettes de jour non choisies. */
val kTagEyelet = Color(0xFFC9C6BE)

/** Poignée des panneaux. */
val kSheetHandle = Color(0xFFD5DCE5)

/** Texte principal. */
val kInk = Color(0xFF141B26)

/** Texte secondaire, icônes inactives. */
val kMuted = Color(0xFF5B6577)

// Billets

/** Fond du badge « Billet » et des vignettes de billet. */
val kTicketBg = Color(0xFFFBEBDD)

/** Texte et icône du badge « Billet ». */
val kTicketFg = Color(0xFF9A4A17)

/** Fond de la visionneuse de billet. */
val kTicketViewerBg = Color(0xFFEAE8E3)

// Exemples d'accents par ville

/** Accent brique (Bruges). */
val kCityBruges = Color(0xFF9B4A3A)

/** Accent terre cuite (Rome). */
val kCityRome = Color(0xFFB5532F)

// Carte stylisée

/** Terre. */
val kMapLand = Color(0xFFEDECE7)

/** Parcs. */
val kMapPark = Color(0xFFDAEADB)

/** Eau. */
val kMapWater = Color(0xFFCFE2E6)

// Thème sombre « bleu nuit », esquissé dans le dossier de passation (section 10).

/** Fond sombre. */
val kNightBackground = Color(0xFF121823)

/** Cartes sombres. */
val kNightSurface = Color(0xFF1D2532)

/** Texte principal sombre. */
val kNightInk = Color(0xFFF2F4F8)

/** Texte secondaire sombre. */
val kNightMuted = Color(0xFFA3AEC0)

/** Bordures sombres. */
val kNightBorder = Color(0xFF2C3646)

/** Bleu de marque lisible sur fond sombre (texte, boutons). */
val kNightBrandStrong = Color(0xFF8FB3DE)

/** Fond teinté bleu sombre. */
val kNightBrandTint = Color(0xFF26364D)
