package com.touristplus.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/** Formes Material du dossier de passation. */
val kTouristShapes = Shapes(
	extraSmall = RoundedCornerShape(6.dp),
	small = RoundedCornerShape(12.dp),
	medium = RoundedCornerShape(16.dp),
	large = RoundedCornerShape(24.dp),
	extraLarge = RoundedCornerShape(28.dp),
)

/**
 * Étiquette de bagage : coins gauches coupés à 45° sur [cut] dp, coins droits arrondis à [radius] dp.
 * Utilisée pour les onglets de jours de la frise.
 */
class LuggageTagShape(
	private val cut: Float = 14f,
	private val radius: Float = 14f,
) : Shape {
	/**
	 * Contour de l'étiquette pour la taille [size].
	 */
	override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
		val vCut = cut * density.density
		val vRadius = radius * density.density
		val vPath = Path().apply {
			moveTo(vCut, 0f)
			lineTo(size.width - vRadius, 0f)
			quadraticTo(size.width, 0f, size.width, vRadius)
			lineTo(size.width, size.height - vRadius)
			quadraticTo(size.width, size.height, size.width - vRadius, size.height)
			lineTo(vCut, size.height)
			lineTo(0f, size.height - vCut)
			lineTo(0f, vCut)
			close()
		}
		return Outline.Generic(vPath)
	}
}
