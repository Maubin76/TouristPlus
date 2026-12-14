package com.touristplus.app.ui.tips

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.touristplus.app.AppContainer
import com.touristplus.app.data.CountryInfo
import com.touristplus.app.ui.components.IconTile
import com.touristplus.app.ui.components.SectionHeader
import com.touristplus.app.ui.components.TileTone
import com.touristplus.app.ui.components.TopBar
import com.touristplus.app.ui.theme.Tourist
import com.touristplus.app.ui.theme.TouristIcons
import com.touristplus.app.ui.theme.kScreenPadding
import com.touristplus.app.ui.trip.TripViewModel

// Pages de détail des rubriques « Bon à savoir sur place » (hors maquette, section 10 du dossier) :
// même langage visuel que l'écran Conseils pratiques.

/** Début des conseils qui donnent les numéros d'urgence (affichés avec la vignette « Urgences »). */
private const val kEmergencyPrefix = "Urgences"

/**
 * Page de détail de la rubrique [inSection] (« transports », « argent », « securite ») du voyage [inTripId] ;
 * [inBack] revient à l'écran Conseils pratiques.
 */
@Composable
fun TipDetailScreen(
	inContainer: AppContainer,
	inTripId: Long,
	inSection: String,
	inBack: () -> Unit,
) {
	val vModel: TripViewModel = viewModel(
		factory = viewModelFactory { initializer { TripViewModel(inContainer.repository, inContainer.placeSearch, inTripId) } },
	)
	val vState by vModel.state.collectAsStateWithLifecycle()
	val vTrip = vState.trip
	val vSection = TipSection.of(inSection) ?: TipSection.TRANSPORT
	if (vTrip == null) {
		Box(Modifier.fillMaxSize().background(Tourist.colors.background))
	} else {
		val vCountry = remember(vTrip.countryCode, vTrip.country) { CountryInfo.find(vTrip.countryCode, vTrip.country) }
		TipDetailContent(
			inSection = vSection,
			inPlaceLine = placeLine(vTrip.city, vCountry.name.ifEmpty { vTrip.country }),
			inCountry = vCountry,
			onBack = inBack,
		)
	}
}

/**
 * Contenu sans état d'une page de détail.
 *
 * @param inSection rubrique affichée.
 * @param inPlaceLine ligne de lieu (« Lisbonne · Portugal »), ou texte vide.
 * @param inCountry informations du pays (génériques s'il est inconnu).
 * @param onBack retour à l'écran Conseils pratiques.
 * @param modifier modificateur de la page.
 */
@Composable
fun TipDetailContent(
	inSection: TipSection,
	inPlaceLine: String,
	inCountry: CountryInfo,
	onBack: () -> Unit,
	modifier: Modifier = Modifier,
) {
	val vColors = Tourist.colors
	val vPoints = remember(inSection, inCountry) { sectionPoints(inSection, inCountry) }
	Column(modifier.fillMaxSize().background(vColors.background).statusBarsPadding()) {
		TopBar(onBack = onBack, inTitle = inSection.title)
		Column(
			Modifier
				.fillMaxWidth()
				.weight(1f)
				.verticalScroll(rememberScrollState())
				.padding(start = kScreenPadding, end = kScreenPadding, bottom = 16.dp),
			verticalArrangement = Arrangement.spacedBy(10.dp),
		) {
			if (inPlaceLine.isNotEmpty()) {
				Text(
					inPlaceLine,
					fontSize = 14.sp,
					lineHeight = 18.sp,
					fontWeight = FontWeight.SemiBold,
					fontFamily = MaterialTheme.typography.bodyMedium.fontFamily,
					color = vColors.brandStrong,
					modifier = Modifier.padding(bottom = 4.dp),
				)
			}
			vPoints.forEach { vPoint ->
				if (vPoint.startsWith(kEmergencyPrefix)) {
					PointCard(vPoint, TouristIcons.Phone, TileTone.TICKET)
				} else {
					PointCard(vPoint, inSection.icon)
				}
			}
			SectionHeader("À savoir partout", Modifier.padding(top = 10.dp, bottom = 2.dp))
			inSection.generalPoints.forEach { vPoint -> PointCard(vPoint, inSection.icon) }
		}
	}
}

/**
 * Conseils du pays [inCountry] pour la rubrique [inSection] ; pour « Sécurité & santé » d'un pays connu,
 * le numéro d'urgence est ajouté en tête s'il n'est pas déjà cité.
 */
private fun sectionPoints(
	inSection: TipSection,
	inCountry: CountryInfo,
): List<String> {
	val vPoints = inSection.points(inCountry)
	val vNeedsEmergency = inSection == TipSection.SAFETY && inCountry.known && vPoints.none { it.startsWith(kEmergencyPrefix) }
	return if (vNeedsEmergency) listOf("$kEmergencyPrefix : ${inCountry.emergency}.") + vPoints else vPoints
}

/**
 * Carte d'un conseil : vignette d'icône [inIcon] de ton [inTone] et texte [inText] (15 sp).
 */
@Composable
private fun PointCard(
	inText: String,
	inIcon: ImageVector,
	inTone: TileTone = TileTone.BRAND,
) {
	val vColors = Tourist.colors
	Row(
		Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(vColors.surface).padding(14.dp),
		verticalAlignment = Alignment.Top,
		horizontalArrangement = Arrangement.spacedBy(12.dp),
	) {
		IconTile(inIcon, inTone, inSize = 32.dp)
		Text(
			inText,
			fontSize = 15.sp,
			lineHeight = 21.sp,
			fontFamily = MaterialTheme.typography.bodyMedium.fontFamily,
			color = vColors.ink,
			modifier = Modifier.weight(1f).padding(top = 5.dp),
		)
	}
}
