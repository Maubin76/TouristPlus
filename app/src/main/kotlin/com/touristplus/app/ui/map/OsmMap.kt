package com.touristplus.app.ui.map

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay

/** Niveau de zoom d'un lieu seul. */
const val kPlaceZoom = 17.0

/** Niveau de zoom d'une ville. */
const val kCityZoom = 13.0

/** Niveau de zoom sans aucune position connue (Europe). */
private const val kWorldZoom = 4.0

/** Centre par défaut, sans aucune position connue. */
private val kDefaultCenter = GeoPoint(48.0, 8.0)

/** Demi-côté, en degrés, du cadre construit autour d'un point seul (environ 250 m). */
private const val kPointSpan = 0.0025

/** Saturation conservée des tuiles dans le style « clair et désaturé » (0 : gris, 1 : couleurs d'origine). */
private const val kLightSaturation = 0.22f

/** Contraste conservé des tuiles dans le style clair. */
private const val kLightScale = 0.9f

/** Éclaircissement ajouté à chaque composante (sur 255) dans le style clair. */
private const val kLightLift = 22f

/**
 * Filtre de couleurs du style « clair et désaturé » des maquettes : saturation réduite, puis contraste
 * légèrement adouci et teintes éclaircies.
 */
private val kLightFilter: ColorMatrixColorFilter by lazy {
	val vMatrix = ColorMatrix().apply { setSaturation(kLightSaturation) }
	vMatrix.postConcat(
		ColorMatrix(
			floatArrayOf(
				kLightScale, 0f, 0f, 0f, kLightLift,
				0f, kLightScale, 0f, 0f, kLightLift,
				0f, 0f, kLightScale, 0f, kLightLift,
				0f, 0f, 0f, 1f, 0f,
			),
		),
	)
	ColorMatrixColorFilter(vMatrix)
}

/**
 * Carte OpenStreetMap (osmdroid) : tuiles standard, zoom aux doigts, mention des contributeurs (exigée par
 * la licence des tuiles). [inCreated] est appelé une fois la carte créée, [inUpdate] à chaque recomposition.
 */
@Composable
fun OsmMap(
	modifier: Modifier = Modifier,
	inCreated: (MapView) -> Unit = {},
	inUpdate: (MapView) -> Unit = {},
) {
	val vContext = LocalContext.current
	val vLifecycle = LocalLifecycleOwner.current.lifecycle
	val vMap = remember {
		MapView(vContext).apply {
			setTileSource(TileSourceFactory.MAPNIK)
			setMultiTouchControls(true)
			zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
			setTilesScaledToDpi(true)
			setMinZoomLevel(3.0)
			setMaxZoomLevel(19.5)
			controller.setZoom(kWorldZoom)
			controller.setCenter(kDefaultCenter)
			overlays.add(CopyrightOverlay(vContext))
			inCreated(this)
		}
	}
	DisposableEffect(vLifecycle) {
		val vObserver = LifecycleEventObserver { _, inEvent ->
			when (inEvent) {
				Lifecycle.Event.ON_RESUME -> vMap.onResume()
				Lifecycle.Event.ON_PAUSE -> vMap.onPause()
				else -> Unit
			}
		}
		vLifecycle.addObserver(vObserver)
		if (vLifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) vMap.onResume()
		onDispose {
			vLifecycle.removeObserver(vObserver)
			vMap.onPause()
			vMap.onDetach()
		}
	}
	AndroidView(factory = { vMap }, modifier = modifier, update = inUpdate)
}

/**
 * Applique aux tuiles le style « clair et désaturé » des maquettes ([inLight] vrai) ou les couleurs
 * d'origine d'OpenStreetMap ([inLight] faux).
 */
fun MapView.applyLightStyle(inLight: Boolean) {
	overlayManager.tilesOverlay.setColorFilter(if (inLight) kLightFilter else null)
	invalidate()
}

/**
 * Place la mention « © OpenStreetMap contributors » à [inLeft] pixels du bord gauche et [inBottom] pixels
 * du bas de la carte (au-dessus d'un panneau ou d'un bouton posé sur la carte).
 */
fun MapView.placeCopyright(
	inLeft: Int,
	inBottom: Int,
) {
	overlays.filterIsInstance<CopyrightOverlay>().forEach { vOverlay -> vOverlay.setOffset(inLeft, inBottom) }
	invalidate()
}

/**
 * Cadre la carte sur les points [inPoints], au plus au zoom [inMaxZoom], une fois la carte mesurée.
 * [inTopInset] et [inBottomInset] (pixels) : bandes du haut et du bas cachées par des commandes posées
 * sur la carte ; le cadre est agrandi vers le nord et le sud pour que les points tombent entre elles.
 * Un point seul (ou des points confondus) est cadré dans un carré d'environ 500 m.
 */
fun MapView.frame(
	inPoints: List<GeoPoint>,
	inTopInset: Int = 0,
	inBottomInset: Int = 0,
	inMaxZoom: Double = kPlaceZoom,
) {
	if (inPoints.isEmpty()) return
	val vApply = {
		val vRaw = BoundingBox.fromGeoPointsSafe(inPoints)
		val vBox = if (vRaw.latitudeSpan < 2 * kPointSpan && (vRaw.lonEast - vRaw.lonWest) < 2 * kPointSpan) {
			BoundingBox(
				vRaw.centerLatitude + kPointSpan,
				vRaw.centerLongitude + kPointSpan,
				vRaw.centerLatitude - kPointSpan,
				vRaw.centerLongitude - kPointSpan,
			)
		} else {
			vRaw
		}
		val vVisible = height - inTopInset - inBottomInset
		val vFramed = if (vVisible > height / 4 && (inTopInset > 0 || inBottomInset > 0)) {
			// Agrandissement proportionnel aux bandes cachées (approximation suffisante à l'échelle d'une ville).
			val vSpan = vBox.latNorth - vBox.latSouth
			BoundingBox(
				(vBox.latNorth + vSpan * inTopInset / vVisible).coerceAtMost(MapView.getTileSystem().maxLatitude),
				vBox.lonEast,
				(vBox.latSouth - vSpan * inBottomInset / vVisible).coerceAtLeast(MapView.getTileSystem().minLatitude),
				vBox.lonWest,
			)
		} else {
			vBox
		}
		zoomToBoundingBox(vFramed, false, (48 * resources.displayMetrics.density).toInt(), inMaxZoom, null)
	}
	if (width > 0 && height > 0) vApply() else addOnFirstLayoutListener { _, _, _, _, _ -> vApply() }
}

/**
 * Centre la carte sur [inPoint] au zoom [inZoom], une fois la carte mesurée.
 */
fun MapView.centerOn(
	inPoint: GeoPoint,
	inZoom: Double,
) {
	val vApply = {
		controller.setZoom(inZoom)
		controller.setCenter(inPoint)
	}
	if (width > 0 && height > 0) vApply() else addOnFirstLayoutListener { _, _, _, _, _ -> vApply() }
}
