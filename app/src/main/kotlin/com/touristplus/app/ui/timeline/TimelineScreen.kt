package com.touristplus.app.ui.timeline

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.touristplus.app.AppContainer
import com.touristplus.app.data.Attachment
import com.touristplus.app.data.Place
import com.touristplus.app.data.Trip
import com.touristplus.app.domain.Formats
import com.touristplus.app.domain.TimelineDay
import com.touristplus.app.ui.components.CircleIconButton
import com.touristplus.app.ui.components.DayTagTabs
import com.touristplus.app.ui.components.EmptyState
import com.touristplus.app.ui.components.PrimaryButton
import com.touristplus.app.ui.components.SmallActionPill
import com.touristplus.app.ui.components.label
import com.touristplus.app.ui.theme.Tourist
import com.touristplus.app.ui.theme.TouristIcons
import com.touristplus.app.ui.theme.kScreenPadding
import com.touristplus.app.ui.trip.TripViewModel
import kotlinx.coroutines.delay
import java.time.LocalDateTime

// Écran « Frise chronologique » (README, écran 7.3 ; capture captures/03-frise.png).

/** Intervalle de mise à jour de l'heure courante (étape en cours), en millisecondes. */
private const val kClockTick = 30_000L

/**
 * Frise chronologique du voyage [inTripId] : titre, onglets de jours, résumé de la journée et frise
 * « ligne de métro » de ses étapes. Le jour et l'étape choisis sont partagés avec la carte (session).
 * [inBack] revient à Mes voyages, [inOpenPlace] ouvre la fiche d'un lieu, [inNewPlace] crée une étape le
 * jour donné, [inEditTrip] modifie le voyage, [inTripDeleted] est appelé une fois le voyage supprimé (ou
 * introuvable).
 */
@Composable
fun TimelineScreen(
	inContainer: AppContainer,
	inTripId: Long,
	inBack: () -> Unit,
	inOpenPlace: (Long) -> Unit,
	inNewPlace: (Int) -> Unit,
	inEditTrip: () -> Unit,
	inTripDeleted: () -> Unit,
) {
	val vViewModel: TripViewModel = viewModel(
		factory = viewModelFactory { initializer { TripViewModel(inContainer.repository, inContainer.placeSearch, inTripId) } },
	)
	val vState by vViewModel.state.collectAsStateWithLifecycle()
	val vSession = inContainer.session
	val vDays by vSession.selectedDays.collectAsStateWithLifecycle()
	val vPlaces by vSession.selectedPlaces.collectAsStateWithLifecycle()
	val vContext = LocalContext.current

	// Existence du voyage en base : null tant que la base n'a pas répondu.
	val vExists by produceState<Boolean?>(null, inTripId) {
		inContainer.repository.trip(inTripId).collect { value = it != null }
	}
	// Heure courante, pour l'étape en cours.
	val vNow by produceState(LocalDateTime.now()) {
		while (true) {
			delay(kClockTick)
			value = LocalDateTime.now()
		}
	}
	// Garde : on ne quitte l'écran qu'une fois (suppression confirmée puis disparition en base).
	val vLeft = remember { mutableStateOf(false) }
	val vLeave = {
		if (!vLeft.value) {
			vLeft.value = true
			inTripDeleted()
		}
	}
	LaunchedEffect(vExists) {
		if (vExists == false) vLeave()
	}

	val vTrip = vState.trip
	if (vTrip == null) {
		// Chargement (ou voyage supprimé) : simple fond, sans clignotement de contenu.
		Box(Modifier.fillMaxSize().background(Tourist.colors.background))
		return
	}
	TimelineContent(
		inTrip = vTrip,
		inTimeline = vState.timeline,
		inAttachments = vState.attachments,
		inSelectedDay = vDays[inTripId] ?: 0,
		inSelectedPlaceId = vPlaces[inTripId],
		inNow = vNow,
		onBack = inBack,
		onShare = { shareItinerary(vContext, vTrip, vState.timeline) },
		onEditTrip = inEditTrip,
		onDeleteTrip = { vViewModel.deleteTrip { vLeave() } },
		onSelectDay = { vDay -> vSession.selectDay(inTripId, vDay) },
		onOpenPlace = { vId ->
			vSession.selectPlace(inTripId, vId)
			inOpenPlace(vId)
		},
		onNewPlace = inNewPlace,
		onReorder = { vDay, vIds -> vViewModel.reorder(vDay, vIds) },
		onMove = { vPlace, vDelta -> vViewModel.move(vPlace, vDelta) },
	)
}

/**
 * Contenu sans état de la frise du voyage [inTrip] : barre (retour, partager, plus d'options), titre,
 * onglets de jours, ligne résumé et frise du jour [inSelectedDay] (ramené dans les jours du voyage).
 * L'étape [inSelectedPlaceId] est mise en avant si elle est de ce jour, sinon l'étape en cours à l'heure
 * [inNow] (null : aucune). [inAttachments] donne les pièces jointes par lieu (badge « Billet »).
 * [onDeleteTrip] n'est appelé qu'après confirmation ; [onReorder] reçoit le jour et le nouvel ordre des
 * étapes après un glisser-déposer ; [onMove] déplace une étape d'un cran (actions d'accessibilité).
 */
@Composable
fun TimelineContent(
	inTrip: Trip,
	inTimeline: List<TimelineDay>,
	inAttachments: Map<Long, List<Attachment>>,
	inSelectedDay: Int,
	inSelectedPlaceId: Long?,
	onBack: () -> Unit,
	onShare: () -> Unit,
	onEditTrip: () -> Unit,
	onDeleteTrip: () -> Unit,
	onSelectDay: (Int) -> Unit,
	onOpenPlace: (Long) -> Unit,
	onNewPlace: (Int) -> Unit,
	onReorder: (Int, List<Long>) -> Unit,
	onMove: (Place, Int) -> Unit,
	modifier: Modifier = Modifier,
	inNow: LocalDateTime? = null,
) {
	val vColors = Tourist.colors
	val vDayCount = inTrip.dayCount
	val vDay = inSelectedDay.coerceIn(0, vDayCount - 1)
	val vEntries = inTimeline.getOrNull(vDay)?.entries.orEmpty()
	val vTripEmpty = inTimeline.all { it.entries.isEmpty() }
	val vHighlighted = inSelectedPlaceId?.takeIf { vId -> vEntries.any { it.place.id == vId } }
		?: currentStopId(inTrip, vDay, vEntries.map { it.place }, inNow)
	var vConfirmDelete by rememberSaveable { mutableStateOf(false) }

	Column(modifier.fillMaxSize().background(vColors.background).statusBarsPadding()) {
		// En-tête compact (demande de Mathieu) : la ville et le résumé du jour dans la barre, les dates
		// seulement sur les étiquettes de jour.
		TimelineHeader(
			inTitle = inTrip.city.ifBlank { inTrip.name },
			inSubtitle = if (vTripEmpty) inTrip.kind.label else daySummary(vEntries),
			onBack = onBack,
			onAdd = if (vTripEmpty) null else ({ onNewPlace(vDay) }),
			onShare = onShare,
			onEditTrip = onEditTrip,
			onDeleteTrip = { vConfirmDelete = true },
		)
		DayTagTabs(
			inFirstEpochDay = inTrip.startEpochDay,
			inDayCount = vDayCount,
			inSelected = vDay,
			onSelect = onSelectDay,
			modifier = Modifier.padding(start = kScreenPadding, end = kScreenPadding, top = 4.dp, bottom = 8.dp),
			inHeight = kDayTagHeight,
		)
		if (vTripEmpty) {
			EmptyState(
				inTitle = "Aucune étape pour l'instant",
				inText = "Ajoute les lieux à visiter : la frise se construit au fil des horaires.",
				inIcon = TouristIcons.Timeline,
				modifier = Modifier.weight(1f),
				inAction = {
					PrimaryButton(
						inText = "Ajouter une étape",
						onClick = { onNewPlace(vDay) },
						inIcon = TouristIcons.Add,
						modifier = Modifier.padding(top = 8.dp),
					)
				},
			)
		} else {
			if (vEntries.isEmpty()) {
				Text(
					"Touche « Étape » pour ajouter une visite à cette journée.",
					style = MaterialTheme.typography.bodyMedium,
					color = vColors.muted,
					modifier = Modifier.padding(horizontal = kScreenPadding, vertical = 6.dp),
				)
			} else {
				// Une frise par jour : la position de défilement repart du haut à chaque changement de jour.
				key(vDay) {
					MetroTimeline(
						inEntries = vEntries,
						inAttachments = inAttachments,
						inHighlightedId = vHighlighted,
						onOpenPlace = onOpenPlace,
						onReorder = { vIds -> onReorder(vDay, vIds) },
						onMove = onMove,
						modifier = Modifier.weight(1f),
					)
				}
			}
		}
	}

	if (vConfirmDelete) {
		DeleteTripDialog(
			inTrip = inTrip,
			onConfirm = {
				vConfirmDelete = false
				onDeleteTrip()
			},
			onDismiss = { vConfirmDelete = false },
		)
	}
}

/** Hauteur des étiquettes de jour sur la frise (56 dp dans la maquette, réduite pour l'en-tête compact). */
private val kDayTagHeight = 40.dp

/**
 * En-tête compact de la frise : retour ; ville ([inTitle], à empattements) et résumé du jour ([inSubtitle],
 * « 6 étapes, de Belém à Graça ») ; pilule « + Étape » ([onAdd], absente si null) ; « Plus d'options »
 * (partager, modifier, supprimer le voyage).
 */
@Composable
private fun TimelineHeader(
	inTitle: String,
	inSubtitle: String,
	onBack: () -> Unit,
	onAdd: (() -> Unit)?,
	onShare: () -> Unit,
	onEditTrip: () -> Unit,
	onDeleteTrip: () -> Unit,
) {
	val vColors = Tourist.colors
	var vMenuOpen by remember { mutableStateOf(false) }
	Row(
		Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
		verticalAlignment = Alignment.CenterVertically,
		horizontalArrangement = Arrangement.spacedBy(4.dp),
	) {
		CircleIconButton(TouristIcons.Back, "Retour", onBack, inIconSize = 24.dp)
		Column(Modifier.weight(1f).padding(start = 2.dp)) {
			Text(
				inTitle,
				style = MaterialTheme.typography.titleLarge.copy(letterSpacing = (-0.4).sp),
				color = vColors.ink,
				maxLines = 1,
				overflow = TextOverflow.Ellipsis,
				modifier = Modifier.semantics { heading() },
			)
			Text(
				inSubtitle,
				style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
				color = vColors.muted,
				maxLines = 1,
				overflow = TextOverflow.Ellipsis,
			)
		}
		if (onAdd != null) {
			SmallActionPill("Étape", onClick = onAdd, modifier = Modifier.minimumInteractiveComponentSize())
		}
		Box {
			CircleIconButton(TouristIcons.More, "Plus d'options", onClick = { vMenuOpen = true })
			DropdownMenu(expanded = vMenuOpen, onDismissRequest = { vMenuOpen = false }) {
				MenuItem("Partager le voyage") {
					vMenuOpen = false
					onShare()
				}
				MenuItem("Modifier le voyage") {
					vMenuOpen = false
					onEditTrip()
				}
				MenuItem("Supprimer le voyage") {
					vMenuOpen = false
					onDeleteTrip()
				}
			}
		}
	}
}

/**
 * Entrée du menu « Plus d'options ».
 */
@Composable
private fun MenuItem(
	inText: String,
	onClick: () -> Unit,
) {
	DropdownMenuItem(
		text = { Text(inText, style = MaterialTheme.typography.bodyLarge, color = Tourist.colors.ink) },
		onClick = onClick,
	)
}

/**
 * Confirmation de la suppression du voyage [inTrip] : [onConfirm] supprime, [onDismiss] annule.
 */
@Composable
private fun DeleteTripDialog(
	inTrip: Trip,
	onConfirm: () -> Unit,
	onDismiss: () -> Unit,
) {
	val vColors = Tourist.colors
	AlertDialog(
		onDismissRequest = onDismiss,
		title = { Text("Supprimer ce voyage ?", style = MaterialTheme.typography.titleLarge, color = vColors.ink) },
		text = {
			Text(
				"« ${inTrip.name.ifBlank { inTrip.city }} », ses étapes, billets et pièces jointes seront supprimés de ce téléphone. Cette action est définitive.",
				style = MaterialTheme.typography.bodyMedium,
				color = vColors.muted,
			)
		},
		confirmButton = {
			TextButton(onClick = onConfirm) {
				Text("Supprimer", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.error)
			}
		},
		dismissButton = {
			TextButton(onClick = onDismiss) {
				Text("Annuler", style = MaterialTheme.typography.labelLarge, color = vColors.brandStrong)
			}
		},
		containerColor = vColors.surface,
	)
}

/**
 * Étape en cours parmi les lieux [inPlaces] du jour [inDay] du voyage [inTrip] : celui dont la visite
 * ([début, début + durée]) contient l'heure [inNow], si ce jour est aujourd'hui ; sinon null.
 */
internal fun currentStopId(
	inTrip: Trip,
	inDay: Int,
	inPlaces: List<Place>,
	inNow: LocalDateTime?,
): Long? {
	if (inNow == null || inTrip.startEpochDay + inDay != inNow.toLocalDate().toEpochDay()) return null
	val vMinutes = inNow.hour * 60 + inNow.minute
	return inPlaces.firstOrNull { vPlace ->
		val vStart = vPlace.startMinutes
		vStart != null && vMinutes in vStart..(vStart + vPlace.durationMinutes)
	}?.id
}

/**
 * Programme du voyage en texte, pour le partage : nom et dates, puis chaque jour (« Sam. 13 mars ») et ses
 * étapes (« 09:30 Pastéis de Belém (45 min) »). Les jours sans étape sont omis.
 */
internal fun itineraryText(
	inTrip: Trip,
	inTimeline: List<TimelineDay>,
): String = buildString {
	append(inTrip.name.ifBlank { inTrip.city })
	appendLine()
	append(inTrip.kind.label).append(" · ").append(Formats.compactPeriod(inTrip.startEpochDay, inTrip.endEpochDay, true))
	inTimeline.filter { it.entries.isNotEmpty() }.forEach { vDay ->
		appendLine()
		appendLine()
		append(Formats.weekDayMonth(vDay.epochDay))
		vDay.entries.forEach { vEntry ->
			val vPlace = vEntry.place
			appendLine()
			vPlace.startMinutes?.let { append(Formats.clock(it)).append(' ') }
			append(vPlace.name).append(" (").append(Formats.duration(vPlace.durationMinutes)).append(')')
		}
	}
}

/**
 * Partage le programme du voyage [inTrip] ([inTimeline]) en texte brut, via le sélecteur d'applications.
 */
private fun shareItinerary(
	inContext: Context,
	inTrip: Trip,
	inTimeline: List<TimelineDay>,
) {
	val vSend = Intent(Intent.ACTION_SEND).apply {
		type = "text/plain"
		putExtra(Intent.EXTRA_SUBJECT, inTrip.name.ifBlank { inTrip.city })
		putExtra(Intent.EXTRA_TEXT, itineraryText(inTrip, inTimeline))
	}
	inContext.startActivity(Intent.createChooser(vSend, "Partager le voyage"))
}
