package com.touristplus.app

import android.app.UiModeManager
import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Apparence choisie dans les réglages.
 */
enum class ThemeMode {
	/** Suit le réglage du téléphone. */
	SYSTEM,

	/** Toujours clair. */
	LIGHT,

	/** Toujours sombre (« bleu nuit »). */
	DARK,
}

/**
 * Réglages de l'application. L'apparence est confiée au système (mode nuit propre à l'application,
 * Android 12 et plus) : le thème Compose, les barres système et le fond de la fenêtre au lancement la
 * suivent, et le système la retient d'une ouverture à l'autre.
 */
class AppSettings(inContext: Context) {
	/** Préférences où les réglages sont retenus. */
	private val preferences = inContext.getSharedPreferences(kPreferences, Context.MODE_PRIVATE)

	/** Gestionnaire du mode nuit. */
	private val uiModeManager = inContext.getSystemService(UiModeManager::class.java)

	/** Apparence choisie. */
	private val mutableThemeMode = MutableStateFlow(
		preferences.getString(kThemeMode, null)?.let { vName -> ThemeMode.entries.firstOrNull { it.name == vName } } ?: ThemeMode.SYSTEM,
	)

	/** Apparence choisie. */
	val themeMode: StateFlow<ThemeMode> = mutableThemeMode.asStateFlow()

	/**
	 * Choisit l'apparence [inMode], la retient et l'applique (les écrans ouverts sont recréés par le système).
	 */
	fun setThemeMode(inMode: ThemeMode) {
		mutableThemeMode.value = inMode
		preferences.edit().putString(kThemeMode, inMode.name).apply()
		apply(inMode)
	}

	/**
	 * Réapplique l'apparence retenue (au démarrage de l'application).
	 */
	fun applyStored() = apply(mutableThemeMode.value)

	/**
	 * Transmet l'apparence [inMode] au système.
	 */
	private fun apply(inMode: ThemeMode) {
		uiModeManager?.setApplicationNightMode(
			when (inMode) {
				ThemeMode.SYSTEM -> UiModeManager.MODE_NIGHT_AUTO
				ThemeMode.LIGHT -> UiModeManager.MODE_NIGHT_NO
				ThemeMode.DARK -> UiModeManager.MODE_NIGHT_YES
			},
		)
	}

	companion object {
		/** Fichier des préférences de réglages. */
		private const val kPreferences = "settings"

		/** Clé de l'apparence. */
		private const val kThemeMode = "themeMode"
	}
}
