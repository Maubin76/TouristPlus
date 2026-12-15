package com.touristplus.app

import android.app.Application
import org.maplibre.android.MapLibre

/**
 * Application TouristPlus : crée les dépendances et prépare le moteur de carte.
 */
class TouristPlusApplication : Application() {
	/** Dépendances partagées. */
	lateinit var container: AppContainer
		private set

	/**
	 * Initialise MapLibre (carte vectorielle, sans clé : les tuiles viennent d'OpenFreeMap) puis crée les
	 * dépendances.
	 */
	override fun onCreate() {
		super.onCreate()
		MapLibre.getInstance(this)
		container = AppContainer(this)
		container.settings.applyStored()
	}
}
