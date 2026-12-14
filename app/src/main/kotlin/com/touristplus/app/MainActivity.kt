package com.touristplus.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.touristplus.app.ui.TouristPlusApp
import com.touristplus.app.ui.theme.TouristPlusTheme

/**
 * Activité unique de TouristPlus.
 */
class MainActivity : ComponentActivity() {
	/**
	 * Installe l'application Compose, bord à bord.
	 */
	override fun onCreate(savedInstanceState: Bundle?) {
		enableEdgeToEdge()
		super.onCreate(savedInstanceState)
		val vContainer = (application as TouristPlusApplication).container
		setContent {
			TouristPlusTheme {
				TouristPlusApp(vContainer)
			}
		}
	}
}
