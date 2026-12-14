package com.touristplus.app.ui.place

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.touristplus.app.data.Attachment
import com.touristplus.app.data.Place
import com.touristplus.app.data.Trip
import com.touristplus.app.data.TripRepository
import com.touristplus.app.domain.Itinerary
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * État de la fiche d'un lieu (écran 7.5).
 *
 * @property loaded vrai une fois le lieu cherché dans la base (trouvé ou non).
 * @property trip voyage du lieu, ou null.
 * @property place lieu, ou null s'il n'existe pas (ou plus, après une suppression).
 * @property stepNumber numéro de l'étape dans sa journée, à partir de 1.
 * @property epochDay date du jour de l'étape.
 * @property legMinutes durée du trajet depuis l'étape précédente, ou null (première étape, lieu non placé).
 * @property attachments pièces jointes du lieu.
 */
data class PlaceDetailState(
	val loaded: Boolean = false,
	val trip: Trip? = null,
	val place: Place? = null,
	val stepNumber: Int = 1,
	val epochDay: Long = 0,
	val legMinutes: Int? = null,
	val attachments: List<Attachment> = emptyList(),
) {
	/** Vrai si le lieu a été cherché mais n'existe pas (supprimé) : la fiche doit se fermer. */
	val missing: Boolean
		get() = loaded && place == null
}

/**
 * ViewModel de la fiche d'un lieu : lieu, place dans la journée, trajet depuis l'étape précédente et
 * pièces jointes (ajout, renommage, type « billet », suppression).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PlaceDetailViewModel(
	private val repository: TripRepository,
	private val placeId: Long,
) : ViewModel() {
	/** Voyage du lieu, lu une fois (-1 si le lieu n'existe pas). */
	private val tripId = MutableStateFlow<Long?>(null)

	/** Message à afficher une fois. */
	private val mutableMessage = MutableStateFlow<String?>(null)

	/** Message à afficher une fois (ajout réussi, document illisible), ou null. */
	val message: StateFlow<String?> = mutableMessage.asStateFlow()

	/** État de la fiche, recalculé à chaque changement de la base. */
	val state: StateFlow<PlaceDetailState> = tripId
		.filterNotNull()
		.flatMapLatest { vTripId ->
			if (vTripId < 0) {
				flowOf(PlaceDetailState(loaded = true))
			} else {
				combine(repository.trip(vTripId), repository.places(vTripId), repository.attachments(placeId)) { vTrip, vPlaces, vAttachments ->
					buildState(vTrip, vPlaces, vAttachments)
				}
			}
		}
		.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PlaceDetailState())

	init {
		viewModelScope.launch { tripId.value = repository.placeOnce(placeId)?.tripId ?: -1L }
	}

	/**
	 * État de la fiche d'après le voyage [inTrip], ses lieux [inPlaces] et les pièces jointes [inAttachments].
	 */
	private fun buildState(
		inTrip: Trip?,
		inPlaces: List<Place>,
		inAttachments: List<Attachment>,
	): PlaceDetailState {
		val vPlace = inPlaces.firstOrNull { it.id == placeId } ?: return PlaceDetailState(loaded = true, trip = inTrip)
		val vDays = inTrip?.dayCount ?: 1
		val vDay = Itinerary.dayOf(vPlace, vDays)
		val vSameDay = Itinerary.ordered(inPlaces, vDays).filter { Itinerary.dayOf(it, vDays) == vDay }
		val vEntry = Itinerary.entries(vSameDay).firstOrNull { it.place.id == placeId }
		return PlaceDetailState(
			loaded = true,
			trip = inTrip,
			place = vPlace,
			stepNumber = vEntry?.number ?: 1,
			epochDay = (inTrip?.startEpochDay ?: 0L) + vDay,
			// Pas de trajet pour la première étape de la journée.
			legMinutes = if ((vEntry?.number ?: 1) > 1) vEntry?.legFromPrevious?.minutes else null,
			attachments = inAttachments,
		)
	}

	/**
	 * Prépare une photo prise avec l'appareil : rend le nom du fichier temporaire et son adresse.
	 */
	fun newCameraPhoto(): Pair<String, Uri> = repository.newCameraPhoto()

	/**
	 * Ajoute le document [inUri] (PDF ou image choisi) aux pièces jointes ; une copie locale est gardée.
	 */
	fun addAttachment(inUri: Uri) {
		viewModelScope.launch {
			val vAdded = repository.addAttachment(placeId, inUri)
			mutableMessage.value = if (vAdded) kAddedMessage else kUnreadableMessage
		}
	}

	/**
	 * Ajoute la photo [inFileName] prise avec l'appareil à l'adresse [inUri] (si [inTaken]), puis supprime le
	 * fichier temporaire. La photo reçoit un titre daté (« Photo du 13/03 à 15:30 »).
	 */
	fun addCameraPhoto(
		inFileName: String,
		inUri: Uri,
		inTaken: Boolean,
	) {
		viewModelScope.launch {
			if (inTaken) {
				val vAdded = repository.addAttachment(placeId, inUri)
				if (vAdded) {
					repository.attachments(placeId).first().lastOrNull { it.name == inFileName }?.let { vPhoto ->
						repository.updateAttachment(vPhoto.copy(title = "Photo du " + LocalDateTime.now().format(kPhotoTitle)))
					}
				}
				mutableMessage.value = if (vAdded) kAddedMessage else kUnreadableMessage
			}
			repository.discardCameraPhoto(inFileName)
		}
	}

	/**
	 * Enregistre la pièce jointe modifiée [inAttachment] (titre, type « billet »).
	 */
	fun updateAttachment(inAttachment: Attachment) {
		viewModelScope.launch { repository.updateAttachment(inAttachment) }
	}

	/**
	 * Supprime la pièce jointe [inAttachment] et sa copie locale.
	 */
	fun deleteAttachment(inAttachment: Attachment) {
		viewModelScope.launch {
			repository.deleteAttachment(inAttachment)
			mutableMessage.value = "Pièce jointe supprimée"
		}
	}

	/**
	 * Signale un message à afficher (erreur de l'écran, appareil photo absent…).
	 */
	fun showMessage(inMessage: String) {
		mutableMessage.value = inMessage
	}

	/**
	 * Oublie le message affiché.
	 */
	fun messageShown() {
		mutableMessage.value = null
	}

	companion object {
		/** Message d'une pièce jointe ajoutée. */
		private const val kAddedMessage = "Pièce jointe ajoutée, consultable hors connexion"

		/** Message d'un document illisible. */
		private const val kUnreadableMessage = "Ce document ne peut pas être lu"

		/** Date et heure du titre d'une photo prise : « 13/03 à 15:30 ». */
		private val kPhotoTitle: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM 'à' HH:mm", Locale.FRENCH)
	}
}
