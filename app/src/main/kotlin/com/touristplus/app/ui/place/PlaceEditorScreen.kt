package com.touristplus.app.ui.place

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.touristplus.app.AppContainer
import com.touristplus.app.data.Place
import com.touristplus.app.data.PlaceCategory
import com.touristplus.app.data.TravelMode
import com.touristplus.app.data.Trip
import com.touristplus.app.domain.Formats
import com.touristplus.app.domain.Itinerary
import com.touristplus.app.ui.Routes
import com.touristplus.app.ui.components.CircleIconButton
import com.touristplus.app.ui.components.DayPills
import com.touristplus.app.ui.components.FieldLabel
import com.touristplus.app.ui.components.PrimaryButton
import com.touristplus.app.ui.components.TextLink
import com.touristplus.app.ui.components.TonalButton
import com.touristplus.app.ui.components.TopBar
import com.touristplus.app.ui.components.TouristField
import com.touristplus.app.ui.components.TouristFilterChip
import com.touristplus.app.ui.components.icon
import com.touristplus.app.ui.components.label
import com.touristplus.app.ui.theme.Tourist
import com.touristplus.app.ui.theme.TouristIcons
import com.touristplus.app.ui.theme.kScreenPadding

/** Durées proposées d'un toucher, en minutes. */
private val kDurations = listOf(30, 60, 90, 120, 180)

/** Pas du réglage fin de la durée, en minutes. */
private const val kDurationStep = 15

/** Heure proposée par le sélecteur quand l'étape n'en a pas encore, en minutes depuis minuit. */
private const val kDefaultStart = 10 * 60

/** Forme des champs (Nouveau voyage) : rayon 14 dp. */
private val kFieldShape = RoundedCornerShape(14.dp)

/** Marge laissée sous les messages pour ne pas cacher le bouton « Enregistrer ». */
private val kSnackbarBottom = 88.dp

/**
 * Actions de l'éditeur d'étape.
 *
 * @property onBack retour (avec confirmation si l'étape est modifiée).
 * @property onSave enregistrement.
 * @property onDelete demande de suppression de l'étape.
 * @property onEdit modification de l'étape par une fonction.
 * @property onCategory choix de la catégorie.
 * @property onPickTime ouverture du choix de l'heure d'arrivée.
 * @property onLocate recherche de la position d'après l'adresse ou le nom.
 * @property onPickLocation choix de la position sur la carte.
 * @property onClearLocation retrait de la carte.
 */
data class PlaceEditorActions(
	val onBack: () -> Unit = {},
	val onSave: () -> Unit = {},
	val onDelete: () -> Unit = {},
	val onEdit: ((Place) -> Place) -> Unit = {},
	val onCategory: (PlaceCategory) -> Unit = {},
	val onPickTime: () -> Unit = {},
	val onLocate: () -> Unit = {},
	val onPickLocation: () -> Unit = {},
	val onClearLocation: () -> Unit = {},
)

/**
 * Création ou modification d'une étape (hors maquette, dans le langage visuel de « Nouveau voyage ») :
 * nom, description, catégorie, jour, heure d'arrivée, durée, moyen de transport, adresse et position, billet, notes.
 * Les pièces jointes se gèrent sur la fiche lieu.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaceEditorScreen(
	inContainer: AppContainer,
	inTripId: Long,
	inPlaceId: Long,
	inDay: Int,
	inLatitude: Double?,
	inLongitude: Double?,
	inName: String,
	inAddress: String,
	inPicked: SavedStateHandle,
	inBack: () -> Unit,
	inPickLocation: (Double?, Double?) -> Unit,
	inOpenAttachment: (Long) -> Unit,
) {
	val vModel: PlaceEditorViewModel = viewModel(
		factory = viewModelFactory {
			initializer {
				PlaceEditorViewModel(inContainer.repository, inContainer.placeSearch, inTripId, inPlaceId, inDay, inLatitude, inLongitude, inName, inAddress)
			}
		},
	)
	val vState by vModel.state.collectAsStateWithLifecycle()
	val vSnackbar = remember { SnackbarHostState() }
	var vDeleting by rememberSaveable { mutableStateOf(false) }
	var vLeaving by rememberSaveable { mutableStateOf(false) }
	var vPickingTime by rememberSaveable { mutableStateOf(false) }
	val vPickedLatitude by inPicked.getStateFlow<Double?>(Routes.kPickedLatitude, null).collectAsStateWithLifecycle()

	// Position choisie sur la carte (écran de choix), reprise une seule fois.
	LaunchedEffect(vPickedLatitude, vState.place != null) {
		val vLat = vPickedLatitude ?: return@LaunchedEffect
		val vLon = inPicked.get<Double>(Routes.kPickedLongitude) ?: return@LaunchedEffect
		if (vState.place == null) return@LaunchedEffect
		vModel.setLocation(vLat, vLon)
		inPicked.remove<Double>(Routes.kPickedLatitude)
		inPicked.remove<Double>(Routes.kPickedLongitude)
	}
	LaunchedEffect(vState.message) {
		vState.message?.let {
			vSnackbar.showSnackbar(it)
			vModel.messageShown()
		}
	}
	BackHandler(enabled = vState.dirty) { vLeaving = true }

	val vColors = Tourist.colors
	val vPlace = vState.place
	val vTrip = vState.trip
	Box(Modifier.fillMaxSize().background(vColors.background)) {
		if (vPlace != null && vTrip != null) {
			PlaceEditorContent(
				inPlace = vPlace,
				inTrip = vTrip,
				inLocating = vState.locating,
				inActions = PlaceEditorActions(
					onBack = { if (vState.dirty) vLeaving = true else inBack() },
					onSave = { vModel.save(inBack) },
					onDelete = { vDeleting = true },
					onEdit = vModel::edit,
					onCategory = vModel::setCategory,
					onPickTime = { vPickingTime = true },
					onLocate = vModel::locate,
					onPickLocation = { inPickLocation(vPlace.latitude, vPlace.longitude) },
					onClearLocation = vModel::clearLocation,
				),
			)
		}
		TouristSnackbarHost(
			vSnackbar,
			Modifier.align(Alignment.BottomCenter).navigationBarsPadding().imePadding().padding(start = kScreenPadding, end = kScreenPadding, bottom = kSnackbarBottom),
		)
	}

	if (vPickingTime && vPlace != null) {
		val vStart = vPlace.startMinutes ?: kDefaultStart
		val vTime = rememberTimePickerState(initialHour = vStart / 60, initialMinute = vStart % 60, is24Hour = true)
		AlertDialog(
			onDismissRequest = { vPickingTime = false },
			containerColor = vColors.surface,
			shape = RoundedCornerShape(24.dp),
			title = { Text("Heure d'arrivée", style = MaterialTheme.typography.titleLarge, color = vColors.ink) },
			text = { TimePicker(state = vTime) },
			confirmButton = {
				TextButton(onClick = {
					vPickingTime = false
					vModel.edit { it.copy(startMinutes = vTime.hour * 60 + vTime.minute) }
				}) { Text("Valider", style = MaterialTheme.typography.labelLarge, color = vColors.brandStrong) }
			},
			dismissButton = {
				Row {
					if (vPlace.startMinutes != null) {
						TextButton(onClick = {
							vPickingTime = false
							vModel.edit { it.copy(startMinutes = null) }
						}) { Text("Sans heure", style = MaterialTheme.typography.labelLarge, color = vColors.muted) }
					}
					TextButton(onClick = { vPickingTime = false }) {
						Text("Annuler", style = MaterialTheme.typography.labelLarge, color = vColors.muted)
					}
				}
			},
		)
	}

	if (vDeleting) {
		TouristConfirmDialog(
			inTitle = "Supprimer cette étape ?",
			inText = "Ses pièces jointes seront aussi supprimées de l'application.",
			inConfirm = "Supprimer",
			onConfirm = {
				vDeleting = false
				vModel.delete(inBack)
			},
			onDismiss = { vDeleting = false },
		)
	}

	if (vLeaving) {
		TouristConfirmDialog(
			inTitle = "Enregistrer les modifications ?",
			inText = "",
			inConfirm = "Enregistrer",
			onConfirm = {
				vLeaving = false
				vModel.save(inBack)
			},
			onDismiss = {
				vLeaving = false
				inBack()
			},
			inDismissText = "Ne pas enregistrer",
			// Toucher hors du dialogue ou revenir en arrière ferme seulement le dialogue, sans perdre les modifications.
			onDismissRequest = { vLeaving = false },
		)
	}
}

/**
 * Contenu de l'éditeur d'étape, sans état propre (aperçus) : barre supérieure, champs défilants
 * et bouton « Enregistrer » fixé en bas.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlaceEditorContent(
	inPlace: Place,
	inTrip: Trip,
	inLocating: Boolean,
	inActions: PlaceEditorActions,
	modifier: Modifier = Modifier,
) {
	val vColors = Tourist.colors
	val vNew = inPlace.id == 0L
	val vEdit = inActions.onEdit
	Column(modifier.fillMaxSize().background(vColors.background).statusBarsPadding().imePadding()) {
		TopBar(
			onBack = inActions.onBack,
			inTitle = if (vNew) "Nouvelle étape" else "Modifier l'étape",
			inActions = {
				if (!vNew) CircleIconButton(PlaceIcons.Delete, "Supprimer l'étape", inActions.onDelete)
			},
		)
		Column(
			Modifier
				.fillMaxWidth()
				.weight(1f)
				.verticalScroll(rememberScrollState())
				.padding(start = kScreenPadding, end = kScreenPadding, top = 8.dp, bottom = 24.dp),
			verticalArrangement = Arrangement.spacedBy(20.dp),
		) {
			EditorField("Nom du lieu") {
				TouristField(
					inValue = inPlace.name,
					inIcon = inPlace.category.icon,
					onValueChange = { vName -> vEdit { it.copy(name = vName) } },
					inPlaceholder = "Musée, café, point de vue…",
					inLabel = "Nom du lieu",
					inCapitalization = KeyboardCapitalization.Sentences,
				)
			}
			EditorField("Description", inHint = "(facultatif)") {
				MultilineField(
					inValue = inPlace.description,
					onValueChange = { vDescription -> vEdit { it.copy(description = vDescription) } },
					inLabel = "Description",
					inPlaceholder = "Ce qu'on y voit, son histoire, pourquoi y aller…",
					inMinLines = 3,
				)
			}
			EditorField("Catégorie") {
				ChipFlow {
					PlaceCategory.entries.forEach { vCategory ->
						TouristFilterChip(vCategory.label, inPlace.category == vCategory, onClick = { inActions.onCategory(vCategory) })
					}
				}
			}
			EditorField("Jour") {
				DayPills(
					inFirstEpochDay = inTrip.startEpochDay,
					inDayCount = inTrip.dayCount,
					inSelected = Itinerary.dayOf(inPlace, inTrip.dayCount),
					onSelect = { vDay ->
						// Changement de jour : l'étape passe en fin de sa nouvelle journée.
						vEdit { it.copy(dayIndex = vDay, sortOrder = if (vDay != it.dayIndex) Int.MAX_VALUE / 2 else it.sortOrder) }
					},
				)
			}
			TimeAndDuration(inPlace, inActions)
			EditorField("Comment y aller ?", inHint = "(depuis l'étape précédente)") {
				ChipFlow {
					TravelMode.entries.forEach { vMode ->
						TouristFilterChip(vMode.label, inPlace.travelMode == vMode, onClick = { vEdit { it.copy(travelMode = vMode) } })
					}
				}
			}
			AddressSection(inPlace, inLocating, inActions)
			Box(
				Modifier
					.fillMaxWidth()
					.clip(kFieldShape)
					.background(vColors.surface)
					.border(1.5.dp, vColors.border, kFieldShape)
					.padding(horizontal = 14.dp, vertical = 6.dp),
			) {
				SwitchRow(
					inTitle = "Billet nécessaire",
					inText = "À réserver ou à acheter avant la visite",
					inChecked = inPlace.ticketNeeded,
					onCheckedChange = { vChecked -> vEdit { it.copy(ticketNeeded = vChecked) } },
				)
			}
			EditorField("Notes", inHint = "(facultatif)") {
				MultilineField(
					inValue = inPlace.notes,
					onValueChange = { vNotes -> vEdit { it.copy(notes = vNotes) } },
					inLabel = "Notes",
					inPlaceholder = "Horaires, tarifs, à ne pas manquer…",
					inMinLines = 4,
				)
			}
		}
		Box(
			Modifier
				.fillMaxWidth()
				.padding(start = kScreenPadding, end = kScreenPadding, top = 8.dp, bottom = 24.dp)
				.navigationBarsPadding(),
		) {
			PrimaryButton("Enregistrer", onClick = inActions.onSave, modifier = Modifier.fillMaxWidth(), inHeight = 56.dp)
		}
	}
}

/**
 * Champ de formulaire : libellé (et complément discret [inHint]) au-dessus de son contenu.
 */
@Composable
private fun EditorField(
	inLabel: String,
	modifier: Modifier = Modifier,
	inHint: String = "",
	inContent: @Composable ColumnScope.() -> Unit,
) {
	Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
		FieldLabel(inLabel, inHint = inHint)
		inContent()
	}
}

/**
 * Puces qui passent à la ligne, espacées de 8 dp.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipFlow(inContent: @Composable () -> Unit) {
	FlowRow(
		Modifier.fillMaxWidth().selectableGroup(),
		horizontalArrangement = Arrangement.spacedBy(8.dp),
		verticalArrangement = Arrangement.spacedBy(8.dp),
	) {
		inContent()
	}
}

/**
 * Heure d'arrivée (sélecteur d'heure) et durée (réglage − / + par quart d'heure) côte à côte, comme
 * Arrivée / Départ de « Nouveau voyage », puis les durées proposées d'un toucher.
 */
@Composable
private fun TimeAndDuration(
	inPlace: Place,
	inActions: PlaceEditorActions,
) {
	val vColors = Tourist.colors
	val vEdit = inActions.onEdit
	Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
		Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
			EditorField("Heure d'arrivée", Modifier.weight(1f)) {
				TouristField(
					inValue = inPlace.startMinutes?.let { Formats.clock(it) }.orEmpty(),
					inIcon = TouristIcons.Clock,
					onClick = inActions.onPickTime,
					inPlaceholder = "Libre",
					inLabel = "Heure d'arrivée : " + (inPlace.startMinutes?.let { Formats.clock(it) } ?: "libre"),
				)
			}
			EditorField("Durée", Modifier.weight(1f)) {
				Row(
					Modifier
						.fillMaxWidth()
						.heightIn(min = 52.dp)
						.clip(kFieldShape)
						.background(vColors.surface)
						.border(1.5.dp, vColors.border, kFieldShape),
					verticalAlignment = Alignment.CenterVertically,
				) {
					CircleIconButton(
						PlaceIcons.Remove,
						"Moins longtemps",
						onClick = { vEdit { it.copy(durationMinutes = (it.durationMinutes - kDurationStep).coerceAtLeast(kDurationStep)) } },
						inIconSize = 20.dp,
						inTint = vColors.brandStrong,
					)
					Text(
						Formats.duration(inPlace.durationMinutes),
						fontSize = 16.sp,
						lineHeight = 22.sp,
						fontWeight = FontWeight.Bold,
						fontFamily = MaterialTheme.typography.bodyMedium.fontFamily,
						color = vColors.ink,
						textAlign = TextAlign.Center,
						// Annoncée par TalkBack à chaque appui sur − ou +.
						modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
					)
					CircleIconButton(
						TouristIcons.Add,
						"Plus longtemps",
						onClick = { vEdit { it.copy(durationMinutes = it.durationMinutes + kDurationStep) } },
						inIconSize = 20.dp,
						inTint = vColors.brandStrong,
					)
				}
			}
		}
		ChipFlow {
			kDurations.forEach { vMinutes ->
				TouristFilterChip(
					Formats.duration(vMinutes),
					inPlace.durationMinutes == vMinutes,
					onClick = { vEdit { it.copy(durationMinutes = vMinutes) } },
				)
			}
		}
	}
}

/**
 * Adresse, boutons « Localiser » (recherche dans la ville du voyage) et « Sur la carte », puis l'état de
 * la position (« Placé sur la carte », avec « Retirer »).
 */
@Composable
private fun AddressSection(
	inPlace: Place,
	inLocating: Boolean,
	inActions: PlaceEditorActions,
) {
	val vColors = Tourist.colors
	EditorField("Adresse") {
		TouristField(
			inValue = inPlace.address,
			inIcon = TouristIcons.Pin,
			onValueChange = { vAddress -> inActions.onEdit { it.copy(address = vAddress) } },
			inPlaceholder = "Rue, numéro, ville",
			inLabel = "Adresse",
			inCapitalization = KeyboardCapitalization.Words,
			inImeAction = ImeAction.Search,
			onImeAction = inActions.onLocate,
		)
		Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
			if (inLocating) {
				Box(
					Modifier.weight(1f).heightIn(min = 48.dp).semantics { contentDescription = "Recherche de la position" },
					contentAlignment = Alignment.Center,
				) {
					CircularProgressIndicator(Modifier.size(24.dp), color = vColors.brandStrong, strokeWidth = 2.5.dp)
				}
			} else {
				TonalButton("Localiser", onClick = inActions.onLocate, modifier = Modifier.weight(1f), inIcon = TouristIcons.Search, inHeight = 48.dp)
			}
			TonalButton("Sur la carte", onClick = inActions.onPickLocation, modifier = Modifier.weight(1f), inIcon = TouristIcons.MapRegular, inHeight = 48.dp)
		}
		Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
			Icon(
				if (inPlace.located) TouristIcons.CheckCircle else TouristIcons.Pin,
				contentDescription = null,
				tint = if (inPlace.located) vColors.brandStrong else vColors.muted,
				modifier = Modifier.size(16.dp),
			)
			Text(
				if (inPlace.located) "Placé sur la carte" else "Pas encore placé sur la carte",
				fontSize = 13.sp,
				lineHeight = 18.sp,
				fontWeight = FontWeight.SemiBold,
				fontFamily = MaterialTheme.typography.bodyMedium.fontFamily,
				color = if (inPlace.located) vColors.brandStrong else vColors.muted,
				modifier = Modifier.weight(1f),
			)
			if (inPlace.located) {
				TextLink("Retirer", onClick = inActions.onClearLocation)
			}
		}
	}
}

/**
 * Champ de texte sur plusieurs lignes (description, notes), dans le style des champs (rayon 14 dp, bordure
 * de 1,5 dp, bleue une fois actif), le texte commençant en haut ; [inLabel] est lu par TalkBack.
 */
@Composable
private fun MultilineField(
	inValue: String,
	onValueChange: (String) -> Unit,
	inLabel: String,
	inPlaceholder: String,
	inMinLines: Int,
) {
	val vColors = Tourist.colors
	val vInteraction = remember { MutableInteractionSource() }
	val vFocused by vInteraction.collectIsFocusedAsState()
	val vStyle = TextStyle(
		fontSize = 16.sp,
		lineHeight = 22.sp,
		fontWeight = FontWeight.Medium,
		fontFamily = MaterialTheme.typography.bodyMedium.fontFamily,
		color = vColors.ink,
	)
	BasicTextField(
		value = inValue,
		onValueChange = onValueChange,
		textStyle = vStyle,
		minLines = inMinLines,
		cursorBrush = SolidColor(vColors.brand),
		interactionSource = vInteraction,
		keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
		modifier = Modifier.fillMaxWidth().semantics { contentDescription = inLabel },
		decorationBox = { vInner ->
			Box(
				Modifier
					.fillMaxWidth()
					.clip(kFieldShape)
					.background(vColors.surface)
					.border(1.5.dp, if (vFocused) vColors.brand else vColors.border, kFieldShape)
					.padding(14.dp),
			) {
				if (inValue.isEmpty()) {
					Text(inPlaceholder, style = vStyle, color = vColors.muted)
				}
				vInner()
			}
		},
	)
}
