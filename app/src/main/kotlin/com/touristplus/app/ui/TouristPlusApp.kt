package com.touristplus.app.ui

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.touristplus.app.AppContainer
import com.touristplus.app.data.kDefaultAccent
import com.touristplus.app.ui.attachment.AttachmentViewerScreen
import com.touristplus.app.ui.components.AppTab
import com.touristplus.app.ui.components.EmptyState
import com.touristplus.app.ui.components.PrimaryButton
import com.touristplus.app.ui.components.TouristBottomBar
import com.touristplus.app.ui.map.LocationPickerScreen
import com.touristplus.app.ui.map.MapScreen
import com.touristplus.app.ui.place.PlaceDetailScreen
import com.touristplus.app.ui.place.PlaceEditorScreen
import com.touristplus.app.ui.settings.SettingsScreen
import com.touristplus.app.ui.update.UpdatePrompt
import com.touristplus.app.ui.update.rememberUpdates
import com.touristplus.app.ui.theme.ProvideTripAccent
import com.touristplus.app.ui.theme.Tourist
import com.touristplus.app.ui.theme.TouristIcons
import com.touristplus.app.ui.theme.tripAccentOf
import com.touristplus.app.ui.timeline.TimelineScreen
import com.touristplus.app.ui.tips.TipDetailScreen
import com.touristplus.app.ui.tips.TipsScreen
import com.touristplus.app.ui.trips.TripEditorScreen
import com.touristplus.app.ui.trips.TripImportScreen
import com.touristplus.app.ui.trips.TripsScreen
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/**
 * Routes de navigation de l'application.
 */
object Routes {
	/** Mes voyages (barre du bas : Voyages). */
	const val kTrips = "trips"

	/** Frise du voyage (barre du bas : Frise). */
	const val kTimeline = "timeline/{tripId}"

	/** Carte du voyage, avec une étape choisie facultative (barre du bas : Carte). */
	const val kMap = "map/{tripId}?placeId={placeId}"

	/** Conseils pratiques du voyage (barre du bas : Conseils). */
	const val kTips = "tips/{tripId}"

	/** Détail d'une rubrique « Bon à savoir sur place ». */
	const val kTipDetail = "tipDetail/{tripId}/{section}"

	/** Onglet du voyage courant alors qu'aucun voyage n'est choisi. */
	const val kNoTrip = "noTrip/{tab}"

	/** Création (tripId 0) ou modification d'un voyage. */
	const val kTripEditor = "tripEditor/{tripId}"

	/** Fiche d'un lieu (étape). */
	const val kPlace = "place/{placeId}"

	/** Création ou modification d'une étape (placeId 0 : nouvelle étape, préremplie). */
	const val kPlaceEditor = "placeEditor/{tripId}/{placeId}?day={day}&lat={lat}&lon={lon}&name={name}&address={address}"

	/** Choix d'une position sur la carte. */
	const val kPicker = "picker/{tripId}?lat={lat}&lon={lon}"

	/** Visionneuse d'une pièce jointe (billet). */
	const val kAttachment = "attachment/{attachmentId}"

	/** Réglages (apparence). */
	const val kSettings = "settings"

	/** Import d'un voyage au format JSON. */
	const val kTripImport = "tripImport"

	/** Clé du résultat du choix de position : latitude. */
	const val kPickedLatitude = "pickedLatitude"

	/** Clé du résultat du choix de position : longitude. */
	const val kPickedLongitude = "pickedLongitude"

	/** Frise du voyage [inTripId]. */
	fun timeline(inTripId: Long) = "timeline/$inTripId"

	/** Carte du voyage [inTripId], centrée sur l'étape [inPlaceId] si elle est donnée. */
	fun map(inTripId: Long, inPlaceId: Long? = null) = "map/$inTripId?placeId=${inPlaceId ?: -1}"

	/** Conseils du voyage [inTripId]. */
	fun tips(inTripId: Long) = "tips/$inTripId"

	/** Rubrique [inSection] des conseils du voyage [inTripId]. */
	fun tipDetail(inTripId: Long, inSection: String) = "tipDetail/$inTripId/$inSection"

	/** Onglet [inTab] sans voyage courant. */
	fun noTrip(inTab: AppTab) = "noTrip/${inTab.name}"

	/** Éditeur du voyage [inTripId] (0 : nouveau voyage). */
	fun tripEditor(inTripId: Long) = "tripEditor/$inTripId"

	/** Fiche du lieu [inPlaceId]. */
	fun place(inPlaceId: Long) = "place/$inPlaceId"

	/**
	 * Éditeur de l'étape [inPlaceId] (0 : nouvelle étape, préremplie avec le jour, la position, le nom et l'adresse donnés).
	 */
	fun placeEditor(
		inTripId: Long,
		inPlaceId: Long,
		inDay: Int = -1,
		inLatitude: Double? = null,
		inLongitude: Double? = null,
		inName: String = "",
		inAddress: String = "",
	): String =
		"placeEditor/$inTripId/$inPlaceId?day=$inDay&lat=${inLatitude ?: ""}&lon=${inLongitude ?: ""}" +
			"&name=${Uri.encode(inName)}&address=${Uri.encode(inAddress)}"

	/** Choix de position, centré sur ([inLatitude], [inLongitude]) si elle est connue. */
	fun picker(inTripId: Long, inLatitude: Double?, inLongitude: Double?) = "picker/$inTripId?lat=${inLatitude ?: ""}&lon=${inLongitude ?: ""}"

	/** Visionneuse de la pièce jointe [inAttachmentId]. */
	fun attachment(inAttachmentId: Long) = "attachment/$inAttachmentId"

	/**
	 * Onglet de la barre du bas de la route [inRoute] (modèle de route), ou null pour un écran sans barre.
	 */
	fun tabOf(inRoute: String?): AppTab? = when {
		inRoute == null -> null
		inRoute == kTrips -> AppTab.TRIPS
		inRoute == kTimeline -> AppTab.TIMELINE
		inRoute == kMap -> AppTab.MAP
		inRoute == kTips || inRoute == kTipDetail -> AppTab.TIPS
		inRoute == kNoTrip -> null
		else -> null
	}
}

/**
 * Graphe de navigation de TouristPlus, avec la barre du bas (Voyages, Frise, Carte, Conseils) sur les
 * écrans principaux. Frise, Carte et Conseils portent sur le voyage courant, dont l'accent de destination
 * est appliqué à toute l'application.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@Composable
fun TouristPlusApp(inContainer: AppContainer) {
	val vNav = rememberNavController()
	val vSession = inContainer.session
	val vCurrentTripId by vSession.currentTripId.collectAsStateWithLifecycle()
	val vAccentFlow = remember {
		vSession.currentTripId.flatMapLatest { vId -> if (vId == null) flowOf(null) else inContainer.repository.trip(vId) }
			.map { it?.accentColor ?: kDefaultAccent }
	}
	val vAccent by vAccentFlow.collectAsState(initial = kDefaultAccent)
	val vEntry by vNav.currentBackStackEntryAsState()
	val vRoute = vEntry?.destination?.route
	val vNoTripTab = if (vRoute == Routes.kNoTrip) vEntry?.arguments?.getString("tab")?.let { runCatching { AppTab.valueOf(it) }.getOrNull() } else null
	val vTab = Routes.tabOf(vRoute) ?: vNoTripTab

	ProvideTripAccent(tripAccentOf(vAccent)) {
		Column(Modifier.fillMaxSize().background(Tourist.colors.background)) {
			Box(Modifier.fillMaxWidth().weight(1f)) {
				TouristNavHost(inContainer, vNav)
			}
			if (vTab != null) {
				TouristBottomBar(vTab, onSelect = { vSelected -> selectTab(vNav, vSelected, vCurrentTripId) })
			}
		}
		// Nouvelle version publiée : proposée au lancement, par-dessus n'importe quel écran.
		UpdatePrompt(rememberUpdates(inContainer))
	}
}

/**
 * Ouvre l'onglet [inTab] de la barre du bas pour le voyage courant [inTripId] (ou l'écran « aucun voyage »).
 */
private fun selectTab(
	inNav: NavHostController,
	inTab: AppTab,
	inTripId: Long?,
) {
	val vRoute = when {
		inTab == AppTab.TRIPS -> Routes.kTrips
		inTripId == null -> Routes.noTrip(inTab)
		inTab == AppTab.TIMELINE -> Routes.timeline(inTripId)
		inTab == AppTab.MAP -> Routes.map(inTripId)
		else -> Routes.tips(inTripId)
	}
	inNav.navigate(vRoute) {
		popUpTo(Routes.kTrips)
		launchSingleTop = true
	}
}

/**
 * Destinations de l'application.
 */
@Composable
private fun TouristNavHost(
	inContainer: AppContainer,
	inNav: NavHostController,
) {
	val vSession = inContainer.session
	val vText = { inName: String -> navArgument(inName) { type = NavType.StringType; defaultValue = "" } }
	val vTripArg = navArgument("tripId") { type = NavType.LongType }

	/** Ouvre la frise du voyage [inTripId], qui devient le voyage courant. */
	val vOpenTrip = { inTripId: Long ->
		vSession.setCurrentTrip(inTripId)
		inNav.navigate(Routes.timeline(inTripId)) {
			popUpTo(Routes.kTrips)
			launchSingleTop = true
		}
	}

	NavHost(navController = inNav, startDestination = Routes.kTrips) {
		composable(Routes.kTrips) {
			TripsScreen(
				inContainer = inContainer,
				inOpenTrip = vOpenTrip,
				inNewTrip = { inNav.navigate(Routes.tripEditor(0)) },
				inOpenSettings = { inNav.navigate(Routes.kSettings) { launchSingleTop = true } },
			)
		}
		composable(Routes.kSettings) {
			SettingsScreen(inContainer = inContainer, inBack = { inNav.popBackStack() })
		}
		composable(Routes.kTripEditor, arguments = listOf(vTripArg)) { vEntry ->
			val vTripId = vEntry.arguments!!.getLong("tripId")
			TripEditorScreen(
				inContainer = inContainer,
				inTripId = vTripId,
				inBack = { inNav.popBackStack() },
				inSaved = { vSavedId ->
					inNav.popBackStack()
					// Nouveau voyage : « C'est parti ! » ouvre sa frise.
					if (vTripId == 0L) vOpenTrip(vSavedId)
				},
				inImport = { inNav.navigate(Routes.kTripImport) },
			)
		}
		composable(Routes.kTripImport) {
			TripImportScreen(
				inContainer = inContainer,
				inBack = { inNav.popBackStack() },
				inImported = { vId -> vOpenTrip(vId) },
			)
		}
		composable(Routes.kTimeline, arguments = listOf(vTripArg)) { vEntry ->
			val vTripId = vEntry.arguments!!.getLong("tripId")
			TimelineScreen(
				inContainer = inContainer,
				inTripId = vTripId,
				inBack = { inNav.navigate(Routes.kTrips) { popUpTo(Routes.kTrips) { inclusive = true } } },
				inOpenPlace = { inNav.navigate(Routes.place(it)) },
				inNewPlace = { vDay -> inNav.navigate(Routes.placeEditor(vTripId, 0, vDay)) },
				inEditTrip = { inNav.navigate(Routes.tripEditor(vTripId)) },
				inTripDeleted = {
					vSession.setCurrentTrip(null)
					inNav.navigate(Routes.kTrips) { popUpTo(Routes.kTrips) { inclusive = true } }
				},
			)
		}
		composable(
			Routes.kMap,
			arguments = listOf(vTripArg, navArgument("placeId") { type = NavType.LongType; defaultValue = -1L }),
		) { vEntry ->
			val vArgs = vEntry.arguments!!
			val vTripId = vArgs.getLong("tripId")
			MapScreen(
				inContainer = inContainer,
				inTripId = vTripId,
				inFocusPlaceId = vArgs.getLong("placeId").takeIf { it > 0 },
				inBack = { inNav.navigate(Routes.timeline(vTripId)) { popUpTo(Routes.kTrips) } },
				inOpenPlace = { inNav.navigate(Routes.place(it)) },
				inNewPlace = { vDay, vLat, vLon, vName, vAddress ->
					inNav.navigate(Routes.placeEditor(vTripId, 0, vDay, vLat, vLon, vName, vAddress))
				},
			)
		}
		composable(Routes.kTips, arguments = listOf(vTripArg)) { vEntry ->
			val vTripId = vEntry.arguments!!.getLong("tripId")
			TipsScreen(
				inContainer = inContainer,
				inTripId = vTripId,
				inOpenSection = { inNav.navigate(Routes.tipDetail(vTripId, it)) },
			)
		}
		composable(Routes.kTipDetail, arguments = listOf(vTripArg, navArgument("section") { type = NavType.StringType })) { vEntry ->
			val vArgs = vEntry.arguments!!
			TipDetailScreen(
				inContainer = inContainer,
				inTripId = vArgs.getLong("tripId"),
				inSection = vArgs.getString("section").orEmpty(),
				inBack = { inNav.popBackStack() },
			)
		}
		composable(Routes.kNoTrip, arguments = listOf(navArgument("tab") { type = NavType.StringType })) {
			Box(Modifier.fillMaxSize().statusBarsPadding()) {
				EmptyState(
					inTitle = "Aucun voyage ouvert",
					inText = "Choisis un voyage dans « Mes voyages » pour voir sa frise, sa carte et ses conseils.",
					inIcon = TouristIcons.Trips,
					inAction = {
						PrimaryButton("Mes voyages", onClick = {
							inNav.navigate(Routes.kTrips) { popUpTo(Routes.kTrips) { inclusive = true } }
						}, inHeight = 52.dp)
					},
				)
			}
		}
		composable(Routes.kPlace, arguments = listOf(navArgument("placeId") { type = NavType.LongType })) { vEntry ->
			PlaceDetailScreen(
				inContainer = inContainer,
				inPlaceId = vEntry.arguments!!.getLong("placeId"),
				inBack = { inNav.popBackStack() },
				inEdit = { vTripId, vPlaceId -> inNav.navigate(Routes.placeEditor(vTripId, vPlaceId)) },
				inShowOnMap = { vTripId, vPlaceId ->
					inNav.navigate(Routes.map(vTripId, vPlaceId)) { popUpTo(Routes.kTrips) }
				},
				inOpenAttachment = { inNav.navigate(Routes.attachment(it)) },
			)
		}
		composable(
			Routes.kPlaceEditor,
			arguments = listOf(
				vTripArg,
				navArgument("placeId") { type = NavType.LongType },
				navArgument("day") { type = NavType.IntType; defaultValue = -1 },
				vText("lat"),
				vText("lon"),
				vText("name"),
				vText("address"),
			),
		) { vEntry ->
			val vArgs = vEntry.arguments!!
			val vTripId = vArgs.getLong("tripId")
			PlaceEditorScreen(
				inContainer = inContainer,
				inTripId = vTripId,
				inPlaceId = vArgs.getLong("placeId"),
				inDay = vArgs.getInt("day"),
				inLatitude = vArgs.getString("lat")?.toDoubleOrNull(),
				inLongitude = vArgs.getString("lon")?.toDoubleOrNull(),
				inName = vArgs.getString("name").orEmpty(),
				inAddress = vArgs.getString("address").orEmpty(),
				inPicked = vEntry.savedStateHandle,
				inBack = { inNav.popBackStack() },
				inPickLocation = { vLat, vLon -> inNav.navigate(Routes.picker(vTripId, vLat, vLon)) },
				inOpenAttachment = { inNav.navigate(Routes.attachment(it)) },
			)
		}
		composable(Routes.kPicker, arguments = listOf(vTripArg, vText("lat"), vText("lon"))) { vEntry ->
			val vArgs = vEntry.arguments!!
			LocationPickerScreen(
				inContainer = inContainer,
				inTripId = vArgs.getLong("tripId"),
				inLatitude = vArgs.getString("lat")?.toDoubleOrNull(),
				inLongitude = vArgs.getString("lon")?.toDoubleOrNull(),
				inBack = { inNav.popBackStack() },
				inPicked = { vLat, vLon ->
					inNav.previousBackStackEntry?.savedStateHandle?.apply {
						set(Routes.kPickedLatitude, vLat)
						set(Routes.kPickedLongitude, vLon)
					}
					inNav.popBackStack()
				},
			)
		}
		composable(Routes.kAttachment, arguments = listOf(navArgument("attachmentId") { type = NavType.LongType })) { vEntry ->
			AttachmentViewerScreen(
				inContainer = inContainer,
				inAttachmentId = vEntry.arguments!!.getLong("attachmentId"),
				inBack = { inNav.popBackStack() },
			)
		}
	}
}
