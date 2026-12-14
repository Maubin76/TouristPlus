package com.touristplus.app.data

import android.content.Context
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import java.io.File
import java.util.UUID

/**
 * Fichier copié dans le stockage privé, pas encore enregistré dans la base.
 *
 * @property name nom d'origine du fichier.
 * @property mimeType type du fichier.
 * @property fileName nom de la copie.
 * @property sizeBytes taille de la copie.
 * @property pageCount nombre de pages d'un PDF, 0 sinon.
 */
data class StoredFile(
	val name: String,
	val mimeType: String,
	val fileName: String,
	val sizeBytes: Long,
	val pageCount: Int = 0,
)

/**
 * Copies privées des pièces jointes : un document choisi par l'utilisateur (PDF, image) est copié dans
 * le dossier de l'application, pour rester consultable sans connexion même si l'original disparaît.
 */
class AttachmentStore(private val context: Context) {
	/** Dossier des copies. */
	private val directory: File
		get() = File(context.filesDir, kDirectory).apply { mkdirs() }

	/**
	 * Copie le document [inUri] et rend sa description, ou null s'il ne peut pas être lu.
	 */
	fun copy(inUri: Uri): StoredFile? {
		val vResolver = context.contentResolver
		val vMimeType = vResolver.getType(inUri) ?: "application/octet-stream"
		val vName = vResolver.query(inUri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { vCursor ->
			if (vCursor.moveToFirst()) vCursor.getString(0) else null
		} ?: inUri.lastPathSegment ?: "Document"
		val vExtension = vName.substringAfterLast('.', "").takeIf { it.isNotEmpty() && it.length <= 5 }?.let { ".$it" } ?: ""
		val vFile = File(directory, UUID.randomUUID().toString() + vExtension)
		val vInput = vResolver.openInputStream(inUri) ?: return null
		vInput.use { vIn -> vFile.outputStream().use { vIn.copyTo(it) } }
		val vPages = if (vMimeType == "application/pdf") pageCount(vFile) else 0
		return StoredFile(vName, vMimeType, vFile.name, vFile.length(), vPages)
	}

	/**
	 * Enregistre le contenu [inBytes] (pièce jointe importée) sous le nom d'origine [inName] et le type
	 * [inMimeType], et rend sa description.
	 */
	fun save(inBytes: ByteArray, inName: String, inMimeType: String): StoredFile {
		val vExtension = inName.substringAfterLast('.', "").takeIf { it.isNotEmpty() && it.length <= 5 }?.let { ".$it" } ?: ""
		val vFile = File(directory, UUID.randomUUID().toString() + vExtension)
		vFile.writeBytes(inBytes)
		val vPages = if (inMimeType == "application/pdf") pageCount(vFile) else 0
		return StoredFile(inName, inMimeType, vFile.name, vFile.length(), vPages)
	}

	/**
	 * Nombre de pages du PDF [inFile], ou 0 s'il ne peut pas être lu.
	 */
	private fun pageCount(inFile: File): Int = runCatching {
		ParcelFileDescriptor.open(inFile, ParcelFileDescriptor.MODE_READ_ONLY).use { vDescriptor ->
			PdfRenderer(vDescriptor).use { it.pageCount }
		}
	}.getOrDefault(0)

	/** Dossier des photos de voyage. */
	private val photoDirectory: File
		get() = File(context.filesDir, kPhotoDirectory).apply { mkdirs() }

	/** Dossier des fichiers partagés temporairement avec d'autres applications. */
	private val shareDirectory: File
		get() = File(context.cacheDir, kShareDirectory).apply { mkdirs() }

	/**
	 * Fichier de la photo de voyage [inFileName].
	 */
	fun photoFile(inFileName: String): File = File(photoDirectory, inFileName)

	/**
	 * Copie l'image [inUri] (galerie) comme photo de voyage et rend le nom de la copie, ou null.
	 */
	fun copyPhoto(inUri: Uri): String? {
		val vFile = File(photoDirectory, UUID.randomUUID().toString() + ".jpg")
		val vInput = context.contentResolver.openInputStream(inUri) ?: return null
		vInput.use { vIn -> vFile.outputStream().use { vIn.copyTo(it) } }
		return vFile.name
	}

	/**
	 * Nouveau fichier vide pour une photo prise avec l'appareil, et son adresse à passer à l'appareil photo.
	 */
	fun newCameraPhoto(): Pair<String, Uri> {
		val vFile = File(photoDirectory, UUID.randomUUID().toString() + ".jpg")
		return vFile.name to FileProvider.getUriForFile(context, authority, vFile)
	}

	/**
	 * Supprime la photo de voyage [inFileName].
	 */
	fun deletePhoto(inFileName: String) {
		File(photoDirectory, inFileName).delete()
	}

	/**
	 * Adresse partageable (lecture seule) de la pièce jointe [inAttachment], sous son nom d'origine.
	 */
	fun shareUri(inAttachment: Attachment): Uri {
		val vCopy = File(shareDirectory, inAttachment.name.replace(Regex("[\\\\/:*?\"<>|]"), "_"))
		file(inAttachment).copyTo(vCopy, overwrite = true)
		return FileProvider.getUriForFile(context, authority, vCopy)
	}

	/**
	 * Enregistre une copie de la pièce jointe [inAttachment] à l'adresse [inTarget] (choisie par
	 * l'utilisateur, « Télécharger »). Rend faux en cas d'échec.
	 */
	fun export(inAttachment: Attachment, inTarget: Uri): Boolean = runCatching {
		context.contentResolver.openOutputStream(inTarget)?.use { vOut -> file(inAttachment).inputStream().use { it.copyTo(vOut) } } != null
	}.getOrDefault(false)

	/** Autorité du FileProvider de l'application (déclaré dans le manifeste). */
	private val authority: String
		get() = context.packageName + ".files"

	/**
	 * Fichier de la pièce jointe [inAttachment].
	 */
	fun file(inAttachment: Attachment): File = File(directory, inAttachment.fileName)

	/**
	 * Supprime les copies des pièces jointes [inAttachments].
	 */
	fun delete(inAttachments: List<Attachment>) {
		inAttachments.forEach { file(it).delete() }
	}

	/**
	 * Supprime la copie [inFileName] (fichier copié mais pas enregistré).
	 */
	fun delete(inFileName: String) {
		File(directory, inFileName).delete()
	}

	companion object {
		/** Sous-dossier des copies dans le stockage privé. */
		private const val kDirectory = "attachments"

		/** Sous-dossier des photos de voyage dans le stockage privé. */
		private const val kPhotoDirectory = "photos"

		/** Sous-dossier du cache pour les partages. */
		private const val kShareDirectory = "shared"
	}
}
