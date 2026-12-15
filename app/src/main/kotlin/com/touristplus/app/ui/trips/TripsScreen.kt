package com.touristplus.app.ui.trips

import android.content.ActivityNotFoundException
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.touristplus.app.AppContainer
import com.touristplus.app.data.Trip
import com.touristplus.app.data.TripOverview
import com.touristplus.app.data.TripRepository
import com.touristplus.app.data.kindFor
import com.touristplus.app.domain.Formats
import com.touristplus.app.ui.components.AccentLabel
import com.touristplus.app.ui.components.CircleIconButton
import com.touristplus.app.ui.components.CircleStyle
import com.touristplus.app.ui.components.CityInitial
import com.touristplus.app.ui.components.EmptyState
import com.touristplus.app.ui.components.InfoPill
import com.touristplus.app.ui.components.PrimaryButton
import com.touristplus.app.ui.components.RoundFab
import com.touristplus.app.ui.components.SectionHeader
import com.touristplus.app.ui.components.TextLink
import com.touristplus.app.ui.components.TouristField
import com.touristplus.app.ui.components.TouristFilterChip
import com.touristplus.app.ui.components.VisitedStamp
import com.touristplus.app.ui.components.daysLabel
import com.touristplus.app.ui.components.kNoBreak
import com.touristplus.app.ui.components.label
import com.touristplus.app.ui.theme.ProvideTripAccent
import com.touristplus.app.ui.theme.Tourist
import com.touristplus.app.ui.theme.TouristIcons
import com.touristplus.app.ui.theme.kScreenPadding
import com.touristplus.app.ui.theme.tripAccentOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.Normalizer
import java.time.LocalDate

/** Marge haute de l'écran, sous la barre d'état. */
private val kTopPadding = 28.dp

/** Espace vertical entre les blocs de l'accueil. */
private val kBlockGap = 20.dp

/** Espace entre les lignes de la section « Voyages passés » (ou « Autres voyages »). */
private val kRowGap = 12.dp

/** Marge basse de la liste, pour que le bouton flottant (56 dp à 20 dp du bas) ne cache rien. */
private val kFabClearance = 96.dp

/** Nombre de lignes de voyages passés affichées avant « Tout voir ». */
private const val kCollapsedRows = 3

/** Accents et signes diacritiques, retirés pour la recherche. */
private val kDiacritics = Regex("\\p{M}+")

/** Premières lettres qui demandent une élision (« Souvenir d'Amsterdam »). */
private const val kVowels = "aeiouyàâäéèêëîïôöùûüœæ"

/**
 * ViewModel de l'accueil « Mes voyages » : liste triée des voyages et photo de chaque voyage.
 */
class TripsViewModel(private val repository: TripRepository) : ViewModel() {
	/** Voyages : en cours et à venir d'abord (le plus proche en tête), puis passés (le plus récent en tête). */
	val trips: StateFlow<List<TripOverview>?> = repository.tripOverviews
		.map { inTrips -> sortTrips(inTrips, LocalDate.now().toEpochDay()) }
		.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

	/**
	 * Prépare une photo prise avec l'appareil : nom du futur fichier et adresse à donner à l'appareil photo.
	 */
	fun newCameraPhoto(): Pair<String, Uri> = repository.newCameraPhoto()

	/**
	 * Remplace la photo du voyage [inTripId] par l'image [inUri] de la galerie ; [onFailure] est appelé si elle
	 * ne peut pas être lue.
	 */
	fun setPhoto(
		inTripId: Long,
		inUri: Uri,
		onFailure: () -> Unit,
	) {
		viewModelScope.launch {
			if (!repository.setTripPhoto(inTripId, inUri)) onFailure()
		}
	}

	/**
	 * Remplace la photo du voyage [inTripId] par le fichier [inFileName] (photo prise), ou revient à
	 * l'illustration avec null.
	 */
	fun setPhotoFile(
		inTripId: Long,
		inFileName: String?,
	) {
		viewModelScope.launch { repository.setTripPhotoFile(inTripId, inFileName) }
	}

	/**
	 * Oublie la photo [inFileName] préparée pour l'appareil photo, qui a été annulé.
	 */
	fun discardCameraPhoto(inFileName: String) {
		viewModelScope.launch { repository.discardCameraPhoto(inFileName) }
	}

	/**
	 * Photo du voyage [inTrip] décodée pour une largeur d'environ [inWidthPx] pixels, ou null s'il garde
	 * l'illustration par défaut.
	 */
	suspend fun loadPhoto(
		inTrip: Trip,
		inWidthPx: Int,
	): ImageBitmap? {
		val vFile = withContext(Dispatchers.IO) { repository.tripPhoto(inTrip) } ?: return null
		return loadTripPhoto(vFile, inWidthPx)
	}

	companion object {
		/**
		 * Voyages en cours et à venir (du plus proche au plus lointain), puis passés (du plus récent au plus ancien).
		 */
		fun sortTrips(
			inTrips: List<TripOverview>,
			inToday: Long,
		): List<TripOverview> {
			val (vPast, vComing) = inTrips.partition { it.trip.endEpochDay < inToday }
			return vComing.sortedBy { it.trip.startEpochDay } + vPast.sortedByDescending { it.trip.startEpochDay }
		}
	}
}

/**
 * Filtre de l'accueil (puces « Tous / À venir / Passés »).
 *
 * @property label texte de la puce.
 */
enum class TripFilter(val label: String) {
	/** Tous les voyages. */
	ALL("Tous"),

	/** Voyages en cours ou à venir. */
	COMING("À venir"),

	/** Voyages terminés. */
	PAST("Passés"),
}

/**
 * Voyages affichés sur l'accueil pour un filtre et une recherche.
 *
 * @property heroes voyages affichés en grande carte (photo, compte à rebours, pastilles), du plus proche au
 * plus lointain : tous les voyages en cours ou à venir, ou à défaut le plus récent des voyages passés.
 * @property others voyages affichés en lignes compactes, dans l'ordre de la liste.
 * @property othersArePast vrai si les lignes ne sont que des voyages passés sous des voyages à venir
 * (titre « Voyages passés » plutôt qu'« Autres voyages »).
 */
private class TripSelection(
	val heroes: List<TripOverview>,
	val others: List<TripOverview>,
	val othersArePast: Boolean,
)

/**
 * État d'un voyage par rapport à aujourd'hui : « En cours », « Demain », « Dans 12 jours », « Terminé »
 * (espace fine insécable entre le nombre et « jours »).
 */
fun tripStatus(
	inTrip: Trip,
	inToday: Long = LocalDate.now().toEpochDay(),
): String = when {
	inToday in inTrip.startEpochDay..inTrip.endEpochDay -> "En cours"
	inTrip.endEpochDay < inToday -> "Terminé"
	inTrip.startEpochDay - inToday == 1L -> "Demain"
	else -> "Dans ${inTrip.startEpochDay - inToday}${Formats.kThinSpace}jours"
}

/**
 * Étiquette d'accent de la grande carte : « Cap sur Lisbonne dans 88 jours », « Cap sur Lisbonne demain »,
 * « Cap sur Lisbonne aujourd'hui », « Lisbonne : jour 2 sur 3 » (voyage en cours), « Souvenir de Rome » (passé).
 */
fun heroLabel(
	inTrip: Trip,
	inToday: Long,
): String {
	val vCity = inTrip.city.trim().ifEmpty { inTrip.name.trim() }
	val vUntil = inTrip.startEpochDay - inToday
	return when {
		inTrip.endEpochDay < inToday -> "Souvenir ${ofCity(vCity)}"
		vUntil == 0L -> "Cap sur $vCity aujourd'hui"
		vUntil < 0L -> "$vCity$kNoBreak: jour ${-vUntil + 1} sur ${inTrip.dayCount}"
		vUntil == 1L -> "Cap sur $vCity demain"
		else -> "Cap sur $vCity dans ${daysLabel(vUntil.toInt())}"
	}
}

/**
 * Complément « de {ville} », élidé devant une voyelle (« d'Amsterdam »).
 */
private fun ofCity(inCity: String): String =
	if (inCity.firstOrNull()?.let { it.lowercaseChar() in kVowels } == true) "d'$inCity" else "de $inCity"

/**
 * Ligne « Pays · Type · Dates » d'un voyage : « Portugal · Week-end · 12–14 mars » ; pour un voyage passé,
 * « Italie · août 2026 ». Le pays est omis s'il est inconnu ; le type est déduit des dates.
 */
fun tripMeta(
	inTrip: Trip,
	inToday: Long,
): String {
	val vParts = if (inTrip.endEpochDay < inToday) {
		listOf(inTrip.country, Formats.monthYear(inTrip.startEpochDay))
	} else {
		listOf(inTrip.country, kindFor(inTrip.dayCount).label, Formats.compactPeriod(inTrip.startEpochDay, inTrip.endEpochDay))
	}
	return vParts.filter { it.isNotBlank() }.joinToString(" · ")
}

/**
 * Ligne « Pays · Type · Dates » de la grande carte, toujours avec le type et les dates (même pour un voyage passé).
 */
private fun heroMeta(inTrip: Trip): String =
	listOf(inTrip.country, kindFor(inTrip.dayCount).label, Formats.compactPeriod(inTrip.startEpochDay, inTrip.endEpochDay))
		.filter { it.isNotBlank() }
		.joinToString(" · ")

/**
 * Nombre suivi de son nom au singulier ou au pluriel, séparés par une espace insécable : « 1 étape », « 14 étapes ».
 */
private fun countLabel(
	inCount: Int,
	inSingular: String,
	inPlural: String,
): String = "$inCount$kNoBreak${if (inCount <= 1) inSingular else inPlural}"

/**
 * Texte sans accents et en minuscules, pour comparer une recherche.
 */
private fun folded(inText: String): String = Normalizer.normalize(inText, Normalizer.Form.NFD).replace(kDiacritics, "").lowercase()

/**
 * Voyages de [inTrips] retenus par le filtre [inFilter] et la recherche [inQuery] (nom ou ville) : tous les
 * voyages en cours ou à venir sont mis en avant en grande carte (à défaut, le plus récent des voyages passés),
 * les voyages passés suivent en lignes.
 */
private fun selectTrips(
	inTrips: List<TripOverview>,
	inFilter: TripFilter,
	inQuery: String,
	inToday: Long,
): TripSelection {
	val vQuery = folded(inQuery.trim())
	val vMatching = TripsViewModel.sortTrips(inTrips, inToday).filter { vOverview ->
		vQuery.isEmpty() || folded(vOverview.trip.name).contains(vQuery) || folded(vOverview.trip.city).contains(vQuery)
	}
	val vFiltered = when (inFilter) {
		TripFilter.ALL -> vMatching
		TripFilter.COMING -> vMatching.filter { it.trip.endEpochDay >= inToday }
		TripFilter.PAST -> vMatching.filter { it.trip.endEpochDay < inToday }
	}
	val vComing = vFiltered.filter { it.trip.endEpochDay >= inToday }
	val vHeroes = vComing.ifEmpty { listOfNotNull(vFiltered.firstOrNull()) }
	return TripSelection(vHeroes, vFiltered.filter { vOverview -> vHeroes.none { it === vOverview } }, othersArePast = vComing.isNotEmpty())
}

/**
 * Accueil « Mes voyages » (7.1) : en-tête, filtres, carte du prochain voyage, autres voyages et bouton
 * « Nouveau voyage ». Le bouton photo de la carte ouvre la feuille « Photo du voyage ».
 */
@Composable
fun TripsScreen(
	inContainer: AppContainer,
	inOpenTrip: (Long) -> Unit,
	inNewTrip: () -> Unit,
	inOpenSettings: () -> Unit = {},
) {
	val vModel: TripsViewModel = viewModel(factory = viewModelFactory { initializer { TripsViewModel(inContainer.repository) } })
	val vTrips by vModel.trips.collectAsStateWithLifecycle()
	val vContext = LocalContext.current
	val vWidthPx = LocalWindowInfo.current.containerSize.width.coerceAtLeast(720)
	// Voyage dont la feuille « Photo du voyage » est ouverte.
	var vSheetTripId by rememberSaveable { mutableStateOf<Long?>(null) }
	// Voyage qui recevra la photo prise ou choisie (gardé pendant que l'appareil photo ou la galerie est ouvert).
	var vPhotoTripId by rememberSaveable { mutableLongStateOf(0L) }
	// Fichier préparé pour l'appareil photo, en attente de son résultat.
	var vPendingPhoto by rememberSaveable { mutableStateOf<String?>(null) }

	val vCamera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { vTaken ->
		val vName = vPendingPhoto
		vPendingPhoto = null
		if (vName != null) {
			if (vTaken) vModel.setPhotoFile(vPhotoTripId, vName) else vModel.discardCameraPhoto(vName)
		}
	}
	val vGallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { vUri ->
		if (vUri != null) {
			vModel.setPhoto(vPhotoTripId, vUri, onFailure = {
				Toast.makeText(vContext, "Impossible de lire cette image", Toast.LENGTH_SHORT).show()
			})
		}
	}

	TripsContent(
		inTrips = vTrips,
		inToday = LocalDate.now().toEpochDay(),
		onOpen = inOpenTrip,
		onNew = inNewTrip,
		onEditPhoto = { vSheetTripId = it.id },
		inLoadPhoto = { vModel.loadPhoto(it, vWidthPx) },
		onSettings = inOpenSettings,
	)

	val vSheetTrip = vSheetTripId?.let { vId -> vTrips?.firstOrNull { it.trip.id == vId }?.trip }
	if (vSheetTrip != null) {
		TripPhotoSheet(
			inHasPhoto = vSheetTrip.photoFileName != null,
			onDismiss = { vSheetTripId = null },
			onCamera = {
				vSheetTripId = null
				vPhotoTripId = vSheetTrip.id
				val (vName, vUri) = vModel.newCameraPhoto()
				vPendingPhoto = vName
				try {
					vCamera.launch(vUri)
				} catch (vError: ActivityNotFoundException) {
					vPendingPhoto = null
					vModel.discardCameraPhoto(vName)
					Toast.makeText(vContext, "Aucune application d'appareil photo", Toast.LENGTH_SHORT).show()
				}
			},
			onGallery = {
				vSheetTripId = null
				vPhotoTripId = vSheetTrip.id
				vGallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
			},
			onReset = {
				vSheetTripId = null
				vModel.setPhotoFile(vSheetTrip.id, null)
			},
		)
	}
}

/**
 * Contenu de l'accueil, sans état extérieur : [inTrips] (null pendant le chargement), filtres et recherche,
 * grandes cartes des voyages en cours et à venir, voyages passés en lignes et bouton flottant. [inLoadPhoto] décode la photo
 * d'un voyage (null : illustration par défaut). [onSettings] ouvre les réglages.
 */
@Composable
fun TripsContent(
	inTrips: List<TripOverview>?,
	inToday: Long,
	onOpen: (Long) -> Unit,
	onNew: () -> Unit,
	onEditPhoto: (Trip) -> Unit,
	modifier: Modifier = Modifier,
	inLoadPhoto: suspend (Trip) -> ImageBitmap? = { null },
	onSettings: () -> Unit = {},
) {
	val vColors = Tourist.colors
	var vFilter by rememberSaveable { mutableStateOf(TripFilter.ALL) }
	var vSearching by rememberSaveable { mutableStateOf(false) }
	var vQuery by rememberSaveable { mutableStateOf("") }
	var vExpanded by rememberSaveable { mutableStateOf(false) }

	Box(modifier.fillMaxSize().background(vColors.background).statusBarsPadding()) {
		if (inTrips != null && inTrips.isEmpty()) {
			Column(Modifier.fillMaxSize()) {
				TripsHeader(
					inSearching = false,
					onToggleSearch = null,
					onSettings = onSettings,
					modifier = Modifier.padding(start = kScreenPadding, end = kScreenPadding, top = kTopPadding),
				)
				EmptyState(
					inTitle = "Aucun voyage pour l'instant",
					inText = "Une journée, un week-end ou des vacances : créez votre premier voyage pour organiser vos visites.",
					modifier = Modifier.weight(1f),
					inIcon = TouristIcons.Trips,
					inAction = {
						PrimaryButton(
							"Créer un voyage",
							onClick = onNew,
							modifier = Modifier.padding(top = 8.dp),
							inIcon = TouristIcons.Add,
							inHeight = 52.dp,
						)
					},
				)
			}
		} else {
			val vSelection = remember(inTrips, vFilter, vQuery, inToday) { selectTrips(inTrips.orEmpty(), vFilter, vQuery, inToday) }
			val vOthers = vSelection.others
			val vShown = if (vExpanded || vOthers.size <= kCollapsedRows) vOthers else vOthers.take(kCollapsedRows)

			LazyColumn(
				modifier = Modifier.fillMaxSize(),
				contentPadding = PaddingValues(start = kScreenPadding, end = kScreenPadding, top = kTopPadding, bottom = kFabClearance),
			) {
				item(key = "header") {
					TripsHeader(
						inSearching = vSearching,
						onToggleSearch = {
							vSearching = !vSearching
							if (!vSearching) vQuery = ""
						},
						onSettings = onSettings,
					)
				}
				if (vSearching) {
					item(key = "search") {
						TripSearchField(vQuery, onQueryChange = { vQuery = it }, modifier = Modifier.padding(top = kBlockGap))
					}
				}
				item(key = "filters") {
					Row(Modifier.padding(top = kBlockGap), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
						TripFilter.entries.forEach { vEntry ->
							TouristFilterChip(
								vEntry.label,
								inSelected = vEntry == vFilter,
								onClick = {
									vFilter = vEntry
									vExpanded = false
								},
							)
						}
					}
				}
				if (inTrips == null) return@LazyColumn
				if (vSelection.heroes.isEmpty()) {
					item(key = "none") {
						Text(
							when {
								vQuery.isNotBlank() -> "Aucun voyage ne correspond à « ${vQuery.trim()} »."
								vFilter == TripFilter.PAST -> "Aucun voyage terminé pour l'instant."
								else -> "Aucun voyage à venir pour l'instant."
							},
							style = MaterialTheme.typography.bodyMedium,
							color = vColors.muted,
							textAlign = TextAlign.Center,
							modifier = Modifier.fillMaxWidth().padding(top = 40.dp),
						)
					}
				} else {
					// Tous les voyages en cours ou à venir en grande carte (demande de Mathieu), du plus proche au plus lointain.
					items(vSelection.heroes, key = { "hero-${it.trip.id}" }) { vHero ->
						TripHeroCard(
							vHero,
							inToday,
							onOpen = { onOpen(vHero.trip.id) },
							onEditPhoto = { onEditPhoto(vHero.trip) },
							modifier = Modifier.padding(top = kBlockGap),
							inLoadPhoto = inLoadPhoto,
						)
					}
				}
				if (vOthers.isNotEmpty()) {
					item(key = "others-title") {
						SectionHeader(if (vSelection.othersArePast) "Voyages passés" else "Autres voyages", Modifier.padding(top = kBlockGap)) {
							if (vOthers.size > kCollapsedRows) {
								TextLink(if (vExpanded) "Voir moins" else "Tout voir", onClick = { vExpanded = !vExpanded })
							}
						}
					}
					items(vShown, key = { it.trip.id }) { vOverview ->
						TripListRow(vOverview, inToday, onClick = { onOpen(vOverview.trip.id) }, modifier = Modifier.padding(top = kRowGap))
					}
				}
			}

			RoundFab("Nouveau voyage", onClick = onNew, modifier = Modifier.align(Alignment.BottomEnd).padding(end = kScreenPadding, bottom = 20.dp))
		}
	}
}

/**
 * En-tête de l'accueil : « Bonjour, prêt à repartir ? », titre « Mes voyages » et bouton rond de recherche
 * (absent si [onToggleSearch] est null), qui devient « Fermer la recherche » pendant une recherche.
 */
@Composable
private fun TripsHeader(
	inSearching: Boolean,
	onToggleSearch: (() -> Unit)?,
	onSettings: () -> Unit,
	modifier: Modifier = Modifier,
) {
	val vColors = Tourist.colors
	Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
		Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
			Text(
				"Bonjour, prêt à repartir ?",
				fontSize = 14.sp,
				lineHeight = 18.sp,
				fontWeight = FontWeight.Medium,
				fontFamily = MaterialTheme.typography.bodyMedium.fontFamily,
				color = vColors.muted,
			)
			Text(
				"Mes voyages",
				style = MaterialTheme.typography.headlineLarge.copy(letterSpacing = (-0.5).sp),
				color = vColors.ink,
				modifier = Modifier.semantics { heading() },
			)
		}
		Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
			if (onToggleSearch != null) {
				CircleIconButton(
					if (inSearching) TouristIcons.Close else TouristIcons.Search,
					if (inSearching) "Fermer la recherche" else "Rechercher un voyage",
					onClick = onToggleSearch,
					inStyle = CircleStyle.OUTLINED,
					inIconSize = 20.dp,
					inTint = vColors.ink,
				)
			}
			// Hors maquette : accès aux réglages (apparence), dans le même style que la recherche.
			CircleIconButton(
				TouristIcons.Settings,
				"Réglages",
				onClick = onSettings,
				inStyle = CircleStyle.OUTLINED,
				inIconSize = 20.dp,
				inTint = vColors.ink,
			)
		}
	}
}

/**
 * Champ de recherche d'un voyage par nom ou par ville, qui prend le focus à son ouverture.
 */
@Composable
private fun TripSearchField(
	inQuery: String,
	onQueryChange: (String) -> Unit,
	modifier: Modifier = Modifier,
) {
	val vFocus = remember { FocusRequester() }
	val vFocusManager = LocalFocusManager.current
	TouristField(
		inValue = inQuery,
		inIcon = TouristIcons.Search,
		modifier = modifier.focusRequester(vFocus),
		onValueChange = onQueryChange,
		inPlaceholder = "Ville ou nom du voyage",
		inLabel = "Rechercher un voyage",
		inCapitalization = KeyboardCapitalization.Words,
		inImeAction = ImeAction.Search,
		onImeAction = { vFocusManager.clearFocus() },
		inTextStyle = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium),
	)
	LaunchedEffect(Unit) { runCatching { vFocus.requestFocus() } }
}

/**
 * Carte « Prochain voyage » (6.3) : bandeau de 140 dp (photo du voyage ou illustration par défaut sur le bleu
 * de marque) avec l'étiquette d'accent et le bouton photo, puis ville, « Pays · Type · Dates » et pastilles
 * jours, étapes et billets. Toute la carte, sauf le bouton photo, ouvre le voyage.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TripHeroCard(
	inOverview: TripOverview,
	inToday: Long,
	onOpen: () -> Unit,
	onEditPhoto: () -> Unit,
	modifier: Modifier = Modifier,
	inLoadPhoto: suspend (Trip) -> ImageBitmap? = { null },
) {
	val vTrip = inOverview.trip
	val vColors = Tourist.colors
	val vPhoto by produceState<ImageBitmap?>(null, vTrip.id, vTrip.photoFileName) {
		value = if (vTrip.photoFileName == null) null else inLoadPhoto(vTrip)
	}
	ProvideTripAccent(tripAccentOf(vTrip.accentColor)) {
		Box(modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(vColors.surface)) {
			Column(Modifier.fillMaxWidth().clickable(onClickLabel = "Ouvrir le voyage", role = Role.Button, onClick = onOpen)) {
				Box(Modifier.fillMaxWidth().height(140.dp).background(vColors.brand)) {
					val vBitmap = vPhoto
					if (vBitmap != null) {
						Image(vBitmap, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
					} else {
						TripIllustration(Modifier.align(Alignment.TopEnd))
					}
					// L'étiquette s'arrête avant le bouton photo (44 dp à 8 dp du bord).
					AccentLabel(heroLabel(vTrip, inToday), Modifier.padding(start = 20.dp, top = 16.dp, end = 64.dp))
				}
				Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 18.dp)) {
					Text(
						vTrip.city.ifBlank { vTrip.name },
						style = MaterialTheme.typography.headlineMedium.copy(letterSpacing = (-0.5).sp),
						color = vColors.ink,
					)
					Text(
						heroMeta(vTrip),
						fontSize = 14.sp,
						lineHeight = 20.sp,
						fontWeight = FontWeight.Medium,
						fontFamily = MaterialTheme.typography.bodyMedium.fontFamily,
						color = vColors.muted,
						modifier = Modifier.padding(top = 2.dp),
					)
					FlowRow(
						Modifier.padding(top = 12.dp),
						horizontalArrangement = Arrangement.spacedBy(8.dp),
						verticalArrangement = Arrangement.spacedBy(8.dp),
					) {
						InfoPill(TouristIcons.Calendar, daysLabel(vTrip.dayCount))
						InfoPill(TouristIcons.Pin, countLabel(inOverview.placeCount, "étape", "étapes"))
						InfoPill(TouristIcons.Ticket, countLabel(inOverview.attachmentCount, "billet", "billets"))
					}
				}
			}
			CircleIconButton(
				TouristIcons.Camera,
				"Modifier la photo du voyage",
				onClick = onEditPhoto,
				modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
				inStyle = CircleStyle.FLOATING,
				inIconSize = 20.dp,
				inTint = vColors.brandStrong,
			)
		}
	}
}

/**
 * Ligne d'un voyage (6.4) : vignette à l'initiale de la ville dans l'accent du voyage, nom, « Pays · Type ·
 * Date », tampon « VISITÉ » pour un voyage passé et chevron.
 */
@Composable
fun TripListRow(
	inOverview: TripOverview,
	inToday: Long,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
) {
	val vTrip = inOverview.trip
	val vColors = Tourist.colors
	val vAccent = tripAccentOf(vTrip.accentColor)
	Row(
		modifier
			.fillMaxWidth()
			.clip(RoundedCornerShape(18.dp))
			.background(vColors.surface)
			.clickable(onClick = onClick, role = Role.Button)
			.padding(14.dp),
		verticalAlignment = Alignment.CenterVertically,
		horizontalArrangement = Arrangement.spacedBy(14.dp),
	) {
		CityInitial(vTrip.city.ifBlank { vTrip.name }, vAccent.color, vAccent.onColor)
		Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
			Text(
				vTrip.name.ifBlank { vTrip.city },
				fontSize = 16.sp,
				lineHeight = 22.sp,
				fontWeight = FontWeight.Bold,
				fontFamily = MaterialTheme.typography.bodyMedium.fontFamily,
				color = vColors.ink,
				maxLines = 1,
				overflow = TextOverflow.Ellipsis,
			)
			Text(
				tripMeta(vTrip, inToday),
				fontSize = 13.sp,
				lineHeight = 18.sp,
				fontFamily = MaterialTheme.typography.bodyMedium.fontFamily,
				color = vColors.muted,
				maxLines = 2,
				overflow = TextOverflow.Ellipsis,
			)
		}
		if (vTrip.endEpochDay < inToday) {
			// Un accent clair (jaune tram) serait illisible en trait fin sur blanc : on prend sa teinte foncée.
			VisitedStamp(if (vAccent.color.luminance() > 0.45f) vAccent.ring else vAccent.color)
		}
		Icon(TouristIcons.ChevronRight, contentDescription = null, tint = vColors.muted, modifier = Modifier.size(20.dp))
	}
}
