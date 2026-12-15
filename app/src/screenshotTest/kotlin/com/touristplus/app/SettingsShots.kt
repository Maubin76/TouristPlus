package com.touristplus.app

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest
import com.touristplus.app.ui.settings.SettingsContent
import com.touristplus.app.ui.settings.UpdatesActions
import com.touristplus.app.ui.theme.TouristPlusTheme
import com.touristplus.app.ui.update.UpdateDialog
import com.touristplus.app.ui.update.UpdateUiState
import com.touristplus.app.update.ReleaseAsset
import com.touristplus.app.update.UpdateOffer

/** Mise à jour proposée dans les aperçus. */
private val kOffer = UpdateOffer("1.1.0", "1.0.0", ReleaseAsset("TouristPlus-1.1.0.apk", 8_754_698, "", null))

/** Réglages, thème clair, apparence automatique, vérification des mises à jour activée. */
@PreviewTest
@Preview(widthDp = 390, heightDp = 844)
@Composable
fun SettingsShot() {
	TouristPlusTheme(inDark = false) {
		SettingsContent(inMode = ThemeMode.SYSTEM, onMode = {}, onBack = {}, inVersion = "1.0.0", inUpdates = UpdatesActions(enabled = true))
	}
}

/** Réglages, thème sombre choisi, vérification des mises à jour coupée. */
@PreviewTest
@Preview(widthDp = 390, heightDp = 844, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun SettingsDarkShot() {
	TouristPlusTheme(inDark = true) {
		SettingsContent(inMode = ThemeMode.DARK, onMode = {}, onBack = {}, inVersion = "1.0.0", inUpdates = UpdatesActions(enabled = false))
	}
}

/** Fenêtre « TouristPlus 1.1.0 est disponible ». */
@PreviewTest
@Preview(widthDp = 390, heightDp = 844)
@Composable
fun UpdateDialogShot() {
	TouristPlusTheme(inDark = false) { UpdateDialog(UpdateUiState(kOffer), onUpdate = {}, onLater = {}, onIgnore = {}, onCancel = {}) }
}

/** Fenêtre de mise à jour pendant le téléchargement. */
@PreviewTest
@Preview(widthDp = 390, heightDp = 844)
@Composable
fun UpdateDialogDownloadShot() {
	TouristPlusTheme(inDark = false) { UpdateDialog(UpdateUiState(kOffer, progress = 0.42f), onUpdate = {}, onLater = {}, onIgnore = {}, onCancel = {}) }
}
