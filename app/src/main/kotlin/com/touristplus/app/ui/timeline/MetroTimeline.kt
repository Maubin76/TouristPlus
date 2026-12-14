package com.touristplus.app.ui.timeline

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.touristplus.app.data.Attachment
import com.touristplus.app.data.Place
import com.touristplus.app.data.PlaceCategory
import com.touristplus.app.domain.Formats
import com.touristplus.app.domain.Leg
import com.touristplus.app.domain.TimelineEntry
import com.touristplus.app.ui.components.TicketBadge
import com.touristplus.app.ui.components.icon
import com.touristplus.app.ui.components.label
import com.touristplus.app.ui.components.phrase
import com.touristplus.app.ui.theme.Tourist
import com.touristplus.app.ui.theme.TouristIcons
import com.touristplus.app.ui.theme.kScreenPadding
import kotlinx.coroutines.channels.Channel

// Frise « ligne de métro » (README, composant 6.7) et glisser-déposer des étapes (écran 7.3, « À prévoir »).

/** Largeur de la colonne des heures. */
private val kTimeColumn = 48.dp

/** Largeur de la colonne des stations. */
private val kStationColumn = 36.dp

/** Marge entre la colonne des stations et les cartes d'étape. */
private val kCardGap = 10.dp

/** Hauteur minimale d'une carte d'étape (elle grandit avec la taille de police du système). */
private val kCardHeight = 56.dp

/** Hauteur minimale de la ligne de trajet entre deux étapes. */
private val kLegHeight = 26.dp

/** Diamètre d'une station. */
private val kStationSize = 32.dp

/** Épaisseur de la ligne de métro. */
private val kLineWidth = 6.dp

/** Rayon des cartes d'étape. */
private val kCardShape = RoundedCornerShape(16.dp)

/** Longueur maximale d'un nom court dans la ligne résumé (« de Belém à Graça »). */
private const val kShortNameMax = 18

/** Mots de liaison avant la partie distinctive d'un nom (« Pastéis de Belém », « Jardin d'Estrela »). */
private val kConnector = Regex("""\s(?:(?:de|da|do|du|dos|das|des|di|del|della)\s+|d['’])""", RegexOption.IGNORE_CASE)

/** Article en tête d'un nom court, retiré (« la Concorde » → « Concorde »). */
private val kLeadingArticle = Regex("""^(?:la|le|les)\s+|^l['’]""", RegexOption.IGNORE_CASE)

/** Mots désignant une tour, pour l'icône de station d'un monument. */
private val kTowerWords = Regex("""\b(?:tour|torre|tower|turm|toren|campanile|beffroi)\b""", RegexOption.IGNORE_CASE)

/** Voyelles, pour l'élision « d'Alfama ». */
private const val kVowels = "aàâäeéèêëiîïoôöuùûüyœæ"

/**
 * Nom court d'une étape pour la ligne résumé : la partie après le dernier « de / da / do / du / d' »
 * (« Pastéis de Belém » → « Belém », « Miradouro da Graça » → « Graça »), sinon le nom entier, tronqué.
 */
internal fun shortName(inName: String): String {
	val vName = inName.trim()
	val vLast = kConnector.findAll(vName).lastOrNull()
	val vShort = if (vLast != null) vName.substring(vLast.range.last + 1).replace(kLeadingArticle, "").trim() else vName
	val vResult = vShort.ifBlank { vName }
	return if (vResult.length > kShortNameMax) vResult.take(kShortNameMax - 1).trimEnd() + "…" else vResult
}

/**
 * Ligne résumé de la journée : « 6 étapes, de Belém à Graça », « 1 étape », « Aucune étape ce jour ».
 */
internal fun daySummary(inEntries: List<TimelineEntry>): String {
	val vCount = inEntries.size
	if (vCount == 0) return "Aucune étape ce jour"
	if (vCount == 1) return "1 étape"
	val vFrom = shortName(inEntries.first().place.name)
	val vTo = shortName(inEntries.last().place.name)
	if (vFrom.equals(vTo, ignoreCase = true)) return "$vCount étapes"
	val vDe = if (vFrom.first().lowercaseChar() in kVowels) "d'$vFrom" else "de $vFrom"
	return "$vCount étapes, $vDe à $vTo"
}

/**
 * Nature d'une étape affichée sous son nom : le repas selon l'heure pour un café ou un restaurant
 * (« Petit-déjeuner », « Déjeuner », « Dîner »), « Coucher de soleil » pour un point de vue en fin de
 * journée, sinon la catégorie du lieu (« Monument », « Musée »).
 */
internal fun stopKind(inPlace: Place): String {
	val vStart = inPlace.startMinutes ?: return inPlace.category.label
	return when {
		inPlace.category == PlaceCategory.CAFE && vStart < 11 * 60 -> "Petit-déjeuner"
		inPlace.category == PlaceCategory.RESTAURANT && vStart in 11 * 60 until 15 * 60 -> "Déjeuner"
		inPlace.category == PlaceCategory.RESTAURANT && vStart >= 18 * 60 -> "Dîner"
		inPlace.category == PlaceCategory.VIEWPOINT && vStart >= 17 * 60 -> "Coucher de soleil"
		else -> inPlace.category.label
	}
}

/**
 * Icône de la station d'une étape : la tour pour un monument dont le nom désigne une tour (« Tour de
 * Belém »), sinon l'icône de la catégorie.
 */
internal fun stationIcon(inPlace: Place): ImageVector =
	if (inPlace.category == PlaceCategory.MONUMENT && kTowerWords.containsMatchIn(inPlace.name)) TouristIcons.Tower else inPlace.category.icon

/**
 * Texte d'un trajet entre deux étapes : « 6 min à pied », « 25 min en tram ».
 */
internal fun legText(inLeg: Leg): String = "${Formats.duration(inLeg.minutes)} ${inLeg.mode.phrase}"

/**
 * État du glisser-déposer des étapes de la frise : étape saisie, décalage du doigt et défilement
 * automatique près des bords. Les étapes sont les éléments de clé [Long] (identifiant du lieu) ; l'étape
 * de rang k est l'élément 2k de la liste (un trajet entre deux étapes).
 */
@Stable
internal class StopDragState(
	private val listState: LazyListState,
) {
	/** Identifiant de l'étape saisie, ou null hors glisser-déposer. */
	var draggingId: Long? by mutableStateOf(null)
		private set

	/** Déplacement vertical cumulé du doigt depuis la saisie, en pixels. */
	private var draggedDelta by mutableFloatStateOf(0f)

	/** Position de l'étape saisie dans la liste au moment de la saisie, en pixels. */
	private var initialOffset by mutableIntStateOf(0)

	/** Défilements demandés quand l'étape saisie atteint un bord de la liste. */
	val scrollRequests = Channel<Float>(Channel.UNLIMITED)

	/** Élément de la liste de l'étape saisie, s'il est visible. */
	private val draggedItem: LazyListItemInfo?
		get() = draggingId?.let { vId -> listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == vId } }

	/** Décalage à appliquer à l'étape saisie pour qu'elle suive le doigt, en pixels. */
	val draggedOffset: Float
		get() = draggedItem?.let { initialOffset + draggedDelta - it.offset } ?: 0f

	/**
	 * Saisit l'étape sous le point [inY] (coordonnée verticale dans la liste) et renvoie son identifiant,
	 * ou null s'il n'y a pas d'étape à cet endroit.
	 */
	fun start(inY: Float): Long? {
		val vInfo = listState.layoutInfo
		val vY = inY.toInt() + vInfo.viewportStartOffset
		val vItem = vInfo.visibleItemsInfo.firstOrNull { it.key is Long && vY in it.offset..(it.offset + it.size) } ?: return null
		draggingId = vItem.key as Long
		initialOffset = vItem.offset
		draggedDelta = 0f
		return draggingId
	}

	/**
	 * Suit un déplacement [inDelta] du doigt. Quand le milieu de l'étape saisie passe sur une autre étape
	 * de l'ordre [inOrder], appelle [onMove] avec les rangs de départ et d'arrivée ; près d'un bord, demande
	 * un défilement.
	 */
	@OptIn(ExperimentalFoundationApi::class)
	fun drag(
		inDelta: Float,
		inOrder: List<Long>,
		onMove: (Int, Int) -> Unit,
	) {
		draggedDelta += inDelta
		val vId = draggingId ?: return
		val vItem = draggedItem ?: return
		val vFrom = inOrder.indexOf(vId)
		// Mise en page pas encore à jour après le dernier échange : on attend la suivante.
		if (vFrom < 0 || vItem.index != vFrom * 2) return
		val vStart = vItem.offset + draggedOffset
		val vMiddle = (vStart + vItem.size / 2f).toInt()
		val vTarget = listState.layoutInfo.visibleItemsInfo.firstOrNull {
			it.key is Long && it.key != vId && vMiddle in it.offset..(it.offset + it.size)
		}
		if (vTarget != null) {
			val vTo = inOrder.indexOf(vTarget.key as Long)
			if (vTo < 0) return
			if (vItem.index == listState.firstVisibleItemIndex || vTarget.index == listState.firstVisibleItemIndex) {
				// Garde la position de défilement : sinon la liste suivrait le premier élément déplacé.
				listState.requestScrollToItem(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset)
			}
			onMove(vFrom, vTo)
		} else {
			val vInfo = listState.layoutInfo
			val vEnd = vStart + vItem.size
			val vOverscroll = when {
				draggedDelta > 0 -> (vEnd - vInfo.viewportEndOffset).coerceAtLeast(0f)
				draggedDelta < 0 -> (vStart - vInfo.viewportStartOffset).coerceAtMost(0f)
				else -> 0f
			}
			if (vOverscroll != 0f) scrollRequests.trySend(vOverscroll)
		}
	}

	/**
	 * Relâche l'étape saisie.
	 */
	fun stop() {
		draggingId = null
		draggedDelta = 0f
		initialOffset = 0
	}
}

/**
 * Frise « ligne de métro » (6.7) des étapes [inEntries] d'une journée : heure | station | carte d'étape,
 * reliées par une ligne continue de la première à la dernière station, avec le trajet entre deux étapes.
 * L'étape [inHighlightedId] (choisie ou en cours) est mise en avant. Un appui long sur une étape permet de
 * la glisser à une autre place de la journée ([onReorder] reçoit le nouvel ordre) ; TalkBack propose
 * « Monter » et « Descendre » ([onMove] avec -1 ou +1).
 */
@Composable
fun MetroTimeline(
	inEntries: List<TimelineEntry>,
	inAttachments: Map<Long, List<Attachment>>,
	inHighlightedId: Long?,
	onOpenPlace: (Long) -> Unit,
	onReorder: (List<Long>) -> Unit,
	onMove: (Place, Int) -> Unit,
	modifier: Modifier = Modifier,
) {
	val vColors = Tourist.colors
	val vHaptic = LocalHapticFeedback.current
	val vListState = rememberLazyListState()
	val vDrag = remember(vListState) { StopDragState(vListState) }
	val vEntryIds = inEntries.map { it.place.id }
	val vById = inEntries.associateBy { it.place.id }
	// Ordre affiché : celui de la frise, modifié en direct pendant un glisser-déposer.
	val vOrder = remember(vEntryIds) { vEntryIds.toMutableStateList() }
	val vCurrentReorder by rememberUpdatedState(onReorder)
	val vCurrentIds by rememberUpdatedState(vEntryIds)
	// Les trajets ne sont justes que pour l'ordre enregistré : on les masque pendant et juste après un déplacement.
	val vLegsValid = vDrag.draggingId == null && vOrder.toList() == vEntryIds

	LaunchedEffect(vDrag) {
		for (vDelta in vDrag.scrollRequests) vListState.scrollBy(vDelta)
	}

	LazyColumn(
		state = vListState,
		contentPadding = PaddingValues(start = kScreenPadding, end = kScreenPadding, bottom = 16.dp),
		modifier = modifier
			.fillMaxWidth()
			.drawBehind { drawMetroLine(vListState, vColors.brand) }
			.pointerInput(vOrder, vDrag) {
				detectDragGesturesAfterLongPress(
					onDragStart = { vPosition ->
						if (vDrag.start(vPosition.y) != null) vHaptic.performHapticFeedback(HapticFeedbackType.LongPress)
					},
					onDrag = { vChange, vAmount ->
						if (vDrag.draggingId != null) {
							vChange.consume()
							vDrag.drag(vAmount.y, vOrder) { vFrom, vTo ->
								vOrder.add(vTo, vOrder.removeAt(vFrom))
								vHaptic.performHapticFeedback(HapticFeedbackType.SegmentTick)
							}
						}
					},
					onDragEnd = {
						if (vDrag.draggingId != null) {
							vDrag.stop()
							val vNewOrder = vOrder.toList()
							if (vNewOrder != vCurrentIds) {
								vHaptic.performHapticFeedback(HapticFeedbackType.Confirm)
								vCurrentReorder(vNewOrder)
							}
						}
					},
					onDragCancel = {
						vDrag.stop()
						// Abandon : on revient à l'ordre enregistré.
						vOrder.clear()
						vOrder.addAll(vCurrentIds)
					},
				)
			},
	) {
		vOrder.forEachIndexed { vIndex, vId ->
			val vEntry = vById[vId] ?: return@forEachIndexed
			if (vIndex > 0) {
				// Clé par position : les lignes de trajet restent en place quand les étapes bougent.
				item(key = "leg-$vIndex", contentType = "leg") {
					LegRow(if (vLegsValid) vEntry.legFromPrevious else null, Modifier.animateItem())
				}
			}
			item(key = vId, contentType = "stop") {
				val vDragging = vDrag.draggingId == vId
				StopRow(
					inEntry = vEntry,
					inHighlighted = vId == inHighlightedId,
					inTicket = inAttachments[vId].orEmpty().any { it.isTicket },
					inDragging = vDragging,
					inIndex = vIndex,
					inCount = vOrder.size,
					onOpen = { onOpenPlace(vId) },
					onMove = { vDelta -> onMove(vEntry.place, vDelta) },
					modifier = if (vDragging) {
						Modifier.zIndex(1f).graphicsLayer { translationY = vDrag.draggedOffset }
					} else {
						Modifier.animateItem()
					},
				)
			}
		}
	}
}

/**
 * Dessine la ligne de métro (6 dp, bouts arrondis, couleur [inColor]) de la première à la dernière
 * station visibles de la liste [inListState], centrée sur la colonne des stations. Elle file jusqu'au bord
 * de la liste quand la première ou la dernière station est hors de l'écran.
 */
private fun DrawScope.drawMetroLine(
	inListState: LazyListState,
	inColor: Color,
) {
	val vInfo = inListState.layoutInfo
	val vItems = vInfo.visibleItemsInfo
	if (vInfo.totalItemsCount < 2 || vItems.isEmpty()) return
	val vShift = -vInfo.viewportStartOffset
	val vFirst = vItems.firstOrNull { it.index == 0 }
	val vLast = vItems.firstOrNull { it.index == vInfo.totalItemsCount - 1 }
	val vTop = vFirst?.let { it.offset + vShift + it.size / 2f } ?: 0f
	val vBottom = vLast?.let { it.offset + vShift + it.size / 2f } ?: size.height
	if (vBottom <= vTop) return
	val vCenter = (kScreenPadding + kTimeColumn + kStationColumn / 2).toPx()
	val vX = if (layoutDirection == LayoutDirection.Rtl) size.width - vCenter else vCenter
	drawLine(
		color = inColor,
		start = Offset(vX, vTop),
		end = Offset(vX, vBottom),
		strokeWidth = kLineWidth.toPx(),
		cap = StrokeCap.Round,
	)
}

/**
 * Étape de la frise : heure (48 dp), station (36 dp) et carte d'étape. L'étape mise en avant
 * ([inHighlighted]) a une station de l'accent de la destination cerclée de bleu, son heure en bleu foncé
 * et une carte bordée de bleu.
 */
@Composable
private fun StopRow(
	inEntry: TimelineEntry,
	inHighlighted: Boolean,
	inTicket: Boolean,
	inDragging: Boolean,
	inIndex: Int,
	inCount: Int,
	onOpen: () -> Unit,
	onMove: (Int) -> Unit,
	modifier: Modifier = Modifier,
) {
	val vColors = Tourist.colors
	val vPlace = inEntry.place
	val vTime = vPlace.startMinutes?.let { Formats.clock(it) }.orEmpty()
	val vSubtitle = "${stopKind(vPlace)} · ${Formats.duration(vPlace.durationMinutes)}"
	val vDescription = buildString {
		if (vTime.isNotEmpty()) append(vTime).append(", ")
		append(vPlace.name).append(", ").append(vSubtitle)
		if (inTicket) append(", billet")
	}
	val vActions = buildList {
		if (inIndex > 0) add(CustomAccessibilityAction("Monter") { onMove(-1); true })
		if (inIndex < inCount - 1) add(CustomAccessibilityAction("Descendre") { onMove(1); true })
	}
	Row(
		modifier.fillMaxWidth().heightIn(min = kCardHeight),
		verticalAlignment = Alignment.CenterVertically,
	) {
		Text(
			vTime,
			style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold),
			color = if (inHighlighted) vColors.brandStrong else vColors.ink,
			maxLines = 1,
			softWrap = false,
			modifier = Modifier.width(kTimeColumn).clearAndSetSemantics {},
		)
		Box(Modifier.width(kStationColumn).clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
			Station(stationIcon(vPlace), inHighlighted)
		}
		Row(
			Modifier
				.weight(1f)
				.padding(start = kCardGap)
				.then(if (inDragging) Modifier.shadow(8.dp, kCardShape, ambientColor = vColors.ink, spotColor = vColors.ink) else Modifier)
				.heightIn(min = kCardHeight)
				.clip(kCardShape)
				.background(vColors.surface)
				.then(if (inHighlighted) Modifier.border(1.5.dp, vColors.brand, kCardShape) else Modifier)
				.clickable(role = Role.Button, onClick = onOpen)
				.semantics {
					contentDescription = vDescription
					if (inHighlighted) selected = true
					customActions = vActions
				}
				.padding(horizontal = 14.dp, vertical = 9.dp),
			verticalAlignment = Alignment.CenterVertically,
		) {
			Column(Modifier.weight(1f)) {
				Text(
					vPlace.name,
					style = MaterialTheme.typography.titleSmall,
					color = vColors.ink,
					maxLines = 1,
					overflow = TextOverflow.Ellipsis,
				)
				Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
					Text(
						vSubtitle,
						style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp, lineHeight = 18.sp),
						color = vColors.muted,
						maxLines = 1,
						overflow = TextOverflow.Ellipsis,
						modifier = Modifier.weight(1f, fill = false),
					)
					if (inTicket) TicketBadge()
				}
			}
		}
	}
}

/**
 * Station de la ligne de métro : cercle de 32 dp blanc bordé de 3 dp de bleu, icône de 16 dp en bleu
 * foncé ; mise en avant ([inHighlighted]) : fond de l'accent de la destination, icône Ink, anneau extérieur
 * de 4 dp en bleu.
 */
@Composable
private fun Station(
	inIcon: ImageVector,
	inHighlighted: Boolean,
) {
	val vColors = Tourist.colors
	val vAccent = Tourist.accent
	Box(
		Modifier
			.size(kStationSize)
			.drawBehind { if (inHighlighted) drawCircle(vColors.brand, radius = size.minDimension / 2 + 4.dp.toPx()) }
			.clip(CircleShape)
			.background(if (inHighlighted) vAccent.color else vColors.surface)
			.then(if (inHighlighted) Modifier else Modifier.border(3.dp, vColors.brand, CircleShape)),
		contentAlignment = Alignment.Center,
	) {
		Icon(
			inIcon,
			contentDescription = null,
			tint = if (inHighlighted) vAccent.onColor else vColors.brandStrong,
			modifier = Modifier.size(16.dp),
		)
	}
}

/**
 * Trajet entre deux étapes : ligne de 26 dp alignée sur la colonne des cartes, icône de 14 dp et
 * « 25 min en tram » ; vide (la ligne de métro continue) si le trajet [inLeg] est inconnu.
 */
@Composable
private fun LegRow(
	inLeg: Leg?,
	modifier: Modifier = Modifier,
) {
	val vColors = Tourist.colors
	Row(
		modifier
			.fillMaxWidth()
			.heightIn(min = kLegHeight)
			.padding(start = kTimeColumn + kStationColumn + kCardGap),
		verticalAlignment = Alignment.CenterVertically,
		horizontalArrangement = Arrangement.spacedBy(6.dp),
	) {
		if (inLeg != null) {
			Icon(inLeg.mode.icon, contentDescription = null, tint = vColors.muted, modifier = Modifier.size(14.dp))
			Text(
				legText(inLeg),
				style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
				color = vColors.muted,
			)
		}
	}
}
