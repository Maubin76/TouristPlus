package com.touristplus.app

import com.touristplus.app.data.DefaultTips
import com.touristplus.app.data.Trip
import com.touristplus.app.data.TripKind
import com.touristplus.app.data.TripOverview
import com.touristplus.app.ui.place.PlaceEditorViewModel
import com.touristplus.app.ui.trips.TripsViewModel
import com.touristplus.app.ui.trips.tripStatus
import com.touristplus.app.domain.Formats
import com.touristplus.app.data.kindFor
import com.touristplus.app.data.Place
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Tests des voyages : type de séjour, état, tri, conseils de départ et jour proposé pour un nouveau lieu.
 */
class TripsTest {
	/**
	 * Voyage de test.
	 */
	private fun trip(inId: Long, inStart: Long, inEnd: Long = inStart) =
		Trip(id = inId, name = "Voyage $inId", city = "Paris", kind = TripKind.DAY, startEpochDay = inStart, endEpochDay = inEnd)

	/** Type de séjour déduit des dates : 1 jour, 2 ou 3 jours, 4 jours et plus. */
	@Test
	fun kindFromDays() {
		assertEquals(TripKind.DAY, kindFor(1))
		assertEquals(TripKind.WEEKEND, kindFor(2))
		assertEquals(TripKind.WEEKEND, kindFor(3))
		assertEquals(TripKind.VACATION, kindFor(4))
	}

	/** État d'un voyage par rapport à aujourd'hui. */
	@Test
	fun status() {
		assertEquals("En cours", tripStatus(trip(1, 10, 12), 11))
		assertEquals("Demain", tripStatus(trip(1, 12), 11))
		assertEquals("Dans 5${Formats.kThinSpace}jours", tripStatus(trip(1, 16), 11))
		assertEquals("Terminé", tripStatus(trip(1, 5), 11))
	}

	/** En cours et à venir d'abord, du plus proche au plus lointain, puis les voyages passés. */
	@Test
	fun sortComingThenPast() {
		val vTrips = listOf(trip(1, 5), trip(2, 30), trip(3, 12), trip(4, 9, 11), trip(5, 1)).map { TripOverview(it, 0, 0) }
		assertEquals(listOf(4L, 3L, 2L, 1L, 5L), TripsViewModel.sortTrips(vTrips, 10).map { it.trip.id })
	}

	/** Une journée a moins de conseils que des vacances ; tous sont rattachés au voyage. */
	@Test
	fun tipsDependOnKind() {
		val vDay = DefaultTips.forTrip(7, TripKind.DAY)
		val vVacation = DefaultTips.forTrip(7, TripKind.VACATION)
		assertTrue(vDay.size < vVacation.size)
		assertEquals(DefaultTips.kTemplates.size, vVacation.size)
		assertTrue(vDay.all { it.tripId == 7L && !it.done })
	}

	/** Un nouveau lieu va au dernier jour déjà commencé, ou au premier jour. */
	@Test
	fun suggestedDay() {
		assertEquals(0, PlaceEditorViewModel.suggestedDay(emptyList(), 3))
		val vPlaces = listOf(Place(tripId = 1, name = "A", dayIndex = 0), Place(tripId = 1, name = "B", dayIndex = 1))
		assertEquals(1, PlaceEditorViewModel.suggestedDay(vPlaces, 3))
	}
}
