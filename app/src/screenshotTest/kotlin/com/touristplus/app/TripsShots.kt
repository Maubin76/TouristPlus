package com.touristplus.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.android.tools.screenshot.PreviewTest
import com.touristplus.app.data.Trip
import com.touristplus.app.data.TripKind
import com.touristplus.app.data.TripOverview
import com.touristplus.app.map.SearchResult
import com.touristplus.app.ui.components.AppTab
import com.touristplus.app.ui.components.SheetHandle
import com.touristplus.app.ui.components.TouristBottomBar
import com.touristplus.app.ui.theme.Tourist
import com.touristplus.app.ui.theme.TouristPlusTheme
import com.touristplus.app.ui.trips.TripEditorContent
import com.touristplus.app.ui.trips.TripForm
import com.touristplus.app.ui.trips.TripPhotoSheetContent
import com.touristplus.app.ui.trips.TripsContent
import java.time.LocalDate

/** Aujourd'hui dans les aperçus : lundi 14 décembre 2026, 88 jours avant l'arrivée à Lisbonne. */
private val kToday = LocalDate.of(2026, 12, 14).toEpochDay()

/** Arrivée à Lisbonne : vendredi 12 mars 2027. */
private val kLisbonStart = LocalDate.of(2027, 3, 12).toEpochDay()

/** Week-end à Lisbonne (jaune tram), 12–14 mars 2027. */
private val kLisbon = Trip(
	id = 1,
	name = "Lisbonne",
	city = "Lisbonne",
	kind = TripKind.WEEKEND,
	startEpochDay = kLisbonStart,
	endEpochDay = kLisbonStart + 2,
	country = "Portugal",
	countryCode = "PT",
	accentColor = 0xFFF4C430,
)

/** Journée à Bruges (accent brique), 5 avril 2027. */
private val kBruges = Trip(
	id = 2,
	name = "Bruges",
	city = "Bruges",
	kind = TripKind.DAY,
	startEpochDay = LocalDate.of(2027, 4, 5).toEpochDay(),
	endEpochDay = LocalDate.of(2027, 4, 5).toEpochDay(),
	country = "Belgique",
	countryCode = "BE",
	accentColor = 0xFF9B4A3A,
)

/** Séjour passé à Rome (accent terre cuite), août 2026. */
private val kRome = Trip(
	id = 3,
	name = "Rome",
	city = "Rome",
	kind = TripKind.VACATION,
	startEpochDay = LocalDate.of(2026, 8, 14).toEpochDay(),
	endEpochDay = LocalDate.of(2026, 8, 18).toEpochDay(),
	country = "Italie",
	countryCode = "IT",
	accentColor = 0xFFB5532F,
)

/** Voyages de l'accueil, comme sur la capture 01-mes-voyages. */
private val kTrips = listOf(
	TripOverview(kLisbon, 14, 4),
	TripOverview(kBruges, 5, 1),
	TripOverview(kRome, 9, 3),
)

/**
 * Accueil avec la barre du bas dessinée dessous, comme sur la capture.
 */
@Composable
private fun HomeFrame(inTrips: List<TripOverview>) {
	Column(Modifier.fillMaxSize().background(Tourist.colors.background)) {
		Box(Modifier.fillMaxWidth().weight(1f)) {
			TripsContent(inTrips, kToday, onOpen = {}, onNew = {}, onEditPhoto = {})
		}
		TouristBottomBar(AppTab.TRIPS, onSelect = {})
	}
}

/** Accueil « Mes voyages » : Lisbonne à venir, Bruges à venir, Rome passé. */
@PreviewTest
@Preview(widthDp = 390, heightDp = 844)
@Composable
fun TripsHomeShot() {
	TouristPlusTheme(inDark = false) { HomeFrame(kTrips) }
}

/** Accueil « Mes voyages » en thème sombre « bleu nuit ». */
@PreviewTest
@Preview(widthDp = 390, heightDp = 844)
@Composable
fun TripsHomeDarkShot() {
	TouristPlusTheme(inDark = true) { HomeFrame(kTrips) }
}

/** Accueil sans aucun voyage. */
@PreviewTest
@Preview(widthDp = 390, heightDp = 844)
@Composable
fun TripsEmptyShot() {
	TouristPlusTheme(inDark = false) { HomeFrame(emptyList()) }
}

/** « Nouveau voyage » rempli comme sur la capture 02-nouveau-voyage. */
@PreviewTest
@Preview(widthDp = 390, heightDp = 844)
@Composable
fun TripEditorShot() {
	TouristPlusTheme(inDark = false) {
		TripEditorContent(
			inForm = TripForm(
				cityText = "Lisbonne, Portugal",
				city = "Lisbonne",
				country = "Portugal",
				countryCode = "PT",
				latitude = 38.7223,
				longitude = -9.1393,
				startEpochDay = kLisbonStart,
				endEpochDay = kLisbonStart + 2,
			),
			inIsNew = true,
			inSuggestions = emptyList(),
			inSaving = false,
			onBack = {},
			onCityChange = {},
			onPickSuggestion = {},
			onDatesChange = { _, _ -> },
			onHomeChange = {},
			onSave = {},
			onImport = {},
		)
	}
}

/** « Nouveau voyage » pendant la saisie de la ville, avec les villes proposées. */
@PreviewTest
@Preview(widthDp = 390, heightDp = 844)
@Composable
fun TripEditorSuggestionsShot() {
	TouristPlusTheme(inDark = false) {
		TripEditorContent(
			inForm = TripForm(cityText = "Lis", city = "Lis", startEpochDay = kLisbonStart, endEpochDay = kLisbonStart + 2),
			inIsNew = true,
			inSuggestions = listOf(
				SearchResult("Lisbonne", "Lisbonne, Portugal", 38.7223, -9.1393, "Portugal", "PT"),
				SearchResult("Lisieux", "Lisieux, France", 49.1466, 0.2381, "France", "FR"),
				SearchResult("Lismore", "Lismore, Australie", -28.8135, 153.2773, "Australie", "AU"),
			),
			inSaving = false,
			onBack = {},
			onCityChange = {},
			onPickSuggestion = {},
			onDatesChange = { _, _ -> },
			onHomeChange = {},
			onSave = {},
		)
	}
}

/** Feuille « Photo du voyage » d'un voyage qui a déjà une photo. */
@PreviewTest
@Preview(widthDp = 390, heightDp = 844)
@Composable
fun TripPhotoSheetShot() {
	TouristPlusTheme(inDark = false) {
		Box(Modifier.fillMaxSize().background(Tourist.colors.ink.copy(alpha = 0.32f))) {
			Column(
				Modifier
					.align(Alignment.BottomCenter)
					.fillMaxWidth()
					.clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
					.background(Tourist.colors.surface),
			) {
				SheetHandle()
				TripPhotoSheetContent(inHasPhoto = true, onCamera = {}, onGallery = {}, onReset = {})
			}
		}
	}
}
