package com.touristplus.app.ui.attachment

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Intent
import android.graphics.Bitmap
import android.view.WindowManager
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.touristplus.app.AppContainer
import com.touristplus.app.data.Attachment
import com.touristplus.app.ui.components.CircleIconButton
import com.touristplus.app.ui.components.EmptyState
import com.touristplus.app.ui.components.TonalButton
import com.touristplus.app.ui.place.TouristSnackbarHost
import com.touristplus.app.ui.theme.Tourist
import com.touristplus.app.ui.theme.TouristIcons
import com.touristplus.app.ui.theme.kScreenPadding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Rayon des coins de la carte du document. */
private val kCardRadius = 14.dp

/** Rayon des encoches de perforation (24 dp de diamètre). */
private val kNotchRadius = 12.dp

/** Hauteur de la perforation, en fraction de la hauteur de la carte (un peu au-dessus du tiers, comme la maquette). */
private const val kPerforationFraction = 0.27f

/** Marge intérieure de la carte : les encoches ne recouvrent jamais le document. */
private val kCardPadding = 14.dp

/** Place laissée sous la carte pour son ombre (le pager rogne son contenu). */
private val kShadowRoom = 12.dp

/** Marge laissée sous les messages pour ne pas cacher la barre du bas. */
private val kSnackbarBottom = 84.dp

/**
 * Document chargé dans la visionneuse.
 */
private sealed interface ViewerDocument {
	/** Chargement en cours. */
	data object Loading : ViewerDocument

	/** Pièce jointe introuvable (supprimée, fichier absent). */
	data object Missing : ViewerDocument

	/**
	 * Pièce jointe trouvée mais illisible.
	 *
	 * @property attachment pièce jointe.
	 */
	data class Unreadable(val attachment: Attachment) : ViewerDocument

	/**
	 * PDF ouvert.
	 *
	 * @property attachment pièce jointe.
	 * @property document PDF ouvert, fermé en quittant la visionneuse.
	 */
	data class Pdf(val attachment: Attachment, val document: TicketPdf) : ViewerDocument

	/**
	 * Image décodée.
	 *
	 * @property attachment pièce jointe.
	 * @property bitmap image.
	 */
	data class Picture(val attachment: Attachment, val bitmap: Bitmap) : ViewerDocument
}

/** Pièce jointe du document chargé, ou null. */
private val ViewerDocument.attachmentOrNull: Attachment?
	get() = when (this) {
		is ViewerDocument.Unreadable -> attachment
		is ViewerDocument.Pdf -> attachment
		is ViewerDocument.Picture -> attachment
		else -> null
	}

/**
 * Visionneuse de billet (écran 7.6), plein écran : pages du PDF (ou l'image) dans une carte perforée,
 * pagination par balayage, zoom à deux doigts ou par double appui. Luminosité de la fenêtre au maximum
 * et écran maintenu allumé tant qu'elle est ouverte ; téléchargement et partage du fichier.
 */
@Composable
fun AttachmentViewerScreen(
	inContainer: AppContainer,
	inAttachmentId: Long,
	inBack: () -> Unit,
) {
	val vRepository = inContainer.repository
	val vContext = LocalContext.current
	val vScope = rememberCoroutineScope()
	val vSnackbar = remember { SnackbarHostState() }
	val vDocument by produceState<ViewerDocument>(ViewerDocument.Loading, inAttachmentId) {
		val vAttachment = vRepository.attachmentOnce(inAttachmentId)
		val vFile = vAttachment?.let { vRepository.file(it) }
		if (vAttachment == null || vFile == null || !vFile.exists()) {
			value = ViewerDocument.Missing
			return@produceState
		}
		if (vAttachment.isPdf) {
			val vPdf = withContext(Dispatchers.IO) { TicketPdf.open(vFile) }
			value = if (vPdf != null && vPdf.pageCount > 0) ViewerDocument.Pdf(vAttachment, vPdf) else ViewerDocument.Unreadable(vAttachment)
			awaitDispose { vPdf?.close() }
		} else {
			val vBitmap = withContext(Dispatchers.IO) { decodeImage(vFile) }
			value = if (vBitmap != null) ViewerDocument.Picture(vAttachment, vBitmap) else ViewerDocument.Unreadable(vAttachment)
		}
	}
	MaxBrightnessAndScreenOn()

	val vAttachment = vDocument.attachmentOrNull
	val vExport = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(vAttachment?.mimeType ?: "application/octet-stream")) { vUri ->
		val vTarget = vAttachment
		if (vUri != null && vTarget != null) {
			vScope.launch {
				val vSaved = vRepository.exportAttachment(vTarget, vUri)
				vSnackbar.showSnackbar(if (vSaved) "Fichier enregistré" else "Le fichier n'a pas pu être enregistré")
			}
		}
	}
	val vPageCount = when (val vState = vDocument) {
		is ViewerDocument.Pdf -> vState.document.pageCount
		is ViewerDocument.Picture -> 1
		else -> 0
	}
	val vPagerState = rememberPagerState { vPageCount }

	Box(Modifier.fillMaxSize()) {
		AttachmentViewerContent(
			inTitle = vAttachment?.displayTitle ?: if (vDocument == ViewerDocument.Missing) "Document" else "",
			inFileName = vAttachment?.name.orEmpty(),
			inPageCount = vPageCount,
			inIsTicket = vAttachment?.isTicket ?: true,
			inShowPageNumber = vAttachment?.isPdf == true,
			inPagerState = vPagerState,
			onClose = inBack,
			onDownload = {
				vAttachment?.let { vTarget ->
					try {
						vExport.launch(vTarget.name)
					} catch (e: ActivityNotFoundException) {
						vScope.launch { vSnackbar.showSnackbar("Aucune application pour enregistrer le fichier") }
					}
				}
			},
			onShare = {
				vAttachment?.let { vTarget ->
					vScope.launch {
						runCatching {
							val vUri = vRepository.shareUri(vTarget)
							val vSend = Intent(Intent.ACTION_SEND).apply {
								type = vTarget.mimeType
								putExtra(Intent.EXTRA_STREAM, vUri)
								putExtra(Intent.EXTRA_TITLE, vTarget.displayTitle)
								clipData = ClipData.newRawUri(vTarget.name, vUri)
								addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
							}
							vContext.startActivity(Intent.createChooser(vSend, if (vTarget.isTicket) "Partager le billet" else "Partager le document"))
						}.onFailure { vSnackbar.showSnackbar("Le fichier n'a pas pu être partagé") }
					}
				}
			},
			inBody = when (vDocument) {
				ViewerDocument.Loading -> {
					{ ViewerMessage { CircularProgressIndicator(color = Tourist.colors.brandStrong) } }
				}
				ViewerDocument.Missing -> {
					{ ViewerMessage { EmptyState("Document introuvable", "Cette pièce jointe a été supprimée ou ne peut pas être lue.", inIcon = TouristIcons.Ticket) } }
				}
				is ViewerDocument.Unreadable -> {
					{
						ViewerMessage {
							EmptyState(
								if (vAttachment?.isImage == true) "Image illisible" else "Document illisible",
								"Ce document ne peut pas être affiché.",
								inIcon = TouristIcons.Ticket,
							)
						}
					}
				}
				else -> null
			},
		) { vIndex ->
			when (val vState = vDocument) {
				is ViewerDocument.Pdf -> PdfPage(vState.document, vIndex)
				is ViewerDocument.Picture -> ImagePage(vState.bitmap, vState.attachment.displayTitle)
				else -> Unit
			}
		}
		TouristSnackbarHost(
			vSnackbar,
			Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(start = kScreenPadding, end = kScreenPadding, bottom = kSnackbarBottom),
		)
	}
}

/**
 * Luminosité de la fenêtre au maximum (lecture des codes aux contrôles) et écran maintenu allumé tant que
 * la visionneuse est affichée ; la luminosité précédente est rétablie en sortant.
 */
@Composable
private fun MaxBrightnessAndScreenOn() {
	val vActivity = LocalActivity.current
	val vView = LocalView.current
	DisposableEffect(vActivity, vView) {
		val vWindow = vActivity?.window
		val vPrevious = vWindow?.attributes?.screenBrightness ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
		vView.keepScreenOn = true
		vWindow?.let { it.attributes = it.attributes.apply { screenBrightness = 1f } }
		onDispose {
			vView.keepScreenOn = false
			vWindow?.let { it.attributes = it.attributes.apply { screenBrightness = vPrevious } }
		}
	}
}

/**
 * Zone de message de la visionneuse (chargement, document introuvable), centrée.
 */
@Composable
private fun ViewerMessage(inContent: @Composable () -> Unit) {
	Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { inContent() }
}

/**
 * Contenu de la visionneuse, sans état propre (aperçus) : barre (fermer, titre et « fichier · page 1 sur 2 »,
 * télécharger), bandeau de luminosité, pages dans des cartes perforées avec leur indicateur, barre du bas
 * « Disponible hors connexion » / « Partager ».
 *
 * [inPage] dessine la page demandée (rendu PDF, image, ou faux billet des aperçus) ; [inBody], s'il est
 * donné, remplace les pages (chargement, document introuvable).
 */
@Composable
fun AttachmentViewerContent(
	inTitle: String,
	inFileName: String,
	inPageCount: Int,
	onClose: () -> Unit,
	onDownload: () -> Unit,
	onShare: () -> Unit,
	modifier: Modifier = Modifier,
	inIsTicket: Boolean = true,
	inShowPageNumber: Boolean = true,
	inPagerState: PagerState = rememberPagerState { inPageCount },
	inBody: (@Composable () -> Unit)? = null,
	inPage: @Composable (Int) -> Unit,
) {
	val vColors = Tourist.colors
	val vCurrent = inPagerState.currentPage
	val vSubtitle = when {
		inFileName.isEmpty() -> ""
		inShowPageNumber && inPageCount > 0 -> "$inFileName · page ${vCurrent + 1} sur $inPageCount"
		else -> inFileName
	}
	Column(modifier.fillMaxSize().background(vColors.ticketViewerBg)) {
		ViewerTopBar(inTitle, vSubtitle, inIsTicket, onClose, onDownload)
		BrightnessBanner()
		Column(
			Modifier.fillMaxWidth().weight(1f).padding(top = 16.dp),
			horizontalAlignment = Alignment.CenterHorizontally,
		) {
			if (inBody != null || inPageCount == 0) {
				Box(Modifier.fillMaxWidth().weight(1f)) { inBody?.invoke() }
			} else {
				HorizontalPager(
					state = inPagerState,
					modifier = Modifier.fillMaxWidth().weight(1f, fill = false),
					contentPadding = PaddingValues(horizontal = kScreenPadding),
					pageSpacing = kScreenPadding,
					verticalAlignment = Alignment.Top,
				) { vIndex ->
					Box(Modifier.fillMaxWidth().padding(bottom = kShadowRoom), contentAlignment = Alignment.TopCenter) {
						TicketCard { inPage(vIndex) }
					}
				}
				if (inPageCount > 1) {
					Spacer(Modifier.height(2.dp))
					PageDots(inPageCount, vCurrent)
				}
				Spacer(Modifier.height(16.dp))
			}
		}
		ViewerBottomBar(onShare)
	}
}

/**
 * Barre supérieure de la visionneuse : fermer, titre centré à empattements et sous-titre, télécharger.
 */
@Composable
private fun ViewerTopBar(
	inTitle: String,
	inSubtitle: String,
	inIsTicket: Boolean,
	onClose: () -> Unit,
	onDownload: () -> Unit,
) {
	val vColors = Tourist.colors
	Row(
		Modifier.fillMaxWidth().statusBarsPadding().padding(start = 12.dp, end = 12.dp, top = 16.dp, bottom = 8.dp),
		verticalAlignment = Alignment.CenterVertically,
		horizontalArrangement = Arrangement.spacedBy(4.dp),
	) {
		CircleIconButton(TouristIcons.Close, if (inIsTicket) "Fermer le billet" else "Fermer le document", onClose)
		Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
			Text(
				inTitle,
				style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, lineHeight = 22.sp),
				color = vColors.ink,
				maxLines = 1,
				overflow = TextOverflow.Ellipsis,
				textAlign = TextAlign.Center,
				modifier = Modifier.semantics { heading() },
			)
			if (inSubtitle.isNotEmpty()) {
				Text(
					inSubtitle,
					fontSize = 12.sp,
					lineHeight = 16.sp,
					fontFamily = MaterialTheme.typography.bodyMedium.fontFamily,
					color = vColors.muted,
					maxLines = 1,
					overflow = TextOverflow.Ellipsis,
					textAlign = TextAlign.Center,
				)
			}
		}
		CircleIconButton(TouristIcons.Download, "Télécharger le fichier", onDownload)
	}
}

/**
 * Bandeau blanc « Luminosité maximale pour faciliter le scan ».
 */
@Composable
private fun BrightnessBanner() {
	val vColors = Tourist.colors
	Row(
		Modifier
			.padding(start = kScreenPadding, end = kScreenPadding, top = 4.dp)
			.fillMaxWidth()
			.heightIn(min = 40.dp)
			.clip(RoundedCornerShape(12.dp))
			.background(vColors.surface)
			.padding(horizontal = 14.dp, vertical = 8.dp),
		verticalAlignment = Alignment.CenterVertically,
		horizontalArrangement = Arrangement.spacedBy(10.dp),
	) {
		Icon(TouristIcons.Sun, contentDescription = null, tint = vColors.brandStrong, modifier = Modifier.size(18.dp))
		Text(
			"Luminosité maximale pour faciliter le scan",
			fontSize = 13.sp,
			lineHeight = 18.sp,
			fontWeight = FontWeight.SemiBold,
			fontFamily = MaterialTheme.typography.bodyMedium.fontFamily,
			color = vColors.brandStrong,
		)
	}
}

/**
 * Carte blanche d'une page, habillée en billet : encoches de 24 dp couleur du fond sur les deux bords et
 * pointillé horizontal vers le tiers de la hauteur. Le pointillé est dessiné sous la page : le document reste
 * affiché tel quel (un code à scanner n'est jamais barré), le pointillé n'apparaissant que dans ses blancs.
 */
@Composable
fun TicketCard(
	modifier: Modifier = Modifier,
	inContent: @Composable () -> Unit,
) {
	val vColors = Tourist.colors
	val vShape = remember { TicketShape(kCardRadius, kNotchRadius, kPerforationFraction) }
	// Pointillé de la maquette : #D5DCE5, la couleur des poignées de panneau.
	val vDash = vColors.sheetHandle
	Box(
		modifier
			.fillMaxWidth()
			.shadow(10.dp, vShape, ambientColor = vColors.ink.copy(alpha = 0.10f), spotColor = vColors.ink.copy(alpha = 0.10f))
			.clip(vShape)
			.background(vColors.surface)
			.drawBehind {
				val vY = size.height * kPerforationFraction
				// Le pointillé s'arrête à 12 dp des encoches, comme sur la maquette.
				val vInset = kNotchRadius.toPx() + 12.dp.toPx()
				drawLine(
					color = vDash,
					start = Offset(vInset, vY),
					end = Offset(size.width - vInset, vY),
					strokeWidth = 1.5.dp.toPx(),
					pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx())),
				)
			}
			.padding(kCardPadding),
		contentAlignment = Alignment.Center,
	) {
		inContent()
	}
}

/**
 * Forme de billet : rectangle aux coins arrondis de [radius], percé de deux encoches semi-circulaires de
 * rayon [notch] sur les bords gauche et droit, à [fraction] de la hauteur.
 */
private class TicketShape(
	private val radius: Dp,
	private val notch: Dp,
	private val fraction: Float,
) : Shape {
	/**
	 * Contour du billet pour la taille [size].
	 */
	override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
		val vRadius = with(density) { radius.toPx() }
		val vNotch = with(density) { notch.toPx() }
		val vY = size.height * fraction
		val vCard = Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, size.height, CornerRadius(vRadius))) }
		val vHoles = Path().apply {
			addOval(Rect(Offset(0f, vY), vNotch))
			addOval(Rect(Offset(size.width, vY), vNotch))
		}
		return Outline.Generic(Path.combine(PathOperation.Difference, vCard, vHoles))
	}
}

/**
 * Indicateur de pages : page courante en pilule 18 × 6 dp bleue, autres pages en points de 6 dp.
 */
@Composable
private fun PageDots(
	inCount: Int,
	inCurrent: Int,
) {
	val vColors = Tourist.colors
	// Points inactifs de la maquette (#B9C3D2) : texte secondaire atténué, lisible sur le fond de la visionneuse.
	val vInactive = vColors.muted.copy(alpha = 0.35f)
	Row(
		Modifier.semantics { contentDescription = "Page ${inCurrent + 1} sur $inCount" },
		horizontalArrangement = Arrangement.spacedBy(6.dp),
	) {
		repeat(inCount) { vIndex ->
			val vActive = vIndex == inCurrent
			Box(
				Modifier
					.size(width = if (vActive) 18.dp else 6.dp, height = 6.dp)
					.clip(RoundedCornerShape(3.dp))
					.background(if (vActive) vColors.brand else vInactive),
			)
		}
	}
}

/**
 * Barre du bas : « Disponible hors connexion » et bouton « Partager ».
 */
@Composable
private fun ViewerBottomBar(onShare: () -> Unit) {
	val vColors = Tourist.colors
	Column(Modifier.fillMaxWidth().background(vColors.surface)) {
		Box(Modifier.fillMaxWidth().height(1.dp).background(vColors.border))
		Row(
			Modifier
				.fillMaxWidth()
				.padding(start = kScreenPadding, end = kScreenPadding, top = 12.dp, bottom = 24.dp)
				.navigationBarsPadding(),
			verticalAlignment = Alignment.CenterVertically,
			horizontalArrangement = Arrangement.spacedBy(12.dp),
		) {
			Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
				Icon(TouristIcons.CheckCircle, contentDescription = null, tint = vColors.brandStrong, modifier = Modifier.size(18.dp))
				Text(
					"Disponible hors connexion",
					fontSize = 13.sp,
					lineHeight = 18.sp,
					fontWeight = FontWeight.SemiBold,
					fontFamily = MaterialTheme.typography.bodyMedium.fontFamily,
					color = vColors.brandStrong,
				)
			}
			TonalButton("Partager", onClick = onShare, inIcon = TouristIcons.Share, inHeight = 48.dp)
		}
	}
}
