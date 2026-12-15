package com.touristplus.app.update

import com.touristplus.app.domain.Formats
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

// Mises à jour proposées depuis les releases GitHub, publiées par la CI (même système que PatrimoinePlus).

/** Dernière release publiée du dépôt (API publique de GitHub, sans jeton). */
const val kLatestReleaseUrl = "https://api.github.com/repos/Maubin76/TouristPlus/releases/latest"

/** Agent demandé par l'API GitHub. */
private const val kAgent = "TouristPlus"

/** Délai maximal de la vérification (connexion et lecture), en millisecondes. */
private const val kTimeoutMs = 5_000

/** Délai maximal entre deux paquets du téléchargement, en millisecondes. */
private const val kReadMs = 30_000

/** Fin du nom de l'APK joint à une release (TouristPlus-1.1.0.apk). */
private const val kApkSuffix = ".apk"

/** Lecteur de la réponse de GitHub. */
private val kJson = Json { ignoreUnknownKeys = true }

/**
 * Fichier joint à une release.
 *
 * @property name nom (TouristPlus-1.1.0.apk).
 * @property size taille en octets (0 si inconnue).
 * @property url adresse de téléchargement.
 * @property sha256 empreinte SHA-256 en hexadécimal donnée par GitHub, ou null si absente.
 */
data class ReleaseAsset(
	val name: String,
	val size: Long,
	val url: String,
	val sha256: String?,
)

/**
 * Release publiée sur GitHub.
 *
 * @property version numéro, sans le « v » du tag (1.1.0).
 * @property assets fichiers joints.
 */
data class Release(
	val version: String,
	val assets: List<ReleaseAsset>,
)

/**
 * Mise à jour à proposer.
 *
 * @property version version disponible.
 * @property current version installée.
 * @property asset APK à télécharger.
 */
data class UpdateOffer(
	val version: String,
	val current: String,
	val asset: ReleaseAsset,
)

/**
 * Release lue dans la réponse [inJson] de l'API GitHub, ou null si elle est illisible ou sans tag.
 */
fun parseRelease(inJson: String): Release? {
	val vRoot = runCatching { kJson.parseToJsonElement(inJson).jsonObject }.getOrNull() ?: return null
	val vTag = vRoot.text("tag_name")?.removePrefix("v")?.takeIf { it.isNotBlank() } ?: return null
	val vAssets = runCatching { vRoot["assets"]?.jsonArray.orEmpty() }.getOrDefault(emptyList()).mapNotNull { vItem ->
		val vAsset = vItem as? JsonObject ?: return@mapNotNull null
		ReleaseAsset(
			name = vAsset.text("name") ?: return@mapNotNull null,
			size = runCatching { vAsset["size"]?.jsonPrimitive?.longOrNull }.getOrNull() ?: 0L,
			url = vAsset.text("browser_download_url") ?: return@mapNotNull null,
			sha256 = vAsset.text("digest")?.takeIf { it.startsWith("sha256:") }?.removePrefix("sha256:")?.lowercase(),
		)
	}
	return Release(vTag, vAssets)
}

/**
 * Texte du champ [inKey] de l'objet, ou null s'il est absent ou n'est pas un texte.
 */
private fun JsonObject.text(inKey: String): String? = runCatching { this[inKey]?.jsonPrimitive?.contentOrNull }.getOrNull()

/**
 * Vrai si la version [inCandidate] est plus récente que [inCurrent], nombre par nombre (1.10.0 est plus
 * récente que 1.9.0 ; 1.2 et 1.2.0 sont égales). Un « v » en tête est accepté ; une partie non numérique
 * compte pour 0.
 */
fun isNewer(
	inCandidate: String,
	inCurrent: String,
): Boolean {
	val vNew = versionParts(inCandidate)
	val vOld = versionParts(inCurrent)
	for (vIndex in 0 until maxOf(vNew.size, vOld.size)) {
		val vA = vNew.getOrElse(vIndex) { 0 }
		val vB = vOld.getOrElse(vIndex) { 0 }
		if (vA != vB) return vA > vB
	}
	return false
}

/**
 * Nombres de la version [inVersion] (« v1.2.0 » → 1, 2, 0).
 */
private fun versionParts(inVersion: String): List<Int> = inVersion.trim().removePrefix("v").split('.').map { it.toIntOrNull() ?: 0 }

/**
 * Mise à jour à proposer, ou null : release [inRelease] pas plus récente que la version installée
 * [inCurrent], version ignorée par l'utilisateur [inIgnored] (vide sans), ou release sans APK.
 */
fun updateOffer(
	inRelease: Release,
	inCurrent: String,
	inIgnored: String = "",
): UpdateOffer? {
	if (!isNewer(inRelease.version, inCurrent) || inRelease.version == inIgnored) return null
	val vAsset = inRelease.assets.firstOrNull { it.name.endsWith(kApkSuffix) } ?: return null
	return UpdateOffer(inRelease.version, inCurrent, vAsset)
}

/**
 * Taille lisible d'un fichier de [inBytes] octets : « 9 Mo », « 850 ko ».
 */
fun sizeLabel(inBytes: Long): String =
	if (inBytes >= 1_000_000) "${(inBytes + 500_000) / 1_000_000}${Formats.kThinSpace}Mo" else "${maxOf(1, (inBytes + 500) / 1_000)}${Formats.kThinSpace}ko"

/**
 * Source de la dernière release.
 */
fun interface ReleaseSource {
	/**
	 * Dernière release, ou null si elle est introuvable ou illisible. Lève IOException si le service est
	 * injoignable.
	 */
	suspend fun latest(): Release?
}

/**
 * Dernière release du dépôt GitHub de l'application, lue à l'adresse [url] (remplaçable pour les tests).
 * GitHub ne reçoit que l'adresse IP du téléphone : rien n'est envoyé.
 */
class GitHubReleaseSource(private val url: String = kLatestReleaseUrl) : ReleaseSource {
	/**
	 * Dernière release (null tant qu'aucune n'est publiée).
	 */
	override suspend fun latest(): Release? = withContext(Dispatchers.IO) {
		val vConnection = URL(url).openConnection() as HttpURLConnection
		try {
			vConnection.connectTimeout = kTimeoutMs
			vConnection.readTimeout = kTimeoutMs
			vConnection.setRequestProperty("User-Agent", kAgent)
			vConnection.setRequestProperty("Accept", "application/vnd.github+json")
			when (val vCode = vConnection.responseCode) {
				HttpURLConnection.HTTP_OK -> parseRelease(vConnection.inputStream.use { it.readBytes().toString(Charsets.UTF_8) })
				HttpURLConnection.HTTP_NOT_FOUND -> null
				else -> throw IOException("réponse $vCode de GitHub")
			}
		} finally {
			vConnection.disconnect()
		}
	}
}

/**
 * Résultat d'une vérification.
 */
sealed interface UpdateCheck {
	/**
	 * Mise à jour disponible.
	 *
	 * @property offer mise à jour proposée.
	 */
	data class Available(val offer: UpdateOffer) : UpdateCheck

	/** Rien de plus récent (ou version ignorée). */
	data object UpToDate : UpdateCheck

	/** Service injoignable. */
	data object Unreachable : UpdateCheck
}

/**
 * Vérifie auprès de [inSource] s'il existe une version plus récente que [inCurrent] (et différente de la
 * version ignorée [inIgnored]), sans jamais lever d'exception.
 */
suspend fun checkUpdate(
	inSource: ReleaseSource,
	inCurrent: String,
	inIgnored: String = "",
): UpdateCheck {
	val vRelease = try {
		inSource.latest()
	} catch (inError: IOException) {
		return UpdateCheck.Unreachable
	} ?: return UpdateCheck.UpToDate
	return updateOffer(vRelease, inCurrent, inIgnored)?.let { UpdateCheck.Available(it) } ?: UpdateCheck.UpToDate
}

/**
 * Télécharge le fichier [inAsset] vers [inTarget] et vérifie son empreinte et sa taille ; [onProgress]
 * reçoit l'avancement, de 0 à 1. Le fichier est écrit à côté de la cible puis renommé : la cible n'existe
 * que complète et vérifiée. Annulable ; en cas d'échec ou d'annulation, rien ne reste sur le disque.
 */
suspend fun downloadAsset(
	inAsset: ReleaseAsset,
	inTarget: File,
	onProgress: (Float) -> Unit = {},
): File = withContext(Dispatchers.IO) {
	val vPart = File(inTarget.path + ".part")
	val vConnection = URL(inAsset.url).openConnection() as HttpURLConnection
	try {
		vConnection.connectTimeout = kTimeoutMs
		vConnection.readTimeout = kReadMs
		vConnection.setRequestProperty("User-Agent", kAgent)
		vConnection.setRequestProperty("Accept", "application/octet-stream")
		if (vConnection.responseCode != HttpURLConnection.HTTP_OK) throw IOException("réponse ${vConnection.responseCode} au téléchargement")
		val vTotal = inAsset.size.takeIf { it > 0 } ?: vConnection.contentLengthLong
		val vDigest = MessageDigest.getInstance("SHA-256")
		var vRead = 0L
		inTarget.parentFile?.mkdirs()
		vConnection.inputStream.use { vInput ->
			vPart.outputStream().use { vOutput ->
				val vBuffer = ByteArray(64 * 1024)
				while (true) {
					currentCoroutineContext().ensureActive()
					val vCount = vInput.read(vBuffer)
					if (vCount < 0) break
					vOutput.write(vBuffer, 0, vCount)
					vDigest.update(vBuffer, 0, vCount)
					vRead += vCount
					if (vTotal > 0) onProgress((vRead.toFloat() / vTotal).coerceAtMost(1f))
				}
			}
		}
		val vHash = vDigest.digest().joinToString("") { "%02x".format(it) }
		if (inAsset.sha256 != null && vHash != inAsset.sha256) throw IOException("fichier altéré (empreinte différente)")
		if (inAsset.size > 0 && vRead != inAsset.size) throw IOException("fichier incomplet ($vRead octets sur ${inAsset.size})")
		inTarget.delete()
		if (!vPart.renameTo(inTarget)) throw IOException("impossible d'écrire ${inTarget.name}")
		onProgress(1f)
		inTarget
	} catch (inError: Throwable) {
		vPart.delete()
		throw inError
	} finally {
		vConnection.disconnect()
	}
}
