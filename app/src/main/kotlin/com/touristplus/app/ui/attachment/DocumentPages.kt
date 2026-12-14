package com.touristplus.app.ui.attachment

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.touristplus.app.ui.theme.Tourist
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/** Zoom maximal d'une page. */
private const val kMaxZoom = 5f

/** Zoom appliqué par un double appui. */
private const val kDoubleTapZoom = 2.5f

/** Largeur maximale de rendu d'une page ou d'une image, en pixels (mémoire). */
internal const val kMaxBitmapWidth = 2400

/** Format A4 (largeur sur hauteur), en attendant le rendu d'une page. */
private const val kA4Ratio = 0.707f

/**
 * Portée des tâches qui survivent à la visionneuse : fermeture du PDF après la fin d'un rendu en cours.
 */
private val kCloseScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

/**
 * PDF ouvert pour l'affichage. PdfRenderer ne rend qu'une page à la fois : les rendus et la fermeture
 * passent par un verrou, et la fermeture attend la fin du rendu en cours.
 */
internal class TicketPdf private constructor(private val renderer: PdfRenderer) {
	/** Verrou des accès au moteur de rendu. */
	private val lock = Mutex()

	/** Vrai une fois le document fermé (plus aucun rendu). */
	private var closed = false

	/** Nombre de pages. */
	val pageCount: Int = renderer.pageCount

	/**
	 * Rend la page [inIndex] à la largeur [inWidth] pixels, sur fond transparent (la carte blanche est dessous,
	 * le pointillé de perforation reste visible dans les blancs de la page sans jamais recouvrir son contenu) ;
	 * null si le document est fermé ou si la page est illisible.
	 */
	suspend fun render(
		inIndex: Int,
		inWidth: Int,
	): Bitmap? = withContext(Dispatchers.IO) {
		lock.withLock {
			if (closed) {
				null
			} else {
				runCatching {
					renderer.openPage(inIndex).use { vPage ->
						val vHeight = (inWidth.toFloat() * vPage.height / vPage.width).toInt().coerceAtLeast(1)
						val vBitmap = Bitmap.createBitmap(inWidth, vHeight, Bitmap.Config.ARGB_8888)
						vPage.render(vBitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
						vBitmap
					}
				}.getOrNull()
			}
		}
	}

	/**
	 * Ferme le document hors du fil principal, après le rendu éventuellement en cours.
	 */
	fun close() {
		kCloseScope.launch {
			lock.withLock {
				if (!closed) {
					closed = true
					runCatching { renderer.close() }
				}
			}
		}
	}

	companion object {
		/**
		 * Ouvre le PDF [inFile], ou rend null s'il est illisible (le fichier est alors refermé).
		 */
		fun open(inFile: File): TicketPdf? {
			val vDescriptor = runCatching { ParcelFileDescriptor.open(inFile, ParcelFileDescriptor.MODE_READ_ONLY) }.getOrNull() ?: return null
			return runCatching { TicketPdf(PdfRenderer(vDescriptor)) }
				.onFailure { runCatching { vDescriptor.close() } }
				.getOrNull()
		}
	}
}

/**
 * Décode l'image [inFile], réduite à [kMaxBitmapWidth] pixels de large au plus ; null si elle est illisible.
 */
internal fun decodeImage(inFile: File): Bitmap? = runCatching {
	ImageDecoder.decodeBitmap(ImageDecoder.createSource(inFile)) { vDecoder, vInfo, _ ->
		val vWidth = vInfo.size.width
		if (vWidth > kMaxBitmapWidth) {
			vDecoder.setTargetSize(kMaxBitmapWidth, (vInfo.size.height.toLong() * kMaxBitmapWidth / vWidth).toInt().coerceAtLeast(1))
		}
		vDecoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
	}
}.getOrNull()

/**
 * Page [inIndex] du PDF [inDocument], rendue à deux fois la largeur disponible (netteté du zoom), au format
 * de la page ; zoomable.
 */
@Composable
internal fun PdfPage(
	inDocument: TicketPdf,
	inIndex: Int,
	modifier: Modifier = Modifier,
) {
	BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
		val vWidth = constraints.maxWidth
		val vBitmap by produceState<Bitmap?>(null, inDocument, inIndex, vWidth) {
			value = inDocument.render(inIndex, (vWidth * 2).coerceIn(1, kMaxBitmapWidth))
		}
		val vPage = vBitmap
		Zoomable(Modifier.aspectRatio(vPage?.let { it.width.toFloat() / it.height } ?: kA4Ratio)) {
			if (vPage != null) {
				Image(
					bitmap = vPage.asImageBitmap(),
					contentDescription = "Page ${inIndex + 1} sur ${inDocument.pageCount}",
					contentScale = ContentScale.Fit,
					modifier = Modifier.fillMaxSize(),
				)
			} else {
				Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
					CircularProgressIndicator(Modifier.size(28.dp), color = Tourist.colors.brandStrong, strokeWidth = 2.5.dp)
				}
			}
		}
	}
}

/**
 * Image décodée [inBitmap] au format de l'image, zoomable ; [inDescription] est lue par TalkBack.
 */
@Composable
internal fun ImagePage(
	inBitmap: Bitmap,
	inDescription: String,
	modifier: Modifier = Modifier,
) {
	val vImage = remember(inBitmap) { inBitmap.asImageBitmap() }
	Box(modifier, contentAlignment = Alignment.Center) {
		Zoomable(Modifier.aspectRatio(inBitmap.width.toFloat() / inBitmap.height.coerceAtLeast(1))) {
			Image(bitmap = vImage, contentDescription = inDescription, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
		}
	}
}

/**
 * Conteneur zoomable : zoom à deux doigts, déplacement une fois zoomé, double appui pour zoomer ou revenir.
 * Sans zoom, un seul doigt reste libre pour tourner les pages.
 */
@Composable
private fun Zoomable(
	modifier: Modifier = Modifier,
	inContent: @Composable () -> Unit,
) {
	var vScale by remember { mutableFloatStateOf(1f) }
	var vOffset by remember { mutableStateOf(Offset.Zero) }
	Box(
		modifier
			.pointerInput(Unit) {
				detectTapGestures(onDoubleTap = {
					if (vScale > 1f) {
						vScale = 1f
						vOffset = Offset.Zero
					} else {
						vScale = kDoubleTapZoom
					}
				})
			}
			.pointerInput(Unit) {
				awaitEachGesture {
					awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
					do {
						val vEvent = awaitPointerEvent(PointerEventPass.Initial)
						val vFingers = vEvent.changes.count { it.pressed }
						if (vFingers >= 2 || vScale > 1f) {
							vScale = (vScale * vEvent.calculateZoom()).coerceIn(1f, kMaxZoom)
							val vMaxX = size.width * (vScale - 1f) / 2f
							val vMaxY = size.height * (vScale - 1f) / 2f
							val vPan = vEvent.calculatePan()
							vOffset = if (vScale == 1f) {
								Offset.Zero
							} else {
								Offset((vOffset.x + vPan.x * vScale).coerceIn(-vMaxX, vMaxX), (vOffset.y + vPan.y * vScale).coerceIn(-vMaxY, vMaxY))
							}
							vEvent.changes.forEach { if (it.positionChanged()) it.consume() }
						}
					} while (vEvent.changes.any { it.pressed })
				}
			}
			.graphicsLayer {
				scaleX = vScale
				scaleY = vScale
				translationX = vOffset.x
				translationY = vOffset.y
			},
	) {
		inContent()
	}
}
