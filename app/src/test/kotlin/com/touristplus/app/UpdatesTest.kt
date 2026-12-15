package com.touristplus.app

import com.touristplus.app.domain.Formats
import com.touristplus.app.update.Release
import com.touristplus.app.update.ReleaseAsset
import com.touristplus.app.update.ReleaseSource
import com.touristplus.app.update.UpdateCheck
import com.touristplus.app.update.checkUpdate
import com.touristplus.app.update.isNewer
import com.touristplus.app.update.parseRelease
import com.touristplus.app.update.sizeLabel
import com.touristplus.app.update.updateOffer
import kotlinx.coroutines.runBlocking
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Tests des mises à jour : lecture de la release GitHub, comparaison des versions, offre proposée.
 */
class UpdatesTest {
	/** Réponse de l'API GitHub pour une release publiée par la CI (champs inutiles retirés). */
	private val kResponse = """
		{
			"tag_name": "v1.1.0",
			"name": "TouristPlus 1.1.0",
			"assets": [
				{
					"name": "TouristPlus-1.1.0.apk",
					"size": 8754698,
					"digest": "sha256:ABCDEF0123",
					"browser_download_url": "https://github.com/Maubin76/TouristPlus/releases/download/v1.1.0/TouristPlus-1.1.0.apk"
				}
			]
		}
	""".trimIndent()

	/** APK d'une release. */
	private val kApk = ReleaseAsset("TouristPlus-1.1.0.apk", 8_754_698, "https://exemple/TouristPlus-1.1.0.apk", null)

	/** Tag sans « v », fichier, taille, adresse et empreinte (en minuscules) lus. */
	@Test
	fun parsesRelease() {
		val vRelease = parseRelease(kResponse)!!
		assertEquals("1.1.0", vRelease.version)
		val vAsset = vRelease.assets.single()
		assertEquals("TouristPlus-1.1.0.apk", vAsset.name)
		assertEquals(8_754_698, vAsset.size)
		assertEquals("https://github.com/Maubin76/TouristPlus/releases/download/v1.1.0/TouristPlus-1.1.0.apk", vAsset.url)
		assertEquals("abcdef0123", vAsset.sha256)
	}

	/** Réponse illisible ou sans tag : pas de release. */
	@Test
	fun rejectsUnreadableRelease() {
		assertNull(parseRelease("pas du JSON"))
		assertNull(parseRelease("""{"name": "sans tag"}"""))
	}

	/** Comparaison nombre par nombre, sans tenir compte du « v » ni d'un zéro final. */
	@Test
	fun comparesVersions() {
		assertTrue(isNewer("1.1.0", "1.0.0"))
		assertTrue(isNewer("1.10.0", "1.9.0"))
		assertTrue(isNewer("v2.0.0", "1.9.0"))
		assertFalse(isNewer("1.0.0", "1.0.0"))
		assertFalse(isNewer("1.2", "1.2.0"))
		assertFalse(isNewer("1.0.0", "1.1.0"))
	}

	/** Offre seulement pour une version plus récente, non ignorée, avec un APK. */
	@Test
	fun offersOnlyNewerApk() {
		val vRelease = Release("1.1.0", listOf(kApk))
		assertEquals("1.1.0", updateOffer(vRelease, "1.0.0")?.version)
		assertEquals("1.0.0", updateOffer(vRelease, "1.0.0")?.current)
		assertNull(updateOffer(vRelease, "1.1.0"))
		assertNull(updateOffer(vRelease, "1.0.0", inIgnored = "1.1.0"))
		assertNull(updateOffer(Release("1.1.0", emptyList()), "1.0.0"))
	}

	/** Vérification : disponible, à jour (aucune release publiée) ou injoignable. */
	@Test
	fun checksWithoutThrowing() {
		runBlocking {
			assertIs<UpdateCheck.Available>(checkUpdate({ Release("1.1.0", listOf(kApk)) }, "1.0.0"))
			assertIs<UpdateCheck.UpToDate>(checkUpdate(ReleaseSource { null }, "1.0.0"))
			assertIs<UpdateCheck.Unreachable>(checkUpdate(ReleaseSource { throw IOException("hors ligne") }, "1.0.0"))
		}
	}

	/** Tailles en mégaoctets puis en kilooctets, avec l'espace fine. */
	@Test
	fun labelsSizes() {
		val vS = Formats.kThinSpace
		assertEquals("9${vS}Mo", sizeLabel(8_754_698))
		assertEquals("850${vS}ko", sizeLabel(850_000))
		assertEquals("1${vS}ko", sizeLabel(10))
	}
}
