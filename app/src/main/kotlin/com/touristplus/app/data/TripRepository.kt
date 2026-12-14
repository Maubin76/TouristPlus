package com.touristplus.app.data

import android.net.Uri
import android.util.Base64
import com.touristplus.app.domain.ImportedAttachment
import com.touristplus.app.domain.ImportedTrip
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

/**
 * Point d'accès unique aux données : base Room et copies des pièces jointes, tenues cohérentes
 * (supprimer un voyage ou un lieu supprime aussi les fichiers de ses pièces jointes).
 */
class TripRepository(
	private val dao: TouristDao,
	private val store: AttachmentStore,
) {
	/** Voyages et nombre de leurs lieux. */
	val tripOverviews: Flow<List<TripOverview>> = dao.tripOverviews()

	/** Voyage [inId]. */
	fun trip(inId: Long): Flow<Trip?> = dao.trip(inId)

	/** Voyage [inId], lu une fois. */
	suspend fun tripOnce(inId: Long): Trip? = dao.tripOnce(inId)

	/** Lieux du voyage [inTripId]. */
	fun places(inTripId: Long): Flow<List<Place>> = dao.places(inTripId)

	/** Lieu [inId], lu une fois. */
	suspend fun placeOnce(inId: Long): Place? = dao.placeOnce(inId)

	/** Pièces jointes du lieu [inPlaceId]. */
	fun attachments(inPlaceId: Long): Flow<List<Attachment>> = dao.attachments(inPlaceId)

	/** Pièces jointes de tous les lieux du voyage [inTripId]. */
	fun tripAttachments(inTripId: Long): Flow<List<Attachment>> = dao.tripAttachments(inTripId)

	/** Pièce jointe [inId], lue une fois. */
	suspend fun attachmentOnce(inId: Long): Attachment? = dao.attachmentOnce(inId)

	/** Fichier de la pièce jointe [inAttachment]. */
	fun file(inAttachment: Attachment) = store.file(inAttachment)

	/** Conseils du voyage [inTripId]. */
	fun tips(inTripId: Long): Flow<List<Tip>> = dao.tips(inTripId)

	/**
	 * Crée le voyage [inTrip] avec ses conseils pratiques de départ, et rend son identifiant.
	 */
	suspend fun createTrip(inTrip: Trip): Long {
		val vTrip = inTrip.copy(id = 0, kind = kindFor(inTrip.dayCount))
		val vId = dao.insertTrip(vTrip)
		dao.insertTips(DefaultTips.forTrip(vId, vTrip.kind, vTrip.countryCode))
		return vId
	}

	/**
	 * Enregistre le voyage importé [inImported] (accent [inDefaultAccent] s'il n'en donne pas) : voyage,
	 * étapes, valise (ou la valise par défaut) et pièces jointes, téléchargées ou décodées. Rend l'identifiant
	 * du voyage et les pièces jointes qui n'ont pas pu être récupérées.
	 */
	suspend fun importTrip(inImported: ImportedTrip, inDefaultAccent: Long): Pair<Long, List<String>> {
		val vTrip = inImported.trip.copy(id = 0, kind = kindFor(inImported.trip.dayCount), accentColor = inImported.accent ?: inDefaultAccent)
		val vId = dao.insertTrip(vTrip)
		dao.insertTips(
			inImported.tips?.mapIndexed { vIndex, vTip -> vTip.copy(id = 0, tripId = vId, sortOrder = vIndex) }
				?: DefaultTips.forTrip(vId, vTrip.kind, vTrip.countryCode),
		)
		val vFailed = mutableListOf<String>()
		inImported.places.forEach { vImported ->
			val vPlaceId = dao.insertPlace(vImported.place.copy(id = 0, tripId = vId))
			vImported.attachments.forEach { vAttachment ->
				val vStored = withContext(Dispatchers.IO) { runCatching { fetch(vAttachment) }.getOrNull() }
				if (vStored == null) {
					vFailed += vAttachment.title.ifBlank { vAttachment.fileName ?: vAttachment.url ?: "Pièce jointe" } + " (" + vImported.place.name + ")"
				} else {
					dao.insertAttachment(
						Attachment(
							placeId = vPlaceId,
							name = vStored.name,
							mimeType = vStored.mimeType,
							fileName = vStored.fileName,
							sizeBytes = vStored.sizeBytes,
							title = vAttachment.title,
							isTicket = vAttachment.isTicket,
							pageCount = vStored.pageCount,
						),
					)
				}
			}
		}
		return vId to vFailed
	}

	/**
	 * Récupère le contenu de la pièce jointe importée [inAttachment] (décodage base64 ou téléchargement) et
	 * le copie dans le stockage privé.
	 */
	private fun fetch(inAttachment: ImportedAttachment): StoredFile {
		val vBase64 = inAttachment.base64
		if (vBase64 != null) {
			val vBytes = Base64.decode(vBase64.substringAfter("base64,"), Base64.DEFAULT)
			val vMime = inAttachment.mimeType ?: "application/octet-stream"
			return store.save(vBytes, inAttachment.fileName ?: defaultFileName(inAttachment.title, vMime), vMime)
		}
		val vConnection = URL(inAttachment.url).openConnection() as HttpURLConnection
		vConnection.connectTimeout = kDownloadTimeout
		vConnection.readTimeout = kDownloadTimeout
		vConnection.instanceFollowRedirects = true
		try {
			check(vConnection.responseCode in 200..299) { "HTTP ${vConnection.responseCode}" }
			val vLength = vConnection.contentLengthLong
			check(vLength <= kMaxDownload) { "fichier trop gros" }
			val vBytes = vConnection.inputStream.use { vInput ->
				val vOut = java.io.ByteArrayOutputStream()
				val vBuffer = ByteArray(1 shl 16)
				var vTotal = 0L
				while (true) {
					val vRead = vInput.read(vBuffer)
					if (vRead < 0) break
					vTotal += vRead
					check(vTotal <= kMaxDownload) { "fichier trop gros" }
					vOut.write(vBuffer, 0, vRead)
				}
				vOut.toByteArray()
			}
			val vMime = inAttachment.mimeType ?: vConnection.contentType?.substringBefore(';')?.trim()?.takeIf { it.isNotEmpty() } ?: "application/octet-stream"
			val vName = inAttachment.fileName
				?: inAttachment.url?.substringAfterLast('/')?.substringBefore('?')?.takeIf { it.contains('.') }
				?: defaultFileName(inAttachment.title, vMime)
			return store.save(vBytes, vName, vMime)
		} finally {
			vConnection.disconnect()
		}
	}

	/**
	 * Nom de fichier proposé d'après le titre [inTitle] et le type [inMimeType].
	 */
	private fun defaultFileName(inTitle: String, inMimeType: String): String {
		val vExtension = when {
			inMimeType == "application/pdf" -> "pdf"
			inMimeType == "image/png" -> "png"
			inMimeType.startsWith("image/") -> "jpg"
			else -> "bin"
		}
		return inTitle.ifBlank { "piece_jointe" }.replace(Regex("[^\\p{L}\\p{N}._-]+"), "_") + "." + vExtension
	}

	/** Met à jour le voyage [inTrip] (son type de séjour est recalculé d'après ses dates). */
	suspend fun updateTrip(inTrip: Trip) = dao.updateTrip(inTrip.copy(kind = kindFor(inTrip.dayCount)))

	/** Fichier de la photo du voyage [inTrip], ou null s'il garde l'illustration par défaut. */
	fun tripPhoto(inTrip: Trip): java.io.File? = inTrip.photoFileName?.let { store.photoFile(it) }?.takeIf { it.exists() }

	/**
	 * Prépare une photo prise avec l'appareil : rend le nom du futur fichier et l'adresse à donner à
	 * l'appareil photo. Une fois la photo prise, appeler [setTripPhotoFile].
	 */
	fun newCameraPhoto(): Pair<String, Uri> = store.newCameraPhoto()

	/**
	 * Remplace la photo du voyage [inTripId] par l'image [inUri] de la galerie. Rend faux si elle ne peut pas être lue.
	 */
	suspend fun setTripPhoto(inTripId: Long, inUri: Uri): Boolean {
		val vName = withContext(Dispatchers.IO) { runCatching { store.copyPhoto(inUri) }.getOrNull() } ?: return false
		setTripPhotoFile(inTripId, vName)
		return true
	}

	/**
	 * Remplace la photo du voyage [inTripId] par le fichier [inFileName] déjà copié (photo prise), ou revient
	 * à l'illustration par défaut avec null. L'ancienne photo est supprimée.
	 */
	suspend fun setTripPhotoFile(inTripId: Long, inFileName: String?) {
		val vTrip = dao.tripOnce(inTripId) ?: return
		dao.updateTrip(vTrip.copy(photoFileName = inFileName))
		vTrip.photoFileName?.takeIf { it != inFileName }?.let { vOld -> withContext(Dispatchers.IO) { store.deletePhoto(vOld) } }
	}

	/** Oublie une photo prise abandonnée (appareil photo annulé). */
	suspend fun discardCameraPhoto(inFileName: String) = withContext(Dispatchers.IO) { store.deletePhoto(inFileName) }

	/**
	 * Supprime le voyage [inTrip], ses lieux, ses conseils et les fichiers de ses pièces jointes.
	 */
	suspend fun deleteTrip(inTrip: Trip) {
		val vAttachments = dao.tripAttachmentsOnce(inTrip.id)
		dao.deleteTrip(inTrip)
		withContext(Dispatchers.IO) {
			store.delete(vAttachments)
			inTrip.photoFileName?.let { store.deletePhoto(it) }
		}
	}

	/**
	 * Enregistre le lieu [inPlace] (ajout si son identifiant est 0, placé en fin de journée) et rend
	 * son identifiant.
	 */
	suspend fun savePlace(inPlace: Place): Long {
		if (inPlace.id != 0L) {
			dao.updatePlace(inPlace)
			return inPlace.id
		}
		val vOrder = (dao.maxSortOrder(inPlace.tripId, inPlace.dayIndex) ?: -1) + 1
		return dao.insertPlace(inPlace.copy(sortOrder = vOrder))
	}

	/** Enregistre le nouvel ordre des lieux [inPlaces]. */
	suspend fun updatePlaces(inPlaces: List<Place>) = dao.updatePlaces(inPlaces)

	/**
	 * Supprime le lieu [inPlace] et les fichiers de ses pièces jointes.
	 */
	suspend fun deletePlace(inPlace: Place) {
		val vAttachments = dao.attachmentsOnce(inPlace.id)
		dao.deletePlace(inPlace)
		withContext(Dispatchers.IO) { store.delete(vAttachments) }
	}

	/**
	 * Copie le document [inUri] et l'ajoute aux pièces jointes du lieu [inPlaceId]. Rend faux si le
	 * document ne peut pas être lu.
	 */
	suspend fun addAttachment(inPlaceId: Long, inUri: Uri): Boolean {
		val vStored = withContext(Dispatchers.IO) { runCatching { store.copy(inUri) }.getOrNull() } ?: return false
		runCatching {
			dao.insertAttachment(
				Attachment(
					placeId = inPlaceId,
					name = vStored.name,
					mimeType = vStored.mimeType,
					fileName = vStored.fileName,
					sizeBytes = vStored.sizeBytes,
					// Un PDF est le plus souvent un billet ; l'utilisateur peut le changer.
					isTicket = vStored.mimeType == "application/pdf",
					pageCount = vStored.pageCount,
				),
			)
		}.onFailure {
			withContext(Dispatchers.IO) { store.delete(vStored.fileName) }
			return false
		}
		return true
	}

	/** Met à jour la pièce jointe [inAttachment] (titre, type « billet »). */
	suspend fun updateAttachment(inAttachment: Attachment) = dao.updateAttachment(inAttachment)

	/** Adresse partageable de la pièce jointe [inAttachment] (bouton « Partager »). */
	suspend fun shareUri(inAttachment: Attachment): Uri = withContext(Dispatchers.IO) { store.shareUri(inAttachment) }

	/** Enregistre une copie de la pièce jointe [inAttachment] à l'adresse [inTarget] (« Télécharger »). */
	suspend fun exportAttachment(inAttachment: Attachment, inTarget: Uri): Boolean = withContext(Dispatchers.IO) { store.export(inAttachment, inTarget) }

	/**
	 * Supprime la pièce jointe [inAttachment] et son fichier.
	 */
	suspend fun deleteAttachment(inAttachment: Attachment) {
		dao.deleteAttachment(inAttachment)
		withContext(Dispatchers.IO) { store.delete(listOf(inAttachment)) }
	}

	/** Ajoute le conseil [inTip] en fin de son thème. */
	suspend fun addTip(inTip: Tip) = dao.insertTip(inTip.copy(id = 0, sortOrder = Int.MAX_VALUE / 2))

	/** Met à jour le conseil [inTip] (coché, modifié). */
	suspend fun updateTip(inTip: Tip) = dao.updateTip(inTip)

	/** Supprime le conseil [inTip]. */
	suspend fun deleteTip(inTip: Tip) = dao.deleteTip(inTip)

	companion object {
		/** Délai de connexion et de lecture d'un téléchargement de pièce jointe, en millisecondes. */
		private const val kDownloadTimeout = 20_000

		/** Taille maximale d'une pièce jointe téléchargée (25 Mo). */
		private const val kMaxDownload = 25L * 1024 * 1024
	}
}
