package com.touristplus.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.android.tools.screenshot.PreviewTest
import com.touristplus.app.data.Place
import com.touristplus.app.data.PlaceCategory
import com.touristplus.app.data.TravelMode
import com.touristplus.app.data.Trip
import com.touristplus.app.data.TripKind
import com.touristplus.app.domain.Itinerary
import com.touristplus.app.domain.Leg
import com.touristplus.app.domain.TimelineEntry
import com.touristplus.app.map.SearchResult
import com.touristplus.app.ui.components.AppTab
import com.touristplus.app.ui.components.TouristBottomBar
import com.touristplus.app.ui.map.LocationPickerContent
import com.touristplus.app.ui.map.MapContent
import com.touristplus.app.ui.map.MapPinPainter
import com.touristplus.app.ui.map.PinBitmap
import com.touristplus.app.ui.map.rememberPinColors
import com.touristplus.app.ui.theme.Tourist
import com.touristplus.app.ui.theme.TouristPlusTheme
import com.touristplus.app.ui.trip.SearchState
import java.time.LocalDate
import kotlin.math.roundToInt

// Aperçus de l'écran « Carte & parcours » (captures/04-carte.png) et du choix de position. La vue MapLibre
// ne se dessine pas dans les aperçus : elle est remplacée par une carte stylisée reprenant Carte.dc.html.

/** Premier jour du voyage d'exemple : vendredi 12 mars 2027. */
private val kMapStart = LocalDate.of(2027, 3, 12).toEpochDay()

/** Voyage d'exemple : un week-end à Lisbonne (Ven. 12, Sam. 13, Dim. 14). */
private val kMapTrip = Trip(
	id = 1,
	name = "Week-end à Lisbonne",
	city = "Lisbonne",
	kind = TripKind.WEEKEND,
	startEpochDay = kMapStart,
	endEpochDay = kMapStart + 2,
	country = "Portugal",
	countryCode = "PT",
)

/** Étapes du samedi 13 mars (jour 1). */
private val kMapPlaces = listOf(
	Place(1, 1, "Mosteiro dos Jerónimos", PlaceCategory.MONUMENT, latitude = 38.6979, longitude = -9.2068, dayIndex = 1, startMinutes = 9 * 60 + 30, durationMinutes = 90),
	Place(2, 1, "Torre de Belém", PlaceCategory.MONUMENT, latitude = 38.6916, longitude = -9.2160, dayIndex = 1, startMinutes = 11 * 60 + 15, durationMinutes = 45),
	Place(3, 1, "Pastéis de Belém", PlaceCategory.CAFE, latitude = 38.6975, longitude = -9.2032, dayIndex = 1, startMinutes = 12 * 60 + 15, durationMinutes = 45),
	Place(4, 1, "LX Factory", PlaceCategory.SHOPPING, latitude = 38.7036, longitude = -9.1786, dayIndex = 1, startMinutes = 13 * 60 + 15, durationMinutes = 75, travelMode = TravelMode.TRAM),
	Place(5, 1, "Musée Calouste Gulbenkian", PlaceCategory.MUSEUM, latitude = 38.7375, longitude = -9.1545, dayIndex = 1, startMinutes = 15 * 60 + 30, durationMinutes = 120, ticketNeeded = true, travelMode = TravelMode.METRO),
	Place(6, 1, "Miradouro da Graça", PlaceCategory.VIEWPOINT, latitude = 38.7163, longitude = -9.1310, dayIndex = 1, startMinutes = 18 * 60, durationMinutes = 60, travelMode = TravelMode.TRAM),
)

/** Étapes du jour, avec le trajet de la maquette vers le musée (« 20 min de métro »). */
private val kMapEntries: List<TimelineEntry> = Itinerary.entries(Itinerary.ordered(kMapPlaces, 3)).map { vEntry ->
	if (vEntry.number == 5) vEntry.copy(legFromPrevious = Leg(5_600.0, 20, TravelMode.METRO)) else vEntry
}

/** Carte de Carte.dc.html : parcs, rues, Tage. */
private val kMapParks = listOf(
	"M250 60 C 300 40, 370 70, 380 130 C 386 170, 330 180, 290 160 C 250 140, 230 90, 250 60 Z",
	"M10 220 C 40 200, 90 210, 100 250 C 108 285, 60 300, 30 290 C 5 280, -10 240, 10 220 Z",
	"M150 330 C 175 320, 200 330, 198 352 C 196 372, 165 378, 150 365 C 138 355, 138 336, 150 330 Z",
)

/** Grandes rues (7 dp) de la carte stylisée. */
private val kMapMainRoads = listOf("M0 360 L390 330", "M140 0 L180 470", "M0 160 L390 200", "M262 0 L300 470", "M60 470 L110 110", "M190 250 L390 410")

/** Petites rues (3 dp) de la carte stylisée. */
private val kMapSmallRoads = listOf("M0 100 L390 120", "M0 280 L390 260", "M0 420 L390 395", "M40 0 L30 470", "M210 0 L230 470", "M340 0 L360 470", "M100 300 L250 160")

/** Tage. */
private const val kMapWater = "M0 472 C 80 456, 160 500, 250 482 S 360 458, 390 470 L390 768 L0 768 Z"

/** Parcours à pied (trait plein) de la maquette. */
private const val kMapWalk = "M125 415 L80 385 L45 450"

/** Parcours en transports (pointillés) de la maquette. */
private val kMapTransit = listOf(
	"M45 450 C 120 468, 200 455, 270 430",
	"M270 430 C 282 340, 232 292, 225 215",
	"M225 215 C 270 222, 310 250, 335 290",
)

/** Centres (dp) des points de la maquette, par numéro d'étape. */
private val kMapPinCenters = mapOf(1 to Offset(125f, 415f), 2 to Offset(80f, 385f), 3 to Offset(45f, 450f), 4 to Offset(270f, 430f), 5 to Offset(225f, 215f), 6 to Offset(335f, 290f))

/**
 * Tracé SVG [inData] en chemin Compose (unités de la maquette, à mettre à l'échelle en dp).
 */
private fun svgPath(inData: String): Path = PathParser().parsePathString(inData).toPath()

/**
 * Fausse carte des aperçus : terre, parcs, rues et Tage de la maquette ; si [inWithStops], le parcours du
 * samedi et les points (dessinés avec les mêmes bitmaps que sur la vraie carte), l'étape 5 choisie.
 */
@Composable
private fun StylisedMap(
	inModifier: Modifier,
	inWithStops: Boolean,
) {
	val vColors = Tourist.colors
	val vMeasurer = rememberTextMeasurer()
	val vContext = LocalContext.current
	val vPinColors = rememberPinColors()
	val vPainter = remember(vContext, vPinColors) { MapPinPainter(vContext, vPinColors) }
	Box(inModifier.background(vColors.mapLand)) {
		Canvas(Modifier.fillMaxSize()) {
			scale(scale = density, pivot = Offset.Zero) {
				kMapParks.forEach { drawPath(svgPath(it), vColors.mapPark) }
				kMapMainRoads.forEach { drawPath(svgPath(it), vColors.surface, style = Stroke(width = 7f, cap = StrokeCap.Round)) }
				kMapSmallRoads.forEach { drawPath(svgPath(it), vColors.surface.copy(alpha = 0.9f), style = Stroke(width = 3f, cap = StrokeCap.Round)) }
				drawPath(svgPath(kMapWater), vColors.mapWater)
				if (inWithStops) {
					drawPath(svgPath(kMapWalk), vColors.brand, style = Stroke(width = 4f, cap = StrokeCap.Round, join = StrokeJoin.Round))
					kMapTransit.forEach {
						drawPath(
							svgPath(it),
							vColors.brand,
							style = Stroke(width = 4f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(1f, 9f))),
						)
					}
				}
			}
			drawText(
				vMeasurer,
				"TAGE",
				topLeft = Offset(300.dp.toPx(), 516.dp.toPx()),
				style = TextStyle(color = vColors.muted.copy(alpha = 0.8f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 2.sp),
			)
		}
		if (inWithStops) {
			kMapEntries.forEach { vEntry ->
				val vCenter = kMapPinCenters[vEntry.number] ?: return@forEach
				val vPin = if (vEntry.number == 5) vPainter.selected(5, "Gulbenkian") else vPainter.stop(vEntry.number)
				PinImage(vPin, vCenter)
			}
		}
	}
}

/**
 * Pastille [inPin] centrée (selon son ancrage) sur le point [inCenter] (dp) de la carte stylisée.
 */
@Composable
private fun PinImage(
	inPin: PinBitmap,
	inCenter: Offset,
) {
	Image(
		bitmap = inPin.bitmap.asImageBitmap(),
		contentDescription = null,
		modifier = Modifier.offset {
			IntOffset(
				(inCenter.x * density - inPin.anchorX * inPin.bitmap.width).roundToInt(),
				(inCenter.y * density - inPin.anchorY * inPin.bitmap.height).roundToInt(),
			)
		},
	)
}

/**
 * Cadre d'un aperçu de la carte : thème clair, écran [inContent] au-dessus de la barre du bas (Carte active).
 */
@Composable
private fun MapShotFrame(inContent: @Composable (Modifier) -> Unit) {
	TouristPlusTheme(inDark = false) {
		Column(Modifier.fillMaxSize()) {
			inContent(Modifier.fillMaxWidth().weight(1f))
			TouristBottomBar(AppTab.MAP, onSelect = {})
		}
	}
}

/** Carte & parcours : samedi 13, étape 5 « Musée Calouste Gulbenkian » choisie (captures/04-carte.png). */
@PreviewTest
@Preview(widthDp = 390, heightDp = 844)
@Composable
fun MapShot() {
	MapShotFrame { vModifier ->
		MapContent(
			inTrip = kMapTrip,
			inDay = 1,
			inEntries = kMapEntries,
			inSelected = kMapEntries[4],
			inHasTicket = true,
			inQuery = "",
			inSearch = SearchState(),
			inSimpleStyle = true,
			modifier = vModifier,
		) { StylisedMap(it, inWithStops = true) }
	}
}

/** Carte & parcours : dimanche 14 sans étape. */
@PreviewTest
@Preview(widthDp = 390, heightDp = 844)
@Composable
fun MapEmptyDayShot() {
	MapShotFrame { vModifier ->
		MapContent(
			inTrip = kMapTrip,
			inDay = 2,
			inEntries = emptyList(),
			inSelected = null,
			inHasTicket = false,
			inQuery = "",
			inSearch = SearchState(),
			inSimpleStyle = true,
			modifier = vModifier,
		) { StylisedMap(it, inWithStops = false) }
	}
}

/** Carte & parcours : résultats de la recherche « Ajouter un lieu… ». */
@PreviewTest
@Preview(widthDp = 390, heightDp = 844)
@Composable
fun MapSearchShot() {
	val vResults = listOf(
		SearchResult("Oceanário de Lisboa", "Esplanada Dom Carlos I, 1990-005 Lisboa, Portugal", 38.7635, -9.0937),
		SearchResult("Oceanário", "Parque das Nações, Lisboa, Portugal", 38.7633, -9.0950),
	)
	MapShotFrame { vModifier ->
		MapContent(
			inTrip = kMapTrip,
			inDay = 1,
			inEntries = kMapEntries,
			inSelected = kMapEntries[4],
			inHasTicket = true,
			inQuery = "Oceanário",
			inSearch = SearchState(results = vResults),
			inSimpleStyle = true,
			modifier = vModifier,
		) { StylisedMap(it, inWithStops = true) }
	}
}

/** Choix de la position d'un lieu. */
@PreviewTest
@Preview(widthDp = 390, heightDp = 844)
@Composable
fun LocationPickerShot() {
	TouristPlusTheme(inDark = false) {
		LocationPickerContent(inQuery = "", inSearch = SearchState()) { StylisedMap(it, inWithStops = false) }
	}
}
