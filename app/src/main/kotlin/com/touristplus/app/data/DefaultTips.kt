package com.touristplus.app.data

/**
 * Élément de valise proposé à la création d'un voyage.
 *
 * @property category thème.
 * @property title intitulé court, affiché dans la liste « Dans la valise ».
 * @property detail précision.
 * @property kinds durées de voyage concernées.
 * @property adapter vrai pour l'adaptateur de prise : proposé selon les prises du pays quand il est connu,
 * sinon selon [kinds].
 */
data class TipTemplate(
	val category: TipCategory,
	val title: String,
	val detail: String,
	val kinds: Set<TripKind> = TripKind.entries.toSet(),
	val adapter: Boolean = false,
)

/**
 * Liste « Dans la valise » proposée à la création d'un voyage, adaptée à sa durée et à son pays.
 * L'utilisateur peut ensuite cocher, renommer, supprimer ou ajouter des éléments.
 */
object DefaultTips {
	/** Voyages de plus d'une journée. */
	private val kOvernight = setOf(TripKind.WEEKEND, TripKind.VACATION)

	/** Liste complète des éléments proposés (un voyage de vacances dans un pays inconnu les reçoit tous). */
	val kTemplates = listOf(
		TipTemplate(TipCategory.DOCUMENTS, "Pièce d’identité valide", "Carte d'identité ou passeport selon la destination : vérifie la date d'expiration."),
		TipTemplate(TipCategory.DOCUMENTS, "Billets de musées enregistrés", "Ajoute-les en pièce jointe des étapes : ils restent consultables sans connexion."),
		TipTemplate(TipCategory.MONEY, "Carte bancaire et un peu d’espèces", "Vérifie les frais à l'étranger ; les espèces servent aux petits commerces et aux pourboires."),
		TipTemplate(TipCategory.LUGGAGE, "Chargeur et batterie externe", "La carte et les billets sur le téléphone consomment de la batterie."),
		TipTemplate(TipCategory.LUGGAGE, "Chaussures confortables", "Une visite de ville, c'est souvent plus de 10 km à pied."),
		TipTemplate(TipCategory.DOCUMENTS, "Assurance voyage", "Garde le numéro d'assistance de ton assurance ou de ta carte bancaire.", kOvernight),
		TipTemplate(TipCategory.HEALTH, "Trousse de toilette et médicaments", "Traitements personnels en quantité suffisante, pansements, antidouleur.", kOvernight),
		TipTemplate(TipCategory.LUGGAGE, "Adaptateur de prise", "Les prises du pays peuvent différer des prises françaises.", setOf(TripKind.VACATION), adapter = true),
	)

	/**
	 * Éléments de valise d'un voyage [inTripId] de durée [inKind] dans le pays de code ISO [inCountryCode]
	 * (texte vide si inconnu) : les éléments de la durée, l'adaptateur adapté aux prises du pays (ou, pays
	 * inconnu, pour les vacances seulement) et l'élément propre au pays. Aucun n'est coché.
	 */
	fun forTrip(
		inTripId: Long,
		inKind: TripKind,
		inCountryCode: String = "",
	): List<Tip> {
		val vCountry = CountryInfo.forCode(inCountryCode)
		val vTemplates = kTemplates.mapNotNull { vTemplate ->
			when {
				vTemplate.adapter && vCountry != null -> if (vCountry.adapter.isEmpty()) null else vTemplate.copy(title = vCountry.adapter)
				inKind in vTemplate.kinds -> vTemplate
				else -> null
			}
		}
		val vCountryItem = vCountry?.suitcaseItem?.takeIf { it.isNotEmpty() }?.let { vTitle ->
			TipTemplate(TipCategory.OTHER, vTitle, "Conseil propre à la destination : ${vCountry.name}.")
		}
		return (vTemplates + listOfNotNull(vCountryItem)).mapIndexed { vIndex, vTemplate ->
			Tip(tripId = inTripId, category = vTemplate.category, title = vTemplate.title, detail = vTemplate.detail, sortOrder = vIndex)
		}
	}
}
