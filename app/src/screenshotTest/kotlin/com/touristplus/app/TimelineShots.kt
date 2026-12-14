package com.touristplus.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest
import com.touristplus.app.data.Attachment
import com.touristplus.app.data.Place
import com.touristplus.app.data.PlaceCategory
import com.touristplus.app.data.TravelMode
import com.touristplus.app.data.Trip
import com.touristplus.app.data.TripKind
import com.touristplus.app.domain.Itinerary
import com.touristplus.app.ui.components.AppTab
import com.touristplus.app.ui.components.TouristBottomBar
import com.touristplus.app.ui.theme.Tourist
import com.touristplus.app.ui.theme.TouristPlusTheme
import com.touristplus.app.ui.timeline.TimelineContent
import java.time.LocalDate
import kotlin.math.PI

// Captures de la frise chronologique (écran 7.3), à comparer à docs/design/handoff/captures/03-frise.png.

/** Latitude de départ des lieux d'exemple (Belém, Lisbonne). */
private const val kBaseLatitude = 38.6975

/** Longitude commune des lieux d'exemple. */
private const val kBaseLongitude = -9.2032

/** Mètres par degré de latitude (rayon terrestre de la formule de haversine). */
private const val kMetersPerDegree = 6_371_000.0 * PI / 180.0

/** Voyage d'exemple : Lisbonne, week-end du 12 au 14 mars 2027. */
private val kSampleTrip = Trip(
	id = 1,
	name = "Lisbonne",
	city = "Lisbonne",
	kind = TripKind.WEEKEND,
	startEpochDay = LocalDate.of(2027, 3, 12).toEpochDay(),
	endEpochDay = LocalDate.of(2027, 3, 14).toEpochDay(),
	country = "Portugal",
	countryCode = "PT",
)

/**
 * Lieu d'exemple du samedi (jour 1), placé à [inNorthMeters] mètres au nord du point de départ : les
 * écarts sont choisis pour retrouver les trajets de la maquette (6 min à pied, 25 min en tram…).
 */
private fun samplePlace(
	inId: Long,
	inName: String,
	inCategory: PlaceCategory,
	inNorthMeters: Double,
	inStartMinutes: Int,
	inDurationMinutes: Int,
	inMode: TravelMode = TravelMode.WALK,
): Place = Place(
	id = inId,
	tripId = kSampleTrip.id,
	name = inName,
	category = inCategory,
	latitude = kBaseLatitude + inNorthMeters / kMetersPerDegree,
	longitude = kBaseLongitude,
	dayIndex = 1,
	startMinutes = inStartMinutes,
	durationMinutes = inDurationMinutes,
	travelMode = inMode,
)

/** Étapes de la maquette, le samedi 13 mars. */
private val kSamplePlaces = listOf(
	samplePlace(1, "Pastéis de Belém", PlaceCategory.CAFE, 0.0, 9 * 60 + 30, 45),
	samplePlace(2, "Mosteiro dos Jerónimos", PlaceCategory.MONUMENT, 320.0, 10 * 60 + 30, 90),
	samplePlace(3, "Tour de Belém", PlaceCategory.MONUMENT, 870.0, 12 * 60 + 15, 45),
	samplePlace(4, "Time Out Market", PlaceCategory.RESTAURANT, 4_920.0, 13 * 60 + 45, 75, TravelMode.TRAM),
	samplePlace(5, "Musée Calouste Gulbenkian", PlaceCategory.MUSEUM, -660.0, 15 * 60 + 30, 120, TravelMode.METRO),
	samplePlace(6, "Miradouro da Graça", PlaceCategory.VIEWPOINT, 6_840.0, 18 * 60, 45, TravelMode.METRO),
)

/** Billets joints (Jerónimos, Tour de Belém, Gulbenkian). */
private val kSampleAttachments: Map<Long, List<Attachment>> = listOf(2L, 3L, 5L).associateWith { vPlaceId ->
	listOf(
		Attachment(
			id = vPlaceId,
			placeId = vPlaceId,
			name = "billet.pdf",
			mimeType = "application/pdf",
			fileName = "billet-$vPlaceId.pdf",
			sizeBytes = 120_000,
			isTicket = true,
			pageCount = 1,
		),
	)
}

/**
 * Écran de frise d'exemple au-dessus de la barre du bas (onglet Frise), comme sur la capture : thème
 * [inDark], jour [inDay], lieux [inPlaces], étape choisie [inSelectedPlaceId].
 */
@Composable
private fun TimelineShot(
	inDark: Boolean,
	inDay: Int,
	inPlaces: List<Place>,
	inSelectedPlaceId: Long?,
) {
	TouristPlusTheme(inDark = inDark) {
		Column(Modifier.fillMaxSize().background(Tourist.colors.background)) {
			Box(Modifier.fillMaxWidth().weight(1f)) {
				TimelineContent(
					inTrip = kSampleTrip,
					inTimeline = Itinerary.timeline(inPlaces, kSampleTrip.startEpochDay, kSampleTrip.dayCount),
					inAttachments = kSampleAttachments,
					inSelectedDay = inDay,
					inSelectedPlaceId = inSelectedPlaceId,
					onBack = {},
					onShare = {},
					onEditTrip = {},
					onDeleteTrip = {},
					onSelectDay = {},
					onOpenPlace = {},
					onNewPlace = {},
					onReorder = { _, _ -> },
					onMove = { _, _ -> },
				)
			}
			TouristBottomBar(AppTab.TIMELINE, onSelect = {})
		}
	}
}

/**
 * Frise de la maquette : samedi 13 mars, six étapes, le musée Gulbenkian choisi.
 */
@PreviewTest
@Preview(widthDp = 390, heightDp = 844)
@Composable
fun TimelineLightShot() {
	TimelineShot(inDark = false, inDay = 1, inPlaces = kSamplePlaces, inSelectedPlaceId = 5)
}

/**
 * Même frise en thème sombre « bleu nuit ».
 */
@PreviewTest
@Preview(widthDp = 390, heightDp = 844)
@Composable
fun TimelineDarkShot() {
	TimelineShot(inDark = true, inDay = 1, inPlaces = kSamplePlaces, inSelectedPlaceId = 5)
}

/**
 * Journée sans étape (dimanche 14 mars) d'un voyage qui en a d'autres.
 */
@PreviewTest
@Preview(widthDp = 390, heightDp = 844)
@Composable
fun TimelineEmptyDayShot() {
	TimelineShot(inDark = false, inDay = 2, inPlaces = kSamplePlaces, inSelectedPlaceId = null)
}

/**
 * Voyage sans aucune étape : état vide et bouton « Ajouter une étape ».
 */
@PreviewTest
@Preview(widthDp = 390, heightDp = 844)
@Composable
fun TimelineEmptyTripShot() {
	TimelineShot(inDark = false, inDay = 0, inPlaces = emptyList(), inSelectedPlaceId = null)
}
