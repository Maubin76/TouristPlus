package com.touristplus.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest
import com.touristplus.app.data.CountryInfo
import com.touristplus.app.data.Tip
import com.touristplus.app.data.TipCategory
import com.touristplus.app.ui.components.AppTab
import com.touristplus.app.ui.components.TouristBottomBar
import com.touristplus.app.ui.theme.Tourist
import com.touristplus.app.ui.theme.TouristPlusTheme
import com.touristplus.app.ui.tips.TipDetailContent
import com.touristplus.app.ui.tips.TipSection
import com.touristplus.app.ui.tips.TipsContent

// Captures de l'écran Conseils pratiques (comparées à docs/design/handoff/captures/07-conseils.png)
// et d'une page de détail.

/** Liste « Dans la valise » de la maquette : deux éléments cochés sur trois. */
private val kShotTips = listOf(
	Tip(id = 1, tripId = 1, category = TipCategory.DOCUMENTS, title = "Pièce d’identité valide", done = true, sortOrder = 0),
	Tip(id = 2, tripId = 1, category = TipCategory.DOCUMENTS, title = "Billets de musées enregistrés", done = true, sortOrder = 1),
	Tip(id = 3, tripId = 1, category = TipCategory.OTHER, title = "Carte Viva Viagem à charger", done = false, sortOrder = 2),
)

/** Pays de la maquette. */
private val kShotCountry: CountryInfo
	get() = CountryInfo.forCode("PT") ?: CountryInfo.kUnknown

/**
 * Écran Conseils pratiques de la maquette, au-dessus de la barre du bas (thème clair ou sombre selon [inDark]).
 */
@Composable
private fun TipsShotContent(inDark: Boolean) {
	TouristPlusTheme(inDark = inDark) {
		Column(Modifier.fillMaxSize().background(Tourist.colors.background)) {
			TipsContent(
				inPlaceLine = "Lisbonne · Portugal",
				inCountry = kShotCountry,
				inTips = kShotTips,
				onOpenSection = {},
				onToggleTip = {},
				onSaveTip = {},
				onDeleteTip = {},
				modifier = Modifier.weight(1f),
			)
			TouristBottomBar(AppTab.TIPS, onSelect = {})
		}
	}
}

/** Conseils pratiques, thème clair (référence : 07-conseils.png). */
@PreviewTest
@Preview(widthDp = 390, heightDp = 844)
@Composable
fun TipsShot() {
	TipsShotContent(inDark = false)
}

/** Conseils pratiques, thème sombre « bleu nuit ». */
@PreviewTest
@Preview(widthDp = 390, heightDp = 844)
@Composable
fun TipsDarkShot() {
	TipsShotContent(inDark = true)
}

/** Page de détail « Sécurité & santé » pour Lisbonne. */
@PreviewTest
@Preview(widthDp = 390, heightDp = 844)
@Composable
fun TipDetailShot() {
	TouristPlusTheme(inDark = false) {
		Column(Modifier.fillMaxSize().background(Tourist.colors.background)) {
			TipDetailContent(
				inSection = TipSection.SAFETY,
				inPlaceLine = "Lisbonne · Portugal",
				inCountry = kShotCountry,
				onBack = {},
				modifier = Modifier.weight(1f),
			)
			TouristBottomBar(AppTab.TIPS, onSelect = {})
		}
	}
}
