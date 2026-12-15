package com.touristplus.app.ui.place

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.touristplus.app.AppContainer
import com.touristplus.app.data.Attachment
import com.touristplus.app.data.Place
import com.touristplus.app.data.PlaceCategory
import com.touristplus.app.domain.Formats
import com.touristplus.app.ui.components.AttachButton
import com.touristplus.app.ui.components.AttachmentRow
import com.touristplus.app.ui.components.CategoryTag
import com.touristplus.app.ui.components.CircleIconButton
import com.touristplus.app.ui.components.CircleStyle
import com.touristplus.app.ui.components.InfoTile
import com.touristplus.app.ui.components.PrimaryButton
import com.touristplus.app.ui.components.SectionHeader
import com.touristplus.app.ui.components.SmallActionPill
import com.touristplus.app.ui.components.TextLink
import com.touristplus.app.ui.components.TonalButton
import com.touristplus.app.ui.components.attachmentMeta
import com.touristplus.app.ui.components.icon
import com.touristplus.app.ui.components.label
import com.touristplus.app.ui.theme.Tourist
import com.touristplus.app.ui.theme.TouristIcons
import com.touristplus.app.ui.theme.kScreenPadding

/** Types de documents acceptés en pièce jointe. */
internal val kDocumentTypes = arrayOf("application/pdf", "image/*")

/** Hauteur de l'en-tête bleu de la fiche (sous la barre d'état). */
private val kHeroHeight = 200.dp

/** Taille de l'icône en filigrane de l'en-tête. */
private val kWatermarkSize = 230.dp

/** Épaisseur du trait du filigrane, en unités de la grille 24 × 24 (trait fin de la maquette). */
private const val kWatermarkStroke = 0.9f

/** Valeur d'une tuile sans information (heure libre, première étape). */
private const val kNoValue = "—"

/** Marge laissée sous les messages pour ne pas cacher la barre d'actions. */
private val kSnackbarBottom = 92.dp

/**
 * Fiche d'un lieu (écran 7.5) : en-tête bleu à filigrane, nom et adresse, tuiles Arrivée / Durée / Trajet,
 * pièces jointes (photo, PDF, image, copiées pour la consultation hors connexion) et barre d'actions
 * « Sur la carte » / « Afficher le billet ». L'étape devient l'étape choisie du voyage (Frise, Carte).
 */
@Composable
fun PlaceDetailScreen(
	inContainer: AppContainer,
	inPlaceId: Long,
	inBack: () -> Unit,
	inEdit: (Long, Long) -> Unit,
	inShowOnMap: (Long, Long) -> Unit,
	inOpenAttachment: (Long) -> Unit,
) {
	val vModel: PlaceDetailViewModel = viewModel(
		factory = viewModelFactory {
			initializer { PlaceDetailViewModel(inContainer.repository, inPlaceId) }
		},
	)
	val vState by vModel.state.collectAsStateWithLifecycle()
	val vMessage by vModel.message.collectAsStateWithLifecycle()
	val vSnackbar = remember { SnackbarHostState() }
	val vHaptic = LocalHapticFeedback.current
	var vChoosing by rememberSaveable { mutableStateOf(false) }
	var vEditingId by rememberSaveable { mutableStateOf<Long?>(null) }
	var vPhotoName by rememberSaveable { mutableStateOf<String?>(null) }
	var vPhotoUri by rememberSaveable { mutableStateOf<String?>(null) }

	val vTakePhoto = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { vTaken ->
		val vName = vPhotoName
		val vUri = vPhotoUri
		if (vName != null && vUri != null) vModel.addCameraPhoto(vName, Uri.parse(vUri), vTaken)
		vPhotoName = null
		vPhotoUri = null
	}
	val vPickDocument = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { vUri ->
		vUri?.let { vModel.addAttachment(it) }
	}

	val vTripId = vState.trip?.id
	LaunchedEffect(vTripId) {
		if (vTripId != null) inContainer.session.selectPlace(vTripId, inPlaceId)
	}
	// Lieu supprimé (depuis l'éditeur) : la fiche se ferme.
	LaunchedEffect(vState.missing) {
		if (vState.missing) inBack()
	}
	LaunchedEffect(vMessage) {
		vMessage?.let {
			vSnackbar.showSnackbar(it)
			vModel.messageShown()
		}
	}
	LightStatusBarIcons()

	val vColors = Tourist.colors
	val vPlace = vState.place
	Box(Modifier.fillMaxSize().background(vColors.background)) {
		if (vPlace != null) {
			PlaceDetailContent(
				inPlace = vPlace,
				inStepNumber = vState.stepNumber,
				inEpochDay = vState.epochDay,
				inLegMinutes = vState.legMinutes,
				inAttachments = vState.attachments,
				onBack = inBack,
				onEdit = { inEdit(vPlace.tripId, vPlace.id) },
				onShowOnMap = { inShowOnMap(vPlace.tripId, vPlace.id) },
				onOpenAttachment = { inOpenAttachment(it.id) },
				onAttachmentMenu = {
					vHaptic.performHapticFeedback(HapticFeedbackType.LongPress)
					vEditingId = it.id
				},
				onAdd = { vChoosing = true },
			)
		}
		TouristSnackbarHost(
			vSnackbar,
			Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(start = kScreenPadding, end = kScreenPadding, bottom = kSnackbarBottom),
		)
	}

	if (vChoosing) {
		AttachChoiceSheet(
			onDismiss = { vChoosing = false },
			onTakePhoto = {
				vChoosing = false
				val (vName, vUri) = vModel.newCameraPhoto()
				vPhotoName = vName
				vPhotoUri = vUri.toString()
				try {
					vTakePhoto.launch(vUri)
				} catch (e: ActivityNotFoundException) {
					vModel.addCameraPhoto(vName, vUri, false)
					vPhotoName = null
					vPhotoUri = null
					vModel.showMessage("Aucune application d'appareil photo")
				}
			},
			onPickDocument = {
				vChoosing = false
				try {
					vPickDocument.launch(kDocumentTypes)
				} catch (e: ActivityNotFoundException) {
					vModel.showMessage("Aucune application pour choisir un document")
				}
			},
		)
	}
	vEditingId?.let { vId ->
		vState.attachments.firstOrNull { it.id == vId }?.let { vAttachment ->
			AttachmentEditSheet(
				inAttachment = vAttachment,
				onDismiss = { vEditingId = null },
				onSave = {
					vModel.updateAttachment(it)
					vEditingId = null
				},
				onDelete = {
					vModel.deleteAttachment(it)
					vEditingId = null
				},
			)
		}
	}
}

/**
 * Icônes claires dans la barre d'état tant que l'écran est affiché (en-tête bleu sous la barre d'état) ;
 * l'apparence précédente est rétablie en quittant l'écran.
 */
@Composable
private fun LightStatusBarIcons() {
	val vActivity = LocalActivity.current
	val vView = LocalView.current
	DisposableEffect(vActivity, vView) {
		val vWindow = vActivity?.window
		if (vWindow == null) {
			onDispose {}
		} else {
			val vController = WindowCompat.getInsetsController(vWindow, vView)
			val vPrevious = vController.isAppearanceLightStatusBars
			vController.isAppearanceLightStatusBars = false
			onDispose { vController.isAppearanceLightStatusBars = vPrevious }
		}
	}
}

/**
 * Contenu de la fiche d'un lieu, sans état propre (aperçus) : en-tête, informations, pièces jointes
 * défilantes et barre d'actions fixée en bas.
 *
 * [inStepNumber] est le numéro de l'étape dans sa journée, [inEpochDay] la date de cette journée,
 * [inLegMinutes] la durée du trajet depuis l'étape précédente (null : « — »). Un appui long sur une pièce
 * jointe appelle [onAttachmentMenu] ; [inMetaOf] donne sa description (« PDF · 2 pages · hors connexion »).
 */
@Composable
fun PlaceDetailContent(
	inPlace: Place,
	inStepNumber: Int,
	inEpochDay: Long,
	inLegMinutes: Int?,
	inAttachments: List<Attachment>,
	onBack: () -> Unit,
	onEdit: () -> Unit,
	onShowOnMap: () -> Unit,
	onOpenAttachment: (Attachment) -> Unit,
	onAttachmentMenu: (Attachment) -> Unit,
	onAdd: () -> Unit,
	modifier: Modifier = Modifier,
	inMetaOf: (Attachment) -> String = ::attachmentMeta,
) {
	val vColors = Tourist.colors
	Column(modifier.fillMaxSize().background(vColors.background)) {
		Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())) {
			PlaceHero(
				inCategory = inPlace.category,
				inStep = "Étape $inStepNumber · ${Formats.weekDayMonth(inEpochDay)}",
				onBack = onBack,
				onEdit = onEdit,
			)
			Column(
				Modifier.fillMaxWidth().padding(start = kScreenPadding, end = kScreenPadding, top = 20.dp, bottom = 24.dp),
				verticalArrangement = Arrangement.spacedBy(18.dp),
			) {
				PlaceIdentity(inPlace)
				Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
					val vTile = Modifier.weight(1f).fillMaxHeight()
					InfoTile("Arrivée", inPlace.startMinutes?.let { Formats.clock(it) } ?: kNoValue, vTile)
					InfoTile("Durée", Formats.duration(inPlace.durationMinutes), vTile)
					InfoTile("Trajet", inLegMinutes?.let { Formats.duration(it) } ?: kNoValue, vTile)
				}
				Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
					SectionHeader("Pièces jointes", inCount = inAttachments.size.takeIf { it > 0 }, inSize = 17f) {
						SmallActionPill("Ajouter", onClick = onAdd, inFilled = false)
					}
					inAttachments.forEach { vAttachment ->
						AttachmentItem(vAttachment, inMetaOf(vAttachment), onOpenAttachment, onAttachmentMenu)
					}
					AttachButton(onClick = onAdd)
				}
				if (inPlace.notes.isNotBlank()) PlaceNotes(inPlace.notes)
			}
		}
		DetailActionBar(inAttachments, onShowOnMap, onOpenAttachment, onAdd)
	}
}

/**
 * En-tête bleu de 200 dp : icône de la catégorie en filigrane (trait fin, rognée à droite et en bas),
 * boutons ronds translucides Retour et Modifier, pilule blanche « Étape 5 · Sam. 13 mars ».
 */
@Composable
private fun PlaceHero(
	inCategory: PlaceCategory,
	inStep: String,
	onBack: () -> Unit,
	onEdit: () -> Unit,
) {
	val vColors = Tourist.colors
	// Blanc sur le bleu de marque (MaterialTheme : onSecondary, la couleur secondaire étant Brand).
	val vOnBrand = MaterialTheme.colorScheme.onSecondary
	val vWatermark = remember(inCategory) { inCategory.icon.withStroke(kWatermarkStroke) }
	Box(
		Modifier
			.fillMaxWidth()
			.background(vColors.brand)
			.statusBarsPadding()
			.height(kHeroHeight)
			.clipToBounds(),
	) {
		Icon(
			vWatermark,
			contentDescription = null,
			tint = vColors.heroWatermark,
			modifier = Modifier
				.align(Alignment.BottomEnd)
				.offset(x = 24.dp, y = 40.dp)
				.wrapContentSize(Alignment.BottomEnd, unbounded = true)
				.size(kWatermarkSize),
		)
		Row(
			Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 16.dp),
			horizontalArrangement = Arrangement.SpaceBetween,
		) {
			CircleIconButton(TouristIcons.Back, "Retour", onBack, inStyle = CircleStyle.TRANSLUCENT, inTint = vOnBrand)
			CircleIconButton(TouristIcons.Edit, "Modifier l'étape", onEdit, inStyle = CircleStyle.TRANSLUCENT, inIconSize = 20.dp, inTint = vOnBrand)
		}
		Row(
			Modifier
				.align(Alignment.BottomStart)
				.padding(start = kScreenPadding, end = kScreenPadding, bottom = 20.dp)
				.heightIn(min = 30.dp)
				.clip(RoundedCornerShape(15.dp))
				.background(vColors.surface)
				.padding(horizontal = 12.dp, vertical = 5.dp),
			verticalAlignment = Alignment.CenterVertically,
			horizontalArrangement = Arrangement.spacedBy(6.dp),
		) {
			Icon(TouristIcons.Calendar, contentDescription = null, tint = vColors.brandStrong, modifier = Modifier.size(14.dp))
			Text(
				inStep,
				fontSize = 13.sp,
				lineHeight = 18.sp,
				fontWeight = FontWeight.Bold,
				fontFamily = MaterialTheme.typography.bodyMedium.fontFamily,
				color = vColors.brandStrong,
				maxLines = 1,
				overflow = TextOverflow.Ellipsis,
			)
		}
	}
}

/**
 * Catégorie, nom (2 lignes au plus), adresse du lieu (masquée si elle est vide) et description (repliée
 * au-delà de [kDescriptionLines] lignes, « Lire la suite »).
 */
@Composable
private fun PlaceIdentity(inPlace: Place) {
	val vColors = Tourist.colors
	Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
		CategoryTag(inPlace.category.label)
		Text(
			inPlace.name,
			style = MaterialTheme.typography.headlineSmall,
			color = vColors.ink,
			maxLines = 2,
			overflow = TextOverflow.Ellipsis,
			modifier = Modifier.semantics { heading() },
		)
		if (inPlace.address.isNotBlank()) {
			Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
				Icon(TouristIcons.Pin, contentDescription = null, tint = vColors.muted, modifier = Modifier.size(16.dp))
				Text(
					inPlace.address,
					fontSize = 14.sp,
					lineHeight = 20.sp,
					fontFamily = MaterialTheme.typography.bodyMedium.fontFamily,
					color = vColors.muted,
				)
			}
		}
		if (inPlace.description.isNotBlank()) {
			PlaceDescription(inPlace.description, Modifier.padding(top = 4.dp))
		}
	}
}

/** Nombre de lignes de la description affichées avant « Lire la suite ». */
private const val kDescriptionLines = 5

/**
 * Description du lieu en texte courant ; au-delà de [kDescriptionLines] lignes, elle se replie et un lien
 * « Lire la suite » / « Réduire » la déplie.
 */
@Composable
private fun PlaceDescription(
	inText: String,
	modifier: Modifier = Modifier,
) {
	val vColors = Tourist.colors
	var vExpanded by rememberSaveable(inText) { mutableStateOf(false) }
	val vStyle = TextStyle(fontSize = 15.sp, lineHeight = 22.sp, fontFamily = MaterialTheme.typography.bodyMedium.fontFamily, color = vColors.ink)
	val vMeasurer = rememberTextMeasurer()
	BoxWithConstraints(modifier) {
		// Mesure avant affichage : le lien « Lire la suite » apparaît dès la première image si le texte déborde.
		val vWidth = constraints.maxWidth
		val vOverflows = remember(inText, vWidth, vStyle) {
			vMeasurer.measure(inText, vStyle, constraints = Constraints(maxWidth = vWidth)).lineCount > kDescriptionLines
		}
		Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
			Text(
				inText,
				style = vStyle,
				maxLines = if (vExpanded) Int.MAX_VALUE else kDescriptionLines,
				overflow = TextOverflow.Ellipsis,
			)
			if (vOverflows) {
				TextLink(if (vExpanded) "Réduire" else "Lire la suite", onClick = { vExpanded = !vExpanded })
			}
		}
	}
}

/**
 * Notes personnelles de l'étape (horaires, tarifs…), dans une carte blanche.
 */
@Composable
private fun PlaceNotes(inNotes: String) {
	val vColors = Tourist.colors
	Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
		SectionHeader("Notes", inSize = 17f)
		Text(
			inNotes,
			fontSize = 14.sp,
			lineHeight = 20.sp,
			fontFamily = MaterialTheme.typography.bodyMedium.fontFamily,
			color = vColors.ink,
			modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(vColors.surface).padding(14.dp),
		)
	}
}

/**
 * Pièce jointe de la fiche : toucher l'ouvre, un appui long ouvre sa modification. Pour TalkBack, une
 * seule cible avec les deux actions.
 */
@Composable
private fun AttachmentItem(
	inAttachment: Attachment,
	inMeta: String,
	onOpen: (Attachment) -> Unit,
	onMenu: (Attachment) -> Unit,
) {
	AttachmentRow(
		inAttachment = inAttachment,
		onClick = { onOpen(inAttachment) },
		inMeta = inMeta,
		modifier = Modifier
			.longPressFirst(inAttachment) { onMenu(inAttachment) }
			.clearAndSetSemantics {
				contentDescription = (if (inAttachment.isTicket) "Billet : " else "") + inAttachment.displayTitle + ", " + inMeta
				role = Role.Button
				onClick(label = "Ouvrir") {
					onOpen(inAttachment)
					true
				}
				onLongClick(label = "Renommer ou supprimer") {
					onMenu(inAttachment)
					true
				}
			},
	)
}

/**
 * Barre d'actions basse : « Sur la carte » (teinté) et « Afficher le billet » (plein), qui ouvre le premier
 * billet (sinon la première pièce jointe) ; sans pièce jointe, « Joindre un billet » ouvre le choix d'un document.
 */
@Composable
private fun DetailActionBar(
	inAttachments: List<Attachment>,
	onShowOnMap: () -> Unit,
	onOpenAttachment: (Attachment) -> Unit,
	onAdd: () -> Unit,
) {
	val vColors = Tourist.colors
	val vTicket = inAttachments.firstOrNull { it.isTicket } ?: inAttachments.firstOrNull()
	Column(Modifier.fillMaxWidth().background(vColors.surface)) {
		Box(Modifier.fillMaxWidth().height(1.dp).background(vColors.border))
		Row(
			Modifier
				.fillMaxWidth()
				.padding(start = kScreenPadding, end = kScreenPadding, top = 12.dp, bottom = 24.dp)
				.navigationBarsPadding(),
			horizontalArrangement = Arrangement.spacedBy(10.dp),
			verticalAlignment = Alignment.CenterVertically,
		) {
			TonalButton("Sur la carte", onClick = onShowOnMap, modifier = Modifier.weight(1f), inIcon = TouristIcons.MapRegular)
			if (vTicket != null) {
				PrimaryButton(
					"Afficher le billet",
					onClick = { onOpenAttachment(vTicket) },
					modifier = Modifier.weight(1.3f),
					inIcon = TouristIcons.Ticket,
					inHeight = 52.dp,
				)
			} else {
				PrimaryButton("Joindre un billet", onClick = onAdd, modifier = Modifier.weight(1.3f), inIcon = TouristIcons.Attach, inHeight = 52.dp)
			}
		}
	}
}
