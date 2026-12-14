package com.touristplus.app.ui.tips

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.touristplus.app.AppContainer
import com.touristplus.app.data.CountryInfo
import com.touristplus.app.data.Tip
import com.touristplus.app.data.TipCategory
import com.touristplus.app.ui.components.IconTile
import com.touristplus.app.ui.components.InfoTile
import com.touristplus.app.ui.components.SectionHeader
import com.touristplus.app.ui.components.SmallActionPill
import com.touristplus.app.ui.components.TileTone
import com.touristplus.app.ui.components.TouristField
import com.touristplus.app.ui.theme.Tourist
import com.touristplus.app.ui.theme.TouristIcons
import com.touristplus.app.ui.theme.kScreenPadding
import com.touristplus.app.ui.trip.TripViewModel

// Écran « Conseils pratiques » (dossier de passation, 7.7) : tuiles du pays, rubriques « Bon à savoir sur
// place » et liste « Dans la valise ».

/**
 * Écran Conseils pratiques du voyage [inTripId] ; [inOpenSection] ouvre la page de détail d'une rubrique
 * (clé « transports », « argent » ou « securite »). La barre du bas est dessinée par la navigation.
 */
@Composable
fun TipsScreen(
	inContainer: AppContainer,
	inTripId: Long,
	inOpenSection: (String) -> Unit,
) {
	val vModel: TripViewModel = viewModel(
		factory = viewModelFactory { initializer { TripViewModel(inContainer.repository, inContainer.placeSearch, inTripId) } },
	)
	val vState by vModel.state.collectAsStateWithLifecycle()
	val vTrip = vState.trip
	// Une fois le voyage chargé : cherche le centre de la ville, ce qui complète aussi le pays s'il manquait.
	LaunchedEffect(vTrip?.id) {
		if (vTrip != null) vModel.locateCity()
	}
	if (vTrip == null) {
		Box(Modifier.fillMaxSize().background(Tourist.colors.background))
	} else {
		val vCountry = remember(vTrip.countryCode, vTrip.country) { CountryInfo.find(vTrip.countryCode, vTrip.country) }
		val vTips = remember(vState.tips) { vState.tips.sortedWith(compareBy<Tip>({ it.sortOrder }, { it.id })) }
		TipsContent(
			inPlaceLine = placeLine(vTrip.city, vCountry.name.ifEmpty { vTrip.country }),
			inCountry = vCountry,
			inTips = vTips,
			onOpenSection = inOpenSection,
			onToggleTip = vModel::toggleTip,
			onSaveTip = vModel::saveTip,
			onDeleteTip = vModel::deleteTip,
		)
	}
}

/**
 * Contenu sans état de l'écran Conseils pratiques.
 *
 * @param inPlaceLine ligne de lieu (« Lisbonne · Portugal »), ou texte vide.
 * @param inCountry informations du pays (génériques s'il est inconnu).
 * @param inTips éléments de la liste « Dans la valise », dans l'ordre d'affichage.
 * @param onOpenSection ouvre la page de détail de la rubrique de clé donnée.
 * @param onToggleTip coche ou décoche un élément.
 * @param onSaveTip ajoute (identifiant 0) ou renomme un élément.
 * @param onDeleteTip supprime un élément.
 * @param modifier modificateur de l'écran.
 */
@Composable
fun TipsContent(
	inPlaceLine: String,
	inCountry: CountryInfo,
	inTips: List<Tip>,
	onOpenSection: (String) -> Unit,
	onToggleTip: (Tip) -> Unit,
	onSaveTip: (Tip) -> Unit,
	onDeleteTip: (Tip) -> Unit,
	modifier: Modifier = Modifier,
) {
	val vColors = Tourist.colors
	var vEditing by remember { mutableStateOf<Tip?>(null) }
	Column(
		modifier
			.fillMaxSize()
			.background(vColors.background)
			.statusBarsPadding()
			.verticalScroll(rememberScrollState())
			.padding(start = kScreenPadding, end = kScreenPadding, top = 28.dp, bottom = 16.dp),
		verticalArrangement = Arrangement.spacedBy(20.dp),
	) {
		TipsHeader(inPlaceLine)
		CountryTiles(inCountry)
		Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
			SectionHeader("Bon à savoir sur place")
			SectionsCard(inCountry, onOpenSection)
		}
		SuitcaseCard(
			inTips = inTips,
			onToggle = onToggleTip,
			onAdd = { vTitle -> onSaveTip(Tip(tripId = 0L, category = TipCategory.OTHER, title = vTitle)) },
			onEdit = { vEditing = it },
		)
	}
	vEditing?.let { vTip ->
		EditTipDialog(
			inTip = vTip,
			onDismiss = { vEditing = null },
			onSave = {
				onSaveTip(it)
				vEditing = null
			},
			onDelete = {
				onDeleteTip(it)
				vEditing = null
			},
		)
	}
}

/**
 * En-tête : ligne de lieu [inPlaceLine] (14 sp, bleu foncé) et titre « Conseils pratiques ».
 */
@Composable
private fun TipsHeader(inPlaceLine: String) {
	val vColors = Tourist.colors
	Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
		if (inPlaceLine.isNotEmpty()) {
			Text(
				inPlaceLine,
				fontSize = 14.sp,
				lineHeight = 18.sp,
				fontWeight = FontWeight.SemiBold,
				fontFamily = MaterialTheme.typography.bodyMedium.fontFamily,
				color = vColors.brandStrong,
			)
		}
		Text(
			"Conseils pratiques",
			style = MaterialTheme.typography.headlineMedium,
			color = vColors.ink,
			modifier = Modifier.semantics { heading() },
		)
	}
}

/**
 * Grille 2 × 2 des tuiles du pays [inCountry] : langue, monnaie, prises, urgences.
 */
@Composable
private fun CountryTiles(inCountry: CountryInfo) {
	Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
		Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
			CountryTile("Langue", inCountry.languages, TouristIcons.Globe)
			CountryTile("Monnaie", inCountry.currency, TouristIcons.Euro)
		}
		Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
			CountryTile("Prises", inCountry.plugs, TouristIcons.Plug)
			CountryTile("Urgences", inCountry.emergency, TouristIcons.Phone, TileTone.TICKET)
		}
	}
}

/**
 * Tuile d'info du pays (6.11), de même largeur et hauteur que sa voisine : libellé [inLabel], valeur
 * [inValue], vignette [inIcon] de ton [inTone].
 */
@Composable
private fun RowScope.CountryTile(
	inLabel: String,
	inValue: String,
	inIcon: ImageVector,
	inTone: TileTone = TileTone.BRAND,
) {
	InfoTile(
		inLabel = inLabel,
		inValue = inValue,
		modifier = Modifier
			.weight(1f)
			.fillMaxHeight()
			.heightIn(min = 68.dp)
			.semantics(mergeDescendants = true) {},
		inIcon = inIcon,
		inTone = inTone,
		inValueSize = 15f,
	)
}

/**
 * Carte blanche groupant les rubriques « Bon à savoir sur place », séparées par un trait en retrait de 66 dp.
 */
@Composable
private fun SectionsCard(
	inCountry: CountryInfo,
	onOpenSection: (String) -> Unit,
) {
	val vColors = Tourist.colors
	Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(vColors.surface)) {
		TipSection.entries.forEachIndexed { vIndex, vSection ->
			if (vIndex > 0) {
				Box(Modifier.padding(start = 66.dp).fillMaxWidth().height(1.dp).background(vColors.divider))
			}
			SectionRow(vSection, vSection.summary(inCountry), onClick = { onOpenSection(vSection.key) })
		}
	}
}

/**
 * Ligne de rubrique (64 dp) : vignette d'icône, titre, résumé [inSummary] et chevron.
 */
@Composable
private fun SectionRow(
	inSection: TipSection,
	inSummary: String,
	onClick: () -> Unit,
) {
	val vColors = Tourist.colors
	Row(
		Modifier
			.fillMaxWidth()
			.heightIn(min = 64.dp)
			.clickable(role = Role.Button, onClick = onClick)
			.padding(horizontal = 14.dp, vertical = 8.dp),
		verticalAlignment = Alignment.CenterVertically,
		horizontalArrangement = Arrangement.spacedBy(12.dp),
	) {
		IconTile(inSection.icon)
		Column(Modifier.weight(1f)) {
			Text(inSection.title, style = MaterialTheme.typography.titleSmall, color = vColors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
			Text(inSummary, style = MaterialTheme.typography.bodySmall, color = vColors.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
		}
		Icon(TouristIcons.ChevronRight, contentDescription = null, tint = vColors.muted, modifier = Modifier.size(18.dp))
	}
}

/**
 * Libellé du compteur de la valise (« 2 / 3 prêts ») pour [inDone] éléments cochés sur [inTotal].
 */
fun readyLabel(
	inDone: Int,
	inTotal: Int,
): String = "$inDone / $inTotal ${if (inDone > 1) "prêts" else "prêt"}"

/**
 * Carte « Dans la valise » : titre, compteur, barre de progression segmentée, cases à cocher et ajout.
 */
@Composable
private fun SuitcaseCard(
	inTips: List<Tip>,
	onToggle: (Tip) -> Unit,
	onAdd: (String) -> Unit,
	onEdit: (Tip) -> Unit,
) {
	val vColors = Tourist.colors
	val vDone = inTips.count { it.done }
	Column(
		Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(vColors.surface).padding(16.dp),
		verticalArrangement = Arrangement.spacedBy(8.dp),
	) {
		Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
			Text(
				"Dans la valise",
				style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, lineHeight = 22.sp),
				color = vColors.ink,
				modifier = Modifier.weight(1f).semantics { heading() },
			)
			Text(
				readyLabel(vDone, inTips.size),
				fontSize = 13.sp,
				lineHeight = 18.sp,
				fontWeight = FontWeight.Bold,
				fontFamily = MaterialTheme.typography.bodyMedium.fontFamily,
				color = vColors.brandStrong,
				maxLines = 1,
			)
		}
		if (inTips.isNotEmpty()) {
			SegmentedProgress(vDone, inTips.size, Modifier.padding(bottom = 4.dp))
		}
		inTips.forEach { vTip ->
			key(vTip.id) {
				ChecklistRow(vTip, onToggle = { onToggle(vTip) }, onLongClick = { onEdit(vTip) })
			}
		}
		AddItemRow(onAdd)
	}
}

/**
 * Barre de progression segmentée : un segment de 6 dp par élément, les [inDone] premiers en bleu de marque,
 * les autres teintés.
 */
@Composable
private fun SegmentedProgress(
	inDone: Int,
	inTotal: Int,
	modifier: Modifier = Modifier,
) {
	val vColors = Tourist.colors
	Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
		repeat(inTotal) { vIndex ->
			Box(
				Modifier
					.weight(1f)
					.height(6.dp)
					.clip(RoundedCornerShape(3.dp))
					.background(if (vIndex < inDone) vColors.brand else vColors.brandTint),
			)
		}
	}
}

/**
 * Élément de la valise : case à cocher et libellé, toute la ligne (44 dp minimum) coche ou décoche ; un appui
 * long ouvre la modification.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChecklistRow(
	inTip: Tip,
	onToggle: () -> Unit,
	onLongClick: () -> Unit,
) {
	val vColors = Tourist.colors
	Row(
		Modifier
			.fillMaxWidth()
			.heightIn(min = 44.dp)
			.clip(RoundedCornerShape(10.dp))
			.combinedClickable(
				role = Role.Checkbox,
				onLongClickLabel = "Modifier ou supprimer",
				onLongClick = onLongClick,
				onClick = onToggle,
			)
			.semantics { toggleableState = ToggleableState(inTip.done) },
		verticalAlignment = Alignment.CenterVertically,
		horizontalArrangement = Arrangement.spacedBy(8.dp),
	) {
		Checkbox(
			checked = inTip.done,
			onCheckedChange = null,
			colors = CheckboxDefaults.colors(
				checkedColor = vColors.brand,
				uncheckedColor = vColors.muted,
				checkmarkColor = MaterialTheme.colorScheme.onSecondary,
			),
		)
		Text(
			inTip.title,
			fontSize = 15.sp,
			lineHeight = 20.sp,
			fontWeight = FontWeight.Medium,
			fontFamily = MaterialTheme.typography.bodyMedium.fontFamily,
			color = vColors.ink,
			modifier = Modifier.weight(1f),
		)
	}
}

/**
 * Dernière ligne de la valise : pilule « + Ajouter », remplacée par un champ de saisie une fois touchée.
 */
@Composable
private fun AddItemRow(onAdd: (String) -> Unit) {
	var vAdding by rememberSaveable { mutableStateOf(false) }
	var vText by rememberSaveable { mutableStateOf("") }
	if (!vAdding) {
		SmallActionPill("Ajouter", onClick = { vAdding = true }, modifier = Modifier.heightIn(min = 44.dp), inFilled = false)
	} else {
		val vFocus = remember { FocusRequester() }
		val vSubmit: () -> Unit = {
			if (vText.isNotBlank()) onAdd(vText.trim())
			vText = ""
			vAdding = false
		}
		TouristField(
			inValue = vText,
			inIcon = TouristIcons.Add,
			modifier = Modifier.focusRequester(vFocus),
			onValueChange = { vText = it },
			inPlaceholder = "Nouvel élément",
			inLabel = "Nouvel élément de la valise",
			inImeAction = ImeAction.Done,
			onImeAction = vSubmit,
			inTextStyle = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium),
			inMinHeight = 44.dp,
		)
		LaunchedEffect(Unit) { vFocus.requestFocus() }
	}
}

/**
 * Fenêtre de modification d'un élément de la valise [inTip] : renommer ([onSave]) ou supprimer ([onDelete]).
 */
@Composable
private fun EditTipDialog(
	inTip: Tip,
	onDismiss: () -> Unit,
	onSave: (Tip) -> Unit,
	onDelete: (Tip) -> Unit,
) {
	val vColors = Tourist.colors
	var vTitle by rememberSaveable(inTip.id) { mutableStateOf(inTip.title) }
	val vSave: () -> Unit = { if (vTitle.isNotBlank()) onSave(inTip.copy(title = vTitle.trim())) }
	AlertDialog(
		onDismissRequest = onDismiss,
		containerColor = vColors.surface,
		title = { Text("Modifier l’élément", style = MaterialTheme.typography.titleLarge, color = vColors.ink) },
		text = {
			TouristField(
				inValue = vTitle,
				inIcon = TouristIcons.Edit,
				onValueChange = { vTitle = it },
				inPlaceholder = "Intitulé",
				inLabel = "Intitulé de l’élément",
				inImeAction = ImeAction.Done,
				onImeAction = vSave,
				inTextStyle = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Medium),
			)
		},
		confirmButton = {
			TextButton(
				onClick = vSave,
				enabled = vTitle.isNotBlank(),
				colors = ButtonDefaults.textButtonColors(contentColor = vColors.brandStrong),
			) {
				Text("Enregistrer", style = MaterialTheme.typography.labelLarge)
			}
		},
		dismissButton = {
			Row {
				TextButton(
					onClick = { onDelete(inTip) },
					colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
				) {
					Text("Supprimer", style = MaterialTheme.typography.labelLarge)
				}
				TextButton(
					onClick = onDismiss,
					colors = ButtonDefaults.textButtonColors(contentColor = vColors.muted),
				) {
					Text("Annuler", style = MaterialTheme.typography.labelLarge)
				}
			}
		},
	)
}
