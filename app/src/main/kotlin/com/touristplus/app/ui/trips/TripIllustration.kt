package com.touristplus.app.ui.trips

import android.graphics.ImageDecoder
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.dp
import com.touristplus.app.ui.theme.Tourist
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/** Largeur de l'illustration par défaut, en dp (unités du SVG de Main.dc.html). */
private const val kIllustrationWidth = 180f

/** Hauteur de l'illustration par défaut, en dp. */
private const val kIllustrationHeight = 140f

/**
 * Colline de l'illustration, en unités du SVG : « M0 140 C 40 100, 80 120, 120 96 S 170 80, 180 86 L180 140 Z »
 * (le premier point de contrôle du « S » est le reflet de (80, 120) autour de (120, 96), soit (160, 72)).
 */
private fun hillPath(): Path = Path().apply {
	moveTo(0f, 140f)
	cubicTo(40f, 100f, 80f, 120f, 120f, 96f)
	cubicTo(160f, 72f, 170f, 80f, 180f, 86f)
	lineTo(180f, 140f)
	close()
}

/**
 * Trajet pointillé de l'illustration : « M14 118 C 44 100, 66 80, 88 72 S 106 64, 110 58 » (reflet de
 * (66, 80) autour de (88, 72) : (110, 64)).
 */
private fun routePath(): Path = Path().apply {
	moveTo(14f, 118f)
	cubicTo(44f, 100f, 66f, 80f, 88f, 72f)
	cubicTo(110f, 64f, 106f, 64f, 110f, 58f)
}

/**
 * Illustration par défaut d'un voyage (6.3), dessinée à 1:1 depuis le SVG de la maquette (180 × 140 dp) :
 * soleil qui se couche derrière la colline et trajet en pointillés blancs partant d'un point blanc. Elle se
 * pose en haut à droite du bandeau bleu de la carte « Prochain voyage ».
 */
@Composable
fun TripIllustration(modifier: Modifier = Modifier) {
	val vColors = Tourist.colors
	val vHill = remember { hillPath() }
	val vRoute = remember { routePath() }
	Canvas(modifier.size(kIllustrationWidth.dp, kIllustrationHeight.dp)) {
		// Une unité du SVG vaut un dp : on dessine dans le repère du SVG, mis à l'échelle de l'écran.
		scale(scale = density, pivot = Offset.Zero) {
			drawCircle(color = vColors.sun, radius = 22f, center = Offset(130f, 80f))
			drawPath(path = vHill, color = vColors.brandHill)
			drawPath(
				path = vRoute,
				color = Color.White.copy(alpha = 0.7f),
				style = Stroke(
					width = 2.5f,
					cap = StrokeCap.Round,
					pathEffect = PathEffect.dashPathEffect(floatArrayOf(1f, 8f), 0f),
				),
			)
			drawCircle(color = Color.White, radius = 5f, center = Offset(14f, 118f))
		}
	}
}

/**
 * Décode la photo de voyage [inFile] hors du fil principal, réduite par puissances de deux tant que sa
 * largeur reste au moins égale à [inTargetWidthPx] (l'orientation EXIF est appliquée). Rend null si le
 * fichier est absent ou illisible.
 */
suspend fun loadTripPhoto(
	inFile: File,
	inTargetWidthPx: Int,
): ImageBitmap? = withContext(Dispatchers.IO) {
	try {
		if (!inFile.exists()) return@withContext null
		val vSource = ImageDecoder.createSource(inFile)
		ImageDecoder.decodeBitmap(vSource) { vDecoder, vInfo, _ ->
			var vSample = 1
			while (vInfo.size.width / (vSample * 2) >= inTargetWidthPx.coerceAtLeast(1)) vSample *= 2
			vDecoder.setTargetSampleSize(vSample)
		}.asImageBitmap()
	} catch (vCancel: CancellationException) {
		throw vCancel
	} catch (vError: Exception) {
		null
	}
}
