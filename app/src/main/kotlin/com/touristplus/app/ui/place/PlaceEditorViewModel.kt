package com.touristplus.app.ui.place

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.touristplus.app.data.Attachment
import com.touristplus.app.data.Place
import com.touristplus.app.data.PlaceCategory
import com.touristplus.app.data.Trip
import com.touristplus.app.data.TripRepository
import com.touristplus.app.domain.Itinerary
import com.touristplus.app.map.PlaceSearch
import com.touristplus.app.ui.components.usuallyTicketed
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * État de la fiche d'un lieu.
 *
 * @property trip voyage du lieu, ou null avant son chargement.
 * @property place lieu en cours de modification, ou null avant son chargement.
 * @property dirty vrai si le lieu a été modifié depuis son dernier enregistrement.
 * @property locating vrai pendant la recherche de la position.
 * @property message message à afficher une fois (erreur, confirmation), ou null.
 */
data class PlaceEditorState(
	val trip: Trip? = null,
	val place: Place? = null,
	val dirty: Boolean = false,
	val locating: Boolean = false,
	val message: String? = null,
)

/**
 * ViewModel de la fiche d'un lieu : création ou modification, position, pièces jointes.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PlaceEditorViewModel(
	private val repository: TripRepository,
	private val search: PlaceSearch,
	private val tripId: Long,
	placeId: Long,
	day: Int,
	latitude: Double?,
	longitude: Double?,
	name: String,
	address: String,
) : ViewModel() {
	/** État de la fiche. */
	private val mutableState = MutableStateFlow(PlaceEditorState())

	/** État de la fiche. */
	val state: StateFlow<PlaceEditorState> = mutableState.asStateFlow()

	/** Identifiant du lieu enregistré (0 tant que le nouveau lieu ne l'est pas). */
	private val savedId = MutableStateFlow(placeId)

	/** Pièces jointes du lieu enregistré. */
	val attachments: StateFlow<List<Attachment>> = savedId
		.flatMapLatest { if (it == 0L) flowOf(emptyList()) else repository.attachments(it) }
		.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

	init {
		viewModelScope.launch {
			val vTrip = repository.tripOnce(tripId)
			val vPlace = if (placeId != 0L) {
				repository.placeOnce(placeId)
			} else {
				val vDays = vTrip?.dayCount ?: 1
				val vDay = if (day >= 0) day else suggestedDay(repository.places(tripId).first(), vDays)
				Place(tripId = tripId, name = name, address = address, latitude = latitude, longitude = longitude, dayIndex = vDay)
			}
			mutableState.update { it.copy(trip = vTrip, place = vPlace) }
		}
	}

	/**
	 * Modifie le lieu par [inChange].
	 */
	fun edit(inChange: (Place) -> Place) {
		mutableState.update { vState -> vState.place?.let { vState.copy(place = inChange(it), dirty = true) } ?: vState }
	}

	/**
	 * Change la catégorie ; pour un nouveau lieu, propose aussi « billet nécessaire » selon la catégorie.
	 */
	fun setCategory(inCategory: PlaceCategory) {
		edit { vPlace ->
			if (vPlace.id == 0L) vPlace.copy(category = inCategory, ticketNeeded = inCategory.usuallyTicketed) else vPlace.copy(category = inCategory)
		}
	}

	/**
	 * Place le lieu au point ([inLatitude], [inLongitude]) choisi sur la carte, et cherche son adresse
	 * si elle n'est pas encore renseignée.
	 */
	fun setLocation(inLatitude: Double, inLongitude: Double) {
		edit { it.copy(latitude = inLatitude, longitude = inLongitude) }
		if (state.value.place?.address.isNullOrBlank()) {
			viewModelScope.launch {
				search.reverse(inLatitude, inLongitude)?.let { vAddress -> edit { it.copy(address = vAddress) } }
			}
		}
	}

	/**
	 * Retire le lieu de la carte.
	 */
	fun clearLocation() {
		edit { it.copy(latitude = null, longitude = null) }
	}

	/**
	 * Cherche la position du lieu d'après son adresse, ou son nom, dans la ville du voyage.
	 */
	fun locate() {
		val vPlace = state.value.place ?: return
		val vCity = state.value.trip?.city.orEmpty()
		val vQuery = vPlace.address.ifBlank { vPlace.name }.trim()
		if (vQuery.isEmpty()) {
			mutableState.update { it.copy(message = "Indique un nom ou une adresse à chercher") }
			return
		}
		mutableState.update { it.copy(locating = true) }
		viewModelScope.launch {
			val vWithCity = if (vCity.isNotEmpty() && !vQuery.contains(vCity, ignoreCase = true)) "$vQuery, $vCity" else vQuery
			val vResult = search.search(vWithCity, 1).firstOrNull() ?: search.search(vQuery, 1).firstOrNull()
			if (vResult == null) {
				mutableState.update { it.copy(locating = false, message = "Lieu introuvable : choisis sa position sur la carte") }
			} else {
				edit { it.copy(latitude = vResult.latitude, longitude = vResult.longitude, address = it.address.ifBlank { vResult.address }) }
				mutableState.update { it.copy(locating = false, message = "Placé sur la carte : ${vResult.address}") }
			}
		}
	}

	/**
	 * Enregistre le lieu, puis appelle [inDone] (sans nom, affiche un message et n'enregistre pas).
	 */
	fun save(inDone: () -> Unit) {
		val vPlace = state.value.place ?: return
		if (vPlace.name.isBlank()) {
			mutableState.update { it.copy(message = "Donne un nom au lieu") }
			return
		}
		viewModelScope.launch {
			persist(vPlace)
			inDone()
		}
	}

	/**
	 * Ajoute le document [inUri] aux pièces jointes ; un nouveau lieu est d'abord enregistré.
	 */
	fun addAttachment(inUri: Uri) {
		val vPlace = state.value.place ?: return
		viewModelScope.launch {
			val vId = persist(vPlace.copy(name = vPlace.name.ifBlank { "Lieu sans nom" }))
			val vAdded = repository.addAttachment(vId, inUri)
			mutableState.update { it.copy(message = if (vAdded) "Pièce jointe ajoutée, consultable sans connexion" else "Ce document ne peut pas être lu") }
		}
	}

	/**
	 * Supprime la pièce jointe [inAttachment].
	 */
	fun deleteAttachment(inAttachment: Attachment) {
		viewModelScope.launch { repository.deleteAttachment(inAttachment) }
	}

	/**
	 * Supprime le lieu (s'il est enregistré), puis appelle [inDone].
	 */
	fun delete(inDone: () -> Unit) {
		val vPlace = state.value.place ?: return
		viewModelScope.launch {
			if (vPlace.id != 0L) repository.deletePlace(vPlace)
			inDone()
		}
	}

	/**
	 * Oublie le message affiché.
	 */
	fun messageShown() {
		mutableState.update { it.copy(message = null) }
	}

	/**
	 * Enregistre [inPlace] et rend son identifiant ; le lieu enregistré devient le lieu de la fiche.
	 */
	private suspend fun persist(inPlace: Place): Long {
		val vId = repository.savePlace(inPlace)
		val vSaved = repository.placeOnce(vId) ?: inPlace.copy(id = vId)
		mutableState.update { it.copy(place = vSaved, dirty = false) }
		savedId.value = vId
		return vId
	}

	companion object {
		/**
		 * Jour proposé pour un nouveau lieu : dernier jour qui a déjà des lieux (suite de l'itinéraire),
		 * sinon le premier jour.
		 */
		fun suggestedDay(inPlaces: List<Place>, inDayCount: Int): Int =
			inPlaces.maxOfOrNull { Itinerary.dayOf(it, inDayCount) } ?: 0
	}
}
