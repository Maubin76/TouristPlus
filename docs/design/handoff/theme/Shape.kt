package com.example.touristplus.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

val TouristShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),   // tampon « VISITÉ »
    small = RoundedCornerShape(12.dp),       // vignettes d'icône
    medium = RoundedCornerShape(16.dp),      // cartes, champs, boutons
    large = RoundedCornerShape(24.dp),       // carte voyage, panneaux
    extraLarge = RoundedCornerShape(28.dp),
)

/**
 * Étiquette de bagage : coins gauches coupés à 45° sur [cut], coins droits arrondis à [radius].
 * Utilisée pour les onglets de jours de la frise.
 */
class LuggageTagShape(
    private val cut: Float = 14f,
    private val radius: Float = 14f,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val c = cut * density.density
        val r = radius * density.density
        val path = Path().apply {
            moveTo(c, 0f)
            lineTo(size.width - r, 0f)
            quadraticBezierTo(size.width, 0f, size.width, r)
            lineTo(size.width, size.height - r)
            quadraticBezierTo(size.width, size.height, size.width - r, size.height)
            lineTo(c, size.height)
            lineTo(0f, size.height - c)
            lineTo(0f, c)
            close()
        }
        return Outline.Generic(path)
    }
}
