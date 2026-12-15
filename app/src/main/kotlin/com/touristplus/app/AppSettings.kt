package com.touristplus.app

import android.app.UiModeManager
import android.content.Context
import androidx.core.content.edit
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
 * Réglages de l'application : apparence et mises à jour. L'apparence est confiée au système (mode nuit propre à l'application,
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
		preferences.edit { putString(kThemeMode, inMode.name) }
		apply(inMode)
	}

	/** Vérification des mises à jour au lancement. */
	private val mutableUpdatesEnabled = MutableStateFlow(preferences.getBoolean(kUpdatesEnabled, true))

	/** Vérification des mises à jour au lancement (activée par défaut). */
	val updatesEnabled: StateFlow<Boolean> = mutableUpdatesEnabled.asStateFlow()

	/** Version que l'utilisateur a choisi de ne plus se voir proposer, ou texte vide. */
	val ignoredUpdate: String
		get() = preferences.getString(kIgnoredUpdate, null).orEmpty()

	/**
	 * Active ou coupe ([inOn]) la vérification des mises à jour au lancement.
	 */
	fun setUpdatesEnabled(inOn: Boolean) {
		mutableUpdatesEnabled.value = inOn
		preferences.edit { putBoolean(kUpdatesEnabled, inOn) }
	}

	/**
	 * Ne plus proposer la version [inVersion] au lancement.
	 */
	fun setIgnoredUpdate(inVersion: String) {
		preferences.edit { putString(kIgnoredUpdate, inVersion) }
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

		/** Clé de la vérification des mises à jour au lancement. */
		private const val kUpdatesEnabled = "updatesEnabled"

		/** Clé de la version ignorée. */
		private const val kIgnoredUpdate = "ignoredUpdate"
	}
}
