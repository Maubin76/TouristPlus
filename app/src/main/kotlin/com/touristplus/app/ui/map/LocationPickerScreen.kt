package com.touristplus.app.ui.map

import android.graphics.PointF
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.touristplus.app.AppContainer
import com.touristplus.app.map.SearchResult
import com.touristplus.app.ui.components.CircleIconButton
import com.touristplus.app.ui.components.CircleStyle
import com.touristplus.app.ui.components.PrimaryButton
import com.touristplus.app.ui.theme.Tourist
import com.touristplus.app.ui.theme.TouristIcons
import com.touristplus.app.ui.trip.SearchState
import com.touristplus.app.ui.trip.TripViewModel
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap

/** Hauteur du repère fixe (tête de 28 dp et pointe), dont la pointe marque le centre de la carte. */
private val kCenterPinHeight = 48.dp

/** Hauteur réservée au bouton « Placer le lieu ici » et à ses marges (20 + 56 + 20 dp). */
private val kPickerBottom = 96.dp

/** Hauteur des commandes du haut sous la barre d'état (16 + 48 dp et une marge). */
private val kPickerTop = 72.dp

/**
 * Actions du choix de position (toutes facultatives, pour les aperçus).
 *
 * @property onBack retour sans choisir.
 * @property onQueryChange saisie dans le champ de recherche.
 * @property onSearch lancement de la recherche.
 * @property onPickResult choix d'un résultat : la carte se centre dessus.
 * @property onClearSearch effacement de la recherche.
 * @property onPlace « Placer le lieu ici ».
 */
class PickerActions(
	val onBack: () -> Unit = {},
	val onQueryChange: (String) -> Unit = {},
	val onSearch: () -> Unit = {},
	val onPickResult: (SearchResult) -> Unit = {},
	val onClearSearch: () -> Unit = {},
	val onPlace: () -> Unit = {},
)

/**
 * Choix de la position d'un lieu du voyage [inTripId] : carte plein écran au style des maquettes qui se déplace sous
 * un repère fixe, bouton retour et recherche en haut, « Placer le lieu ici » en bas. Cadrage de départ :
 * la position ([inLatitude], [inLongitude]) si elle est donnée, sinon les lieux du voyage, sinon la ville.
 * [inPicked] reçoit la latitude et la longitude du centre de la carte.
 */
@Composable
fun LocationPickerScreen(
	inContainer: AppContainer,
	inTripId: Long,
	inLatitude: Double?,
	inLongitude: Double?,
	inBack: () -> Unit,
	inPicked: (Double, Double) -> Unit,
) {
	val vModel: TripViewModel = viewModel(
		factory = viewModelFactory { initializer { TripViewModel(inContainer.repository, inContainer.placeSearch, inTripId) } },
	)
	val vState by vModel.state.collectAsStateWithLifecycle()
	val vSearch by vModel.searching.collectAsStateWithLifecycle()
	val vDensity = LocalDensity.current
	val vStatusBar = WindowInsets.statusBars.getTop(vDensity)
	val vNavigationBar = WindowInsets.navigationBars.getBottom(vDensity)
	val vDark = Tourist.colors.background.luminance() < 0.5f
	var vMap by remember { mutableStateOf<MapLibreMap?>(null) }
	var vMapSize by remember { mutableStateOf(IntSize.Zero) }
	var vQuery by rememberSaveable { mutableStateOf("") }
	var vFramed by remember { mutableStateOf(false) }

	// Cadrage de départ : position du lieu, sinon lieux placés du voyage, sinon centre de la ville.
	LaunchedEffect(vMap, vState.trip, vState.places) {
		val vReady = vMap ?: return@LaunchedEffect
		if (vFramed) return@LaunchedEffect
		if (inLatitude != null && inLongitude != null) {
			vReady.centerOn(LatLng(inLatitude, inLongitude), kPlaceZoom)
			vFramed = true
			return@LaunchedEffect
		}
		val vTrip = vState.trip ?: return@LaunchedEffect
		val vPoints = vState.places.mapNotNull { vPlace ->
			vPlace.latitude?.let { vLat -> vPlace.longitude?.let { LatLng(vLat, it) } }
		}
		val vTop = vStatusBar + with(vDensity) { kPickerTop.roundToPx() }
		val vBottom = vNavigationBar + with(vDensity) { kPickerBottom.roundToPx() }
		when {
			vPoints.isNotEmpty() -> {
				vReady.frame(vPoints, vTop, vBottom, with(vDensity) { 48.dp.roundToPx() })
				vFramed = true
			}
			vTrip.centerLatitude != null && vTrip.centerLongitude != null -> {
				vReady.centerOn(LatLng(vTrip.centerLatitude, vTrip.centerLongitude), kCityZoom)
				vFramed = true
			}
			else -> vModel.locateCity()
		}
	}

	BackHandler(enabled = vSearch.results != null) { vModel.clearSearch() }

	LocationPickerContent(
		inQuery = vQuery,
		inSearch = vSearch,
		inActions = PickerActions(
			onBack = inBack,
			onQueryChange = { vQuery = it },
			onSearch = { vModel.search(vQuery) },
			onPickResult = { vResult ->
				vModel.clearSearch()
				vQuery = ""
				vMap?.centerOn(LatLng(vResult.latitude, vResult.longitude), kPlaceZoom, inAnimate = true)
			},
			onClearSearch = {
				vModel.clearSearch()
				vQuery = ""
			},
			onPlace = {
				// Point sous la pointe du repère fixe, au centre de la vue (la caméra peut avoir des marges).
				vMap?.projection?.fromScreenLocation(PointF(vMapSize.width / 2f, vMapSize.height / 2f))?.let { inPicked(it.latitude, it.longitude) }
			},
		),
	) { vModifier ->
		Box(vModifier.onSizeChanged { vMapSize = it }) {
			TouristMap(
				inStyleUri = mapStyleUri(vDark, inSimple = true),
				modifier = Modifier.fillMaxSize(),
				onMapReady = { vMap = it },
			)
			// Mention des sources (licence des données), au-dessus du bouton du bas.
			MapAttribution(
				Modifier
					.align(Alignment.BottomStart)
					.navigationBarsPadding()
					.padding(start = 12.dp, bottom = kPickerBottom + 8.dp),
			)
		}
	}
}

/**
 * Choix de position sans état : la carte [inMap] en plein écran, le repère fixe au centre, le retour et la
 * recherche en haut, le bouton « Placer le lieu ici » en bas.
 */
@Composable
fun LocationPickerContent(
	inQuery: String,
	inSearch: SearchState,
	modifier: Modifier = Modifier,
	inActions: PickerActions = PickerActions(),
	inMap: @Composable (Modifier) -> Unit,
) {
	Box(modifier.fillMaxSize().background(Tourist.colors.mapLand)) {
		inMap(Modifier.fillMaxSize())

		// Repère fixe : sa pointe marque le centre de la carte.
		CenterPin(Modifier.align(Alignment.Center).offset(y = -kCenterPinHeight / 2))

		Row(
			Modifier
				.align(Alignment.TopCenter)
				.fillMaxWidth()
				.statusBarsPadding()
				.padding(start = 16.dp, end = 16.dp, top = 16.dp),
			horizontalArrangement = Arrangement.spacedBy(8.dp),
			verticalAlignment = Alignment.Top,
		) {
			CircleIconButton(TouristIcons.Back, "Retour", inActions.onBack, inStyle = CircleStyle.FLOATING, inSize = 48.dp, inIconSize = 22.dp)
			MapSearchField(
				inQuery = inQuery,
				inPlaceholder = "Chercher un lieu, une adresse…",
				inRunning = inSearch.running,
				inResults = inSearch.results,
				onQueryChange = inActions.onQueryChange,
				onSearch = inActions.onSearch,
				onPick = inActions.onPickResult,
				onClear = inActions.onClearSearch,
				modifier = Modifier.weight(1f),
			)
		}

		PrimaryButton(
			"Placer le lieu ici",
			onClick = inActions.onPlace,
			modifier = Modifier
				.align(Alignment.BottomCenter)
				.fillMaxWidth()
				.navigationBarsPadding()
				.padding(20.dp),
		)
	}
}

/**
 * Repère fixe du choix de position : tête ronde de 28 dp à l'accent de la destination cerclée de 3 dp
 * BrandStrong, point central, tige jusqu'à la pointe (centre exact de la carte), ombre au sol.
 */
@Composable
private fun CenterPin(modifier: Modifier = Modifier) {
	val vColors = Tourist.colors
	val vAccent = Tourist.accent
	Canvas(modifier.size(width = 32.dp, height = kCenterPinHeight).semantics { contentDescription = "Position choisie, au centre de la carte" }) {
		val vCenterX = size.width / 2f
		val vHeadRadius = 14.dp.toPx()
		val vHeadCenter = Offset(vCenterX, 2.dp.toPx() + vHeadRadius)
		val vRing = 3.dp.toPx()
		// Ombre au sol sous la pointe.
		drawOval(
			color = vColors.ink.copy(alpha = 0.18f),
			topLeft = Offset(vCenterX - 5.dp.toPx(), size.height - 3.dp.toPx()),
			size = Size(10.dp.toPx(), 4.dp.toPx()),
		)
		// Tige jusqu'à la pointe.
		drawLine(
			color = vColors.brandStrong,
			start = Offset(vCenterX, vHeadCenter.y + vHeadRadius - vRing),
			end = Offset(vCenterX, size.height - 1.dp.toPx()),
			strokeWidth = vRing,
			cap = StrokeCap.Round,
		)
		// Tête : accent cerclé de BrandStrong, point central.
		drawCircle(color = vAccent.color, radius = vHeadRadius - vRing / 2f, center = vHeadCenter)
		drawCircle(color = vColors.brandStrong, radius = vHeadRadius - vRing / 2f, center = vHeadCenter, style = Stroke(width = vRing))
		drawCircle(color = vColors.brandStrong, radius = 3.5.dp.toPx(), center = vHeadCenter)
	}
}
