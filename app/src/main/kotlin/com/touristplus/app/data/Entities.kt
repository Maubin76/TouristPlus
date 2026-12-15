package com.touristplus.app.data

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** Accent de destination par défaut : jaune tram (ARGB 0xFFF4C430). */
const val kDefaultAccent: Long = 0xFFF4C430

/**
 * Durée d'un voyage, choisie à la création : elle fixe la date de fin proposée et les conseils pratiques.
 */
enum class TripKind {
	/** Visite d'une journée. */
	DAY,

	/** Week-end (deux jours). */
	WEEKEND,

	/** Vacances (plusieurs jours). */
	VACATION,
}

/**
 * Type de séjour déduit du nombre de jours : 1 jour = journée, 2 ou 3 jours = week-end, 4 et plus = vacances.
 */
fun kindFor(inDayCount: Int): TripKind = when {
	inDayCount <= 1 -> TripKind.DAY
	inDayCount <= 3 -> TripKind.WEEKEND
	else -> TripKind.VACATION
}

/**
 * Moyen de transport pour rejoindre un lieu depuis l'étape précédente.
 */
enum class TravelMode {
	/** À pied (parcours plein sur la carte). */
	WALK,

	/** En tram. */
	TRAM,

	/** En métro. */
	METRO,

	/** En bus. */
	BUS,

	/** En train. */
	TRAIN,

	/** En voiture ou en taxi. */
	CAR,

	/** À vélo. */
	BIKE,
}

/**
 * Catégorie d'un lieu, qui donne son icône sur la frise et sur la carte.
 */
enum class PlaceCategory {
	/** Musée, exposition. */
	MUSEUM,

	/** Monument, site historique. */
	MONUMENT,

	/** Église, cathédrale, temple. */
	WORSHIP,

	/** Parc, jardin. */
	PARK,

	/** Point de vue, panorama. */
	VIEWPOINT,

	/** Restaurant. */
	RESTAURANT,

	/** Café, pause. */
	CAFE,

	/** Boutiques, marché. */
	SHOPPING,

	/** Spectacle, concert. */
	SHOW,

	/** Hébergement. */
	HOTEL,

	/** Gare, aéroport, station. */
	TRANSPORT,

	/** Autre lieu. */
	OTHER,
}

/**
 * Thème d'un conseil pratique.
 */
enum class TipCategory {
	/** Papiers, réservations. */
	DOCUMENTS,

	/** Argent, paiement. */
	MONEY,

	/** Transports. */
	TRANSPORT,

	/** Santé. */
	HEALTH,

	/** Sécurité. */
	SAFETY,

	/** Bagages. */
	LUGGAGE,

	/** Culture et usages locaux. */
	CULTURE,

	/** Autre conseil. */
	OTHER,
}

/**
 * Voyage : visite d'une ville sur une ou plusieurs journées.
 *
 * @property id identifiant (0 avant l'enregistrement).
 * @property name nom du voyage.
 * @property city ville visitée.
 * @property kind type de séjour, déduit des dates (voir [kindFor]).
 * @property startEpochDay premier jour (jours depuis le 1er janvier 1970).
 * @property endEpochDay dernier jour, inclus.
 * @property centerLatitude latitude du centre de la ville, trouvée à la première ouverture de la carte, ou null.
 * @property centerLongitude longitude du centre de la ville, ou null.
 * @property country pays de la ville (« Portugal »), ou texte vide s'il est inconnu.
 * @property countryCode code ISO 3166-1 alpha-2 du pays (« PT »), ou texte vide : il choisit les conseils pratiques.
 * @property accentColor couleur d'accent de la destination (ARGB), jaune tram par défaut.
 * @property photoFileName photo du voyage copiée dans le stockage privé, ou null pour l'illustration par défaut.
 * @property homeAddress adresse du logement (point de départ et d'arrivée des parcours), ou texte vide.
 * @property homeLatitude latitude du logement, ou null.
 * @property homeLongitude longitude du logement, ou null.
 */
@Entity(tableName = "trips")
data class Trip(
	@PrimaryKey(autoGenerate = true) val id: Long = 0,
	val name: String,
	val city: String,
	val kind: TripKind,
	val startEpochDay: Long,
	val endEpochDay: Long,
	val centerLatitude: Double? = null,
	val centerLongitude: Double? = null,
	@ColumnInfo(defaultValue = "") val country: String = "",
	@ColumnInfo(defaultValue = "") val countryCode: String = "",
	@ColumnInfo(defaultValue = "4294231088") val accentColor: Long = kDefaultAccent,
	val photoFileName: String? = null,
	@ColumnInfo(defaultValue = "") val homeAddress: String = "",
	val homeLatitude: Double? = null,
	val homeLongitude: Double? = null,
) {
	/** Nombre de jours du voyage (au moins un). */
	val dayCount: Int
		get() = (endEpochDay - startEpochDay + 1).coerceAtLeast(1).toInt()
}

/**
 * Voyage, nombre de ses lieux et de ses pièces jointes, pour la liste des voyages.
 *
 * @property trip voyage.
 * @property placeCount nombre de lieux prévus.
 * @property attachmentCount nombre de billets et documents joints.
 */
data class TripOverview(
	@Embedded val trip: Trip,
	val placeCount: Int,
	val attachmentCount: Int,
)

/**
 * Point d'intérêt d'un voyage, placé sur la frise (jour, heure) et sur la carte (position).
 *
 * @property id identifiant (0 avant l'enregistrement).
 * @property tripId voyage du lieu.
 * @property name nom du lieu.
 * @property category catégorie.
 * @property address adresse, ou texte vide.
 * @property latitude latitude, ou null si le lieu n'est pas placé sur la carte.
 * @property longitude longitude, ou null.
 * @property dayIndex jour de la visite, à partir de 0.
 * @property startMinutes heure d'arrivée en minutes depuis minuit, ou null si elle n'est pas fixée.
 * @property durationMinutes durée de la visite.
 * @property ticketNeeded vrai si le lieu demande un billet.
 * @property notes notes libres (pense-bête personnel : horaires, tarifs…).
 * @property sortOrder ordre des lieux sans heure dans la journée.
 * @property travelMode moyen de transport pour venir de l'étape précédente.
 * @property description présentation du lieu, plus détaillée que son nom, ou texte vide.
 */
@Entity(
	tableName = "places",
	foreignKeys = [ForeignKey(entity = Trip::class, parentColumns = ["id"], childColumns = ["tripId"], onDelete = ForeignKey.CASCADE)],
	indices = [Index("tripId")],
)
data class Place(
	@PrimaryKey(autoGenerate = true) val id: Long = 0,
	val tripId: Long,
	val name: String,
	val category: PlaceCategory = PlaceCategory.OTHER,
	val address: String = "",
	val latitude: Double? = null,
	val longitude: Double? = null,
	val dayIndex: Int = 0,
	val startMinutes: Int? = null,
	val durationMinutes: Int = 60,
	val ticketNeeded: Boolean = false,
	val notes: String = "",
	val sortOrder: Int = 0,
	@ColumnInfo(defaultValue = "WALK") val travelMode: TravelMode = TravelMode.WALK,
	@ColumnInfo(defaultValue = "") val description: String = "",
) {
	/** Vrai si le lieu est placé sur la carte. */
	val located: Boolean
		get() = latitude != null && longitude != null
}

/**
 * Pièce jointe d'un lieu (billet, réservation, plan), copiée dans le stockage privé de l'application
 * pour rester consultable sans connexion.
 *
 * @property id identifiant (0 avant l'enregistrement).
 * @property placeId lieu de la pièce jointe.
 * @property name nom affiché (nom du fichier d'origine).
 * @property mimeType type du fichier (application/pdf, image/…).
 * @property fileName nom du fichier copié dans le dossier des pièces jointes.
 * @property sizeBytes taille du fichier.
 * @property title titre affiché (« Billet d'entrée · 2 adultes »), ou texte vide pour le nom du fichier.
 * @property isTicket vrai pour un billet (talon perforé, bouton « Afficher le billet »).
 * @property pageCount nombre de pages d'un PDF, 0 pour une image.
 */
@Entity(
	tableName = "attachments",
	foreignKeys = [ForeignKey(entity = Place::class, parentColumns = ["id"], childColumns = ["placeId"], onDelete = ForeignKey.CASCADE)],
	indices = [Index("placeId")],
)
data class Attachment(
	@PrimaryKey(autoGenerate = true) val id: Long = 0,
	val placeId: Long,
	val name: String,
	val mimeType: String,
	val fileName: String,
	val sizeBytes: Long,
	@ColumnInfo(defaultValue = "") val title: String = "",
	@ColumnInfo(defaultValue = "0") val isTicket: Boolean = false,
	@ColumnInfo(defaultValue = "0") val pageCount: Int = 0,
) {
	/** Vrai pour un document PDF. */
	val isPdf: Boolean
		get() = mimeType == "application/pdf"

	/** Vrai pour une image. */
	val isImage: Boolean
		get() = mimeType.startsWith("image/")

	/** Titre affiché : le titre saisi, sinon le nom du fichier sans extension. */
	val displayTitle: String
		get() = title.ifBlank { name.substringBeforeLast('.') }
}

/**
 * Conseil pratique d'un voyage, à cocher une fois traité.
 *
 * @property id identifiant (0 avant l'enregistrement).
 * @property tripId voyage du conseil.
 * @property category thème.
 * @property title intitulé.
 * @property detail précision, ou texte vide.
 * @property done vrai une fois le conseil traité.
 * @property sortOrder ordre dans son thème.
 */
@Entity(
	tableName = "tips",
	foreignKeys = [ForeignKey(entity = Trip::class, parentColumns = ["id"], childColumns = ["tripId"], onDelete = ForeignKey.CASCADE)],
	indices = [Index("tripId")],
)
data class Tip(
	@PrimaryKey(autoGenerate = true) val id: Long = 0,
	val tripId: Long,
	val category: TipCategory,
	val title: String,
	val detail: String = "",
	val done: Boolean = false,
	val sortOrder: Int = 0,
)
