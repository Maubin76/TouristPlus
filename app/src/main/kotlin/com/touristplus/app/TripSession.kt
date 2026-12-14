package com.touristplus.app

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Voyage courant et sélections partagées entre les onglets Frise et Carte : le jour choisi et l'étape
 * choisie, par voyage. Le voyage courant est retenu d'une ouverture de l'application à l'autre.
 */
class TripSession(inContext: Context) {
	/** Préférences où le voyage courant est retenu. */
	private val preferences = inContext.getSharedPreferences(kPreferences, Context.MODE_PRIVATE)

	/** Voyage courant (Frise, Carte, Conseils), ou null avant d'en avoir ouvert un. */
	private val mutableCurrentTripId = MutableStateFlow(preferences.getLong(kCurrentTrip, -1L).takeIf { it > 0 })

	/** Voyage courant (Frise, Carte, Conseils), ou null avant d'en avoir ouvert un. */
	val currentTripId: StateFlow<Long?> = mutableCurrentTripId.asStateFlow()

	/** Jour choisi, par voyage. */
	private val mutableDays = MutableStateFlow<Map<Long, Int>>(emptyMap())

	/** Jour choisi, par voyage (0 si aucun). */
	val selectedDays: StateFlow<Map<Long, Int>> = mutableDays.asStateFlow()

	/** Étape choisie, par voyage. */
	private val mutablePlaces = MutableStateFlow<Map<Long, Long>>(emptyMap())

	/** Étape choisie, par voyage (absente si aucune). */
	val selectedPlaces: StateFlow<Map<Long, Long>> = mutablePlaces.asStateFlow()

	/**
	 * Fait du voyage [inTripId] le voyage courant (null : plus de voyage courant, après une suppression).
	 */
	fun setCurrentTrip(inTripId: Long?) {
		mutableCurrentTripId.value = inTripId
		preferences.edit().putLong(kCurrentTrip, inTripId ?: -1L).apply()
	}

	/**
	 * Choisit le jour [inDay] du voyage [inTripId].
	 */
	fun selectDay(inTripId: Long, inDay: Int) {
		mutableDays.update { it + (inTripId to inDay) }
	}

	/**
	 * Choisit l'étape [inPlaceId] du voyage [inTripId] (null : aucune).
	 */
	fun selectPlace(inTripId: Long, inPlaceId: Long?) {
		mutablePlaces.update { if (inPlaceId == null) it - inTripId else it + (inTripId to inPlaceId) }
	}

	companion object {
		/** Fichier des préférences de session. */
		private const val kPreferences = "session"

		/** Clé du voyage courant. */
		private const val kCurrentTrip = "currentTripId"
	}
}
