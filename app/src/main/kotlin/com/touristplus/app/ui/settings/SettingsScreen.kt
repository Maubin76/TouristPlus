package com.touristplus.app.ui.settings

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Switch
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
import com.touristplus.app.ui.place.touristSwitchColors
import com.touristplus.app.ui.theme.Tourist
import com.touristplus.app.ui.theme.TouristIcons
import com.touristplus.app.ui.theme.kScreenPadding
import com.touristplus.app.ui.update.rememberUpdates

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
 * Réglages des mises à jour.
 *
 * @property enabled vérification au lancement activée.
 * @property onEnabled active ou coupe la vérification au lancement.
 * @property onCheckNow « Vérifier maintenant ».
 */
class UpdatesActions(
	val enabled: Boolean,
	val onEnabled: (Boolean) -> Unit = {},
	val onCheckNow: () -> Unit = {},
)

/**
 * Écran « Réglages » (hors maquette, dans le langage visuel des Conseils) : apparence de l'application et
 * mises à jour.
 */
@Composable
fun SettingsScreen(
	inContainer: AppContainer,
	inBack: () -> Unit,
) {
	val vMode by inContainer.settings.themeMode.collectAsStateWithLifecycle()
	val vContext = LocalContext.current
	val vUpdates = rememberUpdates(inContainer)
	val vChecking by vUpdates.enabled.collectAsStateWithLifecycle()
	SettingsContent(
		inMode = vMode,
		onMode = inContainer.settings::setThemeMode,
		onBack = inBack,
		inVersion = vUpdates.version,
		inUpdates = UpdatesActions(
			enabled = vChecking,
			onEnabled = vUpdates::setEnabled,
			onCheckNow = { vUpdates.checkNow { vMessage -> Toast.makeText(vContext, vMessage, Toast.LENGTH_LONG).show() } },
		),
	)
}

/**
 * Contenu des réglages, sans état extérieur : apparence choisie [inMode], mises à jour [inUpdates] (section
 * masquée si null) et version de l'application.
 */
@Composable
fun SettingsContent(
	inMode: ThemeMode,
	onMode: (ThemeMode) -> Unit,
	onBack: () -> Unit,
	inVersion: String,
	modifier: Modifier = Modifier,
	inUpdates: UpdatesActions? = null,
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
			inUpdates?.let { vUpdates ->
				SectionHeader("Mises à jour", Modifier.padding(top = 12.dp))
				Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(vColors.surface)) {
					Row(
						Modifier
							.fillMaxWidth()
							.heightIn(min = 64.dp)
							.toggleable(value = vUpdates.enabled, role = Role.Switch, onValueChange = vUpdates.onEnabled)
							.padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
						verticalAlignment = Alignment.CenterVertically,
						horizontalArrangement = Arrangement.spacedBy(12.dp),
					) {
						IconTile(TouristIcons.Download)
						SettingText("Vérifier au lancement", "Propose les nouvelles versions dès leur publication", Modifier.weight(1f))
						// Le clic est porté par la ligne : l'interrupteur n'est qu'un indicateur.
						Switch(checked = vUpdates.enabled, onCheckedChange = null, colors = touristSwitchColors())
					}
					Divider()
					Row(
						Modifier
							.fillMaxWidth()
							.heightIn(min = 64.dp)
							.clickable(role = Role.Button, onClick = vUpdates.onCheckNow)
							.padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
						verticalAlignment = Alignment.CenterVertically,
						horizontalArrangement = Arrangement.spacedBy(12.dp),
					) {
						IconTile(TouristIcons.CheckCircle)
						SettingText("Vérifier maintenant", if (inVersion.isEmpty()) "" else "Version installée : $inVersion", Modifier.weight(1f))
						Icon(TouristIcons.ChevronRight, contentDescription = null, tint = vColors.muted, modifier = Modifier.size(20.dp))
					}
				}
			}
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
						"Cartes © contributeurs OpenStreetMap, OpenFreeMap. Polices Fraunces et Plus Jakarta Sans (licence OFL).",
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
		SettingText(inChoice.title, inChoice.detail, Modifier.weight(1f))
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
 * Titre [inTitle] et précision [inDetail] (absente si vide) d'une ligne de réglage.
 */
@Composable
private fun SettingText(
	inTitle: String,
	inDetail: String,
	modifier: Modifier = Modifier,
) {
	val vColors = Tourist.colors
	Column(modifier) {
		Text(inTitle, style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold), color = vColors.ink)
		if (inDetail.isNotEmpty()) {
			Text(inDetail, fontSize = 13.sp, lineHeight = 18.sp, fontFamily = MaterialTheme.typography.bodyMedium.fontFamily, color = vColors.muted)
		}
	}
}

/**
 * Séparateur des lignes, en retrait de 66 dp comme dans les listes des Conseils.
 */
@Composable
private fun Divider() {
	Box(Modifier.fillMaxWidth().padding(start = 66.dp).height(1.dp).background(Tourist.colors.divider))
}
