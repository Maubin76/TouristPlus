package com.touristplus.app.ui.tips

import androidx.compose.ui.graphics.vector.ImageVector
import com.touristplus.app.data.CountryInfo
import com.touristplus.app.ui.theme.TouristIcons

/**
 * Rubrique « Bon à savoir sur place » de l'écran Conseils, ouverte dans sa page de détail.
 *
 * @property key clé de navigation (« transports », « argent », « securite »).
 * @property title titre de la ligne et de la page de détail.
 */
enum class TipSection(val key: String, val title: String) {
	/** Transports en commun, taxis, trains. */
	TRANSPORT("transports", "Transports"),

	/** Paiement, retraits, pourboires. */
	MONEY("argent", "Argent & pourboires"),

	/** Pickpockets, pharmacies, eau, urgences. */
	SAFETY("securite", "Sécurité & santé");

	/** Icône de la rubrique (vignette de la ligne et des cartes de détail). */
	val icon: ImageVector
		get() = when (this) {
			TRANSPORT -> TouristIcons.Transit
			MONEY -> TouristIcons.Card
			SAFETY -> TouristIcons.Shield
		}

	/** Conseils valables dans tous les pays, affichés sous « À savoir partout ». */
	val generalPoints: List<String>
		get() = when (this) {
			TRANSPORT -> listOf(
				"Télécharge l'application du réseau local avant le départ : plans, horaires et billets dématérialisés.",
				"Garde ton titre de transport jusqu'à la sortie : les contrôles sont fréquents.",
				"Vérifie l'heure du dernier métro ou du dernier bus pour rentrer.",
			)
			MONEY -> listOf(
				"Quand le terminal ou le distributeur propose de payer en euros, refuse : paie dans la monnaie locale.",
				"Note le numéro d'opposition de ta carte bancaire et emporte si possible une seconde carte.",
				"Garde un peu d'espèces pour les petits commerces, les marchés et les pourboires.",
			)
			SAFETY -> listOf(
				"Garde une copie numérique de tes papiers, par exemple en pièce jointe d'une étape.",
				"Dans la foule et les transports, sac fermé et porté devant toi.",
				"Le 112 fonctionne dans toute l'Union européenne, depuis n'importe quel téléphone portable.",
			)
		}

	/**
	 * Résumé de la rubrique pour le pays [inCountry] (sous-titre de la ligne).
	 */
	fun summary(inCountry: CountryInfo): String = when (this) {
		TRANSPORT -> inCountry.transportSummary
		MONEY -> inCountry.moneySummary
		SAFETY -> inCountry.safetySummary
	}

	/**
	 * Conseils de la rubrique pour le pays [inCountry].
	 */
	fun points(inCountry: CountryInfo): List<String> = when (this) {
		TRANSPORT -> inCountry.transport
		MONEY -> inCountry.money
		SAFETY -> inCountry.safety
	}

	/**
	 * Recherche d'une rubrique par sa clé de navigation.
	 */
	companion object {
		/**
		 * Rubrique de clé [inKey], ou null si la clé est inconnue.
		 */
		fun of(inKey: String): TipSection? = entries.firstOrNull { it.key == inKey }
	}
}

/**
 * Ligne de lieu de l'en-tête (« Lisbonne · Portugal ») : la ville [inCity], suivie du pays [inCountry]
 * s'il est connu.
 */
fun placeLine(
	inCity: String,
	inCountry: String,
): String = when {
	inCountry.isBlank() -> inCity
	inCity.isBlank() -> inCountry
	else -> "$inCity · $inCountry"
}
