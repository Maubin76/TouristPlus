package com.touristplus.app.ui.trip

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.touristplus.app.data.Attachment
import com.touristplus.app.data.Place
import com.touristplus.app.data.Tip
import com.touristplus.app.data.Trip
import com.touristplus.app.data.TripRepository
import com.touristplus.app.domain.Itinerary
import com.touristplus.app.domain.TimelineDay
import com.touristplus.app.map.PlaceSearch
import com.touristplus.app.map.SearchResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * État d'un voyage.
 *
 * @property trip voyage, ou null s'il n'est pas encore chargé (ou supprimé).
 * @property places lieux dans l'ordre de la visite.
 * @property timeline frise, une entrée par jour.
 * @property attachments pièces jointes, par lieu.
 * @property tips conseils pratiques, par thème.
 */
data class TripUiState(
	val trip: Trip? = null,
	val places: List<Place> = emptyList(),
	val timeline: List<TimelineDay> = emptyList(),
	val attachments: Map<Long, List<Attachment>> = emptyMap(),
	val tips: List<Tip> = emptyList(),
) {
	/** Nombre total de pièces jointes du voyage. */
	val attachmentCount: Int
		get() = attachments.values.sumOf { it.size }
}

/**
 * État de la recherche de lieux sur la carte.
 *
 * @property running vrai pendant la recherche.
 * @property results résultats de la dernière recherche, ou null si aucune n'a été lancée.
 */
data class SearchState(
	val running: Boolean = false,
	val results: List<SearchResult>? = null,
)

/**
 * ViewModel d'un voyage : frise, carte et conseils pratiques.
 */
class TripViewModel(
	private val repository: TripRepository,
	private val search: PlaceSearch,
	private val tripId: Long,
) : ViewModel() {
	/** État du voyage, recalculé à chaque changement de la base. */
	val state: StateFlow<TripUiState> = combine(
		repository.trip(tripId),
		repository.places(tripId),
		repository.tripAttachments(tripId),
		repository.tips(tripId),
	) { vTrip, vPlaces, vAttachments, vTips ->
		val vDays = vTrip?.dayCount ?: 1
		TripUiState(
			trip = vTrip,
			places = Itinerary.ordered(vPlaces, vDays),
			timeline = vTrip?.let { Itinerary.timeline(vPlaces, it.startEpochDay, vDays) }.orEmpty(),
			attachments = vAttachments.groupBy { it.placeId },
			tips = vTips,
		)
	}.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TripUiState())

	/** Recherche en cours sur la carte. */
	private val searchState = MutableStateFlow(SearchState())

	/** Recherche en cours sur la carte. */
	val searching: StateFlow<SearchState> = searchState.asStateFlow()

	/**
	 * Enregistre le voyage modifié [inTrip].
	 */
	fun updateTrip(inTrip: Trip) {
		viewModelScope.launch { repository.updateTrip(inTrip) }
	}

	/**
	 * Supprime le voyage, puis appelle [inDone].
	 */
	fun deleteTrip(inDone: () -> Unit) {
		val vTrip = state.value.trip ?: return
		viewModelScope.launch {
			repository.deleteTrip(vTrip)
			inDone()
		}
	}

	/**
	 * Cherche le centre de la ville du voyage s'il n'est pas encore connu, et le retient.
	 */
	fun locateCity() {
		val vTrip = state.value.trip ?: return
		if (vTrip.centerLatitude != null) return
		viewModelScope.launch {
			search.search(vTrip.city, 1).firstOrNull()?.let { vResult ->
				repository.updateTrip(
					vTrip.copy(
						centerLatitude = vResult.latitude,
						centerLongitude = vResult.longitude,
						country = vTrip.country.ifBlank { vResult.country },
						countryCode = vTrip.countryCode.ifBlank { vResult.countryCode },
					),
				)
			}
		}
	}

	/**
	 * Déplace le lieu [inPlace] d'un cran ([inDelta] = -1 : plus tôt, +1 : plus tard) dans sa journée.
	 * Les deux lieux échangent leur créneau : le lieu déplacé prend l'heure d'arrivée de son voisin.
	 */
	fun move(inPlace: Place, inDelta: Int) {
		val vState = state.value
		val vDays = vState.trip?.dayCount ?: return
		val vDay = Itinerary.dayOf(inPlace, vDays)
		val vSameDay = vState.places.filter { Itinerary.dayOf(it, vDays) == vDay }.toMutableList()
		val vIndex = vSameDay.indexOfFirst { it.id == inPlace.id }
		val vTarget = vIndex + inDelta
		if (vIndex < 0 || vTarget !in vSameDay.indices) return
		val vOther = vSameDay[vTarget]
		vSameDay[vTarget] = inPlace.copy(startMinutes = vOther.startMinutes)
		vSameDay[vIndex] = vOther.copy(startMinutes = inPlace.startMinutes)
		val vRenumbered = vSameDay.mapIndexed { vOrder, vPlace -> vPlace.copy(sortOrder = vOrder) }
		viewModelScope.launch { repository.updatePlaces(vRenumbered) }
	}

	/**
	 * Réordonne les étapes du jour [inDay] selon [inOrderedIds] (glisser-déposer sur la frise). Les créneaux
	 * horaires de la journée restent dans l'ordre : chaque étape prend le créneau de sa nouvelle position.
	 */
	fun reorder(inDay: Int, inOrderedIds: List<Long>) {
		val vState = state.value
		val vDays = vState.trip?.dayCount ?: return
		val vSameDay = vState.places.filter { Itinerary.dayOf(it, vDays) == inDay }
		if (vSameDay.map { it.id }.toSet() != inOrderedIds.toSet()) return
		val vSlots = vSameDay.map { it.startMinutes }
		val vById = vSameDay.associateBy { it.id }
		val vUpdated = inOrderedIds.mapIndexed { vOrder, vId -> vById.getValue(vId).copy(startMinutes = vSlots[vOrder], sortOrder = vOrder) }
		viewModelScope.launch { repository.updatePlaces(vUpdated) }
	}

	/**
	 * Supprime le lieu [inPlace] et ses pièces jointes.
	 */
	fun deletePlace(inPlace: Place) {
		viewModelScope.launch { repository.deletePlace(inPlace) }
	}

	/**
	 * Coche ou décoche le conseil [inTip].
	 */
	fun toggleTip(inTip: Tip) {
		viewModelScope.launch { repository.updateTip(inTip.copy(done = !inTip.done)) }
	}

	/**
	 * Ajoute ou modifie le conseil [inTip] (identifiant 0 : ajout).
	 */
	fun saveTip(inTip: Tip) {
		viewModelScope.launch {
			if (inTip.id == 0L) repository.addTip(inTip.copy(tripId = tripId)) else repository.updateTip(inTip)
		}
	}

	/**
	 * Supprime le conseil [inTip].
	 */
	fun deleteTip(inTip: Tip) {
		viewModelScope.launch { repository.deleteTip(inTip) }
	}

	/**
	 * Cherche [inQuery] sur la carte (dans la ville du voyage si elle n'est pas précisée).
	 */
	fun search(inQuery: String) {
		val vCity = state.value.trip?.city.orEmpty()
		val vQuery = if (vCity.isNotEmpty() && !inQuery.contains(vCity, ignoreCase = true)) "$inQuery, $vCity" else inQuery
		searchState.value = SearchState(running = true)
		viewModelScope.launch {
			val vResults = search.search(vQuery).ifEmpty { search.search(inQuery) }
			searchState.value = SearchState(results = vResults)
		}
	}

	/**
	 * Efface les résultats de la recherche.
	 */
	fun clearSearch() {
		searchState.value = SearchState()
	}

	/**
	 * Cherche l'adresse du point ([inLatitude], [inLongitude]) et la passe à [inFound] (null si inconnue).
	 */
	fun reverse(inLatitude: Double, inLongitude: Double, inFound: (String?) -> Unit) {
		viewModelScope.launch { inFound(search.reverse(inLatitude, inLongitude)) }
	}
}
