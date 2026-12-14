package com.touristplus.app

import com.touristplus.app.data.Place
import com.touristplus.app.domain.Itinerary
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Tests de l'itinéraire : ordre des lieux, frise, trajets et chevauchements.
 */
class ItineraryTest {
	/** Notre-Dame de Paris. */
	private val kNotreDame = 48.8530 to 2.3499

	/** Musée du Louvre. */
	private val kLouvre = 48.8606 to 2.3376

	/**
	 * Lieu de test.
	 */
	private fun place(
		inId: Long,
		inDay: Int = 0,
		inStart: Int? = null,
		inOrder: Int = 0,
		inAt: Pair<Double, Double>? = null,
		inDuration: Int = 60,
	) = Place(
		id = inId,
		tripId = 1,
		name = "Lieu $inId",
		dayIndex = inDay,
		startMinutes = inStart,
		sortOrder = inOrder,
		latitude = inAt?.first,
		longitude = inAt?.second,
		durationMinutes = inDuration,
	)

	/** Les lieux sont triés par jour, puis par heure (sans heure à la fin), puis dans l'ordre choisi. */
	@Test
	fun orderedByDayTimeThenOrder() {
		val vPlaces = listOf(
			place(1, inDay = 1, inStart = 9 * 60),
			place(2, inDay = 0, inOrder = 1),
			place(3, inDay = 0, inStart = 14 * 60),
			place(4, inDay = 0, inStart = 10 * 60),
			place(5, inDay = 0, inOrder = 0),
		)
		assertEquals(listOf(4L, 3L, 5L, 2L, 1L), Itinerary.ordered(vPlaces, 2).map { it.id })
	}

	/** Un lieu hors des jours du voyage (voyage raccourci) est ramené au dernier jour. */
	@Test
	fun dayClampedToTrip() {
		assertEquals(1, Itinerary.dayOf(place(1, inDay = 5), 2))
		assertEquals(0, Itinerary.dayOf(place(1, inDay = -1), 3))
	}

	/** La frise compte une journée par jour, même vide, avec les dates successives. */
	@Test
	fun timelineHasEveryDay() {
		val vDays = Itinerary.timeline(listOf(place(1, inDay = 2)), 20_000, 3)
		assertEquals(listOf(20_000L, 20_001L, 20_002L), vDays.map { it.epochDay })
		assertEquals(listOf(0, 0, 1), vDays.map { it.entries.size })
	}

	/** Distance Notre-Dame - Louvre : environ 1,2 km à vol d'oiseau. */
	@Test
	fun distanceIsHaversine() {
		val vMeters = Itinerary.distanceMeters(kNotreDame.first, kNotreDame.second, kLouvre.first, kLouvre.second)
		assertTrue(vMeters in 1_150.0..1_300.0, "distance : $vMeters")
	}

	/** Le trajet relie le dernier lieu placé sur la carte, en sautant ceux qui ne le sont pas. */
	@Test
	fun legSkipsUnlocatedPlaces() {
		val vEntries = Itinerary.entries(listOf(place(1, inAt = kNotreDame), place(2), place(3, inAt = kLouvre)))
		assertNull(vEntries[0].legFromPrevious)
		assertNull(vEntries[1].legFromPrevious)
		assertEquals(Itinerary.leg(vEntries[0].place, vEntries[2].place), vEntries[2].legFromPrevious)
		assertEquals(listOf(1, 2, 3), vEntries.map { it.number })
	}

	/** Une arrivée avant la fin du lieu précédent plus le trajet à pied est signalée. */
	@Test
	fun overlapIncludesWalking() {
		val vFirst = place(1, inStart = 10 * 60, inDuration = 60, inAt = kNotreDame)
		val vWalk = Itinerary.leg(vFirst, place(9, inAt = kLouvre))!!.minutes
		val vTooEarly = Itinerary.entries(listOf(vFirst, place(2, inStart = 11 * 60, inAt = kLouvre)))
		assertTrue(vTooEarly[1].overlapsPrevious)
		val vOnTime = Itinerary.entries(listOf(vFirst, place(2, inStart = 11 * 60 + vWalk, inAt = kLouvre)))
		assertFalse(vOnTime[1].overlapsPrevious)
	}

	/** Le temps de marche compte les détours et s'arrondit à la minute supérieure. */
	@Test
	fun walkingMinutesRoundUp() {
		assertEquals(0, Itinerary.walkingMinutes(0.0))
		assertEquals(18, Itinerary.walkingMinutes(1_000.0))
	}
}
