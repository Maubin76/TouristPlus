package com.example.touristplus.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

private val TouristLightColors = lightColorScheme(
    primary = BrandStrong,
    onPrimary = Color.White,
    primaryContainer = BrandTint,
    onPrimaryContainer = BrandStrong,
    secondary = Brand,
    onSecondary = Color.White,
    secondaryContainer = BrandTint2,
    onSecondaryContainer = Ink,
    tertiary = TramYellow,
    onTertiary = Ink,
    background = Background,
    onBackground = Ink,
    surface = Surface,
    onSurface = Ink,
    surfaceVariant = Background,
    onSurfaceVariant = Muted,
    outline = Border,
    outlineVariant = Divider,
)

/** Couleurs propres à TouristPlus, absentes du ColorScheme Material. */
@Immutable
data class TouristColors(
    val brand: Color = Brand,
    val ticketBg: Color = TicketBg,
    val ticketFg: Color = TicketFg,
    val ticketViewerBg: Color = TicketViewerBg,
    val dashedBorder: Color = DashedBorder,
    val tagEyelet: Color = TagEyelet,
    val sheetHandle: Color = SheetHandle,
    val muted: Color = Muted,
)

/** Accent de la destination du voyage courant (jaune tram par défaut). Texte en Ink dessus. */
@Immutable
data class TripAccent(
    val color: Color = TramYellow,
    val onColorSubtle: Color = TramYellowOnSubtle,
    val ring: Color = TramYellowRing,
)

val LocalTouristColors = staticCompositionLocalOf { TouristColors() }
val LocalTripAccent = staticCompositionLocalOf { TripAccent() }

@Composable
fun TouristPlusTheme(
    tripAccent: TripAccent = TripAccent(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalTouristColors provides TouristColors(),
        LocalTripAccent provides tripAccent,
    ) {
        MaterialTheme(
            colorScheme = TouristLightColors,
            typography = TouristTypography,
            shapes = TouristShapes,
            content = content,
        )
    }
}
