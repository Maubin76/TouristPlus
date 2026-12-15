package com.touristplus.app

import com.touristplus.app.data.PlaceCategory
import com.touristplus.app.data.TravelMode
import com.touristplus.app.data.TripKind
import com.touristplus.app.domain.TripJson
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Tests du format JSON d'import d'un voyage.
 */
class TripJsonTest {
	/**
	 * Document minimal valide, complété par [inExtra] (champs du voyage) et [inSteps] (étapes).
	 */
	private fun doc(inExtra: String = "", inSteps: String = "") = """
		{
		  "format": "touristplus-voyage",
		  "version": 1,
		  "voyage": { "ville": "Lisbonne", "debut": "2027-03-12", "fin": "2027-03-14"$inExtra },
		  "etapes": [$inSteps]
		}
	""".trimIndent()

	/** L'exemple copiable depuis l'application s'importe sans erreur ni avertissement. */
	@Test
	fun exampleIsValid() {
		val vResult = TripJson.parse(TripJson.kExample)
		assertEquals(emptyList(), vResult.errors.map { it.toString() })
		assertEquals(emptyList(), vResult.warnings.map { it.toString() })
		val vTrip = assertNotNull(vResult.trip)
		assertEquals("Lisbonne", vTrip.trip.city)
		assertEquals("PT", vTrip.trip.countryCode)
		assertEquals(TripKind.WEEKEND, vTrip.trip.kind)
		assertEquals(LocalDate.of(2027, 3, 12).toEpochDay(), vTrip.trip.startEpochDay)
		assertEquals(10, vTrip.places.size)
		assertEquals(4, vTrip.tips?.size)
		assertEquals(0xFFF4C430, vTrip.accent)
		val vGulbenkian = vTrip.places.first { it.place.name == "Musée Calouste Gulbenkian" }.place
		assertEquals(1, vGulbenkian.dayIndex)
		assertEquals(15 * 60 + 30, vGulbenkian.startMinutes)
		assertEquals(PlaceCategory.MUSEUM, vGulbenkian.category)
		assertEquals(TravelMode.METRO, vGulbenkian.travelMode)
		assertTrue(vGulbenkian.description.startsWith("Collection d'art"), vGulbenkian.description)
		// « date » vaut le troisième jour.
		assertEquals(2, vTrip.places.first { it.place.name == "Castelo de São Jorge" }.place.dayIndex)
	}

	/** Les champs obligatoires manquants sont signalés avec leur chemin. */
	@Test
	fun requiredFields() {
		val vResult = TripJson.parse("""{ "voyage": { } }""")
		assertNull(vResult.trip)
		val vPaths = vResult.errors.map { it.path }
		assertTrue("format" in vPaths && "version" in vPaths && "voyage.ville" in vPaths && "voyage.debut" in vPaths, vPaths.toString())
	}

	/** Un JSON mal formé donne une erreur lisible, sans exception. */
	@Test
	fun malformedJson() {
		val vResult = TripJson.parse("{ \"format\": ")
		assertNull(vResult.trip)
		assertTrue(vResult.errors.single().message.startsWith("JSON illisible"))
	}

	/** Une version plus récente du format est refusée. */
	@Test
	fun futureVersion() {
		val vResult = TripJson.parse(doc().replace("\"version\": 1", "\"version\": 2"))
		assertEquals("version", vResult.errors.single().path)
	}

	/** Les erreurs d'étape portent l'indice de l'étape et le champ fautif. */
	@Test
	fun stepErrors() {
		val vResult = TripJson.parse(
			doc(inSteps = """{ "nom": "A", "jour": 4 }, { "nom": "B", "heure": "25:00" }, { "jour": 1 }, { "nom": "C", "duree": "1h" }"""),
		)
		assertNull(vResult.trip)
		assertEquals(listOf("etapes[0].jour", "etapes[1].heure", "etapes[2].nom", "etapes[3].duree"), vResult.errors.map { it.path })
	}

	/** Catégories et transports tolèrent accents, majuscules et espaces ; une valeur inconnue devient un avertissement. */
	@Test
	fun lenientEnumerations() {
		val vResult = TripJson.parse(
			doc(inSteps = """{ "nom": "A", "categorie": "Point de vue", "transport": "à pied" }, { "nom": "B", "categorie": "plage" }"""),
		)
		val vTrip = assertNotNull(vResult.trip)
		assertEquals(PlaceCategory.VIEWPOINT, vTrip.places[0].place.category)
		assertEquals(TravelMode.WALK, vTrip.places[0].place.travelMode)
		assertEquals(PlaceCategory.OTHER, vTrip.places[1].place.category)
		assertEquals("etapes[1].categorie", vResult.warnings.single().path)
	}

	/** Une date d'étape hors du voyage et une fin avant le début sont refusées. */
	@Test
	fun datesOutsideTrip() {
		val vResult = TripJson.parse(doc(inSteps = """{ "nom": "A", "date": "2027-04-01" }""").replace("\"fin\": \"2027-03-14\"", "\"fin\": \"2027-03-10\""))
		val vPaths = vResult.errors.map { it.path }
		assertTrue("voyage.fin" in vPaths, vPaths.toString())
	}

	/** Une pièce jointe sans contenu est refusée ; une clé mal orthographiée est signalée. */
	@Test
	fun attachmentsAndUnknownKeys() {
		val vResult = TripJson.parse(doc(inSteps = """{ "nom": "A", "piecesJointes": [ { "titre": "Billet" } ], "heur": "10:00" }"""))
		assertEquals("etapes[0].piecesJointes[0]", vResult.errors.single().path)
		assertEquals("etapes[0].heur", vResult.warnings.single().path)
	}

	/** Sans valise, la valise par défaut sera proposée (null) ; une position incomplète est refusée. */
	@Test
	fun defaultsAndPositions() {
		val vValid = TripJson.parse(doc())
		assertNull(assertNotNull(vValid.trip).tips)
		val vResult = TripJson.parse(doc(inSteps = """{ "nom": "A", "latitude": 38.7 }"""))
		assertEquals("etapes[0]", vResult.errors.single().path)
	}
}
