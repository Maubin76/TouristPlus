package com.touristplus.app.domain

import com.touristplus.app.data.Place
import com.touristplus.app.data.PlaceCategory
import com.touristplus.app.data.Tip
import com.touristplus.app.data.TipCategory
import com.touristplus.app.data.TravelMode
import com.touristplus.app.data.Trip
import com.touristplus.app.data.kindFor
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import java.text.Normalizer
import java.time.LocalDate
import java.time.format.DateTimeParseException

/**
 * Pièce jointe d'une étape importée, à télécharger ([url]) ou à décoder ([base64]).
 *
 * @property title titre affiché.
 * @property isTicket vrai pour un billet.
 * @property url adresse du fichier à télécharger, ou null.
 * @property base64 contenu du fichier encodé en base64, ou null.
 * @property mimeType type du fichier, ou null pour le déduire.
 * @property fileName nom du fichier, ou null pour le déduire.
 */
data class ImportedAttachment(
	val title: String,
	val isTicket: Boolean,
	val url: String?,
	val base64: String?,
	val mimeType: String?,
	val fileName: String?,
)

/**
 * Étape importée (pas encore rattachée à un voyage) et ses pièces jointes.
 *
 * @property place étape, avec un tripId à 0.
 * @property attachments pièces jointes à créer.
 */
data class ImportedPlace(
	val place: Place,
	val attachments: List<ImportedAttachment>,
)

/**
 * Voyage importé, prêt à être enregistré.
 *
 * @property trip voyage (identifiant 0).
 * @property accent couleur d'accent donnée (ARGB), ou null pour celle de la ville.
 * @property places étapes, dans l'ordre du fichier.
 * @property tips éléments de la valise, ou null pour la valise proposée par défaut.
 */
data class ImportedTrip(
	val trip: Trip,
	val accent: Long?,
	val places: List<ImportedPlace>,
	val tips: List<Tip>?,
) {
	/** Nombre total de pièces jointes. */
	val attachmentCount: Int
		get() = places.sumOf { it.attachments.size }
}

/**
 * Remarque sur un fichier importé : emplacement dans le JSON (« etapes[2].heure ») et message.
 *
 * @property path chemin du champ concerné.
 * @property message explication en français.
 */
data class ImportIssue(
	val path: String,
	val message: String,
) {
	/** Texte affiché : « etapes[2].heure : … ». */
	override fun toString(): String = if (path.isEmpty()) message else "$path : $message"
}

/**
 * Résultat de la lecture d'un fichier : le voyage s'il est valide, les erreurs bloquantes et les avertissements.
 *
 * @property trip voyage lu, ou null en cas d'erreur.
 * @property errors erreurs qui empêchent l'import.
 * @property warnings remarques qui n'empêchent pas l'import (valeur inconnue remplacée, champ ignoré).
 */
data class ImportResult(
	val trip: ImportedTrip?,
	val errors: List<ImportIssue>,
	val warnings: List<ImportIssue>,
)

/**
 * Format JSON d'import d'un voyage TouristPlus, version 1 (référence : docs/format-import-voyage.md).
 * Les clés sont en français, sans accents ; les valeurs de catégorie et de transport acceptent aussi les
 * accents, les majuscules et les espaces (« Point de vue », « à pied »).
 */
object TripJson {
	/** Valeur obligatoire du champ « format ». */
	const val kFormat = "touristplus-voyage"

	/** Version du format lue par cette version de l'application. */
	const val kVersion = 1

	/** Durée maximale d'un voyage, en jours. */
	const val kMaxDays = 60

	/** Durée d'étape par défaut, en minutes. */
	private const val kDefaultDuration = 60

	/** Valeurs JSON des catégories de lieu. */
	val kCategories: Map<String, PlaceCategory> = linkedMapOf(
		"musee" to PlaceCategory.MUSEUM,
		"monument" to PlaceCategory.MONUMENT,
		"culte" to PlaceCategory.WORSHIP,
		"parc" to PlaceCategory.PARK,
		"point_de_vue" to PlaceCategory.VIEWPOINT,
		"restaurant" to PlaceCategory.RESTAURANT,
		"cafe" to PlaceCategory.CAFE,
		"shopping" to PlaceCategory.SHOPPING,
		"spectacle" to PlaceCategory.SHOW,
		"hebergement" to PlaceCategory.HOTEL,
		"transport" to PlaceCategory.TRANSPORT,
		"autre" to PlaceCategory.OTHER,
	)

	/** Valeurs JSON des moyens de transport. */
	val kTransports: Map<String, TravelMode> = linkedMapOf(
		"a_pied" to TravelMode.WALK,
		"tram" to TravelMode.TRAM,
		"metro" to TravelMode.METRO,
		"bus" to TravelMode.BUS,
		"train" to TravelMode.TRAIN,
		"voiture" to TravelMode.CAR,
		"velo" to TravelMode.BIKE,
	)

	/** Lecteur JSON strict : la norme JSON, sans commentaires ni virgules finales. */
	private val kJson = Json { isLenient = false }

	/**
	 * Lit le texte [inText] au format TouristPlus.
	 */
	fun parse(inText: String): ImportResult {
		val vReader = Reader()
		val vRoot = runCatching { kJson.parseToJsonElement(inText.trim().removePrefix("\uFEFF")) }.getOrElse { vError ->
			return ImportResult(null, listOf(ImportIssue("", "JSON illisible (${vError.message?.lineSequence()?.firstOrNull()?.take(120) ?: "syntaxe incorrecte"})")), emptyList())
		}
		val vTrip = vReader.root(vRoot)
		return ImportResult(vTrip?.takeIf { vReader.errors.isEmpty() }, vReader.errors, vReader.warnings)
	}

	/**
	 * Valeur normalisée d'une énumération : minuscules, sans accents, espaces et tirets remplacés par « _ ».
	 */
	fun normalize(inValue: String): String =
		Normalizer.normalize(inValue.trim().lowercase(), Normalizer.Form.NFD)
			.replace(Regex("\\p{M}+"), "")
			.replace(Regex("[\\s'’-]+"), "_")

	/**
	 * Lecture d'un document, qui accumule erreurs et avertissements.
	 */
	private class Reader {
		/** Erreurs bloquantes. */
		val errors = mutableListOf<ImportIssue>()

		/** Avertissements. */
		val warnings = mutableListOf<ImportIssue>()

		/**
		 * Signale l'erreur [inMessage] sur [inPath].
		 */
		fun error(inPath: String, inMessage: String) {
			errors += ImportIssue(inPath, inMessage)
		}

		/**
		 * Signale l'avertissement [inMessage] sur [inPath].
		 */
		fun warn(inPath: String, inMessage: String) {
			warnings += ImportIssue(inPath, inMessage)
		}

		/**
		 * Lit le document entier.
		 */
		fun root(inRoot: JsonElement): ImportedTrip? {
			val vRoot = inRoot as? JsonObject ?: run {
				error("", "le document doit être un objet JSON { … }")
				return null
			}
			val vFormat = string(vRoot, "format", "format")
			if (vFormat == null) {
				error("format", "champ obligatoire, valeur attendue « $kFormat »")
			} else if (vFormat != kFormat) {
				error("format", "valeur attendue « $kFormat »")
			}
			val vVersion = int(vRoot, "version", "version")
			if (vVersion == null) {
				error("version", "champ obligatoire, valeur attendue $kVersion")
			} else if (vVersion != kVersion) {
				error("version", "version $vVersion non prise en charge (cette application lit la version $kVersion)")
			}
			val vTripObject = obj(vRoot, "voyage", "voyage", inRequired = true) ?: return null
			val vTrip = trip(vTripObject) ?: return null
			val vPlaces = array(vRoot, "etapes", "etapes")?.mapIndexedNotNull { vIndex, vElement -> place(vElement, "etapes[$vIndex]", vTrip.first, vIndex) }.orEmpty()
			val vTips = array(vRoot, "valise", "valise")?.mapIndexedNotNull { vIndex, vElement -> tip(vElement, "valise[$vIndex]", vIndex) }
			unknownKeys(vRoot, "", setOf("format", "version", "voyage", "etapes", "valise"))
			return ImportedTrip(vTrip.first, vTrip.second, vPlaces, vTips)
		}

		/**
		 * Lit l'objet « voyage » : le voyage et sa couleur d'accent éventuelle.
		 */
		fun trip(inObject: JsonObject): Pair<Trip, Long?>? {
			val vCity = string(inObject, "ville", "voyage.ville")?.trim()
			if (vCity.isNullOrEmpty()) error("voyage.ville", "champ obligatoire (nom de la ville)")
			val vStart = date(inObject, "debut", "voyage.debut", inRequired = true)
			val vEnd = date(inObject, "fin", "voyage.fin", inRequired = false) ?: vStart
			if (vStart != null && vEnd != null) {
				if (vEnd < vStart) error("voyage.fin", "la fin doit être le même jour que le début ou après")
				if (vEnd - vStart + 1 > kMaxDays) error("voyage.fin", "un voyage dure au plus $kMaxDays jours")
			}
			val vCenter = obj(inObject, "centre", "voyage.centre")?.let { position(it, "voyage.centre", inRequired = true) }
			val vHome = obj(inObject, "logement", "voyage.logement")
			val vHomePosition = vHome?.let { position(it, "voyage.logement", inRequired = false) }
			val vAccent = string(inObject, "accent", "voyage.accent")?.let { vText ->
				val vHex = vText.trim().removePrefix("#")
				vHex.takeIf { it.length == 6 && it.all { vChar -> vChar.isDigit() || vChar.lowercaseChar() in 'a'..'f' } }
					?.let { 0xFF000000L or it.toLong(16) }
					?: run {
						warn("voyage.accent", "couleur attendue au format #RRVVBB : accent de la ville utilisé")
						null
					}
			}
			val vCountryCode = string(inObject, "codePays", "voyage.codePays")?.trim()?.uppercase().orEmpty()
			if (vCountryCode.isNotEmpty() && !Regex("[A-Z]{2}").matches(vCountryCode)) {
				error("voyage.codePays", "code pays à deux lettres attendu (ISO 3166-1, ex. « PT »)")
			}
			unknownKeys(inObject, "voyage", setOf("nom", "ville", "pays", "codePays", "debut", "fin", "accent", "centre", "logement"))
			vHome?.let { unknownKeys(it, "voyage.logement", setOf("adresse", "latitude", "longitude")) }
			if (vCity.isNullOrEmpty() || vStart == null || vEnd == null) return null
			val vDays = (vEnd - vStart + 1).toInt()
			val vTrip = Trip(
				name = string(inObject, "nom", "voyage.nom")?.trim()?.takeIf { it.isNotEmpty() } ?: vCity,
				city = vCity,
				kind = kindFor(vDays),
				startEpochDay = vStart,
				endEpochDay = vEnd,
				centerLatitude = vCenter?.first,
				centerLongitude = vCenter?.second,
				country = string(inObject, "pays", "voyage.pays")?.trim().orEmpty(),
				countryCode = vCountryCode,
				homeAddress = vHome?.let { string(it, "adresse", "voyage.logement.adresse") }?.trim().orEmpty(),
				homeLatitude = vHomePosition?.first,
				homeLongitude = vHomePosition?.second,
			)
			return vTrip to vAccent
		}

		/**
		 * Lit l'étape [inElement] (position [inIndex] dans la liste) du voyage [inTrip].
		 */
		fun place(inElement: JsonElement, inPath: String, inTrip: Trip, inIndex: Int): ImportedPlace? {
			val vObject = inElement as? JsonObject ?: run {
				error(inPath, "une étape doit être un objet { … }")
				return null
			}
			val vName = string(vObject, "nom", "$inPath.nom")?.trim()
			if (vName.isNullOrEmpty()) error("$inPath.nom", "champ obligatoire (nom du lieu)")
			val vDay = day(vObject, inPath, inTrip)
			val vTime = string(vObject, "heure", "$inPath.heure")?.let { vText ->
				val vMatch = Regex("^(\\d{1,2})[:h](\\d{2})$").matchEntire(vText.trim())
				val vMinutes = vMatch?.let { it.groupValues[1].toInt() * 60 + it.groupValues[2].toInt() }
				if (vMatch == null || vMatch.groupValues[1].toInt() > 23 || vMatch.groupValues[2].toInt() > 59) {
					error("$inPath.heure", "heure attendue au format HH:MM (ex. « 09:30 »)")
					null
				} else {
					vMinutes
				}
			}
			val vDuration = when (val vValue = vObject["duree"]) {
				null, JsonNull -> kDefaultDuration
				else -> (vValue as? JsonPrimitive)?.takeIf { !it.isString }?.intOrNull?.takeIf { it in 5..1440 } ?: run {
					error("$inPath.duree", "durée attendue en minutes, nombre entier entre 5 et 1440")
					kDefaultDuration
				}
			}
			val vCategory = enumValue(vObject, "categorie", "$inPath.categorie", kCategories, PlaceCategory.OTHER)
			val vMode = enumValue(vObject, "transport", "$inPath.transport", kTransports, TravelMode.WALK)
			val vPosition = position(vObject, inPath, inRequired = false)
			val vTicket = bool(vObject, "billetNecessaire", "$inPath.billetNecessaire") ?: false
			val vAttachments = array(vObject, "piecesJointes", "$inPath.piecesJointes")
				?.mapIndexedNotNull { vIndex, vItem -> attachment(vItem, "$inPath.piecesJointes[$vIndex]") }
				.orEmpty()
			unknownKeys(
				vObject,
				inPath,
				setOf("nom", "description", "jour", "date", "heure", "duree", "categorie", "transport", "adresse", "latitude", "longitude", "billetNecessaire", "notes", "piecesJointes"),
			)
			if (vName.isNullOrEmpty()) return null
			val vPlace = Place(
				tripId = 0,
				name = vName,
				category = vCategory,
				address = string(vObject, "adresse", "$inPath.adresse")?.trim().orEmpty(),
				latitude = vPosition?.first,
				longitude = vPosition?.second,
				dayIndex = vDay,
				startMinutes = vTime,
				durationMinutes = vDuration,
				ticketNeeded = vTicket || vAttachments.any { it.isTicket },
				notes = string(vObject, "notes", "$inPath.notes").orEmpty(),
				sortOrder = inIndex,
				travelMode = vMode,
				description = string(vObject, "description", "$inPath.description")?.trim().orEmpty(),
			)
			return ImportedPlace(vPlace, vAttachments)
		}

		/**
		 * Jour de l'étape (à partir de 0) : « date » si elle est donnée, sinon « jour » (1 = premier jour).
		 */
		fun day(inObject: JsonObject, inPath: String, inTrip: Trip): Int {
			val vDate = date(inObject, "date", "$inPath.date", inRequired = false)
			if (vDate != null) {
				if (vDate !in inTrip.startEpochDay..inTrip.endEpochDay) {
					error("$inPath.date", "la date doit être comprise dans le voyage")
					return 0
				}
				return (vDate - inTrip.startEpochDay).toInt()
			}
			val vDay = int(inObject, "jour", "$inPath.jour") ?: return 0
			if (vDay !in 1..inTrip.dayCount) {
				error("$inPath.jour", "jour attendu entre 1 et ${inTrip.dayCount} (1 = premier jour du voyage)")
				return 0
			}
			return vDay - 1
		}

		/**
		 * Lit la pièce jointe [inElement].
		 */
		fun attachment(inElement: JsonElement, inPath: String): ImportedAttachment? {
			val vObject = inElement as? JsonObject ?: run {
				error(inPath, "une pièce jointe doit être un objet { … }")
				return null
			}
			val vUrl = string(vObject, "url", "$inPath.url")?.trim()?.takeIf { it.isNotEmpty() }
			val vBase64 = string(vObject, "contenuBase64", "$inPath.contenuBase64")?.trim()?.takeIf { it.isNotEmpty() }
			if (vUrl == null && vBase64 == null) {
				error(inPath, "« url » ou « contenuBase64 » obligatoire")
			}
			if (vUrl != null && !(vUrl.startsWith("https://") || vUrl.startsWith("http://"))) {
				error("$inPath.url", "adresse web attendue (https://…)")
			}
			unknownKeys(vObject, inPath, setOf("titre", "billet", "url", "contenuBase64", "type", "nomFichier"))
			if (vUrl == null && vBase64 == null) return null
			return ImportedAttachment(
				title = string(vObject, "titre", "$inPath.titre")?.trim().orEmpty(),
				isTicket = bool(vObject, "billet", "$inPath.billet") ?: false,
				url = vUrl,
				base64 = vBase64,
				mimeType = string(vObject, "type", "$inPath.type")?.trim()?.takeIf { it.isNotEmpty() },
				fileName = string(vObject, "nomFichier", "$inPath.nomFichier")?.trim()?.takeIf { it.isNotEmpty() },
			)
		}

		/**
		 * Lit l'élément de valise [inElement] : un texte, ou un objet { libelle, fait, detail }.
		 */
		fun tip(inElement: JsonElement, inPath: String, inIndex: Int): Tip? {
			if (inElement is JsonPrimitive && inElement.isString) {
				val vTitle = inElement.content.trim()
				if (vTitle.isEmpty()) {
					error(inPath, "libellé vide")
					return null
				}
				return Tip(tripId = 0, category = TipCategory.OTHER, title = vTitle, sortOrder = inIndex)
			}
			val vObject = inElement as? JsonObject ?: run {
				error(inPath, "un élément de valise doit être un texte ou un objet { \"libelle\": … }")
				return null
			}
			val vTitle = string(vObject, "libelle", "$inPath.libelle")?.trim()
			if (vTitle.isNullOrEmpty()) {
				error("$inPath.libelle", "champ obligatoire")
				return null
			}
			unknownKeys(vObject, inPath, setOf("libelle", "fait", "detail"))
			return Tip(
				tripId = 0,
				category = TipCategory.OTHER,
				title = vTitle,
				detail = string(vObject, "detail", "$inPath.detail")?.trim().orEmpty(),
				done = bool(vObject, "fait", "$inPath.fait") ?: false,
				sortOrder = inIndex,
			)
		}

		/**
		 * Position (« latitude », « longitude ») de [inObject] : les deux ou aucune.
		 */
		fun position(inObject: JsonObject, inPath: String, inRequired: Boolean): Pair<Double, Double>? {
			val vPrefix = if (inPath.isEmpty()) "" else "$inPath."
			val vLatitude = double(inObject, "latitude", "${vPrefix}latitude")
			val vLongitude = double(inObject, "longitude", "${vPrefix}longitude")
			if (vLatitude == null && vLongitude == null) {
				if (inRequired) error(inPath, "« latitude » et « longitude » obligatoires")
				return null
			}
			if (vLatitude == null || vLongitude == null) {
				error(inPath, "« latitude » et « longitude » vont ensemble")
				return null
			}
			if (vLatitude !in -90.0..90.0) error("${vPrefix}latitude", "valeur attendue entre -90 et 90")
			if (vLongitude !in -180.0..180.0) error("${vPrefix}longitude", "valeur attendue entre -180 et 180")
			return vLatitude to vLongitude
		}

		/**
		 * Valeur d'énumération [inKey] lue dans [inValues], ou [inDefault] (avec un avertissement si elle est inconnue).
		 */
		fun <T> enumValue(inObject: JsonObject, inKey: String, inPath: String, inValues: Map<String, T>, inDefault: T): T {
			val vText = string(inObject, inKey, inPath) ?: return inDefault
			return inValues[normalize(vText)] ?: run {
				warn(inPath, "valeur « $vText » inconnue, « ${inValues.entries.first { it.value == inDefault }.key} » utilisée (valeurs : ${inValues.keys.joinToString(", ")})")
				inDefault
			}
		}

		/**
		 * Date [inKey] au format AAAA-MM-JJ, en jours depuis le 1er janvier 1970.
		 */
		fun date(inObject: JsonObject, inKey: String, inPath: String, inRequired: Boolean): Long? {
			val vText = string(inObject, inKey, inPath)
			if (vText == null) {
				if (inRequired) error(inPath, "champ obligatoire, date au format AAAA-MM-JJ")
				return null
			}
			return try {
				LocalDate.parse(vText.trim()).toEpochDay()
			} catch (vError: DateTimeParseException) {
				error(inPath, "date attendue au format AAAA-MM-JJ (ex. « 2027-03-12 »)")
				null
			}
		}

		/**
		 * Objet [inKey], ou null s'il est absent (erreur s'il est obligatoire ou d'un autre type).
		 */
		fun obj(inObject: JsonObject, inKey: String, inPath: String, inRequired: Boolean = false): JsonObject? = when (val vValue = inObject[inKey]) {
			null, JsonNull -> {
				if (inRequired) error(inPath, "objet obligatoire")
				null
			}
			is JsonObject -> vValue
			else -> {
				error(inPath, "objet { … } attendu")
				null
			}
		}

		/**
		 * Tableau [inKey], ou null s'il est absent (erreur s'il est d'un autre type).
		 */
		fun array(inObject: JsonObject, inKey: String, inPath: String): JsonArray? = when (val vValue = inObject[inKey]) {
			null, JsonNull -> null
			is JsonArray -> vValue
			else -> {
				error(inPath, "tableau [ … ] attendu")
				null
			}
		}

		/**
		 * Texte [inKey], ou null s'il est absent (erreur s'il est d'un autre type).
		 */
		fun string(inObject: JsonObject, inKey: String, inPath: String): String? = when (val vValue = inObject[inKey]) {
			null, JsonNull -> null
			is JsonPrimitive -> if (vValue.isString) vValue.content else {
				error(inPath, "texte entre guillemets attendu")
				null
			}
			else -> {
				error(inPath, "texte entre guillemets attendu")
				null
			}
		}

		/**
		 * Nombre entier [inKey], ou null s'il est absent (erreur s'il est d'un autre type).
		 */
		fun int(inObject: JsonObject, inKey: String, inPath: String): Int? = when (val vValue = inObject[inKey]) {
			null, JsonNull -> null
			is JsonPrimitive -> vValue.takeIf { !it.isString }?.intOrNull ?: run {
				error(inPath, "nombre entier attendu")
				null
			}
			else -> {
				error(inPath, "nombre entier attendu")
				null
			}
		}

		/**
		 * Nombre [inKey], ou null s'il est absent (erreur s'il est d'un autre type).
		 */
		fun double(inObject: JsonObject, inKey: String, inPath: String): Double? = when (val vValue = inObject[inKey]) {
			null, JsonNull -> null
			is JsonPrimitive -> vValue.takeIf { !it.isString }?.doubleOrNull ?: run {
				error(inPath, "nombre attendu (ex. 38.7223)")
				null
			}
			else -> {
				error(inPath, "nombre attendu (ex. 38.7223)")
				null
			}
		}

		/**
		 * Booléen [inKey], ou null s'il est absent (erreur s'il est d'un autre type).
		 */
		fun bool(inObject: JsonObject, inKey: String, inPath: String): Boolean? = when (val vValue = inObject[inKey]) {
			null, JsonNull -> null
			is JsonPrimitive -> vValue.takeIf { !it.isString }?.booleanOrNull ?: run {
				error(inPath, "true ou false attendu")
				null
			}
			else -> {
				error(inPath, "true ou false attendu")
				null
			}
		}

		/**
		 * Signale les clés de [inObject] absentes de [inKnown] (fautes de frappe probables).
		 */
		fun unknownKeys(inObject: JsonObject, inPath: String, inKnown: Set<String>) {
			inObject.keys.filter { it !in inKnown }.forEach { vKey ->
				warn(if (inPath.isEmpty()) vKey else "$inPath.$vKey", "champ inconnu, ignoré")
			}
		}
	}

	/** Exemple complet et valide, copiable depuis l'application (week-end à Lisbonne). */
	val kExample: String = """
{
  "format": "touristplus-voyage",
  "version": 1,
  "voyage": {
    "nom": "Week-end à Lisbonne",
    "ville": "Lisbonne",
    "pays": "Portugal",
    "codePays": "PT",
    "debut": "2027-03-12",
    "fin": "2027-03-14",
    "accent": "#F4C430",
    "centre": { "latitude": 38.7223, "longitude": -9.1393 },
    "logement": {
      "adresse": "Rua Augusta 100, 1100-053 Lisboa",
      "latitude": 38.7103,
      "longitude": -9.1373
    }
  },
  "etapes": [
    {
      "jour": 1,
      "nom": "Praça do Comércio",
      "description": "Grande place royale ouverte sur le Tage, au bout de la Rua Augusta et de son arc de triomphe.",
      "heure": "16:00",
      "duree": 60,
      "categorie": "monument",
      "transport": "a_pied",
      "adresse": "Praça do Comércio, 1100-148 Lisboa",
      "latitude": 38.7075,
      "longitude": -9.1364
    },
    {
      "jour": 1,
      "nom": "Cervejaria Ramiro",
      "description": "Brasserie de fruits de mer réputée, institution lisboète depuis 1956.",
      "heure": "20:00",
      "duree": 90,
      "categorie": "restaurant",
      "transport": "metro",
      "adresse": "Av. Almirante Reis 1, 1150-007 Lisboa",
      "latitude": 38.7208,
      "longitude": -9.1357,
      "notes": "Réservation conseillée le week-end."
    },
    {
      "jour": 2,
      "nom": "Pastéis de Belém",
      "description": "La pâtisserie historique des pastéis de nata, servis tièdes avec cannelle et sucre glace depuis 1837.",
      "heure": "09:30",
      "duree": 45,
      "categorie": "cafe",
      "transport": "tram",
      "adresse": "R. de Belém 84-92, 1300-085 Lisboa",
      "latitude": 38.6975,
      "longitude": -9.2032
    },
    {
      "jour": 2,
      "nom": "Mosteiro dos Jerónimos",
      "description": "Monastère manuélin du XVIe siècle, classé au patrimoine mondial de l'UNESCO, où repose Vasco de Gama.",
      "heure": "10:30",
      "duree": 90,
      "categorie": "monument",
      "transport": "a_pied",
      "adresse": "Praça do Império, 1400-206 Lisboa",
      "latitude": 38.6979,
      "longitude": -9.2068,
      "billetNecessaire": true
    },
    {
      "jour": 2,
      "nom": "Tour de Belém",
      "description": "Tour fortifiée du XVIe siècle au bord du Tage, symbole des Grandes Découvertes.",
      "heure": "12:15",
      "duree": 45,
      "categorie": "monument",
      "transport": "a_pied",
      "adresse": "Av. Brasília, 1400-038 Lisboa",
      "latitude": 38.6916,
      "longitude": -9.2160,
      "billetNecessaire": true
    },
    {
      "jour": 2,
      "nom": "Time Out Market",
      "description": "Halle du marché de la Ribeira réunissant des comptoirs de chefs et de producteurs locaux.",
      "heure": "13:45",
      "duree": 75,
      "categorie": "restaurant",
      "transport": "tram",
      "adresse": "Av. 24 de Julho 49, 1200-479 Lisboa",
      "latitude": 38.7069,
      "longitude": -9.1459
    },
    {
      "jour": 2,
      "nom": "Musée Calouste Gulbenkian",
      "description": "Collection d'art de l'Égypte antique aux bijoux de Lalique, réunie par Calouste Gulbenkian, au milieu d'un jardin moderniste.",
      "heure": "15:30",
      "duree": 120,
      "categorie": "musee",
      "transport": "metro",
      "adresse": "Av. de Berna 45A, 1067-001 Lisboa",
      "latitude": 38.7375,
      "longitude": -9.1545,
      "billetNecessaire": true,
      "notes": "Collection permanente, entrée par le jardin."
    },
    {
      "jour": 2,
      "nom": "Miradouro da Graça",
      "description": "Belvédère sur le château, la Baixa et le Tage, idéal au coucher du soleil.",
      "heure": "18:00",
      "duree": 45,
      "categorie": "point_de_vue",
      "transport": "metro",
      "adresse": "Largo da Graça, 1170-165 Lisboa",
      "latitude": 38.7163,
      "longitude": -9.1313
    },
    {
      "date": "2027-03-14",
      "nom": "Castelo de São Jorge",
      "description": "Château mauresque qui domine la ville : remparts, jardins et vue panoramique.",
      "heure": "10:00",
      "duree": 120,
      "categorie": "monument",
      "transport": "tram",
      "adresse": "R. de Santa Cruz do Castelo, 1100-129 Lisboa",
      "latitude": 38.7139,
      "longitude": -9.1335,
      "billetNecessaire": true
    },
    {
      "date": "2027-03-14",
      "nom": "LX Factory",
      "description": "Ancien complexe industriel reconverti en quartier créatif, au pied du pont du 25-Avril.",
      "heure": "13:00",
      "duree": 90,
      "categorie": "shopping",
      "transport": "tram",
      "adresse": "R. Rodrigues de Faria 103, 1300-501 Lisboa",
      "latitude": 38.7037,
      "longitude": -9.1784,
      "notes": "Ouvert le dimanche ; la librairie Ler Devagar vaut le détour."
    }
  ],
  "valise": [
    { "libelle": "Pièce d'identité valide", "fait": true },
    { "libelle": "Billets de musées enregistrés", "fait": true },
    "Carte Viva Viagem à charger",
    { "libelle": "Chaussures confortables", "detail": "Les rues de l'Alfama sont en pente et pavées." }
  ]
}
""".trimIndent()
}
