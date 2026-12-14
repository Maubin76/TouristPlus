package com.touristplus.app

import android.content.Context
import com.touristplus.app.data.AttachmentStore
import com.touristplus.app.data.TouristDatabase
import com.touristplus.app.data.TripRepository
import com.touristplus.app.map.PlaceSearch

/**
 * Dépendances partagées de l'application, créées une seule fois.
 */
class AppContainer(inContext: Context) {
	/** Base locale. */
	private val database = TouristDatabase.open(inContext)

	/** Voyages, lieux, pièces jointes et conseils. */
	val repository = TripRepository(database.dao(), AttachmentStore(inContext))

	/** Recherche d'adresses et de lieux. */
	val placeSearch = PlaceSearch(inContext)

	/** Voyage courant, jour et étape choisis. */
	val session = TripSession(inContext)

	/** Réglages (apparence). */
	val settings = AppSettings(inContext)
}
