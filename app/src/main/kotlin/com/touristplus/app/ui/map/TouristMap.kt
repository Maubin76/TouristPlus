package com.touristplus.app.ui.map

import android.graphics.Bitmap
import android.graphics.PointF
import android.os.Bundle
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.doOnLayout
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.gson.JsonArray
import com.touristplus.app.ui.theme.Tourist
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point

/** Niveau de zoom d'un lieu seul. */
const val kPlaceZoom = 17.0

/** Niveau de zoom d'une ville. */
const val kCityZoom = 13.0

/** Niveau de zoom sans aucune position connue (Europe). */
private const val kWorldZoom = 3.5

/** Centre par défaut, sans aucune position connue. */
private val kDefaultCenter = LatLng(48.0, 8.0)

/** Zoom maximal de la carte (au-delà, les tuiles n'apportent plus de détail). */
private const val kMaxZoom = 19.0

/** Style clair des maquettes, embarqué (généré par ci/carte_style.py). */
private const val kStyleLight = "asset://map/style-clair.json"

/** Style sombre « bleu nuit », embarqué (généré par ci/carte_style.py). */
private const val kStyleDark = "asset://map/style-sombre.json"

/** Plan détaillé d'OpenFreeMap (noms de rues, commerces, bâtiments), proposé par « Fond de carte ». */
private const val kStyleDetailed = "https://tiles.openfreemap.org/styles/liberty"

/** Page des droits des données OpenStreetMap. */
private const val kCopyrightUrl = "https://www.openstreetmap.org/copyright"

/** Source GeoJSON du parcours du jour. */
private const val kLegsSource = "tp-legs"

/** Source GeoJSON des pastilles (étapes, logement, lieu en attente, position). */
private const val kPinsSource = "tp-pins"

/** Calque du parcours à pied (trait plein). */
private const val kWalkLayer = "tp-legs-walk"

/** Calque du parcours en transports (pointillé de points ronds). */
private const val kTransitLayer = "tp-legs-transit"

/** Calque des pastilles. */
const val kPinsLayer = "tp-pins"

/** Propriété d'une jambe du parcours : vrai pour un trajet en transports (pointillé). */
private const val kDottedProperty = "dotted"

/** Propriété d'une pastille : nom de son image dans le style. */
private const val kIconProperty = "icon"

/** Propriété d'une pastille : décalage de son image par rapport à sa position (dp). */
private const val kOffsetProperty = "offset"

/** Propriété d'une pastille d'étape : identifiant du lieu (absent pour les autres pastilles). */
const val kPlaceIdProperty = "placeId"

/** Épaisseur du trait du parcours (6.10 : 4 dp). */
private const val kRouteWidth = 4f

/**
 * URI du style de la carte : plan simple des maquettes (clair ou sombre), ou plan détaillé d'OpenFreeMap.
 */
fun mapStyleUri(
	inDark: Boolean,
	inSimple: Boolean,
): String = when {
	!inSimple -> kStyleDetailed
	inDark -> kStyleDark
	else -> kStyleLight
}

/**
 * Pastille à poser sur la carte.
 *
 * @property position position du lieu.
 * @property image image de la pastille et son point d'ancrage.
 * @property imageId nom unique de l'image dans le style (une même image peut servir à plusieurs pastilles).
 * @property placeId identifiant de l'étape (toucher la pastille la choisit), ou null.
 */
class MapPin(
	val position: LatLng,
	val image: PinBitmap,
	val imageId: String,
	val placeId: Long? = null,
)

/**
 * Jambe du parcours entre deux positions, en trait plein (à pied) ou en pointillé (transports, logement).
 *
 * @property from départ.
 * @property to arrivée.
 * @property dotted vrai pour le pointillé.
 */
class MapLeg(
	val from: LatLng,
	val to: LatLng,
	val dotted: Boolean,
)

/**
 * Carte vectorielle MapLibre (données OpenStreetMap servies par OpenFreeMap) au style [inStyleUri] : zoom et
 * déplacement aux doigts, sans rotation ni inclinaison. [onMapReady] reçoit la carte une fois créée,
 * [onStyleLoaded] chaque style chargé (premier style et changement de style), pour y reposer les calques.
 * La mention des sources est affichée par l'écran (elle doit rester visible).
 */
@Composable
fun TouristMap(
	inStyleUri: String,
	modifier: Modifier = Modifier,
	onMapReady: (MapLibreMap) -> Unit = {},
	onStyleLoaded: (Style) -> Unit = {},
) {
	val vContext = LocalContext.current
	val vLifecycle = LocalLifecycleOwner.current.lifecycle
	val vOnMapReady by rememberUpdatedState(onMapReady)
	val vOnStyleLoaded by rememberUpdatedState(onStyleLoaded)
	var vMap by remember { mutableStateOf<MapLibreMap?>(null) }
	val vView = remember {
		MapView(vContext).apply {
			onCreate(Bundle())
			getMapAsync { vReady ->
				vReady.uiSettings.apply {
					isLogoEnabled = false
					isAttributionEnabled = false
					isCompassEnabled = false
					isRotateGesturesEnabled = false
					isTiltGesturesEnabled = false
				}
				vReady.setMaxZoomPreference(kMaxZoom)
				vReady.moveCamera(CameraUpdateFactory.newLatLngZoom(kDefaultCenter, kWorldZoom))
				// Carte confiée à l'écran une fois mesurée : le cadrage a besoin de sa taille.
				doOnLayout {
					vMap = vReady
					vOnMapReady(vReady)
				}
			}
		}
	}
	// Style : chargé à l'ouverture et à chaque changement (thème, « Fond de carte »).
	LaunchedEffect(vMap, inStyleUri) {
		vMap?.setStyle(Style.Builder().fromUri(inStyleUri)) { vStyle -> vOnStyleLoaded(vStyle) }
	}
	DisposableEffect(vLifecycle) {
		val vObserver = LifecycleEventObserver { _, inEvent ->
			when (inEvent) {
				Lifecycle.Event.ON_START -> vView.onStart()
				Lifecycle.Event.ON_RESUME -> vView.onResume()
				Lifecycle.Event.ON_PAUSE -> vView.onPause()
				Lifecycle.Event.ON_STOP -> vView.onStop()
				else -> Unit
			}
		}
		// Rattrape l'état courant : la carte peut être créée alors que l'écran est déjà affiché.
		if (vLifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) vView.onStart()
		if (vLifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) vView.onResume()
		vLifecycle.addObserver(vObserver)
		onDispose {
			vLifecycle.removeObserver(vObserver)
			if (vLifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) vView.onPause()
			if (vLifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) vView.onStop()
			vView.onDestroy()
		}
	}
	AndroidView(factory = { vView }, modifier = modifier)
}

/**
 * Mention des sources de la carte, exigée par la licence des données OpenStreetMap (ODbL) ; la toucher
 * ouvre la page des droits d'OpenStreetMap.
 */
@Composable
fun MapAttribution(modifier: Modifier = Modifier) {
	val vColors = Tourist.colors
	val vUriHandler = LocalUriHandler.current
	Text(
		"© OpenStreetMap · OpenFreeMap",
		fontSize = 10.sp,
		lineHeight = 14.sp,
		fontFamily = MaterialTheme.typography.bodyMedium.fontFamily,
		color = vColors.muted,
		modifier = modifier
			.clip(RoundedCornerShape(6.dp))
			.background(vColors.surface.copy(alpha = 0.75f))
			.clickable(onClickLabel = "Voir les droits d'OpenStreetMap") { vUriHandler.openUri(kCopyrightUrl) }
			.padding(horizontal = 6.dp, vertical = 2.dp),
	)
}

/**
 * Cadre la carte sur les points [inPoints], au plus au zoom [inMaxZoom]. [inTopInset] et [inBottomInset]
 * (pixels) : bandes du haut et du bas cachées par des commandes posées sur la carte ; les points tombent
 * entre elles, avec une marge de [inEdge] pixels. Un point seul est centré au zoom [inMaxZoom].
 */
fun MapLibreMap.frame(
	inPoints: List<LatLng>,
	inTopInset: Int,
	inBottomInset: Int,
	inEdge: Int,
	inMaxZoom: Double = kPlaceZoom,
) {
	if (inPoints.isEmpty()) return
	val vDistinct = inPoints.distinctBy { it.latitude to it.longitude }
	if (vDistinct.size == 1) {
		centerOn(vDistinct.first(), inMaxZoom, inTopInset, inBottomInset)
		return
	}
	moveCamera(CameraUpdateFactory.paddingTo(0.0, 0.0, 0.0, 0.0))
	val vBounds = LatLngBounds.Builder().includes(vDistinct).build()
	moveCamera(CameraUpdateFactory.newLatLngBounds(vBounds, inEdge, inTopInset + inEdge, inEdge, inBottomInset + inEdge))
	if (cameraPosition.zoom > inMaxZoom) moveCamera(CameraUpdateFactory.zoomTo(inMaxZoom))
}

/**
 * Centre la carte sur [inPoint] au zoom [inZoom], dans la partie visible entre les bandes du haut
 * [inTopInset] et du bas [inBottomInset] (pixels), avec ou sans animation.
 */
fun MapLibreMap.centerOn(
	inPoint: LatLng,
	inZoom: Double,
	inTopInset: Int = 0,
	inBottomInset: Int = 0,
	inAnimate: Boolean = false,
) {
	val vPosition = CameraPosition.Builder()
		.target(inPoint)
		.zoom(inZoom)
		.padding(0.0, inTopInset.toDouble(), 0.0, inBottomInset.toDouble())
		.build()
	val vUpdate = CameraUpdateFactory.newCameraPosition(vPosition)
	if (inAnimate) animateCamera(vUpdate) else moveCamera(vUpdate)
}

/**
 * Pose sur le style [inStyle] le parcours [inLegs] (couleur [inRouteColor]) et les pastilles [inPins]
 * (dessinées dans l'ordre : la dernière par-dessus). Les sources et calques sont créés au premier appel
 * pour ce style, puis seulement mis à jour.
 */
fun showOverlay(
	inStyle: Style,
	inRouteColor: Int,
	inLegs: List<MapLeg>,
	inPins: List<MapPin>,
	inDensity: Float,
) {
	if (!inStyle.isFullyLoaded) return
	ensureOverlayLayers(inStyle, inRouteColor)
	inPins.distinctBy { it.imageId }.forEach { vPin ->
		if (inStyle.getImage(vPin.imageId) == null) inStyle.addImage(vPin.imageId, vPin.image.bitmap)
	}
	val vLegs = inLegs.map { vLeg ->
		Feature.fromGeometry(LineString.fromLngLats(listOf(vLeg.from.toPoint(), vLeg.to.toPoint()))).apply {
			addBooleanProperty(kDottedProperty, vLeg.dotted)
		}
	}
	val vPins = inPins.map { vPin ->
		Feature.fromGeometry(vPin.position.toPoint()).apply {
			addStringProperty(kIconProperty, vPin.imageId)
			// Décalage (dp) qui amène le point d'ancrage de l'image sur la position.
			val vBitmap: Bitmap = vPin.image.bitmap
			val vDx = (0.5f - vPin.image.anchorX) * vBitmap.width / inDensity
			val vDy = (0.5f - vPin.image.anchorY) * vBitmap.height / inDensity
			addProperty(kOffsetProperty, JsonArray().apply {
				add(vDx)
				add(vDy)
			})
			vPin.placeId?.let { addNumberProperty(kPlaceIdProperty, it) }
		}
	}
	inStyle.getSourceAs<GeoJsonSource>(kLegsSource)?.setGeoJson(FeatureCollection.fromFeatures(vLegs))
	inStyle.getSourceAs<GeoJsonSource>(kPinsSource)?.setGeoJson(FeatureCollection.fromFeatures(vPins))
}

/**
 * Crée, s'ils manquent, les sources et calques du parcours et des pastilles, au-dessus du fond de carte.
 */
private fun ensureOverlayLayers(
	inStyle: Style,
	inRouteColor: Int,
) {
	if (inStyle.getSource(kLegsSource) == null) inStyle.addSource(GeoJsonSource(kLegsSource))
	if (inStyle.getSource(kPinsSource) == null) inStyle.addSource(GeoJsonSource(kPinsSource))
	if (inStyle.getLayer(kWalkLayer) == null) {
		inStyle.addLayer(
			LineLayer(kWalkLayer, kLegsSource)
				.withFilter(Expression.not(Expression.get(kDottedProperty)))
				.withProperties(
					PropertyFactory.lineColor(inRouteColor),
					PropertyFactory.lineWidth(kRouteWidth),
					PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
					PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
				),
		)
	}
	if (inStyle.getLayer(kTransitLayer) == null) {
		// Pointillé de points ronds (6.10 : motif 1/9) : tirets quasi nuls et bouts arrondis, en largeurs de trait.
		inStyle.addLayer(
			LineLayer(kTransitLayer, kLegsSource)
				.withFilter(Expression.get(kDottedProperty))
				.withProperties(
					PropertyFactory.lineColor(inRouteColor),
					PropertyFactory.lineWidth(kRouteWidth),
					PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
					PropertyFactory.lineDasharray(arrayOf(0.25f, 2.25f)),
				),
		)
	}
	if (inStyle.getLayer(kPinsLayer) == null) {
		inStyle.addLayer(
			SymbolLayer(kPinsLayer, kPinsSource).withProperties(
				PropertyFactory.iconImage(Expression.get(kIconProperty)),
				PropertyFactory.iconOffset(Expression.get(kOffsetProperty)),
				PropertyFactory.iconAllowOverlap(true),
				PropertyFactory.iconIgnorePlacement(true),
				PropertyFactory.symbolZOrder(Property.SYMBOL_Z_ORDER_SOURCE),
			),
		)
	}
}

/**
 * Identifiant de l'étape dont la pastille est sous le point [inScreenPoint] (pixels de la carte), ou null.
 */
fun MapLibreMap.placeAt(inScreenPoint: PointF): Long? =
	queryRenderedFeatures(inScreenPoint, kPinsLayer)
		.lastOrNull { it.hasProperty(kPlaceIdProperty) }
		?.getNumberProperty(kPlaceIdProperty)
		?.toLong()

/**
 * Point GeoJSON (longitude, latitude) de la position.
 */
private fun LatLng.toPoint(): Point = Point.fromLngLat(longitude, latitude)
