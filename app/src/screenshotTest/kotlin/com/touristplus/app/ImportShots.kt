package com.touristplus.app

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest
import com.touristplus.app.domain.TripJson
import com.touristplus.app.ui.theme.TouristPlusTheme
import com.touristplus.app.ui.trips.TripImportContent

/**
 * Écran d'import avec le texte [inText] (vérifié comme dans l'application).
 */
@Composable
private fun ImportShot(inText: String) {
	TouristPlusTheme(inDark = false) {
		TripImportContent(
			inText = inText,
			inResult = inText.takeIf { it.isNotBlank() }?.let { TripJson.parse(it) },
			inImporting = false,
			inCopied = false,
			onBack = {},
			onTextChange = {},
			onPickFile = {},
			onPaste = {},
			onCopyExample = {},
			onUseExample = {},
			onImport = {},
		)
	}
}

/** Import, avant de coller un fichier. */
@PreviewTest
@Preview(widthDp = 390, heightDp = 844)
@Composable
fun ImportEmptyShot() {
	ImportShot("")
}

/** Import de l'exemple : prêt à importer. */
@PreviewTest
@Preview(widthDp = 390, heightDp = 844)
@Composable
fun ImportValidShot() {
	ImportShot(TripJson.kExample)
}

/** Import d'un fichier avec des erreurs. */
@PreviewTest
@Preview(widthDp = 390, heightDp = 844)
@Composable
fun ImportErrorsShot() {
	ImportShot(
		"""
		{
		  "format": "touristplus-voyage",
		  "version": 1,
		  "voyage": { "ville": "Rome", "debut": "2027-05-01", "fin": "2027-05-03" },
		  "etapes": [
		    { "nom": "Colisée", "jour": 1, "heure": "9h", "categorie": "monument" },
		    { "nom": "Vatican", "jour": 5, "categorie": "musée" },
		    { "jour": 2, "heur": "10:00" }
		  ]
		}
		""".trimIndent(),
	)
}
