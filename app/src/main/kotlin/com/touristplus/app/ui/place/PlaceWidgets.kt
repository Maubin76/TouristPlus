package com.touristplus.app.ui.place

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.touristplus.app.ui.theme.Tourist

// Petits éléments partagés par la fiche lieu, l'éditeur d'étape et la visionneuse de billet.

/**
 * Icônes au trait (2 dp, bouts arrondis) absentes de TouristIcons, dessinées dans le même style.
 */
internal object PlaceIcons {
	/** Supprimer (corbeille). */
	val Delete: ImageVector by lazy { strokeIcon("Delete", "M4 7h16", "M10 11v6M14 11v6", "M6 7l1 13h10l1-13", "M9 7V4h6v3") }

	/** Moins (réglage de la durée). */
	val Remove: ImageVector by lazy { strokeIcon("Remove", "M5 12h14") }
}

/**
 * Icône au trait 24 × 24 nommée [inName], d'épaisseur 2, faite des tracés SVG [inPaths].
 */
private fun strokeIcon(inName: String, vararg inPaths: String): ImageVector {
	val vBuilder = ImageVector.Builder(name = inName, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
	inPaths.forEach { vPath ->
		vBuilder.addPath(
			pathData = PathParser().parsePathString(vPath).toNodes(),
			stroke = SolidColor(Color.Black),
			strokeLineWidth = 2f,
			strokeLineCap = StrokeCap.Round,
			strokeLineJoin = StrokeJoin.Round,
		)
	}
	return vBuilder.build()
}

/**
 * Copie de l'icône au trait avec un trait d'épaisseur [inWidth] (unités de la grille 24 × 24) : le filigrane de
 * l'en-tête de la fiche lieu garde ainsi le trait fin de la maquette malgré sa grande taille. Les tracés pleins
 * (icônes Material) sont repris tels quels.
 */
internal fun ImageVector.withStroke(inWidth: Float): ImageVector {
	val vBuilder = ImageVector.Builder(
		name = name + "Thin",
		defaultWidth = defaultWidth,
		defaultHeight = defaultHeight,
		viewportWidth = viewportWidth,
		viewportHeight = viewportHeight,
		tintColor = tintColor,
		tintBlendMode = tintBlendMode,
		autoMirror = autoMirror,
	)
	copyNodes(vBuilder, root, inWidth)
	return vBuilder.build()
}

/**
 * Recopie dans [inBuilder] les éléments du groupe [inGroup], avec un trait d'épaisseur [inWidth].
 */
private fun copyNodes(
	inBuilder: ImageVector.Builder,
	inGroup: VectorGroup,
	inWidth: Float,
) {
	for (vNode in inGroup) {
		if (vNode is VectorGroup) {
			inBuilder.addGroup(
				name = vNode.name,
				rotate = vNode.rotation,
				pivotX = vNode.pivotX,
				pivotY = vNode.pivotY,
				scaleX = vNode.scaleX,
				scaleY = vNode.scaleY,
				translationX = vNode.translationX,
				translationY = vNode.translationY,
				clipPathData = vNode.clipPathData,
			)
			copyNodes(inBuilder, vNode, inWidth)
			inBuilder.clearGroup()
		} else if (vNode is VectorPath) {
			inBuilder.addPath(
				pathData = vNode.pathData,
				pathFillType = vNode.pathFillType,
				name = vNode.name,
				fill = vNode.fill,
				fillAlpha = vNode.fillAlpha,
				stroke = vNode.stroke,
				strokeAlpha = vNode.strokeAlpha,
				strokeLineWidth = if (vNode.stroke != null) inWidth else vNode.strokeLineWidth,
				strokeLineCap = vNode.strokeLineCap,
				strokeLineJoin = vNode.strokeLineJoin,
				strokeLineMiter = vNode.strokeLineMiter,
				trimPathStart = vNode.trimPathStart,
				trimPathEnd = vNode.trimPathEnd,
				trimPathOffset = vNode.trimPathOffset,
			)
		}
	}
}

/**
 * Appui long détecté avant les enfants (passe initiale) : un élément déjà cliquable (ligne de pièce jointe)
 * peut ainsi recevoir aussi un appui long. Une fois l'appui long reconnu, le reste du geste est consommé
 * pour que l'enfant ne reçoive pas de clic. [inKey] relance la détection quand l'élément change.
 */
internal fun Modifier.longPressFirst(
	inKey: Any?,
	onLongPress: () -> Unit,
): Modifier = pointerInput(inKey) {
	awaitEachGesture {
		val vDown = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
		val vSlop = viewConfiguration.touchSlop
		val vEnded = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
			var vDone = false
			while (!vDone) {
				val vEvent = awaitPointerEvent(PointerEventPass.Initial)
				val vChange = vEvent.changes.firstOrNull { it.id == vDown.id }
				vDone = vChange == null || !vChange.pressed || (vChange.position - vDown.position).getDistance() > vSlop
			}
			true
		}
		if (vEnded == null) {
			onLongPress()
			// Le doigt est encore posé : le relâcher ne doit pas ouvrir la pièce jointe.
			var vPressed = true
			while (vPressed) {
				val vEvent = awaitPointerEvent(PointerEventPass.Initial)
				vEvent.changes.forEach { it.consume() }
				vPressed = vEvent.changes.any { it.pressed }
			}
		}
	}
}

/**
 * Dialogue de confirmation aux couleurs de l'application. [onDismiss] répond au bouton de refus,
 * [onDismissRequest] au toucher hors du dialogue et au retour (par défaut, comme le bouton de refus).
 */
@Composable
internal fun TouristConfirmDialog(
	inTitle: String,
	inText: String,
	inConfirm: String,
	onConfirm: () -> Unit,
	onDismiss: () -> Unit,
	inDismissText: String = "Annuler",
	onDismissRequest: () -> Unit = onDismiss,
) {
	val vColors = Tourist.colors
	AlertDialog(
		onDismissRequest = onDismissRequest,
		containerColor = vColors.surface,
		shape = RoundedCornerShape(24.dp),
		title = { Text(inTitle, style = MaterialTheme.typography.titleLarge, color = vColors.ink) },
		text = if (inText.isNotEmpty()) {
			{ Text(inText, style = MaterialTheme.typography.bodyMedium, color = vColors.muted) }
		} else {
			null
		},
		confirmButton = {
			TextButton(onClick = onConfirm) { Text(inConfirm, style = MaterialTheme.typography.labelLarge, color = vColors.brandStrong) }
		},
		dismissButton = {
			TextButton(onClick = onDismiss) { Text(inDismissText, style = MaterialTheme.typography.labelLarge, color = vColors.muted) }
		},
	)
}

/**
 * Zone des messages éphémères : bandeau encre, texte blanc, rayon 14 dp.
 */
@Composable
internal fun TouristSnackbarHost(
	inState: SnackbarHostState,
	modifier: Modifier = Modifier,
) {
	val vColors = Tourist.colors
	SnackbarHost(inState, modifier) { vData ->
		Snackbar(vData, shape = RoundedCornerShape(14.dp), containerColor = vColors.ink, contentColor = vColors.background)
	}
}

/**
 * Couleurs des interrupteurs : piste bleu foncé une fois activé, blanche bordée sinon.
 */
@Composable
internal fun touristSwitchColors(): SwitchColors {
	val vColors = Tourist.colors
	return SwitchDefaults.colors(
		checkedThumbColor = vColors.surface,
		checkedTrackColor = vColors.brandStrong,
		checkedBorderColor = vColors.brandStrong,
		uncheckedThumbColor = vColors.muted,
		uncheckedTrackColor = vColors.background,
		uncheckedBorderColor = vColors.border,
	)
}
