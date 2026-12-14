package com.touristplus.app

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest
import com.touristplus.app.ui.settings.SettingsContent
import com.touristplus.app.ui.theme.TouristPlusTheme

/** Réglages, thème clair, apparence automatique. */
@PreviewTest
@Preview(widthDp = 390, heightDp = 844)
@Composable
fun SettingsShot() {
	TouristPlusTheme(inDark = false) { SettingsContent(inMode = ThemeMode.SYSTEM, onMode = {}, onBack = {}, inVersion = "1.0.0") }
}

/** Réglages, thème sombre choisi. */
@PreviewTest
@Preview(widthDp = 390, heightDp = 844, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun SettingsDarkShot() {
	TouristPlusTheme(inDark = true) { SettingsContent(inMode = ThemeMode.DARK, onMode = {}, onBack = {}, inVersion = "1.0.0") }
}
