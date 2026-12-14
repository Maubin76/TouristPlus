package com.touristplus.app.ui.map

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animate
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.touristplus.app.AppContainer
import com.touristplus.app.data.Place
import com.touristplus.app.data.TravelMode
import com.touristplus.app.data.Trip
import com.touristplus.app.domain.Formats
import com.touristplus.app.domain.Itinerary
import com.touristplus.app.domain.TimelineEntry
import com.touristplus.app.map.SearchResult
import com.touristplus.app.ui.components.CircleIconButton
import com.touristplus.app.ui.components.CircleStyle
import com.touristplus.app.ui.components.PrimaryButton
import com.touristplus.app.ui.components.SheetHandle
import com.touristplus.app.ui.components.TicketBadge
import com.touristplus.app.ui.components.TonalButton
import com.touristplus.app.ui.components.label
import com.touristplus.app.ui.theme.Tourist
import com.touristplus.app.ui.theme.TouristIcons
import com.touristplus.app.ui.trip.SearchState
import com.touristplus.app.ui.trip.TripViewModel
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Overlay
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay
import java.util.Locale
import kotlin.math.roundToInt

// Écran « Carte & parcours » (dossier de passation, 7.4).

/** Hauteur repliée du panneau de l'étape choisie (maquette : 208 dp). */
private val kPanelHeight = 208.dp

/** Forme du panneau du bas : coins hauts arrondis à 24 dp. */
private val kPanelShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)

/** Hauteur des commandes du haut sous la barre d'état (16 + 48 + 12 + 36 dp), avant leur mesure. */
private val kTopControlsHeight = 112.dp

/** Distance de glissement vers le bas au-delà de laquelle le panneau se ferme. */
private val kDismissDrag = 72.dp

/** Épaisseur du trait du parcours (6.10). */
private const val kRouteWidthDp = 4f

/** Zoom minimal quand la carte se centre sur l'utilisateur. */
private const val kMyLocationZoom = 16.0

/**
 * Lieu sur le point d'être ajouté au jour affiché (résultat de recherche ou appui long sur la carte).
 *
 * @property latitude latitude.
 * @property longitude longitude.
 * @property name nom du lieu, ou texte vide (appui long).
 * @property address adresse, ou texte vide si elle est inconnue.
 * @property loading vrai pendant la recherche de l'adresse.
 */
data class PendingPlace(
	val latitude: Double,
	val longitude: Double,
	val name: String,
	val address: String,
	val loading: Boolean = false,
)

/**
 * Actions de l'écran Carte (toutes facultatives, pour les aperçus).
 *
 * @property onBack retour à la frise.
 * @property onQueryChange saisie dans le champ « Ajouter un lieu… ».
 * @property onSearch lancement de la recherche.
 * @property onPickResult choix d'un résultat de recherche.
 * @property onClearSearch effacement de la recherche.
 * @property onSelectDay choix d'un jour.
 * @property onToggleStyle bascule entre le fond clair et le fond en couleurs.
 * @property onMyLocation bouton « Ma position ».
 * @property onOpenPlace « Voir la fiche » de l'étape.
 * @property onNavigate « Itinéraire » vers l'étape.
 * @property onDismissPanel panneau glissé vers le bas.
 * @property onConfirmPending ajout du lieu en attente.
 * @property onCancelPending abandon du lieu en attente.
 * @property onTopMeasured hauteur (pixels) des commandes du haut, barre d'état comprise.
 * @property onPanelMeasured hauteur (pixels) du panneau du bas, 0 s'il est caché.
 */
class MapActions(
	val onBack: () -> Unit = {},
	val onQueryChange: (String) -> Unit = {},
	val onSearch: () -> Unit = {},
	val onPickResult: (SearchResult) -> Unit = {},
	val onClearSearch: () -> Unit = {},
	val onSelectDay: (Int) -> Unit = {},
	val onToggleStyle: () -> Unit = {},
	val onMyLocation: () -> Unit = {},
	val onOpenPlace: (Long) -> Unit = {},
	val onNavigate: (Place) -> Unit = {},
	val onDismissPanel: () -> Unit = {},
	val onConfirmPending: () -> Unit = {},
	val onCancelPending: () -> Unit = {},
	val onTopMeasured: (Int) -> Unit = {},
	val onPanelMeasured: (Int) -> Unit = {},
)

/**
 * Carte & parcours du voyage [inTripId] : carte OpenStreetMap plein écran au style clair, points numérotés
 * et parcours du jour choisi (jour partagé avec la frise), recherche pour ajouter un lieu, panneau de
 * l'étape choisie. [inFocusPlaceId] (« Sur la carte » de la fiche) choisit cette étape et centre la carte
 * dessus. [inNewPlace] ouvre la création d'une étape (jour, latitude, longitude, nom, adresse).
 */
@Composable
fun MapScreen(
	inContainer: AppContainer,
	inTripId: Long,
	inFocusPlaceId: Long?,
	inBack: () -> Unit,
	inOpenPlace: (Long) -> Unit,
	inNewPlace: (Int, Double?, Double?, String, String) -> Unit,
) {
	val vModel: TripViewModel = viewModel(
		factory = viewModelFactory { initializer { TripViewModel(inContainer.repository, inContainer.placeSearch, inTripId) } },
	)
	val vSession = inContainer.session
	val vState by vModel.state.collectAsStateWithLifecycle()
	val vSearch by vModel.searching.collectAsStateWithLifecycle()
	val vSelectedDays by vSession.selectedDays.collectAsStateWithLifecycle()
	val vSelectedPlaces by vSession.selectedPlaces.collectAsStateWithLifecycle()
	val vContext = LocalContext.current
	val vDensity = LocalDensity.current
	val vStatusBar = WindowInsets.statusBars.getTop(vDensity)

	val vTrip = vState.trip
	val vDayCount = vTrip?.dayCount ?: 1
	val vDay = (vSelectedDays[inTripId] ?: 0).coerceIn(0, vDayCount - 1)
	val vEntries = vState.timeline.getOrNull(vDay)?.entries.orEmpty()

	var vMapView by remember { mutableStateOf<MapView?>(null) }
	var vLight by rememberSaveable { mutableStateOf(true) }
	var vQuery by rememberSaveable { mutableStateOf("") }
	var vPanelHidden by rememberSaveable { mutableStateOf(false) }
	var vFocusHandled by rememberSaveable { mutableStateOf(inFocusPlaceId == null) }
	var vFocusCentered by rememberSaveable { mutableStateOf(inFocusPlaceId == null) }
	var vPending by remember { mutableStateOf<PendingPlace?>(null) }
	var vTopPx by remember { mutableIntStateOf(0) }
	var vPanelPx by remember { mutableIntStateOf(0) }
	var vLocationOverlay by remember { mutableStateOf<MyLocationNewOverlay?>(null) }
	val vRouteOverlays = remember { mutableListOf<Overlay>() }
	val vPinColors = rememberPinColors()
	val vPainter = remember(vContext, vPinColors) { MapPinPainter(vContext, vPinColors) }

	// Étape du panneau : celle choisie si elle est de ce jour, sinon la première du jour.
	val vSelected = if (vPanelHidden) null else vEntries.firstOrNull { it.place.id == vSelectedPlaces[inTripId] } ?: vEntries.firstOrNull()
	val vHasTicket = vSelected?.let { vEntry -> vState.attachments[vEntry.place.id].orEmpty().any { it.isTicket } } ?: false

	// Centre de la ville cherché une fois le voyage chargé (si la carte ne le connaît pas encore).
	LaunchedEffect(vTrip != null) {
		if (vTrip != null) vModel.locateCity()
	}

	// Étape demandée par la fiche : elle devient l'étape choisie, et son jour le jour affiché.
	LaunchedEffect(vTrip != null, vState.places) {
		if (vFocusHandled || vTrip == null) return@LaunchedEffect
		vState.places.firstOrNull { it.id == inFocusPlaceId }?.let { vPlace ->
			vSession.selectDay(inTripId, Itinerary.dayOf(vPlace, vDayCount))
			vSession.selectPlace(inTripId, vPlace.id)
			vPanelHidden = false
		}
		vFocusHandled = true
	}

	// Cadrage : l'étape demandée, sinon les étapes placées du jour, sinon le centre de la ville.
	val vDayPoints = vEntries.mapNotNull { vEntry -> vEntry.place.point() }
	val vCityCenter = vTrip?.let { vValue -> vValue.centerLatitude?.let { vLat -> vValue.centerLongitude?.let { GeoPoint(vLat, it) } } }
	LaunchedEffect(vMapView, vFocusHandled, vTrip != null, vDay, vDayPoints, vCityCenter) {
		val vView = vMapView ?: return@LaunchedEffect
		if (!vFocusHandled || vTrip == null) return@LaunchedEffect
		val vTop = (if (vTopPx > 0) vTopPx else vStatusBar + with(vDensity) { kTopControlsHeight.roundToPx() }) + with(vDensity) { 8.dp.roundToPx() }
		val vBottom = (if (vPanelPx > 0) vPanelPx else with(vDensity) { kPanelHeight.roundToPx() }) + with(vDensity) { 8.dp.roundToPx() }
		if (!vFocusCentered) {
			val vFocusPlace = vState.places.firstOrNull { it.id == inFocusPlaceId }
			// Attente du passage au jour de l'étape demandée (le jour choisi arrive par la session).
			if (vFocusPlace != null && Itinerary.dayOf(vFocusPlace, vDayCount) != vDay) return@LaunchedEffect
			vFocusCentered = true
			val vFocusPoint = vFocusPlace?.point()
			if (vFocusPoint != null) {
				vView.frame(listOf(vFocusPoint), vTop, vBottom)
				return@LaunchedEffect
			}
		}
		when {
			vDayPoints.isNotEmpty() -> vView.frame(vDayPoints, vTop, vBottom)
			vCityCenter != null -> vView.centerOn(vCityCenter, kCityZoom)
		}
	}

	// Style des tuiles : clair et désaturé (maquettes) ou couleurs d'OpenStreetMap.
	LaunchedEffect(vMapView, vLight) {
		vMapView?.applyLightStyle(vLight)
	}

	// Mention des contributeurs d'OpenStreetMap, au-dessus du panneau du bas.
	LaunchedEffect(vMapView, vPanelPx) {
		vMapView?.placeCopyright(with(vDensity) { 12.dp.roundToPx() }, vPanelPx + with(vDensity) { 10.dp.roundToPx() })
	}

	// Points numérotés et parcours du jour, logement, lieu en attente.
	val vSelectedPinId = vSelected?.place?.id
	val vHome = vTrip?.let { vValue -> vValue.homeLatitude?.let { vLat -> vValue.homeLongitude?.let { GeoPoint(vLat, it) } } }
	val vCandidate = vPending?.let { GeoPoint(it.latitude, it.longitude) }
	val vOnPin by rememberUpdatedState { vPlaceId: Long ->
		vSession.selectPlace(inTripId, vPlaceId)
		vPanelHidden = false
	}
	LaunchedEffect(vMapView, vEntries, vSelectedPinId, vHome, vCandidate, vPainter) {
		vMapView?.drawDay(vRouteOverlays, vPainter, vPinColors.route, vEntries, vSelectedPinId, vHome, vCandidate) { vOnPin(it) }
	}

	// Appui long sur la carte : lieu à ajouter, avec l'adresse trouvée pour ce point.
	val vOnLongPress by rememberUpdatedState { vPoint: GeoPoint ->
		vPending = PendingPlace(vPoint.latitude, vPoint.longitude, "", "", loading = true)
		vModel.reverse(vPoint.latitude, vPoint.longitude) { vAddress ->
			// Le lieu en attente a pu être abandonné ou remplacé entre-temps.
			val vCurrent = vPending
			if (vCurrent != null && vCurrent.latitude == vPoint.latitude && vCurrent.longitude == vPoint.longitude) {
				vPending = vCurrent.copy(address = vAddress.orEmpty(), loading = false)
			}
		}
	}

	// « Ma position » : affichée par osmdroid une fois l'autorisation donnée, puis carte centrée dessus.
	val vShowMyLocation = {
		vMapView?.let { vView ->
			val vOverlay = vLocationOverlay ?: MyLocationNewOverlay(GpsMyLocationProvider(vContext), vView).also { vNew ->
				val vDot = vPainter.myLocation()
				vNew.setPersonIcon(vDot)
				vNew.setDirectionIcon(vDot)
				vNew.setPersonAnchor(0.5f, 0.5f)
				vNew.setDirectionAnchor(0.5f, 0.5f)
				vView.overlays.add(vNew)
				vLocationOverlay = vNew
			}
			vOverlay.enableMyLocation()
			val vZoom = maxOf(vView.zoomLevelDouble, kMyLocationZoom)
			val vFix = vOverlay.myLocation
			if (vFix != null) {
				vView.controller.animateTo(vFix, vZoom, null)
			} else {
				Toast.makeText(vContext, "Recherche de ta position…", Toast.LENGTH_SHORT).show()
				vOverlay.runOnFirstFix {
					vView.post { vOverlay.myLocation?.let { vView.controller.animateTo(it, vZoom, null) } }
				}
			}
			vView.invalidate()
		}
		Unit
	}
	val vPermissions = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { vGrants ->
		if (vGrants.values.any { it }) {
			vShowMyLocation()
		} else {
			Toast.makeText(vContext, "Sans accès à ta position, la carte ne peut pas te situer. Tu peux l'autoriser dans les réglages.", Toast.LENGTH_LONG).show()
		}
	}

	BackHandler(enabled = vSearch.results != null) { vModel.clearSearch() }

	MapContent(
		inTrip = vTrip,
		inDay = vDay,
		inEntries = vEntries,
		inSelected = vSelected,
		inHasTicket = vHasTicket,
		inQuery = vQuery,
		inSearch = vSearch,
		inLightStyle = vLight,
		inPending = vPending,
		inActions = MapActions(
			onBack = inBack,
			onQueryChange = { vQuery = it },
			onSearch = { vModel.search(vQuery) },
			onPickResult = { vResult ->
				vModel.clearSearch()
				vQuery = ""
				val vPoint = GeoPoint(vResult.latitude, vResult.longitude)
				vMapView?.controller?.animateTo(vPoint, maxOf(vMapView?.zoomLevelDouble ?: kPlaceZoom, kPlaceZoom - 1), null)
				vPending = PendingPlace(vResult.latitude, vResult.longitude, vResult.name, vResult.address)
			},
			onClearSearch = {
				vModel.clearSearch()
				vQuery = ""
			},
			onSelectDay = { vIndex ->
				vSession.selectDay(inTripId, vIndex)
				vPanelHidden = false
			},
			onToggleStyle = { vLight = !vLight },
			onMyLocation = {
				val vGranted = listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION).any {
					ContextCompat.checkSelfPermission(vContext, it) == PackageManager.PERMISSION_GRANTED
				}
				if (vGranted) {
					vShowMyLocation()
				} else {
					vPermissions.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
				}
			},
			onOpenPlace = inOpenPlace,
			onNavigate = { openNavigation(vContext, it) },
			onDismissPanel = { vPanelHidden = true },
			onConfirmPending = {
				vPending?.let { inNewPlace(vDay, it.latitude, it.longitude, it.name, it.address) }
				vPending = null
			},
			onCancelPending = { vPending = null },
			onTopMeasured = { vTopPx = it },
			onPanelMeasured = { vPanelPx = it },
		),
	) { vModifier ->
		OsmMap(
			modifier = vModifier,
			inCreated = { vView ->
				// Appui long : lieu à ajouter. Placé sous les repères pour qu'ils reçoivent les touchers d'abord.
				vView.overlays.add(
					0,
					MapEventsOverlay(object : MapEventsReceiver {
						/** Toucher simple : laissé aux autres calques. */
						override fun singleTapConfirmedHelper(inPoint: GeoPoint?): Boolean = false

						/** Appui long : propose d'ajouter un lieu à ce point. */
						override fun longPressHelper(inPoint: GeoPoint?): Boolean {
							inPoint?.let { vOnLongPress(it) }
							return true
						}
					}),
				)
				vMapView = vView
			},
		)
	}
}

/**
 * Écran « Carte & parcours » sans état : la carte [inMap] (vue osmdroid, ou fausse carte des aperçus) en
 * plein écran, le retour, la recherche, les puces de jour et les boutons de carte en haut, le panneau de
 * l'étape [inSelected] en bas (ou « Aucune étape ce jour » si [inEntries] est vide), et la confirmation
 * du lieu en attente [inPending].
 */
@Composable
fun MapContent(
	inTrip: Trip?,
	inDay: Int,
	inEntries: List<TimelineEntry>,
	inSelected: TimelineEntry?,
	inHasTicket: Boolean,
	inQuery: String,
	inSearch: SearchState,
	inLightStyle: Boolean,
	modifier: Modifier = Modifier,
	inPending: PendingPlace? = null,
	inActions: MapActions = MapActions(),
	inMap: @Composable (Modifier) -> Unit,
) {
	val vColors = Tourist.colors
	Box(modifier.fillMaxSize().background(vColors.mapLand)) {
		inMap(Modifier.fillMaxSize())

		// Panneau du bas : étape choisie, ou jour sans étape.
		val vShowPanel = inTrip != null && (inEntries.isEmpty() || inSelected != null)
		// Dernière étape montrée, gardée pendant l'animation de fermeture du panneau.
		val vLastShown = remember { arrayOfNulls<TimelineEntry>(1) }
		if (inSelected != null) vLastShown[0] = inSelected
		val vPanelEntry = if (inEntries.isEmpty()) null else inSelected ?: vLastShown[0]
		LaunchedEffect(vShowPanel) {
			if (!vShowPanel) inActions.onPanelMeasured(0)
		}
		AnimatedVisibility(
			visible = vShowPanel,
			modifier = Modifier.align(Alignment.BottomCenter),
			enter = slideInVertically { it },
			exit = slideOutVertically { it },
		) {
			val vPanelModifier = Modifier.onSizeChanged { inActions.onPanelMeasured(it.height) }
			if (vPanelEntry != null) {
				StopPanel(vPanelEntry, inEntries.size, inHasTicket, inActions, vPanelModifier)
			} else {
				EmptyDayPanel(vPanelModifier)
			}
		}

		// Commandes du haut : retour, recherche, puces de jour, boutons de carte.
		Column(
			Modifier
				.fillMaxWidth()
				.statusBarsPadding()
				.padding(top = 16.dp),
		) {
			Row(
				Modifier
					.fillMaxWidth()
					.padding(horizontal = 16.dp),
				horizontalArrangement = Arrangement.spacedBy(8.dp),
				verticalAlignment = Alignment.Top,
			) {
				CircleIconButton(
					TouristIcons.Back,
					"Retour à la frise",
					inActions.onBack,
					inStyle = CircleStyle.FLOATING,
					inSize = 48.dp,
					inIconSize = 22.dp,
				)
				MapSearchField(
					inQuery = inQuery,
					inPlaceholder = "Ajouter un lieu…",
					inLabel = "Ajouter un lieu à la carte",
					inRunning = inSearch.running,
					inResults = inSearch.results,
					onQueryChange = inActions.onQueryChange,
					onSearch = inActions.onSearch,
					onPick = inActions.onPickResult,
					onClear = inActions.onClearSearch,
					modifier = Modifier.weight(1f),
				)
			}
			if (inSearch.results == null && inTrip != null) {
				Spacer(Modifier.height(12.dp))
				MapDayPills(
					inFirstEpochDay = inTrip.startEpochDay,
					inDayCount = inTrip.dayCount,
					inSelected = inDay,
					onSelect = inActions.onSelectDay,
					modifier = Modifier.onGloballyPositioned { vCoordinates -> inActions.onTopMeasured(vCoordinates.boundsInRoot().bottom.roundToInt()) },
				)
				Column(
					Modifier
						.align(Alignment.End)
						.padding(top = 16.dp, end = 12.dp),
					verticalArrangement = Arrangement.spacedBy(8.dp),
				) {
					MapSquareButton(
						TouristIcons.Layers,
						"Fond de carte",
						inActions.onToggleStyle,
						inState = if (inLightStyle) "Carte claire" else "Carte en couleurs",
					)
					MapSquareButton(TouristIcons.MyLocation, "Ma position", inActions.onMyLocation, inTint = vColors.brandStrong)
				}
			}
		}
		if (inPending != null) {
			AddPlaceDialog(inPending, inDay, inActions)
		}
	}
}

/**
 * Panneau de l'étape choisie (bottom sheet replié, ≈ 208 dp) : poignée, « ÉTAPE 5 SUR 6 · 15:30 », nom du
 * lieu, « Musée · 2 h · 20 min de métro » et badge Billet, boutons « Voir la fiche » et « Itinéraire ».
 * Glisser le panneau vers le bas le ferme.
 */
@Composable
private fun StopPanel(
	inEntry: TimelineEntry,
	inCount: Int,
	inHasTicket: Boolean,
	inActions: MapActions,
	modifier: Modifier = Modifier,
) {
	val vColors = Tourist.colors
	val vPlace = inEntry.place
	val vHeader = buildString {
		append("Étape ${inEntry.number} sur $inCount")
		vPlace.startMinutes?.let { append(" · " + Formats.clock(it)) }
	}.uppercase(Locale.FRENCH)
	val vMeta = buildList {
		add(vPlace.category.label)
		add(Formats.duration(vPlace.durationMinutes))
		inEntry.legFromPrevious?.let { vLeg -> add("${vLeg.minutes}${Formats.kThinSpace}min ${vLeg.mode.mapPhrase}") }
	}.joinToString(" · ")
	PanelSurface(
		onDismiss = inActions.onDismissPanel,
		modifier = modifier.heightIn(min = kPanelHeight),
		inBottom = {
			Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
				PrimaryButton("Voir la fiche", onClick = { inActions.onOpenPlace(vPlace.id) }, modifier = Modifier.weight(1f), inHeight = 48.dp)
				TonalButton("Itinéraire", onClick = { inActions.onNavigate(vPlace) }, modifier = Modifier.weight(1f), inIcon = TouristIcons.Navigate, inHeight = 48.dp)
			}
		},
	) {
		Column {
			Text(
				vHeader,
				fontSize = 12.sp,
				lineHeight = 16.sp,
				fontWeight = FontWeight.Bold,
				letterSpacing = 0.6.sp,
				fontFamily = MaterialTheme.typography.bodyMedium.fontFamily,
				color = vColors.brandStrong,
			)
			Spacer(Modifier.height(6.dp))
			Text(
				vPlace.name,
				style = MaterialTheme.typography.titleLarge,
				color = vColors.ink,
				maxLines = 2,
				overflow = TextOverflow.Ellipsis,
				modifier = Modifier.semantics { heading() },
			)
			Spacer(Modifier.height(6.dp))
			Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
				Text(
					vMeta,
					fontSize = 13.sp,
					lineHeight = 20.sp,
					fontFamily = MaterialTheme.typography.bodyMedium.fontFamily,
					color = vColors.muted,
					maxLines = 1,
					overflow = TextOverflow.Ellipsis,
					modifier = Modifier.weight(1f, fill = false),
				)
				if (inHasTicket) TicketBadge()
			}
		}
	}
}

/**
 * Panneau d'un jour sans étape : « Aucune étape ce jour » et l'aide à l'ajout par appui long.
 */
@Composable
private fun EmptyDayPanel(modifier: Modifier = Modifier) {
	val vColors = Tourist.colors
	PanelSurface(onDismiss = null, modifier = modifier) {
		Column {
			Text("Aucune étape ce jour", style = MaterialTheme.typography.titleLarge, color = vColors.ink, modifier = Modifier.semantics { heading() })
			Spacer(Modifier.height(6.dp))
			Text("Appui long sur la carte pour ajouter un lieu.", style = MaterialTheme.typography.bodyMedium, color = vColors.muted)
		}
	}
}

/**
 * Fond du panneau du bas : blanc, coins hauts arrondis à 24 dp, ombre « 0 −6 24 » à 10 % d'Ink, poignée,
 * marges 20 dp ; [inTop] est posé sous la poignée et [inBottom] en bas du panneau. Glisser vers le bas
 * appelle [onDismiss] (si donné).
 */
@Composable
private fun PanelSurface(
	onDismiss: (() -> Unit)?,
	modifier: Modifier = Modifier,
	inBottom: (@Composable () -> Unit)? = null,
	inTop: @Composable () -> Unit,
) {
	val vColors = Tourist.colors
	val vDensity = LocalDensity.current
	var vDrag by remember { mutableFloatStateOf(0f) }
	val vDragModifier = if (onDismiss == null) {
		Modifier
	} else {
		Modifier.draggable(
			state = rememberDraggableState { vDelta -> vDrag = (vDrag + vDelta).coerceAtLeast(0f) },
			orientation = Orientation.Vertical,
			onDragStopped = {
				if (vDrag > with(vDensity) { kDismissDrag.toPx() }) {
					onDismiss()
					vDrag = 0f
				} else {
					animate(vDrag, 0f) { vValue, _ -> vDrag = vValue }
				}
			},
		)
	}
	Column(
		modifier
			.fillMaxWidth()
			.offset { IntOffset(0, vDrag.roundToInt()) }
			.mapShadow(kPanelShape, vColors.ink.copy(alpha = 0.1f), inBlur = 24.dp, inY = (-6).dp)
			.clip(kPanelShape)
			.background(vColors.surface)
			.then(vDragModifier)
			.semantics { paneTitle = "Étape sélectionnée" }
			.padding(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 20.dp),
		verticalArrangement = Arrangement.SpaceBetween,
	) {
		Column {
			SheetHandle()
			Spacer(Modifier.height(10.dp))
			inTop()
		}
		inBottom?.invoke()
	}
}

/**
 * Confirmation de l'ajout du lieu en attente [inPending] au jour [inDay] (« Ajouter Belém au jour 2 ? »),
 * avec son adresse.
 */
@Composable
private fun AddPlaceDialog(
	inPending: PendingPlace,
	inDay: Int,
	inActions: MapActions,
) {
	val vColors = Tourist.colors
	val vName = inPending.name.ifBlank { "ce lieu" }
	AlertDialog(
		onDismissRequest = inActions.onCancelPending,
		containerColor = vColors.surface,
		shape = RoundedCornerShape(24.dp),
		title = { Text("Ajouter $vName au jour ${inDay + 1} ?", style = MaterialTheme.typography.titleLarge, color = vColors.ink) },
		text = {
			Text(
				when {
					inPending.loading -> "Recherche de l'adresse…"
					inPending.address.isNotBlank() -> inPending.address
					else -> "Adresse inconnue : tu pourras la saisir sur la fiche."
				},
				style = MaterialTheme.typography.bodyMedium,
				color = vColors.muted,
			)
		},
		confirmButton = {
			TextButton(onClick = inActions.onConfirmPending) {
				Text("Ajouter", style = MaterialTheme.typography.labelLarge, color = vColors.brandStrong)
			}
		},
		dismissButton = {
			TextButton(onClick = inActions.onCancelPending) {
				Text("Annuler", style = MaterialTheme.typography.labelLarge, color = vColors.muted)
			}
		},
	)
}

/**
 * Fin de phrase d'un trajet sur le panneau de la carte : « 20 min de métro », « 10 min à pied ».
 */
private val TravelMode.mapPhrase: String
	get() = when (this) {
		TravelMode.WALK -> "à pied"
		TravelMode.TRAM -> "de tram"
		TravelMode.METRO -> "de métro"
		TravelMode.BUS -> "de bus"
		TravelMode.TRAIN -> "de train"
		TravelMode.CAR -> "en voiture"
		TravelMode.BIKE -> "à vélo"
	}

/**
 * Position du lieu sur la carte, ou null s'il n'y est pas placé.
 */
private fun Place.point(): GeoPoint? = if (latitude != null && longitude != null) GeoPoint(latitude, longitude) else null

/**
 * Remplace les calques du jour ([inPrevious], mis à jour) par : le parcours (trait plein de 4 dp pour la
 * marche, pointillé de points ronds pour les transports) entre les étapes placées [inEntries], les liaisons
 * pointillées avec le logement [inHome], le logement, les points numérotés (le point [inSelectedId] en
 * dernier, avec son étiquette) et le lieu en attente [inCandidate]. Toucher un point appelle [onSelect].
 */
private fun MapView.drawDay(
	inPrevious: MutableList<Overlay>,
	inPainter: MapPinPainter,
	inRouteColor: Int,
	inEntries: List<TimelineEntry>,
	inSelectedId: Long?,
	inHome: GeoPoint?,
	inCandidate: GeoPoint?,
	onSelect: (Long) -> Unit,
) {
	overlays.removeAll(inPrevious)
	inPrevious.clear()
	val vWidth = kRouteWidthDp * resources.displayMetrics.density
	val vLocated = inEntries.mapNotNull { vEntry -> vEntry.place.point()?.let { vEntry to it } }

	/** Trait du parcours entre [inFrom] et [inTo], pointillé si [inDotted]. */
	fun leg(
		inFrom: GeoPoint,
		inTo: GeoPoint,
		inDotted: Boolean,
	) {
		val vLine = Polyline(this, true)
		vLine.setPoints(listOf(inFrom, inTo))
		vLine.outlinePaint.apply {
			color = inRouteColor
			strokeWidth = vWidth
			strokeCap = Paint.Cap.ROUND
			strokeJoin = Paint.Join.ROUND
			isAntiAlias = true
			pathEffect = if (inDotted) DashPathEffect(floatArrayOf(vWidth / 4f, vWidth * 9f / 4f), 0f) else null
		}
		vLine.setInfoWindow(null)
		vLine.setOnClickListener { _, _, _ -> false }
		inPrevious.add(vLine)
	}

	/** Repère [inPin] posé en [inPoint], [onTap] appelé au toucher (null : toucher laissé à la carte). */
	fun marker(
		inPoint: GeoPoint,
		inPin: PinBitmap,
		onTap: (() -> Unit)?,
	) {
		val vMarker = Marker(this)
		vMarker.position = inPoint
		vMarker.icon = BitmapDrawable(resources, inPin.bitmap)
		vMarker.setAnchor(inPin.anchorX, inPin.anchorY)
		vMarker.setInfoWindow(null)
		vMarker.setPanToView(false)
		vMarker.setOnMarkerClickListener { _, _ ->
			onTap?.invoke()
			onTap != null
		}
		inPrevious.add(vMarker)
	}

	vLocated.zipWithNext { vFrom, vTo -> leg(vFrom.second, vTo.second, vTo.first.place.travelMode != TravelMode.WALK) }
	if (inHome != null && vLocated.isNotEmpty()) {
		leg(inHome, vLocated.first().second, true)
		if (vLocated.size > 1) leg(vLocated.last().second, inHome, true)
		marker(inHome, inPainter.home(), null)
	}
	vLocated.filter { it.first.place.id != inSelectedId }.forEach { (vEntry, vPoint) ->
		marker(vPoint, inPainter.stop(vEntry.number)) { onSelect(vEntry.place.id) }
	}
	vLocated.firstOrNull { it.first.place.id == inSelectedId }?.let { (vEntry, vPoint) ->
		marker(vPoint, inPainter.selected(vEntry.number, shortPlaceName(vEntry.place.name))) { onSelect(vEntry.place.id) }
	}
	if (inCandidate != null) marker(inCandidate, inPainter.candidate(), null)
	overlays.addAll(inPrevious)
	invalidate()
}

/**
 * Ouvre la navigation vers le lieu [inPlace] dans une application de cartes : Google Maps en navigation
 * (à pied, à vélo, en voiture) ou en itinéraire en transports, sinon toute application gérant « geo: ».
 */
private fun openNavigation(
	inContext: Context,
	inPlace: Place,
) {
	val vLatitude = inPlace.latitude
	val vLongitude = inPlace.longitude
	val vUris = if (vLatitude != null && vLongitude != null) {
		val vCoordinates = "$vLatitude,$vLongitude"
		val vPrimary = when (inPlace.travelMode) {
			TravelMode.WALK -> "google.navigation:q=$vCoordinates&mode=w"
			TravelMode.BIKE -> "google.navigation:q=$vCoordinates&mode=b"
			TravelMode.CAR -> "google.navigation:q=$vCoordinates&mode=d"
			else -> "https://www.google.com/maps/dir/?api=1&destination=$vCoordinates&travelmode=transit"
		}
		listOf(vPrimary, "geo:$vCoordinates?q=$vCoordinates(${Uri.encode(inPlace.name)})")
	} else {
		listOf("geo:0,0?q=" + Uri.encode(inPlace.address.ifBlank { inPlace.name }))
	}
	val vOpened = vUris.any { vUri ->
		try {
			inContext.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(vUri)))
			true
		} catch (inError: ActivityNotFoundException) {
			false
		}
	}
	if (!vOpened) Toast.makeText(inContext, "Aucune application de cartes pour l'itinéraire.", Toast.LENGTH_LONG).show()
}
