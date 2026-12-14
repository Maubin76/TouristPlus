package com.touristplus.app.domain

import com.touristplus.app.data.Place
import com.touristplus.app.data.TravelMode
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Trajet entre deux lieux, estimé à vol d'oiseau, avec le moyen de transport choisi pour le second.
 *
 * @property meters distance à vol d'oiseau.
 * @property minutes durée estimée.
 * @property mode moyen de transport.
 */
data class Leg(
	val meters: Double,
	val minutes: Int,
	val mode: TravelMode = TravelMode.WALK,
)

/**
 * Étape de la frise : un lieu, le trajet depuis le lieu précédent de la journée et ses éventuels conflits.
 *
 * @property place lieu.
 * @property number numéro du lieu dans la journée, à partir de 1 (repère sur la carte).
 * @property legFromPrevious trajet depuis le lieu précédent placé sur la carte, ou null.
 * @property overlapsPrevious vrai si l'heure d'arrivée ne laisse pas le temps de finir le lieu précédent et d'y venir à pied.
 */
data class TimelineEntry(
	val place: Place,
	val number: Int,
	val legFromPrevious: Leg?,
	val overlapsPrevious: Boolean,
)

/**
 * Journée de la frise.
 *
 * @property index jour, à partir de 0.
 * @property epochDay date du jour.
 * @property entries étapes dans l'ordre de la visite.
 */
data class TimelineDay(
	val index: Int,
	val epochDay: Long,
	val entries: List<TimelineEntry>,
) {
	/** Distance totale à pied de la journée. */
	val walkingMeters: Double
		get() = entries.sumOf { it.legFromPrevious?.meters ?: 0.0 }
}

/**
 * Calculs de l'itinéraire : ordre des lieux, frise par journée, distances et temps de marche.
 */
object Itinerary {
	/** Rayon moyen de la Terre, en mètres. */
	private const val kEarthRadius = 6_371_000.0

	/** Vitesse de marche en ville, en mètres par minute (4,5 km/h). */
	private const val kWalkingSpeed = 75.0

	/** Allongement d'un trajet réel par rapport à la ligne droite, en ville. */
	private const val kDetour = 1.3

	/**
	 * Lieux dans l'ordre de la visite : par jour (ramené dans les [inDayCount] jours du voyage), puis
	 * par heure d'arrivée (lieux sans heure après ceux qui en ont une), puis dans l'ordre choisi.
	 */
	fun ordered(inPlaces: List<Place>, inDayCount: Int): List<Place> =
		inPlaces.sortedWith(
			compareBy<Place> { dayOf(it, inDayCount) }
				.thenBy { it.startMinutes ?: Int.MAX_VALUE }
				.thenBy { it.sortOrder }
				.thenBy { it.id },
		)

	/**
	 * Jour du lieu [inPlace], ramené dans les [inDayCount] jours du voyage (voyage raccourci après coup).
	 */
	fun dayOf(inPlace: Place, inDayCount: Int): Int = inPlace.dayIndex.coerceIn(0, (inDayCount - 1).coerceAtLeast(0))

	/**
	 * Frise du voyage : une journée par jour, du jour [inStartEpochDay] au [inDayCount]-ième.
	 */
	fun timeline(inPlaces: List<Place>, inStartEpochDay: Long, inDayCount: Int): List<TimelineDay> {
		val vByDay = ordered(inPlaces, inDayCount).groupBy { dayOf(it, inDayCount) }
		return (0 until inDayCount).map { vDay ->
			TimelineDay(vDay, inStartEpochDay + vDay, entries(vByDay[vDay].orEmpty()))
		}
	}

	/**
	 * Étapes d'une journée dont les lieux [inPlaces] sont déjà dans l'ordre de la visite.
	 */
	fun entries(inPlaces: List<Place>): List<TimelineEntry> {
		var vLastLocated: Place? = null
		var vPrevious: Place? = null
		return inPlaces.mapIndexed { vIndex, vPlace ->
			val vLeg = vLastLocated?.let { leg(it, vPlace) }
			val vOverlap = vPrevious?.let { overlaps(it, vPlace, if (vLastLocated == vPrevious) vLeg else null) } ?: false
			if (vPlace.located) vLastLocated = vPlace
			vPrevious = vPlace
			TimelineEntry(vPlace, vIndex + 1, vLeg, vOverlap)
		}
	}

	/**
	 * Heure de fin de visite du lieu [inPlace], en minutes depuis minuit, ou null sans heure d'arrivée.
	 */
	fun endMinutes(inPlace: Place): Int? = inPlace.startMinutes?.let { it + inPlace.durationMinutes }

	/**
	 * Vrai si l'arrivée au lieu [inNext] est prévue avant la fin du lieu [inPrevious] plus le trajet [inLeg].
	 */
	fun overlaps(inPrevious: Place, inNext: Place, inLeg: Leg?): Boolean {
		val vEnd = endMinutes(inPrevious) ?: return false
		val vStart = inNext.startMinutes ?: return false
		return vStart < vEnd + (inLeg?.minutes ?: 0)
	}

	/**
	 * Trajet à pied entre deux lieux placés sur la carte, ou null si l'un d'eux ne l'est pas.
	 */
	fun leg(inFrom: Place, inTo: Place): Leg? {
		if (!inFrom.located || !inTo.located) return null
		val vMeters = distanceMeters(inFrom.latitude!!, inFrom.longitude!!, inTo.latitude!!, inTo.longitude!!)
		return Leg(vMeters, travelMinutes(vMeters, inTo.travelMode), inTo.travelMode)
	}

	/**
	 * Durée de marche estimée pour [inMeters] mètres à vol d'oiseau (détours compris), arrondie à la minute supérieure.
	 */
	fun walkingMinutes(inMeters: Double): Int = ceil(inMeters * kDetour / kWalkingSpeed).toInt()

	/**
	 * Durée estimée pour [inMeters] mètres à vol d'oiseau avec le moyen [inMode] (détours compris, attente
	 * comprise pour les transports en commun), arrondie à la minute supérieure.
	 */
	fun travelMinutes(inMeters: Double, inMode: TravelMode): Int {
		if (inMode == TravelMode.WALK) return walkingMinutes(inMeters)
		val (vSpeed, vWait) = when (inMode) {
			TravelMode.WALK -> kWalkingSpeed to 0
			TravelMode.BIKE -> 250.0 to 0
			TravelMode.TRAM -> 270.0 to 5
			TravelMode.BUS -> 250.0 to 5
			TravelMode.METRO -> 500.0 to 5
			TravelMode.TRAIN -> 800.0 to 10
			TravelMode.CAR -> 400.0 to 3
		}
		return vWait + ceil(inMeters * kDetour / vSpeed).toInt()
	}

	/**
	 * Distance à vol d'oiseau entre deux points, en mètres (formule de haversine).
	 */
	fun distanceMeters(inLat1: Double, inLon1: Double, inLat2: Double, inLon2: Double): Double {
		val vDLat = Math.toRadians(inLat2 - inLat1)
		val vDLon = Math.toRadians(inLon2 - inLon1)
		val vA = sin(vDLat / 2) * sin(vDLat / 2) +
			cos(Math.toRadians(inLat1)) * cos(Math.toRadians(inLat2)) * sin(vDLon / 2) * sin(vDLon / 2)
		return 2 * kEarthRadius * atan2(sqrt(vA), sqrt(1 - vA))
	}
}
