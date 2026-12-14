package com.touristplus.app.ui.trips

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.touristplus.app.AppContainer
import com.touristplus.app.data.Trip
import com.touristplus.app.data.TripRepository
import com.touristplus.app.data.kindFor
import com.touristplus.app.domain.Formats
import com.touristplus.app.map.PlaceSearch
import com.touristplus.app.map.SearchResult
import com.touristplus.app.ui.components.FieldLabel
import com.touristplus.app.ui.components.PrimaryButton
import com.touristplus.app.ui.components.SmallActionPill
import com.touristplus.app.ui.components.TopBar
import com.touristplus.app.ui.components.TouristField
import com.touristplus.app.ui.theme.Tourist
import com.touristplus.app.ui.theme.TouristIcons
import com.touristplus.app.ui.theme.kCityAccents
import com.touristplus.app.ui.theme.kScreenPadding
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate

/** Millisecondes par jour, pour les sélecteurs de date (dates en UTC). */
private const val kDayMillis = 86_400_000L

/** Attente après la dernière frappe avant de chercher des villes, en millisecondes. */
private const val kSearchDelay = 400L

/** Nombre minimal de caractères pour chercher des villes. */
private const val kMinQueryLength = 2

/** Nombre de villes proposées sous le champ. */
private const val kMaxSuggestions = 5

/** Temps maximal accordé à la recherche de l'adresse du logement à l'enregistrement, en millisecondes. */
private const val kHomeSearchTimeout = 8_000L

/**
 * Accent de destination proposé pour la ville [inCity] (ARGB) : toujours le même pour une ville donnée,
 * pris dans [kCityAccents] (le premier étant le jaune tram).
 */
fun accentFor(inCity: String): Long = kCityAccents[(inCity.trim().lowercase().hashCode() and 0x7fffffff) % kCityAccents.size]

/**
 * Libellé d'une ville proposée : nom et pays, « Lisbonne, Portugal ».
 */
fun suggestionLabel(inResult: SearchResult): String =
	listOf(inResult.name.trim(), inResult.country.trim()).filter { it.isNotEmpty() }.distinct().joinToString(", ")

/**
 * Formulaire d'un voyage en cours de saisie.
 *
 * @property cityText texte du champ « Où allez-vous ? » (« Lisbonne, Portugal » après le choix d'une ville).
 * @property city ville retenue (« Lisbonne »).
 * @property country pays de la ville choisie, ou texte vide si aucune ville proposée n'a été choisie.
 * @property countryCode code ISO du pays de la ville choisie, ou texte vide.
 * @property latitude latitude du centre de la ville choisie, ou null.
 * @property longitude longitude du centre de la ville choisie, ou null.
 * @property startEpochDay jour d'arrivée.
 * @property endEpochDay jour de départ (au plus tôt le jour d'arrivée).
 * @property homeAddress adresse du logement, ou texte vide.
 */
data class TripForm(
	val cityText: String = "",
	val city: String = "",
	val country: String = "",
	val countryCode: String = "",
	val latitude: Double? = null,
	val longitude: Double? = null,
	val startEpochDay: Long,
	val endEpochDay: Long,
	val homeAddress: String = "",
) {
	/** Nombre de jours du voyage (au moins un). */
	val dayCount: Int
		get() = (endEpochDay - startEpochDay + 1).coerceAtLeast(1).toInt()

	companion object {
		/**
		 * Formulaire d'un nouveau voyage : arrivée le jour [inToday], départ le lendemain.
		 */
		fun empty(inToday: Long): TripForm = TripForm(startEpochDay = inToday, endEpochDay = inToday + 1)

		/**
		 * Formulaire prérempli avec le voyage [inTrip].
		 */
		fun of(inTrip: Trip): TripForm = TripForm(
			cityText = listOf(inTrip.city.trim(), inTrip.country.trim()).filter { it.isNotEmpty() }.distinct().joinToString(", "),
			city = inTrip.city.trim(),
			country = inTrip.country,
			countryCode = inTrip.countryCode,
			latitude = inTrip.centerLatitude,
			longitude = inTrip.centerLongitude,
			startEpochDay = inTrip.startEpochDay,
			endEpochDay = inTrip.endEpochDay,
			homeAddress = inTrip.homeAddress,
		)
	}
}

/**
 * ViewModel de la création (tripId 0) ou de la modification d'un voyage : formulaire, villes proposées
 * pendant la saisie et enregistrement. Le formulaire est un état Compose (et non un flux) pour que la saisie
 * reste fluide.
 */
class TripEditorViewModel(
	private val repository: TripRepository,
	private val placeSearch: PlaceSearch,
	private val tripId: Long,
) : ViewModel() {
	/** Voyage modifié tel qu'il a été lu, ou null pour un nouveau voyage. */
	private var initial: Trip? = null

	/** Recherche de villes en attente ou en cours. */
	private var searchJob: Job? = null

	/** Formulaire, ou null pendant le chargement du voyage à modifier. */
	var form by mutableStateOf(if (tripId > 0) null else TripForm.empty(LocalDate.now().toEpochDay()))
		private set

	/** Villes proposées sous le champ « Où allez-vous ? ». */
	var suggestions by mutableStateOf<List<SearchResult>>(emptyList())
		private set

	/** Vrai pendant l'enregistrement. */
	var saving by mutableStateOf(false)
		private set

	init {
		if (tripId > 0) {
			viewModelScope.launch {
				val vTrip = repository.tripOnce(tripId)
				initial = vTrip
				form = vTrip?.let { TripForm.of(it) } ?: TripForm.empty(LocalDate.now().toEpochDay())
			}
		}
	}

	/**
	 * Saisie [inText] dans le champ de la ville : la ville retenue suit le texte (le pays et la position sont
	 * oubliés) et des villes sont cherchées après un court délai.
	 */
	fun setCityText(inText: String) {
		val vForm = form ?: return
		form = vForm.copy(
			cityText = inText,
			city = inText.substringBefore(',').trim(),
			country = "",
			countryCode = "",
			latitude = null,
			longitude = null,
		)
		searchJob?.cancel()
		val vQuery = inText.trim()
		if (vQuery.length < kMinQueryLength) {
			suggestions = emptyList()
			return
		}
		searchJob = viewModelScope.launch {
			delay(kSearchDelay)
			suggestions = safeSearch(vQuery, kMaxSuggestions).distinctBy { suggestionLabel(it) }
		}
	}

	/**
	 * Choix de la ville proposée [inResult] : ville, pays, code du pays et centre de la carte.
	 */
	fun pickSuggestion(inResult: SearchResult) {
		val vForm = form ?: return
		searchJob?.cancel()
		suggestions = emptyList()
		form = vForm.copy(
			cityText = suggestionLabel(inResult),
			city = inResult.name.trim(),
			country = inResult.country.trim(),
			countryCode = inResult.countryCode,
			latitude = inResult.latitude,
			longitude = inResult.longitude,
		)
	}

	/**
	 * Nouvelles dates : arrivée [inStart] et départ [inEnd] (ramené au jour d'arrivée s'il le précède).
	 */
	fun setDates(
		inStart: Long,
		inEnd: Long,
	) {
		val vForm = form ?: return
		form = vForm.copy(startEpochDay = inStart, endEpochDay = inEnd.coerceAtLeast(inStart))
	}

	/**
	 * Saisie [inText] de l'adresse du logement.
	 */
	fun setHomeAddress(inText: String) {
		val vForm = form ?: return
		form = vForm.copy(homeAddress = inText)
	}

	/**
	 * Crée ou met à jour le voyage, puis appelle [inDone] avec son identifiant.
	 */
	fun save(inDone: (Long) -> Unit) {
		val vForm = form ?: return
		if (saving || vForm.city.isBlank()) return
		saving = true
		searchJob?.cancel()
		suggestions = emptyList()
		viewModelScope.launch {
			val vId = try {
				persist(vForm)
			} finally {
				saving = false
			}
			inDone(vId)
		}
	}

	/**
	 * Enregistre le formulaire [inForm] et rend l'identifiant du voyage. Une adresse de logement nouvelle est
	 * cherchée pour placer le logement sur la carte (au mieux : sans réponse, il reste sans position).
	 */
	private suspend fun persist(inForm: TripForm): Long {
		val vInitial = initial
		val vCity = inForm.city.trim()
		val vHome = inForm.homeAddress.trim()
		var vHomeLatitude = vInitial?.homeLatitude
		var vHomeLongitude = vInitial?.homeLongitude
		if (vHome != vInitial?.homeAddress.orEmpty().trim()) {
			val vPoint = if (vHome.isEmpty()) null else searchHome(vHome, vCity)
			vHomeLatitude = vPoint?.latitude
			vHomeLongitude = vPoint?.longitude
		}
		val vKind = kindFor(inForm.dayCount)
		if (vInitial == null) {
			return repository.createTrip(
				Trip(
					name = vCity,
					city = vCity,
					kind = vKind,
					startEpochDay = inForm.startEpochDay,
					endEpochDay = inForm.endEpochDay,
					centerLatitude = inForm.latitude,
					centerLongitude = inForm.longitude,
					country = inForm.country,
					countryCode = inForm.countryCode,
					accentColor = accentFor(vCity),
					homeAddress = vHome,
					homeLatitude = vHomeLatitude,
					homeLongitude = vHomeLongitude,
				),
			)
		}
		val vOldCity = vInitial.city.trim()
		val vSameCity = vCity.equals(vOldCity, ignoreCase = true)
		// Même ville retapée sans choisir de proposition : on garde son pays et sa position.
		val vKeepPlace = vSameCity && inForm.latitude == null && inForm.country.isEmpty()
		repository.updateTrip(
			vInitial.copy(
				// Un nom qui reprenait la ville la suit ; un nom choisi est gardé.
				name = if (vInitial.name.isBlank() || vInitial.name.trim() == vOldCity) vCity else vInitial.name,
				city = vCity,
				kind = vKind,
				startEpochDay = inForm.startEpochDay,
				endEpochDay = inForm.endEpochDay,
				centerLatitude = if (vKeepPlace) vInitial.centerLatitude else inForm.latitude,
				centerLongitude = if (vKeepPlace) vInitial.centerLongitude else inForm.longitude,
				country = if (vKeepPlace) vInitial.country else inForm.country,
				countryCode = if (vKeepPlace) vInitial.countryCode else inForm.countryCode,
				// L'accent proposé d'après l'ancienne ville suit la nouvelle ville.
				accentColor = if (!vSameCity && vInitial.accentColor == accentFor(vOldCity)) accentFor(vCity) else vInitial.accentColor,
				homeAddress = vHome,
				homeLatitude = vHomeLatitude,
				homeLongitude = vHomeLongitude,
			),
		)
		return vInitial.id
	}

	/**
	 * Position de l'adresse du logement [inAddress], cherchée dans la ville [inCity] puis seule, ou null.
	 */
	private suspend fun searchHome(
		inAddress: String,
		inCity: String,
	): SearchResult? = withTimeoutOrNull(kHomeSearchTimeout) {
		val vInCity = if (inCity.isNotEmpty() && !inAddress.contains(inCity, ignoreCase = true)) "$inAddress, $inCity" else inAddress
		safeSearch(vInCity, 1).firstOrNull() ?: if (vInCity != inAddress) safeSearch(inAddress, 1).firstOrNull() else null
	}

	/**
	 * Recherche [inQuery] (au plus [inMax] résultats) qui rend une liste vide en cas d'erreur.
	 */
	private suspend fun safeSearch(
		inQuery: String,
		inMax: Int,
	): List<SearchResult> = try {
		placeSearch.search(inQuery, inMax)
	} catch (vCancel: CancellationException) {
		throw vCancel
	} catch (vError: Exception) {
		emptyList()
	}
}

/**
 * Date en cours de choix dans le formulaire.
 */
private enum class PickedDate {
	/** Aucun sélecteur ouvert. */
	NONE,

	/** Jour d'arrivée. */
	START,

	/** Jour de départ. */
	END,
}

/**
 * Création (tripId 0 : « Nouveau voyage », « C'est parti ! ») ou modification (« Modifier le voyage »,
 * « Enregistrer ») d'un voyage. [inSaved] reçoit l'identifiant du voyage enregistré.
 */
@Composable
fun TripEditorScreen(
	inContainer: AppContainer,
	inTripId: Long,
	inBack: () -> Unit,
	inSaved: (Long) -> Unit,
	inImport: () -> Unit = {},
) {
	val vModel: TripEditorViewModel = viewModel(
		factory = viewModelFactory { initializer { TripEditorViewModel(inContainer.repository, inContainer.placeSearch, inTripId) } },
	)
	val vIsNew = inTripId == 0L
	val vForm = vModel.form
	if (vForm == null) {
		// Voyage à modifier en cours de lecture.
		Column(Modifier.fillMaxSize().background(Tourist.colors.background).statusBarsPadding()) {
			TopBar(onBack = inBack, inTitle = "Modifier le voyage")
		}
	} else {
		TripEditorContent(
			inForm = vForm,
			inIsNew = vIsNew,
			inSuggestions = vModel.suggestions,
			inSaving = vModel.saving,
			onBack = inBack,
			onCityChange = vModel::setCityText,
			onPickSuggestion = vModel::pickSuggestion,
			onDatesChange = vModel::setDates,
			onHomeChange = vModel::setHomeAddress,
			onSave = { vModel.save(inSaved) },
			onImport = if (vIsNew) inImport else null,
		)
	}
}

/**
 * Formulaire d'un voyage (7.2), sans état extérieur : « Où allez-vous ? » avec les villes proposées,
 * « Arrivée » et « Départ » (sélecteurs de date Material), durée du séjour, « Point de départ (facultatif) »,
 * puis le bouton plein du bas. Le type de séjour n'est pas demandé : il découle des dates.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripEditorContent(
	inForm: TripForm,
	inIsNew: Boolean,
	inSuggestions: List<SearchResult>,
	inSaving: Boolean,
	onBack: () -> Unit,
	onCityChange: (String) -> Unit,
	onPickSuggestion: (SearchResult) -> Unit,
	onDatesChange: (Long, Long) -> Unit,
	onHomeChange: (String) -> Unit,
	onSave: () -> Unit,
	modifier: Modifier = Modifier,
	onImport: (() -> Unit)? = null,
) {
	val vColors = Tourist.colors
	val vFocusManager = LocalFocusManager.current
	var vPicking by rememberSaveable { mutableStateOf(PickedDate.NONE) }

	Column(modifier.fillMaxSize().background(vColors.background).statusBarsPadding().imePadding()) {
		TopBar(onBack = onBack, inTitle = if (inIsNew) "Nouveau voyage" else "Modifier le voyage") {
			// Hors maquette : import d'un voyage complet au format JSON.
			if (onImport != null) SmallActionPill("Importer", onImport, inIcon = TouristIcons.Import)
		}
		Column(
			Modifier
				.weight(1f)
				.verticalScroll(rememberScrollState())
				.padding(start = kScreenPadding, end = kScreenPadding, top = 8.dp, bottom = 16.dp),
			verticalArrangement = Arrangement.spacedBy(24.dp),
		) {
			Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
				FieldLabel("Où allez-vous ?")
				TouristField(
					inValue = inForm.cityText,
					inIcon = TouristIcons.Pin,
					onValueChange = onCityChange,
					inPlaceholder = "Ville à visiter",
					inLabel = "Où allez-vous ?",
					inIconTint = vColors.brandStrong,
					inCapitalization = KeyboardCapitalization.Words,
					onImeAction = { vFocusManager.clearFocus() },
				)
				if (inSuggestions.isNotEmpty()) {
					CitySuggestions(inSuggestions, onPick = { vResult ->
						vFocusManager.clearFocus()
						onPickSuggestion(vResult)
					})
				}
			}
			Column {
				Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
					DateField("Arrivée", inForm.startEpochDay, onClick = { vPicking = PickedDate.START }, modifier = Modifier.weight(1f))
					DateField("Départ", inForm.endEpochDay, onClick = { vPicking = PickedDate.END }, modifier = Modifier.weight(1f))
				}
				Row(
					Modifier.padding(top = 12.dp),
					verticalAlignment = Alignment.CenterVertically,
					horizontalArrangement = Arrangement.spacedBy(8.dp),
				) {
					Icon(TouristIcons.Clock, contentDescription = null, tint = vColors.brandStrong, modifier = Modifier.size(16.dp))
					Text(
						Formats.stay(inForm.dayCount),
						fontSize = 13.sp,
						lineHeight = 18.sp,
						fontWeight = FontWeight.SemiBold,
						fontFamily = MaterialTheme.typography.bodyMedium.fontFamily,
						color = vColors.brandStrong,
					)
				}
			}
			Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
				FieldLabel("Point de départ", inHint = "(facultatif)")
				TouristField(
					inValue = inForm.homeAddress,
					inIcon = TouristIcons.Home,
					onValueChange = onHomeChange,
					inPlaceholder = "Adresse de l'hôtel ou du logement",
					inLabel = "Point de départ (facultatif)",
					onImeAction = { vFocusManager.clearFocus() },
					inTextStyle = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium),
				)
				Text(
					"Il servira de départ et d'arrivée à vos parcours sur la carte.",
					fontSize = 13.sp,
					lineHeight = 18.sp,
					fontFamily = MaterialTheme.typography.bodyMedium.fontFamily,
					color = vColors.muted,
				)
			}
		}
		PrimaryButton(
			if (inIsNew) "C'est parti !" else "Enregistrer",
			onClick = {
				vFocusManager.clearFocus()
				onSave()
			},
			modifier = Modifier
				.navigationBarsPadding()
				.padding(start = kScreenPadding, end = kScreenPadding, top = 12.dp, bottom = 24.dp)
				.fillMaxWidth(),
			inHeight = 56.dp,
			inEnabled = inForm.city.isNotBlank() && !inSaving,
		)
	}

	when (vPicking) {
		PickedDate.START -> TripDatePicker(
			inTitle = "Date d'arrivée",
			inInitialDay = inForm.startEpochDay,
			inMinDay = null,
			onConfirm = { vDay ->
				// Le départ reste en place, sauf s'il tombe avant la nouvelle arrivée : la durée est alors gardée.
				val vSpan = inForm.endEpochDay - inForm.startEpochDay
				onDatesChange(vDay, if (inForm.endEpochDay < vDay) vDay + vSpan else inForm.endEpochDay)
			},
			onDismiss = { vPicking = PickedDate.NONE },
		)
		PickedDate.END -> TripDatePicker(
			inTitle = "Date de départ",
			inInitialDay = inForm.endEpochDay,
			inMinDay = inForm.startEpochDay,
			onConfirm = { vDay -> onDatesChange(inForm.startEpochDay, vDay) },
			onDismiss = { vPicking = PickedDate.NONE },
		)
		PickedDate.NONE -> Unit
	}
}

/**
 * Champ de date en lecture seule (« Arrivée », « Ven. 12 mars ») qui ouvre un sélecteur de date.
 */
@Composable
private fun DateField(
	inLabel: String,
	inEpochDay: Long,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
) {
	val vDate = Formats.weekDayMonth(inEpochDay)
	Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
		FieldLabel(inLabel)
		TouristField(
			inValue = vDate,
			inIcon = TouristIcons.Calendar,
			onClick = onClick,
			inLabel = "$inLabel, $vDate",
			inTextStyle = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
		)
	}
}

/**
 * Villes proposées sous le champ « Où allez-vous ? » : carte blanche arrondie, une ligne par ville
 * (« Lisbonne, Portugal »).
 */
@Composable
private fun CitySuggestions(
	inSuggestions: List<SearchResult>,
	onPick: (SearchResult) -> Unit,
) {
	val vColors = Tourist.colors
	val vShape = RoundedCornerShape(14.dp)
	Column(Modifier.fillMaxWidth().clip(vShape).background(vColors.surface).border(1.dp, vColors.border, vShape)) {
		inSuggestions.forEachIndexed { vIndex, vResult ->
			if (vIndex > 0) {
				Box(Modifier.fillMaxWidth().padding(start = 46.dp).height(1.dp).background(vColors.divider))
			}
			Row(
				Modifier
					.fillMaxWidth()
					.heightIn(min = 48.dp)
					.clickable(role = Role.Button, onClick = { onPick(vResult) })
					.padding(horizontal = 16.dp, vertical = 12.dp),
				verticalAlignment = Alignment.CenterVertically,
				horizontalArrangement = Arrangement.spacedBy(12.dp),
			) {
				Icon(TouristIcons.Pin, contentDescription = null, tint = vColors.muted, modifier = Modifier.size(18.dp))
				Text(
					suggestionLabel(vResult),
					fontSize = 15.sp,
					lineHeight = 20.sp,
					fontWeight = FontWeight.Medium,
					fontFamily = MaterialTheme.typography.bodyMedium.fontFamily,
					color = vColors.ink,
				)
			}
		}
	}
}

/**
 * Sélecteur de date Material dans une boîte de dialogue, ouvert sur le jour [inInitialDay] ; les jours
 * avant [inMinDay] (s'il est donné) ne peuvent pas être choisis. [onConfirm] reçoit le jour choisi.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TripDatePicker(
	inTitle: String,
	inInitialDay: Long,
	inMinDay: Long?,
	onConfirm: (Long) -> Unit,
	onDismiss: () -> Unit,
) {
	val vState = rememberDatePickerState(
		initialSelectedDateMillis = inInitialDay * kDayMillis,
		selectableDates = object : SelectableDates {
			/** Vrai si le jour [utcTimeMillis] (minuit UTC) peut être choisi. */
			override fun isSelectableDate(utcTimeMillis: Long): Boolean =
				inMinDay == null || Math.floorDiv(utcTimeMillis, kDayMillis) >= inMinDay

			/** Vrai si l'année [year] contient des jours qui peuvent être choisis. */
			override fun isSelectableYear(year: Int): Boolean =
				inMinDay == null || year >= LocalDate.ofEpochDay(inMinDay).year
		},
	)
	DatePickerDialog(
		onDismissRequest = onDismiss,
		confirmButton = {
			TextButton(
				onClick = {
					vState.selectedDateMillis?.let { onConfirm(Math.floorDiv(it, kDayMillis)) }
					onDismiss()
				},
			) { Text("Valider") }
		},
		dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } },
	) {
		DatePicker(
			state = vState,
			title = { Text(inTitle, modifier = Modifier.padding(start = 24.dp, end = 12.dp, top = 16.dp)) },
		)
	}
}
