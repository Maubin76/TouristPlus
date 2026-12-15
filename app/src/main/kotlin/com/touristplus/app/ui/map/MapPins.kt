package com.touristplus.app.ui.map

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import com.touristplus.app.R
import com.touristplus.app.ui.theme.Tourist
import kotlin.math.ceil
import kotlin.math.roundToInt

// Pastilles de carte (dossier de passation, 6.10), dessinées en bitmaps pour les images du style MapLibre.

/** Longueur au-delà de laquelle l'étiquette d'un lieu ne garde que le dernier mot de son nom. */
private const val kShortNameLength = 14

/** Longueur maximale de l'étiquette d'un lieu. */
private const val kLabelMaxLength = 18

/**
 * Couleurs des pastilles et du parcours, converties en ARGB pour android.graphics.
 *
 * @property route trait du parcours (Brand).
 * @property stop fond des points (BrandStrong), anneau des repères.
 * @property onStop numéro des points.
 * @property border bordure blanche des points, fond des étiquettes et du logement.
 * @property accent fond du point choisi (accent de la destination).
 * @property onAccent numéro du point choisi.
 * @property ink texte des étiquettes, couleur des ombres.
 */
@Immutable
data class PinColors(
	val route: Int,
	val stop: Int,
	val onStop: Int,
	val border: Int,
	val accent: Int,
	val onAccent: Int,
	val ink: Int,
)

/**
 * Couleurs des pastilles du thème courant et de l'accent du voyage courant.
 */
@Composable
fun rememberPinColors(): PinColors {
	val vColors = Tourist.colors
	val vAccent = Tourist.accent
	return remember(vColors, vAccent) {
		PinColors(
			route = vColors.brand.toArgb(),
			stop = vColors.brandStrong.toArgb(),
			onStop = vColors.onBrandStrong.toArgb(),
			border = vColors.surface.toArgb(),
			accent = vAccent.color.toArgb(),
			onAccent = vAccent.onColor.toArgb(),
			ink = vColors.ink.toArgb(),
		)
	}
}

/**
 * Image d'une pastille et point d'ancrage sur sa position.
 *
 * @property bitmap image, à la densité de l'écran.
 * @property anchorX abscisse de la position dans l'image (0 : bord gauche, 1 : bord droit).
 * @property anchorY ordonnée de la position dans l'image (0 : haut, 1 : bas).
 */
class PinBitmap(
	val bitmap: Bitmap,
	val anchorX: Float,
	val anchorY: Float,
)

/**
 * Nom court d'un lieu pour l'étiquette du point choisi : le nom entier s'il est court, sinon son dernier
 * mot (« Musée Calouste Gulbenkian » → « Gulbenkian »).
 */
fun shortPlaceName(inName: String): String {
	val vName = inName.trim()
	if (vName.length <= kShortNameLength) return vName
	val vLast = vName.split(' ', '-', '\'', '’').lastOrNull { it.length >= 3 } ?: vName
	return if (vLast.length > kLabelMaxLength) vLast.take(kLabelMaxLength - 1) + "…" else vLast
}

/**
 * Dessin des pastilles de la carte (6.10) à la densité de l'écran : points numérotés, point choisi avec
 * son halo et son étiquette, logement, lieu à ajouter et position de l'utilisateur.
 */
class MapPinPainter(
	private val context: Context,
	private val colors: PinColors,
) {
	/** Pixels par dp de l'écran. */
	private val density = context.resources.displayMetrics.density

	/** Plus Jakarta Sans extra-grasse des numéros. */
	private val numberTypeface: Typeface = loadFont(R.font.plus_jakarta_sans_extrabold)

	/** Plus Jakarta Sans grasse des étiquettes. */
	private val labelTypeface: Typeface = loadFont(R.font.plus_jakarta_sans_bold)

	/**
	 * Police [inId] de l'application, ou la police grasse du système si elle ne se charge pas.
	 */
	private fun loadFont(inId: Int): Typeface =
		runCatching { ResourcesCompat.getFont(context, inId) }.getOrNull() ?: Typeface.DEFAULT_BOLD

	/**
	 * [inValue] dp en pixels.
	 */
	private fun dp(inValue: Float): Float = inValue * density

	/**
	 * Rayon d'ombre d'android.graphics équivalent à un flou CSS de [inBlur] dp.
	 */
	private fun blur(inBlur: Float): Float = ((dp(inBlur) / 2f - 0.5f) / 0.57735f).coerceAtLeast(0.5f)

	/**
	 * Couleur [inColor] avec l'opacité [inAlpha] (0 à 1).
	 */
	private fun withAlpha(
		inColor: Int,
		inAlpha: Float,
	): Int = (inColor and 0x00FFFFFF) or ((inAlpha * 255).roundToInt() shl 24)

	/**
	 * Image carrée vide de [inHalf] pixels de demi-côté, et sa toile.
	 */
	private fun square(inHalf: Float): Pair<Bitmap, Canvas> {
		val vSize = ceil(inHalf * 2).toInt()
		val vBitmap = Bitmap.createBitmap(vSize, vSize, Bitmap.Config.ARGB_8888)
		return vBitmap to Canvas(vBitmap)
	}

	/**
	 * Écrit le numéro [inNumber] centré sur ([inX], [inY]), en [inSize] dp extra-gras de couleur [inColor].
	 */
	private fun drawNumber(
		inCanvas: Canvas,
		inNumber: Int,
		inX: Float,
		inY: Float,
		inSize: Float,
		inColor: Int,
	) {
		val vText = "$inNumber"
		val vPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
			typeface = numberTypeface
			textSize = dp(inSize)
			textAlign = Paint.Align.CENTER
			color = inColor
		}
		val vBounds = Rect()
		vPaint.getTextBounds(vText, 0, vText.length, vBounds)
		inCanvas.drawText(vText, inX, inY - vBounds.exactCenterY(), vPaint)
	}

	/**
	 * Point d'étape : cercle de 32 dp BrandStrong, bordure blanche de 3 dp, numéro blanc 13 sp extra-gras,
	 * ombre « 0 2 6 » à 20 % d'Ink.
	 */
	fun stop(inNumber: Int): PinBitmap {
		val (vBitmap, vCanvas) = square(dp(16f + 8f))
		val vCenter = vBitmap.width / 2f
		val vPaint = Paint(Paint.ANTI_ALIAS_FLAG)
		vPaint.color = colors.border
		vPaint.setShadowLayer(blur(6f), 0f, dp(2f), withAlpha(colors.ink, 0.2f))
		vCanvas.drawCircle(vCenter, vCenter, dp(16f), vPaint)
		vPaint.clearShadowLayer()
		vPaint.color = colors.stop
		vCanvas.drawCircle(vCenter, vCenter, dp(13f), vPaint)
		drawNumber(vCanvas, inNumber, vCenter, vCenter, 13f, colors.onStop)
		return PinBitmap(vBitmap, 0.5f, 0.5f)
	}

	/**
	 * Point choisi : cercle de 44 dp à l'accent de la destination, bordure blanche de 3 dp, numéro Ink 16 sp,
	 * halo de 6 dp BrandStrong à 22 %, et à sa gauche l'étiquette blanche [inLabel] (12 sp gras, ombre légère).
	 */
	fun selected(
		inNumber: Int,
		inLabel: String,
	): PinBitmap {
		val vLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
			typeface = labelTypeface
			textSize = dp(12f)
			color = colors.ink
		}
		val vLabelWidth = if (inLabel.isEmpty()) 0f else vLabelPaint.measureText(inLabel) + dp(20f)
		val vHalf = dp(36f)
		val vCenterX = if (inLabel.isEmpty()) vHalf else dp(8f) + vLabelWidth + dp(44f)
		val vCenterY = vHalf
		val vBitmap = Bitmap.createBitmap(ceil(vCenterX + vHalf).toInt(), ceil(vHalf * 2).toInt(), Bitmap.Config.ARGB_8888)
		val vCanvas = Canvas(vBitmap)
		val vPaint = Paint(Paint.ANTI_ALIAS_FLAG)

		// Étiquette du nom court, à gauche du point (maquette : « Gulbenkian »).
		if (inLabel.isNotEmpty()) {
			val vRect = RectF(dp(8f), vCenterY - dp(14f), dp(8f) + vLabelWidth, vCenterY + dp(14f))
			vPaint.color = colors.border
			vPaint.setShadowLayer(blur(8f), 0f, dp(2f), withAlpha(colors.ink, 0.14f))
			vCanvas.drawRoundRect(vRect, dp(14f), dp(14f), vPaint)
			vPaint.clearShadowLayer()
			val vMetrics = vLabelPaint.fontMetrics
			vCanvas.drawText(inLabel, vRect.left + dp(10f), vCenterY - (vMetrics.ascent + vMetrics.descent) / 2f, vLabelPaint)
		}

		// Bordure blanche et ombre « 0 4 10 » à 20 % d'Ink.
		vPaint.color = colors.border
		vPaint.setShadowLayer(blur(10f), 0f, dp(4f), withAlpha(colors.ink, 0.2f))
		vCanvas.drawCircle(vCenterX, vCenterY, dp(22f), vPaint)
		vPaint.clearShadowLayer()

		// Halo de 6 dp autour de la bordure.
		vPaint.style = Paint.Style.STROKE
		vPaint.strokeWidth = dp(6f)
		vPaint.color = withAlpha(colors.stop, 0.22f)
		vCanvas.drawCircle(vCenterX, vCenterY, dp(25f), vPaint)

		// Fond à l'accent de la destination et numéro.
		vPaint.style = Paint.Style.FILL
		vPaint.color = colors.accent
		vCanvas.drawCircle(vCenterX, vCenterY, dp(19f), vPaint)
		drawNumber(vCanvas, inNumber, vCenterX, vCenterY, 16f, colors.onAccent)
		return PinBitmap(vBitmap, vCenterX / vBitmap.width, 0.5f)
	}

	/**
	 * Logement (point de départ et d'arrivée) : cercle blanc de 30 dp ombré, maison au trait BrandStrong.
	 */
	fun home(): PinBitmap {
		val (vBitmap, vCanvas) = square(dp(15f + 8f))
		val vCenter = vBitmap.width / 2f
		val vPaint = Paint(Paint.ANTI_ALIAS_FLAG)
		vPaint.color = colors.border
		vPaint.setShadowLayer(blur(6f), 0f, dp(2f), withAlpha(colors.ink, 0.2f))
		vCanvas.drawCircle(vCenter, vCenter, dp(15f), vPaint)
		vPaint.clearShadowLayer()

		// Maison de TouristIcons.Home (grille de 24), réduite à 18 dp.
		val vScale = dp(18f) / 24f
		vCanvas.save()
		vCanvas.translate(vCenter - 12f * vScale, vCenter - 12f * vScale)
		vCanvas.scale(vScale, vScale)
		vPaint.style = Paint.Style.STROKE
		vPaint.strokeWidth = 2f
		vPaint.strokeCap = Paint.Cap.ROUND
		vPaint.strokeJoin = Paint.Join.ROUND
		vPaint.color = colors.stop
		val vPath = Path().apply {
			moveTo(3f, 11f)
			lineTo(12f, 4f)
			lineTo(21f, 11f)
			moveTo(5f, 10f)
			lineTo(5f, 20f)
			lineTo(19f, 20f)
			lineTo(19f, 10f)
			moveTo(10f, 20f)
			lineTo(10f, 15f)
			lineTo(14f, 15f)
			lineTo(14f, 20f)
		}
		vCanvas.drawPath(vPath, vPaint)
		vCanvas.restore()
		return PinBitmap(vBitmap, 0.5f, 0.5f)
	}

	/**
	 * Lieu sur le point d'être ajouté (appui long, résultat de recherche) : rond de 20 dp à l'accent de la
	 * destination, anneau BrandStrong de 3 dp.
	 */
	fun candidate(): PinBitmap {
		val (vBitmap, vCanvas) = square(dp(10f + 8f))
		val vCenter = vBitmap.width / 2f
		val vPaint = Paint(Paint.ANTI_ALIAS_FLAG)
		vPaint.color = colors.stop
		vPaint.setShadowLayer(blur(6f), 0f, dp(2f), withAlpha(colors.ink, 0.2f))
		vCanvas.drawCircle(vCenter, vCenter, dp(10f), vPaint)
		vPaint.clearShadowLayer()
		vPaint.color = colors.accent
		vCanvas.drawCircle(vCenter, vCenter, dp(7f), vPaint)
		return PinBitmap(vBitmap, 0.5f, 0.5f)
	}

	/**
	 * Position de l'utilisateur : point BrandStrong bordé de blanc, dans un halo BrandStrong à 22 %.
	 */
	fun myLocation(): Bitmap {
		val (vBitmap, vCanvas) = square(dp(16f))
		val vCenter = vBitmap.width / 2f
		val vPaint = Paint(Paint.ANTI_ALIAS_FLAG)
		vPaint.color = withAlpha(colors.stop, 0.22f)
		vCanvas.drawCircle(vCenter, vCenter, dp(15f), vPaint)
		vPaint.color = colors.border
		vPaint.setShadowLayer(blur(4f), 0f, dp(1f), withAlpha(colors.ink, 0.2f))
		vCanvas.drawCircle(vCenter, vCenter, dp(9f), vPaint)
		vPaint.clearShadowLayer()
		vPaint.color = colors.stop
		vCanvas.drawCircle(vCenter, vCenter, dp(6f), vPaint)
		return vBitmap
	}
}
