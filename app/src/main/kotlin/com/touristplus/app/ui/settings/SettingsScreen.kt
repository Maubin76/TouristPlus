package com.touristplus.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.touristplus.app.AppContainer
import com.touristplus.app.ThemeMode
import com.touristplus.app.ui.components.IconTile
import com.touristplus.app.ui.components.SectionHeader
import com.touristplus.app.ui.components.TopBar
import com.touristplus.app.ui.theme.Tourist
import com.touristplus.app.ui.theme.TouristIcons
import com.touristplus.app.ui.theme.kScreenPadding

/**
 * Libellé, explication et icône d'une apparence.
 *
 * @property title nom de l'apparence.
 * @property detail précision.
 * @property icon icône de la ligne.
 */
private data class ThemeChoice(
	val title: String,
	val detail: String,
	val icon: ImageVector,
)

/**
 * Libellé, explication et icône de l'apparence [inMode].
 */
private fun choiceOf(inMode: ThemeMode): ThemeChoice = when (inMode) {
	ThemeMode.SYSTEM -> ThemeChoice("Automatique", "Suit le réglage du téléphone", TouristIcons.Contrast)
	ThemeMode.LIGHT -> ThemeChoice("Clair", "Fond « pierre » et cartes blanches", TouristIcons.Sun)
	ThemeMode.DARK -> ThemeChoice("Sombre", "« Bleu nuit », plus doux le soir", TouristIcons.Moon)
}

/**
 * Écran « Réglages » (hors maquette, dans le langage visuel des Conseils) : apparence de l'application.
 */
@Composable
fun SettingsScreen(
	inContainer: AppContainer,
	inBack: () -> Unit,
) {
	val vMode by inContainer.settings.themeMode.collectAsStateWithLifecycle()
	val vContext = LocalContext.current
	val vVersion = runCatching { vContext.packageManager.getPackageInfo(vContext.packageName, 0).versionName }.getOrNull().orEmpty()
	SettingsContent(inMode = vMode, onMode = inContainer.settings::setThemeMode, onBack = inBack, inVersion = vVersion)
}

/**
 * Contenu des réglages, sans état extérieur : apparence choisie [inMode] et version de l'application.
 */
@Composable
fun SettingsContent(
	inMode: ThemeMode,
	onMode: (ThemeMode) -> Unit,
	onBack: () -> Unit,
	inVersion: String,
	modifier: Modifier = Modifier,
) {
	val vColors = Tourist.colors
	Column(modifier.fillMaxSize().background(vColors.background).statusBarsPadding().navigationBarsPadding()) {
		TopBar(onBack = onBack, inTitle = "Réglages")
		Column(
			Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = kScreenPadding, end = kScreenPadding, top = 8.dp, bottom = 24.dp),
			verticalArrangement = Arrangement.spacedBy(12.dp),
		) {
			SectionHeader("Apparence")
			Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(vColors.surface).selectableGroup()) {
				ThemeMode.entries.forEachIndexed { vIndex, vMode ->
					if (vIndex > 0) Divider()
					ThemeRow(choiceOf(vMode), inSelected = vMode == inMode, onClick = { onMode(vMode) })
				}
			}
			Text(
				"Le thème choisi s'applique à toute l'application, dès son ouverture.",
				fontSize = 13.sp,
				lineHeight = 18.sp,
				fontFamily = MaterialTheme.typography.bodyMedium.fontFamily,
				color = vColors.muted,
			)
			SectionHeader("À propos", Modifier.padding(top = 12.dp))
			Row(
				Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(vColors.surface).padding(horizontal = 14.dp, vertical = 14.dp),
				verticalAlignment = Alignment.Top,
				horizontalArrangement = Arrangement.spacedBy(12.dp),
			) {
				IconTile(TouristIcons.Info)
				Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
					Text(
						if (inVersion.isEmpty()) "TouristPlus" else "TouristPlus $inVersion",
						style = MaterialTheme.typography.titleSmall,
						color = vColors.ink,
					)
					Text(
						"Cartes © contributeurs OpenStreetMap. Polices Fraunces et Plus Jakarta Sans (licence OFL).",
						fontSize = 13.sp,
						lineHeight = 18.sp,
						fontFamily = MaterialTheme.typography.bodyMedium.fontFamily,
						color = vColors.muted,
					)
				}
			}
		}
	}
}

/**
 * Ligne d'une apparence : vignette d'icône, titre et précision, bouton radio. Toute la ligne est cliquable.
 */
@Composable
private fun ThemeRow(
	inChoice: ThemeChoice,
	inSelected: Boolean,
	onClick: () -> Unit,
) {
	val vColors = Tourist.colors
	Row(
		Modifier
			.fillMaxWidth()
			.heightIn(min = 64.dp)
			.selectable(selected = inSelected, onClick = onClick, role = Role.RadioButton)
			.padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
		verticalAlignment = Alignment.CenterVertically,
		horizontalArrangement = Arrangement.spacedBy(12.dp),
	) {
		IconTile(inChoice.icon)
		Column(Modifier.weight(1f)) {
			Text(inChoice.title, style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold), color = vColors.ink)
			Text(inChoice.detail, fontSize = 13.sp, lineHeight = 18.sp, fontFamily = MaterialTheme.typography.bodyMedium.fontFamily, color = vColors.muted)
		}
		// Le clic est porté par la ligne : le bouton radio n'est qu'un indicateur.
		RadioButton(
			selected = inSelected,
			onClick = null,
			colors = RadioButtonDefaults.colors(selectedColor = vColors.brand, unselectedColor = vColors.muted),
			modifier = Modifier.padding(end = 8.dp),
		)
	}
}

/**
 * Séparateur des lignes, en retrait de 66 dp comme dans les listes des Conseils.
 */
@Composable
private fun Divider() {
	Box(Modifier.fillMaxWidth().padding(start = 66.dp).height(1.dp).background(Tourist.colors.divider))
}
