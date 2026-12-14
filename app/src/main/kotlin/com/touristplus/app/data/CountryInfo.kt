package com.touristplus.app.data

import java.text.Normalizer

/**
 * Informations pratiques d'un pays, embarquées dans l'application (écran « Conseils pratiques » et
 * liste « Dans la valise » proposée à la création d'un voyage).
 *
 * @property code code ISO 3166-1 alpha-2 en majuscules (« PT »), ou texte vide pour le pays inconnu.
 * @property name nom du pays en français (« Portugal »), ou texte vide pour le pays inconnu.
 * @property aliases autres noms du pays (anglais, langue locale, variantes) pour la recherche par nom.
 * @property languages langues parlées, en version courte pour la tuile (« Portugais »).
 * @property currency monnaie, en version courte pour la tuile (« Euro (€) »).
 * @property plugs types de prises murales (« Type F », « Types A et B »).
 * @property emergency numéro d'urgence principal, ou deux numéros (« 112 », « 999 / 112 »).
 * @property adapter élément « adaptateur » de la valise si les fiches françaises ne s'adaptent pas aux prises
 * du pays (« Adaptateur de prise type G »), ou texte vide si aucun adaptateur n'est nécessaire.
 * @property transportSummary résumé de la ligne « Transports » (« Tram 28, métro, carte Viva Viagem »).
 * @property moneySummary résumé de la ligne « Argent & pourboires ».
 * @property safetySummary résumé de la ligne « Sécurité & santé ».
 * @property transport conseils de la page « Transports ».
 * @property money conseils de la page « Argent & pourboires ».
 * @property safety conseils de la page « Sécurité & santé ».
 * @property suitcaseItem élément de valise propre au pays (« Carte Viva Viagem à charger »), ou texte vide.
 */
data class CountryInfo(
	val code: String,
	val name: String,
	val aliases: List<String> = emptyList(),
	val languages: String,
	val currency: String,
	val plugs: String,
	val emergency: String,
	val adapter: String = "",
	val transportSummary: String,
	val moneySummary: String,
	val safetySummary: String,
	val transport: List<String>,
	val money: List<String>,
	val safety: List<String>,
	val suitcaseItem: String = "",
) {
	/** Vrai si le pays est connu (faux pour les informations génériques). */
	val known: Boolean
		get() = code.isNotEmpty()

	/**
	 * Recherche des informations d'un pays par code ISO ou par nom.
	 */
	companion object {
		/** Valeur affichée dans les tuiles quand le pays est inconnu. */
		const val kUnknownValue = "—"

		/** Informations génériques, pour un pays inconnu ou absent des données embarquées. */
		val kUnknown = CountryInfo(
			code = "",
			name = "",
			languages = kUnknownValue,
			currency = kUnknownValue,
			plugs = kUnknownValue,
			emergency = kUnknownValue,
			transportSummary = "Réseau local, billets, applications",
			moneySummary = "Paiement, retraits, usages",
			safetySummary = "Pickpockets, pharmacies, eau",
			transport = listOf(
				"Repère avant le départ le trajet depuis la gare ou l'aéroport jusqu'à ton hébergement.",
				"Renseigne-toi sur les cartes ou pass de transport : ils sont souvent moins chers que les billets à l'unité.",
				"Pour les taxis, préfère les stations officielles ou une application qui affiche le prix à l'avance.",
			),
			money = listOf(
				"Vérifie auprès de ta banque les frais de paiement et de retrait à l'étranger.",
				"Renseigne-toi sur les usages en matière de pourboire avant d'arriver.",
				"Garde un peu de monnaie locale pour les petits commerces et les transports.",
			),
			safety = listOf(
				"Note les numéros d'urgence du pays avant de partir.",
				"Renseigne-toi pour savoir si l'eau du robinet est potable ; dans le doute, bois de l'eau en bouteille.",
				"Repère la pharmacie la plus proche de ton hébergement.",
			),
		)

		/** Pays décrits, par ordre alphabétique de code. */
		val kAll: List<CountryInfo> = listOf(
			CountryInfo(
				code = "AT",
				name = "Autriche",
				aliases = listOf("Austria", "Österreich"),
				languages = "Allemand",
				currency = "Euro (€)",
				plugs = "Type F",
				emergency = "112",
				transportSummary = "Métro, tram, trains ÖBB",
				moneySummary = "Espèces utiles, pourboire 5–10 %",
				safetySummary = "Pharmacies, eau, numéros utiles",
				transport = listOf(
					"À Vienne, les billets de 24, 48 ou 72 h couvrent métro, tram et bus ; l'application Wiener Linien les vend.",
					"Pas de portiques : garde ton billet valide sur toi, les contrôles sont fréquents.",
					"Les trains ÖBB relient Vienne, Salzbourg et Innsbruck ; les billets à prix réduit partent vite.",
					"Autoroutes : vignette obligatoire, numérique ou autocollante.",
				),
				money = listOf(
					"Les espèces restent appréciées, surtout dans les cafés et les petits commerces.",
					"Pourboire d'environ 5 à 10 % : annonce le montant arrondi au serveur en payant.",
					"Refuse la conversion en euros proposée pour une carte d'une autre monnaie : paie en euros.",
				),
				safety = listOf(
					"Pays très sûr : précautions habituelles dans les gares et les lieux très fréquentés.",
					"Pharmacies : enseigne « Apotheke » ; la pharmacie de garde est affichée en vitrine.",
					"L'eau du robinet, venue des Alpes, est excellente.",
					"Urgences : 112 ; police : 133 ; ambulance : 144.",
				),
			),
			CountryInfo(
				code = "BE",
				name = "Belgique",
				aliases = listOf("Belgium", "België", "Belgien"),
				languages = "Français, néerlandais",
				currency = "Euro (€)",
				plugs = "Type E",
				emergency = "112",
				transportSummary = "Métro, tram, trains SNCB",
				moneySummary = "Carte partout, service compris",
				safetySummary = "Pickpockets, pharmacies, eau",
				transport = listOf(
					"À Bruxelles, métro, tram et bus (STIB) acceptent le paiement sans contact directement à la borne.",
					"Les trains SNCB relient vite Bruxelles, Bruges, Gand, Anvers et Liège ; billets sur l'application SNCB.",
					"En Flandre, bus et trams sont gérés par De Lijn ; en Wallonie, par TEC.",
				),
				money = listOf(
					"La carte bancaire est acceptée presque partout.",
					"Le service est compris : on arrondit si l'on est satisfait.",
					"Les toilettes publiques sont souvent payantes : garde quelques pièces.",
				),
				safety = listOf(
					"Attention aux pickpockets dans les grandes gares de Bruxelles et dans le métro.",
					"Pharmacies : croix verte ; la pharmacie de garde est affichée en vitrine.",
					"L'eau du robinet est potable.",
					"Urgences : 112 ; police : 101.",
				),
			),
			CountryInfo(
				code = "CA",
				name = "Canada",
				languages = "Anglais, français",
				currency = "Dollar (CAD)",
				plugs = "Types A et B",
				emergency = "911",
				adapter = "Adaptateur de prise type A/B",
				transportSummary = "Métro, bus, train, voiture",
				moneySummary = "Pourboire 15–20 %, taxes en plus",
				safetySummary = "Froid, faune, soins chers",
				transport = listOf(
					"Entrée par avion : autorisation de voyage électronique (AVE) à demander en ligne avant le départ, sur le site officiel.",
					"Montréal : carte OPUS ; Toronto : carte PRESTO ou paiement sans contact ; Vancouver : carte Compass.",
					"Les distances sont grandes : entre les villes, avion, train VIA Rail ou voiture.",
				),
				money = listOf(
					"Les taxes ne sont pas comprises dans les prix affichés : elles s'ajoutent en caisse.",
					"Pourboire attendu : 15 à 20 % au restaurant, un peu aussi pour les taxis et les bars.",
					"La carte bancaire est acceptée presque partout.",
				),
				safety = listOf(
					"En hiver, le froid peut être extrême : vêtements chauds indispensables.",
					"En nature, respecte les consignes concernant les ours et la faune sauvage.",
					"Les soins sont chers pour les visiteurs : une assurance voyage est indispensable.",
					"L'eau du robinet est potable. Courant de 120 V : vérifie que tes chargeurs acceptent 100–240 V.",
				),
				suitcaseItem = "Autorisation AVE validée",
			),
			CountryInfo(
				code = "CH",
				name = "Suisse",
				aliases = listOf("Switzerland", "Schweiz", "Svizzera", "Confédération suisse"),
				languages = "Allemand, français",
				currency = "Franc (CHF)",
				plugs = "Type J",
				emergency = "112",
				adapter = "Adaptateur de prise type J",
				transportSummary = "Trains CFF, bus, bateaux",
				moneySummary = "Francs suisses, prix élevés",
				safetySummary = "Montagne, pharmacies, eau",
				transport = listOf(
					"Trains, bus, bateaux et trams sont parfaitement coordonnés ; l'application CFF donne horaires et billets.",
					"Le Swiss Travel Pass ou l'abonnement demi-tarif deviennent rentables dès quelques trajets.",
					"Dans plusieurs villes (Genève, Bâle, Berne…), l'hébergement remet une carte de transports locaux gratuite.",
					"Autoroutes : vignette obligatoire, électronique ou autocollante.",
				),
				money = listOf(
					"La monnaie est le franc suisse : l'euro est parfois accepté, mais la monnaie est rendue en francs à un taux peu avantageux.",
					"La carte bancaire est acceptée presque partout.",
					"Le service est compris : on arrondit si l'on est satisfait.",
				),
				safety = listOf(
					"Pays très sûr ; en montagne, vérifie la météo et les horaires des remontées avant de partir.",
					"Pharmacies : croix verte ; les soins sont chers, emporte ta carte européenne d'assurance maladie.",
					"L'eau du robinet est potable, comme celle de la plupart des fontaines.",
					"Urgences : 112 ; police : 117 ; ambulance : 144.",
				),
			),
			CountryInfo(
				code = "CZ",
				name = "Tchéquie",
				aliases = listOf("République tchèque", "Czechia", "Czech Republic", "Česko", "Česká republika"),
				languages = "Tchèque",
				currency = "Couronne (CZK)",
				plugs = "Type E",
				emergency = "112",
				transportSummary = "Tram, métro, billets à valider",
				moneySummary = "Couronnes, change prudent",
				safetySummary = "Pickpockets, taxis, eau",
				transport = listOf(
					"À Prague, un même billet sert au métro, au tram et au bus ; valide les billets papier ou achète-les sur l'application PID Lítačka.",
					"Billets de 30 min, de 90 min ou de 24 h : choisis selon tes trajets.",
					"Taxis : préfère les applications aux taxis hélés dans la rue.",
				),
				money = listOf(
					"Paie en couronnes : refuse la conversion en euros proposée par le terminal ou le distributeur.",
					"Méfie-toi des bureaux de change « 0 % de commission » : vérifie le montant rendu avant de changer.",
					"Au restaurant, on laisse environ 10 %.",
				),
				safety = listOf(
					"Pickpockets dans les trams bondés et sur le pont Charles.",
					"Pharmacies : enseigne « Lékárna ».",
					"L'eau du robinet est potable.",
				),
			),
			CountryInfo(
				code = "DE",
				name = "Allemagne",
				aliases = listOf("Germany", "Deutschland"),
				languages = "Allemand",
				currency = "Euro (€)",
				plugs = "Type F",
				emergency = "112",
				transportSummary = "U-Bahn, S-Bahn, Deutschlandticket",
				moneySummary = "Espèces utiles, pourboire 5–10 %",
				safetySummary = "Pharmacies, eau, numéros utiles",
				transport = listOf(
					"Le Deutschlandticket, abonnement mensuel, donne accès à tous les transports locaux et régionaux du pays.",
					"Valide les billets papier (« entwerten ») avant de monter si le distributeur ne l'a pas fait.",
					"L'application DB Navigator vend les billets de train et suit les correspondances en temps réel.",
					"Ne marche pas sur les pistes cyclables : elles sont souvent tracées sur le trottoir.",
				),
				money = listOf(
					"Les espèces restent courantes : certains cafés et petits commerces refusent la carte.",
					"Pourboire d'environ 5 à 10 % : annonce le montant total au serveur en payant.",
					"Consigne (« Pfand ») sur les bouteilles et canettes : rapporte-les en magasin pour être remboursé.",
					"La plupart des magasins sont fermés le dimanche.",
				),
				safety = listOf(
					"Pharmacies : enseigne « Apotheke » ; la pharmacie de garde est affichée en vitrine.",
					"L'eau du robinet est potable.",
					"Attention aux pickpockets dans les gares et sur les marchés de Noël.",
					"Urgences : 112 (pompiers, ambulance) ; police : 110.",
				),
			),
			CountryInfo(
				code = "DK",
				name = "Danemark",
				aliases = listOf("Denmark", "Danmark"),
				languages = "Danois",
				currency = "Couronne (DKK)",
				plugs = "Type K",
				emergency = "112",
				adapter = "Adaptateur de prise type K",
				transportSummary = "Métro, vélo, trains",
				moneySummary = "Carte partout, service compris",
				safetySummary = "Vélos, pharmacies, eau",
				transport = listOf(
					"À Copenhague, le métro circule jour et nuit ; achète tes billets sur l'application des transports ou aux distributeurs.",
					"Le vélo est partout : à pied, reste en dehors des pistes cyclables.",
					"La Copenhagen Card inclut les transports et de nombreux musées.",
				),
				money = listOf(
					"La carte bancaire est acceptée partout, souvent préférée aux espèces.",
					"Le service est compris : pas de pourboire attendu, sauf pour un service exceptionnel.",
				),
				safety = listOf(
					"Pays très sûr ; attention aux vélos en traversant.",
					"Pharmacies : enseigne « Apotek ».",
					"L'eau du robinet est excellente.",
				),
			),
			CountryInfo(
				code = "ES",
				name = "Espagne",
				aliases = listOf("Spain", "España"),
				languages = "Espagnol",
				currency = "Euro (€)",
				plugs = "Type F",
				emergency = "112",
				transportSummary = "Métro, bus, trains Renfe",
				moneySummary = "Carte acceptée, pourboire léger",
				safetySummary = "Pickpockets, soleil, pharmacies",
				transport = listOf(
					"À Madrid et à Barcelone, le métro est le plus rapide ; les cartes rechargeables de 10 trajets font baisser le prix.",
					"Les trains à grande vitesse se réservent à l'avance : les prix montent à l'approche du départ.",
					"Les taxis officiels ont un compteur ; les applications de VTC fonctionnent dans les grandes villes.",
				),
				money = listOf(
					"La carte est acceptée presque partout, même sans contact pour de petits montants.",
					"Pourboire non obligatoire : on arrondit ou on laisse 5 à 10 % si le service était bon.",
					"Les repas se prennent tard : déjeuner vers 14 h, dîner rarement avant 21 h.",
				),
				safety = listOf(
					"Pickpockets fréquents à Barcelone (Rambla, métro) et dans les lieux très touristiques de Madrid.",
					"Pharmacies : croix verte ; la « farmacia de guardia » assure les gardes.",
					"L'eau du robinet est potable ; son goût varie selon les villes.",
					"En été, forte chaleur : chapeau, eau et visites aux heures fraîches.",
				),
			),
			CountryInfo(
				code = "FI",
				name = "Finlande",
				aliases = listOf("Finland", "Suomi"),
				languages = "Finnois, suédois",
				currency = "Euro (€)",
				plugs = "Type F",
				emergency = "112",
				transportSummary = "Tram, métro, trains VR",
				moneySummary = "Carte partout, pas de pourboire",
				safetySummary = "Froid, pharmacies, eau",
				transport = listOf(
					"À Helsinki, l'application HSL vend des billets par zones pour tram, métro, bus, trains urbains et le ferry de Suomenlinna.",
					"Les trains VR relient les grandes villes ; billets sur l'application VR.",
				),
				money = listOf(
					"La carte bancaire est acceptée partout.",
					"Le pourboire n'est pas attendu.",
					"Les alcools forts ne se vendent que dans les magasins Alko.",
				),
				safety = listOf(
					"Pays très sûr ; en hiver, prévois des vêtements chauds et des chaussures antidérapantes.",
					"Pharmacies : enseigne « Apteekki ».",
					"L'eau du robinet est excellente.",
				),
			),
			CountryInfo(
				code = "FR",
				name = "France",
				aliases = listOf("République française", "French Republic"),
				languages = "Français",
				currency = "Euro (€)",
				plugs = "Type E",
				emergency = "112",
				transportSummary = "Métro, tram, TER et TGV",
				moneySummary = "Carte partout, service compris",
				safetySummary = "Pickpockets, pharmacies, eau",
				transport = listOf(
					"Dans les grandes villes, achète tes titres sur l'application du réseau ou sur une carte rechargeable (Navigo Easy à Paris).",
					"Valide ton titre à chaque montée dans le bus ou le tram : les contrôles sont fréquents.",
					"Réserve TGV et Intercités à l'avance sur SNCF Connect ; les TER se prennent sans réservation.",
					"Vélos et trottinettes en libre-service s'utilisent avec leur application.",
				),
				money = listOf(
					"La carte bancaire est acceptée presque partout, même pour de petits montants.",
					"Le service est compris dans l'addition : le pourboire reste un geste facultatif.",
					"Au restaurant, une carafe d'eau du robinet est généralement servie gratuitement sur demande.",
				),
				safety = listOf(
					"Attention aux pickpockets dans le métro et sur les sites très touristiques.",
					"Pharmacies : croix verte ; la pharmacie de garde est affichée en vitrine.",
					"L'eau du robinet est potable.",
					"Urgences : 112 ; SAMU : 15 ; police : 17 ; pompiers : 18.",
				),
			),
			CountryInfo(
				code = "GB",
				name = "Royaume-Uni",
				aliases = listOf("United Kingdom", "UK", "Grande-Bretagne", "Great Britain", "Angleterre", "England", "Écosse", "Scotland", "Pays de Galles", "Wales"),
				languages = "Anglais",
				currency = "Livre (£)",
				plugs = "Type G",
				emergency = "999 / 112",
				adapter = "Adaptateur de prise type G",
				transportSummary = "Métro, bus, paiement sans contact",
				moneySummary = "Sans contact, service souvent ajouté",
				safetySummary = "Circulation à gauche, pharmacies",
				transport = listOf(
					"Entrée : passeport obligatoire et autorisation de voyage électronique (ETA) à demander avant le départ.",
					"À Londres, paie métro, bus et trains urbains par carte sans contact : le montant est plafonné par jour.",
					"On roule à gauche : regarde à droite avant de traverser.",
					"Les billets de train sont bien moins chers réservés à l'avance.",
				),
				money = listOf(
					"La carte sans contact est acceptée presque partout, même pour de petits montants.",
					"Au restaurant, un « service charge » de 10 à 12,5 % est souvent ajouté : vérifie avant de laisser un pourboire.",
					"Pas de pourboire attendu au pub pour les boissons commandées au comptoir.",
					"Refuse la conversion en euros proposée par le terminal : paie en livres.",
				),
				safety = listOf(
					"Pickpockets dans le métro et les quartiers très touristiques de Londres.",
					"Pharmacies : enseignes « pharmacy » ou « chemist ».",
					"L'eau du robinet est potable.",
					"Urgences : 999 ou 112 ; problème de santé non urgent : 111 ; police non urgente : 101.",
				),
				suitcaseItem = "Passeport et autorisation ETA",
			),
			CountryInfo(
				code = "GR",
				name = "Grèce",
				aliases = listOf("Greece", "Hellas", "Ελλάδα", "Ellada"),
				languages = "Grec",
				currency = "Euro (€)",
				plugs = "Type F",
				emergency = "112",
				transportSummary = "Métro d'Athènes, ferries, bus",
				moneySummary = "Espèces utiles, pourboire 5–10 %",
				safetySummary = "Chaleur, pickpockets, eau",
				transport = listOf(
					"À Athènes, le métro dessert l'aéroport, le Pirée et le centre ; la carte rechargeable se recharge aux distributeurs.",
					"Ferries vers les îles : réserve tôt en été et vérifie l'horaire la veille (vent, grèves).",
					"Les taxis jaunes ont un compteur ; les applications de taxi fonctionnent à Athènes.",
				),
				money = listOf(
					"La carte est courante, mais les espèces restent utiles dans les îles et les petites tavernes.",
					"Pourboire : on arrondit ou on laisse 5 à 10 % au restaurant.",
				),
				safety = listOf(
					"Pickpockets dans le métro d'Athènes et autour de Monastiraki.",
					"En été, forte chaleur : visite les sites tôt le matin, avec chapeau et eau.",
					"L'eau du robinet est potable à Athènes ; dans les îles, on préfère souvent l'eau en bouteille.",
					"Pharmacies : croix verte, nombreuses et de bon conseil.",
				),
			),
			CountryInfo(
				code = "HR",
				name = "Croatie",
				aliases = listOf("Croatia", "Hrvatska"),
				languages = "Croate",
				currency = "Euro (€)",
				plugs = "Type F",
				emergency = "112",
				transportSummary = "Bus, ferries, tram à Zagreb",
				moneySummary = "Euro, pourboire ~10 %",
				safetySummary = "Soleil, oursins, eau",
				transport = listOf(
					"Les bus interurbains sont le moyen le plus simple de relier les villes de la côte.",
					"Ferries vers les îles : réserve en été, les places pour les voitures partent vite.",
					"À Zagreb, le tram dessert le centre ; valide ton billet en montant.",
				),
				money = listOf(
					"La monnaie est l'euro depuis 2023.",
					"La carte est courante ; garde des espèces pour les petites îles et les marchés.",
					"Au restaurant, un pourboire d'environ 10 % est apprécié.",
				),
				safety = listOf(
					"Pays sûr ; soleil intense en été : crème, chapeau et eau.",
					"Plages de galets et oursins : des chaussures d'eau sont utiles.",
					"L'eau du robinet est potable.",
					"Pharmacies : enseigne « Ljekarna ».",
				),
			),
			CountryInfo(
				code = "HU",
				name = "Hongrie",
				aliases = listOf("Hungary", "Magyarország"),
				languages = "Hongrois",
				currency = "Forint (HUF)",
				plugs = "Type F",
				emergency = "112",
				transportSummary = "Métro, tram, application BudapestGO",
				moneySummary = "Forints, frais de service",
				safetySummary = "Arnaques aux bars, taxis, eau",
				transport = listOf(
					"À Budapest, achète tes billets sur l'application BudapestGO ou aux distributeurs, et valide les billets papier.",
					"Les passes de 24 h ou de 72 h sont pratiques pour le métro, le tram et le bus.",
					"Taxis : préfère les applications ou les compagnies officielles.",
				),
				money = listOf(
					"Paie en forints : refuse la conversion en euros proposée par le terminal.",
					"Vérifie l'addition : des frais de service de 10 à 15 % y sont souvent déjà inclus.",
					"Sans frais de service, on laisse environ 10 %.",
				),
				safety = listOf(
					"Méfie-toi des invitations à boire un verre dans le centre : certains bars facturent des sommes exorbitantes.",
					"Regarde toujours les prix sur la carte avant de commander.",
					"Pharmacies : enseigne « Gyógyszertár ».",
					"L'eau du robinet est potable.",
				),
			),
			CountryInfo(
				code = "IE",
				name = "Irlande",
				aliases = listOf("Ireland", "Éire", "Eire", "République d'Irlande"),
				languages = "Anglais, irlandais",
				currency = "Euro (€)",
				plugs = "Type G",
				emergency = "112 / 999",
				adapter = "Adaptateur de prise type G",
				transportSummary = "Carte Leap, bus, trains",
				moneySummary = "Carte partout, pourboire ~10 %",
				safetySummary = "Météo, pharmacies, eau",
				transport = listOf(
					"À Dublin, la carte rechargeable Leap fait baisser le prix des bus, du tram Luas et des trains DART.",
					"On roule à gauche : regarde à droite avant de traverser.",
					"Pour la campagne, la voiture de location ou les excursions organisées sont plus pratiques que les bus.",
				),
				money = listOf(
					"La carte sans contact est acceptée presque partout.",
					"Au restaurant, on laisse environ 10 % si le service n'est pas inclus ; rien n'est attendu au pub.",
				),
				safety = listOf(
					"Précautions habituelles contre les pickpockets dans le centre de Dublin.",
					"Pharmacies : enseignes « pharmacy » ou « chemist ».",
					"L'eau du robinet est potable.",
					"Météo changeante : un vêtement de pluie toujours dans le sac.",
				),
			),
			CountryInfo(
				code = "IS",
				name = "Islande",
				aliases = listOf("Iceland", "Ísland"),
				languages = "Islandais",
				currency = "Couronne (ISK)",
				plugs = "Type F",
				emergency = "112",
				transportSummary = "Voiture, bus, routes à vérifier",
				moneySummary = "Carte partout, pas de pourboire",
				safetySummary = "Météo, vagues, sites géothermiques",
				transport = listOf(
					"Hors de Reykjavik, les bus sont rares : la voiture de location ou les excursions sont la norme.",
					"Vérifie l'état des routes et la météo avant chaque trajet.",
					"Les pistes de montagne (routes F) exigent un 4 × 4 et ne sont ouvertes qu'en été.",
				),
				money = listOf(
					"La carte bancaire est acceptée partout, même pour de très petits montants.",
					"Le pourboire n'est pas attendu.",
					"Les prix sont élevés : les supermarchés sont pratiques pour les pique-niques.",
				),
				safety = listOf(
					"Consulte safetravel.is : la météo et l'état des routes changent très vite.",
					"Sur les plages de sable noir, les vagues soudaines sont dangereuses : reste loin de l'eau.",
					"Sur les sites géothermiques, reste sur les sentiers balisés.",
					"L'eau du robinet est excellente ; l'eau chaude peut sentir le soufre, c'est normal.",
				),
			),
			CountryInfo(
				code = "IT",
				name = "Italie",
				aliases = listOf("Italy", "Italia"),
				languages = "Italien",
				currency = "Euro (€)",
				plugs = "Types F et L",
				emergency = "112",
				adapter = "Adaptateur de prise type L",
				transportSummary = "Trains, métro, billets à valider",
				moneySummary = "Coperto, carte, pourboire",
				safetySummary = "Pickpockets, églises, eau",
				transport = listOf(
					"Valide les billets de bus, de tram et de trains régionaux avant de monter : l'amende est immédiate en cas de contrôle.",
					"Trenitalia et Italo relient les grandes villes ; réserve à l'avance pour les meilleurs prix.",
					"À Rome et à Milan, le métro accepte le paiement sans contact par carte bancaire.",
					"Les centres historiques sont souvent en zone à trafic limité (ZTL) : n'y entre pas en voiture.",
				),
				money = listOf(
					"L'addition comprend souvent un « coperto » (couvert) par personne : ce n'est pas un pourboire.",
					"Le pourboire n'est pas attendu ; on peut arrondir si le service était bon.",
					"Un café pris debout au comptoir coûte moins cher qu'en salle.",
					"Une taxe de séjour s'ajoute à l'hébergement dans la plupart des villes.",
				),
				safety = listOf(
					"Pickpockets actifs dans les transports et sur les sites très fréquentés (Rome, Florence, Venise).",
					"Méfie-toi des pétitions ou des bracelets offerts dans la rue : c'est souvent une diversion.",
					"Épaules et genoux couverts pour visiter les églises.",
					"L'eau du robinet est potable, comme celle des fontaines publiques de Rome.",
					"Pharmacies : croix verte ; la pharmacie de garde est indiquée en vitrine.",
				),
			),
			CountryInfo(
				code = "JP",
				name = "Japon",
				aliases = listOf("Japan", "Nippon", "Nihon", "日本"),
				languages = "Japonais",
				currency = "Yen (¥)",
				plugs = "Types A et B",
				emergency = "110 / 119",
				adapter = "Adaptateur de prise type A",
				transportSummary = "Carte IC, trains, Shinkansen",
				moneySummary = "Espèces utiles, pas de pourboire",
				safetySummary = "Séismes, médicaments, eau",
				transport = listOf(
					"Une carte IC rechargeable (Suica, Pasmo, Icoca…) sert dans les trains, métros, bus et supérettes ; elle existe aussi dans le téléphone.",
					"Le Japan Rail Pass n'est rentable que pour plusieurs longs trajets en Shinkansen : fais le calcul.",
					"Dans les trains, on parle bas et on ne téléphone pas.",
				),
				money = listOf(
					"Le pourboire ne se fait pas et peut même gêner.",
					"Les espèces restent utiles : les distributeurs des supérettes et de la Poste acceptent les cartes étrangères.",
					"À la caisse, pose l'argent dans le petit plateau plutôt que dans la main.",
				),
				safety = listOf(
					"Pays très sûr ; en cas de séisme, suis les consignes et les alertes du téléphone.",
					"Certains médicaments courants (contenant de la pseudoéphédrine, par exemple) sont interdits : vérifie avant le départ.",
					"L'eau du robinet est potable. Courant de 100 V : vérifie que tes chargeurs acceptent 100–240 V.",
					"Urgences : police 110 ; pompiers et ambulances 119.",
				),
				suitcaseItem = "Quelques yens en espèces",
			),
			CountryInfo(
				code = "LU",
				name = "Luxembourg",
				aliases = listOf("Lëtzebuerg", "Luxemburg", "Grand-Duché de Luxembourg"),
				languages = "Français, allemand",
				currency = "Euro (€)",
				plugs = "Type F",
				emergency = "112",
				transportSummary = "Transports publics gratuits",
				moneySummary = "Carte partout, service compris",
				safetySummary = "Pharmacies, eau, numéros utiles",
				transport = listOf(
					"Bus, trams et trains sont gratuits dans tout le pays (sauf la première classe des trains).",
					"L'application ou le site mobiliteit.lu donne itinéraires et horaires en temps réel.",
					"Des ascenseurs publics relient la ville haute aux quartiers bas de Luxembourg.",
				),
				money = listOf(
					"La carte bancaire est acceptée presque partout.",
					"Le service est compris : on arrondit si l'on est satisfait.",
				),
				safety = listOf(
					"Pays très sûr : précautions habituelles dans les gares.",
					"Pharmacies : croix verte ; la pharmacie de garde est indiquée en vitrine.",
					"L'eau du robinet est potable.",
					"Urgences : 112 ; police : 113.",
				),
			),
			CountryInfo(
				code = "MA",
				name = "Maroc",
				aliases = listOf("Morocco", "Al Maghrib", "المغرب"),
				languages = "Arabe, français",
				currency = "Dirham (MAD)",
				plugs = "Types C et E",
				emergency = "19 / 15",
				transportSummary = "Petits taxis, trains ONCF",
				moneySummary = "Dirhams, espèces, marchandage",
				safetySummary = "Faux guides, eau en bouteille",
				transport = listOf(
					"Les petits taxis urbains doivent mettre le compteur : demande-le, ou fixe le prix avant de monter.",
					"Les trains ONCF relient les grandes villes ; le TGV Al Boraq relie Tanger à Casablanca.",
					"Les grands taxis et les cars desservent les autres trajets.",
				),
				money = listOf(
					"Le dirham s'obtient sur place : retire aux distributeurs des banques ou change à l'arrivée.",
					"Les espèces restent indispensables dans les souks et les petits commerces.",
					"Le marchandage est d'usage dans les souks.",
					"Pourboire courant : environ 10 % au restaurant, quelques dirhams pour les petits services.",
				),
				safety = listOf(
					"Méfie-toi des faux guides et des « c'est fermé par là » dans les médinas : décline poliment.",
					"Bois de l'eau en bouteille et évite les glaçons d'origine inconnue.",
					"Tenue couvrante recommandée hors des zones touristiques et balnéaires.",
					"Urgences : police 19 ; pompiers et ambulances 15 ; gendarmerie 177.",
				),
			),
			CountryInfo(
				code = "MT",
				name = "Malte",
				aliases = listOf("Malta"),
				languages = "Maltais, anglais",
				currency = "Euro (€)",
				plugs = "Type G",
				emergency = "112",
				adapter = "Adaptateur de prise type G",
				transportSummary = "Bus, ferries vers Gozo",
				moneySummary = "Carte courante, pourboire 5–10 %",
				safetySummary = "Soleil, pharmacies, eau",
				transport = listOf(
					"Le réseau de bus couvre toute l'île ; la carte rechargeable Tallinja fait baisser le prix des trajets.",
					"On roule à gauche : regarde à droite avant de traverser.",
					"Des ferries relient Malte à Gozo, et La Valette aux Trois Cités.",
				),
				money = listOf(
					"La carte est courante ; garde des espèces pour les petits commerces.",
					"Au restaurant, on laisse 5 à 10 % si le service n'est pas compris.",
				),
				safety = listOf(
					"Pays sûr ; soleil fort en été : chapeau, crème et eau.",
					"L'eau du robinet est potable, mais son goût (eau dessalée) fait souvent préférer l'eau en bouteille.",
					"Pharmacies : nombreuses, signalées par une croix verte.",
				),
			),
			CountryInfo(
				code = "NL",
				name = "Pays-Bas",
				aliases = listOf("Netherlands", "Nederland", "Hollande", "Holland"),
				languages = "Néerlandais",
				currency = "Euro (€)",
				plugs = "Type F",
				emergency = "112",
				transportSummary = "Vélo, trains NS, sans contact",
				moneySummary = "Carte souvent exigée, pourboire léger",
				safetySummary = "Vélos, pickpockets, eau",
				transport = listOf(
					"Paie trains, métros, trams et bus par carte sans contact : badge à l'entrée et à la sortie, sinon le tarif maximal est facturé.",
					"Le vélo est roi : regarde avant de traverser une piste cyclable et ne marche pas dessus.",
					"Les trains NS sont fréquents entre les grandes villes ; l'application NS donne horaires et quais.",
				),
				money = listOf(
					"Beaucoup de lieux n'acceptent que la carte, parfois seulement les cartes de débit : garde une seconde carte.",
					"Pourboire facultatif : on arrondit ou on laisse 5 à 10 %.",
				),
				safety = listOf(
					"Pickpockets dans le centre d'Amsterdam et les trams bondés.",
					"Vélo de location : attache-le toujours, les vols sont fréquents.",
					"Pharmacies : « apotheek » ; la « drogist » vend les produits courants sans ordonnance.",
					"L'eau du robinet est d'excellente qualité.",
				),
			),
			CountryInfo(
				code = "NO",
				name = "Norvège",
				aliases = listOf("Norway", "Norge", "Noreg"),
				languages = "Norvégien",
				currency = "Couronne (NOK)",
				plugs = "Type F",
				emergency = "112 / 113",
				transportSummary = "Trains, ferries, application Entur",
				moneySummary = "Carte partout, prix élevés",
				safetySummary = "Météo, randonnée, eau",
				transport = listOf(
					"L'application Entur couvre trains, bus et ferries de tout le pays ; à Oslo, l'application Ruter vend les billets.",
					"Dans les fjords, les ferries font partie du réseau routier : vérifie les horaires.",
				),
				money = listOf(
					"La carte bancaire est acceptée partout ; les espèces sont rarement nécessaires.",
					"Pourboire facultatif ; on arrondit pour un bon service.",
					"Le vin et les alcools forts ne se vendent qu'au Vinmonopolet, aux horaires limités.",
				),
				safety = listOf(
					"En montagne, la météo change vite : consulte les prévisions et indique ton itinéraire à quelqu'un.",
					"Urgences : police 112 ; ambulance 113 ; pompiers 110.",
					"Pharmacies : enseigne « Apotek ».",
					"L'eau du robinet est excellente.",
				),
			),
			CountryInfo(
				code = "PL",
				name = "Pologne",
				aliases = listOf("Poland", "Polska"),
				languages = "Polonais",
				currency = "Złoty (PLN)",
				plugs = "Type E",
				emergency = "112",
				transportSummary = "Tram, bus, trains PKP",
				moneySummary = "Złotys, carte partout",
				safetySummary = "Pharmacies, eau, numéros utiles",
				transport = listOf(
					"À Varsovie et à Cracovie, valide ton billet dès la montée ; l'application Jakdojade donne les trajets et vend des billets.",
					"Les trains PKP Intercity relient les grandes villes ; réserve à l'avance.",
					"Taxis : préfère les applications ou les compagnies officielles.",
				),
				money = listOf(
					"La carte sans contact est acceptée presque partout ; paie en złotys plutôt qu'en euros.",
					"Au restaurant, on laisse environ 10 %.",
					"Dire « merci » en tendant l'argent signifie souvent « gardez la monnaie ».",
				),
				safety = listOf(
					"Pays sûr : précautions habituelles dans les gares et les lieux touristiques.",
					"Pharmacies : enseigne « Apteka ».",
					"L'eau du robinet est potable, mais beaucoup préfèrent l'eau en bouteille.",
				),
			),
			CountryInfo(
				code = "PT",
				name = "Portugal",
				aliases = listOf("Portuguese Republic", "República Portuguesa"),
				languages = "Portugais",
				currency = "Euro (€)",
				plugs = "Type F",
				emergency = "112",
				transportSummary = "Tram 28, métro, carte Viva Viagem",
				moneySummary = "Paiement, retraits, usages",
				safetySummary = "Pickpockets, pharmacies, eau",
				transport = listOf(
					"À Lisbonne, la carte rechargeable Viva Viagem (ou « navegante ») s'achète au métro et sert dans le métro, les bus, les trams et les funiculaires.",
					"Le tram 28 est souvent bondé : monte tôt le matin ou à son terminus.",
					"Les trains de banlieue relient Lisbonne à Sintra (depuis Rossio) et à Cascais (depuis Cais do Sodré).",
					"À Porto, la carte Andante sert dans le métro et les bus.",
				),
				money = listOf(
					"La carte est largement acceptée ; quelques petits cafés préfèrent les espèces.",
					"Préfère les distributeurs Multibanco des banques aux distributeurs indépendants, plus chers.",
					"Le pain, les olives ou le fromage servis en entrée sont facturés si tu y touches.",
					"Pourboire non obligatoire : on arrondit ou on laisse 5 à 10 % au restaurant.",
				),
				safety = listOf(
					"Pickpockets fréquents dans le tram 28 et les quartiers très touristiques (Baixa, Alfama).",
					"Pharmacies : croix verte ; la pharmacie de garde (« farmácia de serviço ») est affichée en vitrine.",
					"L'eau du robinet est potable.",
					"Les pavés sont glissants par temps de pluie : prévois des chaussures à bonne semelle.",
				),
				suitcaseItem = "Carte Viva Viagem à charger",
			),
			CountryInfo(
				code = "SE",
				name = "Suède",
				aliases = listOf("Sweden", "Sverige"),
				languages = "Suédois",
				currency = "Couronne (SEK)",
				plugs = "Type F",
				emergency = "112",
				transportSummary = "Métro, trains, application SL",
				moneySummary = "Carte partout, peu d'espèces",
				safetySummary = "Pharmacies, eau, numéros utiles",
				transport = listOf(
					"À Stockholm, métro, bus et trams s'utilisent avec l'application SL ou une carte bancaire sans contact.",
					"Les trains relient Stockholm, Göteborg et Malmö ; réserve à l'avance pour les meilleurs prix.",
				),
				money = listOf(
					"Beaucoup de commerces n'acceptent plus les espèces : la carte suffit.",
					"Pourboire facultatif : on arrondit au restaurant.",
					"Les boissons de plus de 3,5 % d'alcool ne se vendent qu'au Systembolaget.",
				),
				safety = listOf(
					"Pays sûr : précautions habituelles dans les lieux très fréquentés.",
					"Pharmacies : enseigne « Apotek ».",
					"L'eau du robinet est excellente.",
				),
			),
			CountryInfo(
				code = "TH",
				name = "Thaïlande",
				aliases = listOf("Thailand", "ประเทศไทย", "Prathet Thai"),
				languages = "Thaï",
				currency = "Baht (฿)",
				plugs = "Types A, B, C et O",
				emergency = "191 / 1669",
				adapter = "Adaptateur de prise universel",
				transportSummary = "BTS, MRT, VTC, bateaux",
				moneySummary = "Bahts, frais de retrait, pourboire",
				safetySummary = "Arnaques, eau, moustiques",
				transport = listOf(
					"À Bangkok, le BTS (Skytrain) et le MRT évitent les embouteillages.",
					"Les applications de VTC affichent le prix à l'avance ; dans un taxi, exige le compteur.",
					"Les bateaux express de la Chao Phraya desservent les sites du bord du fleuve.",
					"Tuk-tuk : fixe le prix avant de monter.",
				),
				money = listOf(
					"Les distributeurs facturent des frais fixes aux cartes étrangères : retire de plus grosses sommes en une fois.",
					"Les espèces sont indispensables sur les marchés et dans la rue.",
					"Pourboire non obligatoire : on laisse la petite monnaie ; certains restaurants ajoutent 10 % de service.",
				),
				safety = listOf(
					"Méfie-toi d'un inconnu qui annonce un site « fermé aujourd'hui » et propose une autre visite : arnaque classique.",
					"Bois de l'eau en bouteille.",
					"Protège-toi des moustiques : répulsif et vêtements longs le soir.",
					"Temples : épaules et genoux couverts, chaussures retirées.",
					"Urgences : police 191 ; ambulance 1669 ; police touristique 1155.",
				),
				suitcaseItem = "Répulsif anti-moustiques",
			),
			CountryInfo(
				code = "TN",
				name = "Tunisie",
				aliases = listOf("Tunisia", "تونس", "Tounes"),
				languages = "Arabe, français",
				currency = "Dinar (TND)",
				plugs = "Types C et E",
				emergency = "197 / 190",
				transportSummary = "Louages, trains, métro léger",
				moneySummary = "Dinars, espèces, marchandage",
				safetySummary = "Eau en bouteille, soleil, souks",
				transport = listOf(
					"Les louages (taxis collectifs) relient les villes : rapides et bon marché.",
					"À Tunis, le métro léger et le train TGM desservent La Goulette, Carthage et Sidi Bou Saïd.",
					"Les taxis jaunes ont un compteur : demande qu'il soit mis en marche.",
				),
				money = listOf(
					"Le dinar s'obtient sur place : change à l'arrivée et garde les reçus pour reconvertir le reste au départ.",
					"Les espèces sont indispensables dans les souks et les petits commerces.",
					"Le marchandage est d'usage dans les souks ; au restaurant, on laisse environ 10 %.",
				),
				safety = listOf(
					"Bois de l'eau en bouteille.",
					"Soleil fort : chapeau, crème et eau.",
					"Méfie-toi des rabatteurs dans les souks et sur les sites touristiques.",
					"Urgences : police 197 ; SAMU 190 ; protection civile 198.",
				),
			),
			CountryInfo(
				code = "TR",
				name = "Turquie",
				aliases = listOf("Turkey", "Türkiye", "Turkiye"),
				languages = "Turc",
				currency = "Livre (TRY)",
				plugs = "Type F",
				emergency = "112",
				transportSummary = "Istanbulkart, métro, ferries",
				moneySummary = "Livres turques, bazars, pourboire",
				safetySummary = "Arnaques, eau en bouteille",
				transport = listOf(
					"À Istanbul, la carte rechargeable Istanbulkart sert dans le métro, le tram, les bus et les ferries.",
					"Les ferries sur le Bosphore sont bon marché et offrent une belle balade.",
					"Taxis : exige le compteur ou utilise une application.",
				),
				money = listOf(
					"Paie en livres turques : refuse les prix en euros et la conversion proposée par le terminal.",
					"Au restaurant, on laisse 5 à 10 %.",
					"Le marchandage est d'usage dans les bazars.",
				),
				safety = listOf(
					"À Istanbul, méfie-toi des inconnus sympathiques qui proposent un verre : l'addition peut être exorbitante.",
					"Bois de l'eau en bouteille.",
					"Pharmacies : « Eczane » ; la pharmacie de garde (« nöbetçi eczane ») est affichée en vitrine.",
					"Mosquées : épaules et genoux couverts, foulard pour les femmes, chaussures retirées.",
				),
			),
			CountryInfo(
				code = "US",
				name = "États-Unis",
				aliases = listOf("United States", "United States of America", "USA", "Amérique", "America"),
				languages = "Anglais",
				currency = "Dollar ($)",
				plugs = "Types A et B",
				emergency = "911",
				adapter = "Adaptateur de prise type A/B",
				transportSummary = "Métro, VTC, voiture",
				moneySummary = "Pourboire 15–20 %, taxes en plus",
				safetySummary = "Soins chers, quartiers, eau",
				transport = listOf(
					"Entrée : autorisation ESTA à demander en ligne avant le départ, uniquement sur le site officiel.",
					"À New York, paie le métro et le bus par carte sans contact.",
					"Hors des grandes villes, la voiture est souvent indispensable.",
					"Les applications de VTC fonctionnent presque partout.",
				),
				money = listOf(
					"Les prix affichés sont hors taxes : la taxe locale s'ajoute en caisse.",
					"Pourboire attendu : 15 à 20 % au restaurant, un peu aussi au bar et dans les taxis.",
					"La carte bancaire est acceptée presque partout.",
				),
				safety = listOf(
					"Les soins sont très chers : une assurance voyage couvrant les frais médicaux est indispensable.",
					"Renseigne-toi sur les quartiers à éviter la nuit.",
					"Pharmacies souvent ouvertes tard, parfois jour et nuit.",
					"L'eau du robinet est généralement potable. Courant de 120 V : vérifie que tes chargeurs acceptent 100–240 V.",
				),
				suitcaseItem = "Autorisation ESTA validée",
			),
		)

		/** Pays par code ISO. */
		private val kByCode: Map<String, CountryInfo> by lazy { kAll.associateBy { it.code } }

		/** Pays par nom normalisé (nom français et autres noms). */
		private val kByName: Map<String, CountryInfo> by lazy {
			buildMap {
				kAll.forEach { vCountry ->
					(listOf(vCountry.name) + vCountry.aliases).forEach { vName -> put(normalize(vName), vCountry) }
				}
			}
		}

		/**
		 * Pays du code ISO [inCode] (insensible à la casse), ou null s'il n'est pas décrit.
		 */
		fun forCode(inCode: String): CountryInfo? = kByCode[inCode.trim().uppercase()]

		/**
		 * Pays nommé [inName] (français, anglais ou langue locale, sans tenir compte des accents ni de la
		 * casse), ou null s'il n'est pas décrit.
		 */
		fun forName(inName: String): CountryInfo? {
			val vKey = normalize(inName)
			return if (vKey.isEmpty()) null else kByName[vKey]
		}

		/**
		 * Pays d'un voyage : par code ISO [inCode], sinon par nom [inName], sinon les informations génériques.
		 */
		fun find(
			inCode: String,
			inName: String = "",
		): CountryInfo = forCode(inCode) ?: forName(inName) ?: kUnknown

		/**
		 * Nom [inName] réduit à ses lettres et chiffres, en minuscules et sans accents.
		 */
		private fun normalize(inName: String): String {
			val vDecomposed = Normalizer.normalize(inName.trim().lowercase(), Normalizer.Form.NFD)
			return vDecomposed.replace(Regex("\\p{M}+"), "").filter { it.isLetterOrDigit() }
		}
	}
}
