package com.touristplus.app

import android.app.Application
import org.osmdroid.config.Configuration
import java.io.File

/**
 * Application TouristPlus : crée les dépendances et configure la carte OpenStreetMap.
 */
class TouristPlusApplication : Application() {
	/** Dépendances partagées. */
	lateinit var container: AppContainer
		private set

	/**
	 * Configure osmdroid (identité exigée par les serveurs de tuiles, cache dans le stockage privé)
	 * puis crée les dépendances.
	 */
	override fun onCreate() {
		super.onCreate()
		Configuration.getInstance().apply {
			load(this@TouristPlusApplication, getSharedPreferences("osmdroid", MODE_PRIVATE))
			userAgentValue = packageName
			osmdroidBasePath = File(cacheDir, "osmdroid")
			osmdroidTileCache = File(cacheDir, "osmdroid/tiles")
		}
		container = AppContainer(this)
		container.settings.applyStored()
	}
}
