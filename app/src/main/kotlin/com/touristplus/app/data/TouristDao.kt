package com.touristplus.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * Accès aux voyages, lieux, pièces jointes et conseils.
 */
@Dao
interface TouristDao {
	/** Voyages, nombre de leurs lieux et de leurs pièces jointes, les plus récents d'abord. */
	@Query(
		"SELECT trips.*, (SELECT COUNT(*) FROM places WHERE places.tripId = trips.id) AS placeCount, " +
			"(SELECT COUNT(*) FROM attachments JOIN places ON places.id = attachments.placeId WHERE places.tripId = trips.id) AS attachmentCount " +
			"FROM trips ORDER BY startEpochDay DESC",
	)
	fun tripOverviews(): Flow<List<TripOverview>>

	/** Voyage [inId], ou null s'il n'existe plus. */
	@Query("SELECT * FROM trips WHERE id = :inId")
	fun trip(inId: Long): Flow<Trip?>

	/** Voyage [inId], lu une fois. */
	@Query("SELECT * FROM trips WHERE id = :inId")
	suspend fun tripOnce(inId: Long): Trip?

	/** Ajoute un voyage et rend son identifiant. */
	@Insert
	suspend fun insertTrip(inTrip: Trip): Long

	/** Met à jour un voyage. */
	@Update
	suspend fun updateTrip(inTrip: Trip)

	/** Supprime un voyage, ses lieux, leurs pièces jointes et ses conseils (cascade). */
	@Delete
	suspend fun deleteTrip(inTrip: Trip)

	/** Lieux du voyage [inTripId]. */
	@Query("SELECT * FROM places WHERE tripId = :inTripId")
	fun places(inTripId: Long): Flow<List<Place>>

	/** Lieu [inId], lu une fois. */
	@Query("SELECT * FROM places WHERE id = :inId")
	suspend fun placeOnce(inId: Long): Place?

	/** Plus grand ordre des lieux du jour [inDayIndex] du voyage [inTripId], ou null s'il est vide. */
	@Query("SELECT MAX(sortOrder) FROM places WHERE tripId = :inTripId AND dayIndex = :inDayIndex")
	suspend fun maxSortOrder(inTripId: Long, inDayIndex: Int): Int?

	/** Ajoute un lieu et rend son identifiant. */
	@Insert
	suspend fun insertPlace(inPlace: Place): Long

	/** Met à jour un lieu. */
	@Update
	suspend fun updatePlace(inPlace: Place)

	/** Met à jour plusieurs lieux (nouvel ordre). */
	@Update
	suspend fun updatePlaces(inPlaces: List<Place>)

	/** Supprime un lieu et ses pièces jointes (cascade). */
	@Delete
	suspend fun deletePlace(inPlace: Place)

	/** Pièces jointes du lieu [inPlaceId], dans l'ordre d'ajout. */
	@Query("SELECT * FROM attachments WHERE placeId = :inPlaceId ORDER BY id")
	fun attachments(inPlaceId: Long): Flow<List<Attachment>>

	/** Pièces jointes de tous les lieux du voyage [inTripId]. */
	@Query("SELECT attachments.* FROM attachments JOIN places ON places.id = attachments.placeId WHERE places.tripId = :inTripId ORDER BY attachments.id")
	fun tripAttachments(inTripId: Long): Flow<List<Attachment>>

	/** Pièces jointes de tous les lieux du voyage [inTripId], lues une fois. */
	@Query("SELECT attachments.* FROM attachments JOIN places ON places.id = attachments.placeId WHERE places.tripId = :inTripId")
	suspend fun tripAttachmentsOnce(inTripId: Long): List<Attachment>

	/** Pièces jointes du lieu [inPlaceId], lues une fois. */
	@Query("SELECT * FROM attachments WHERE placeId = :inPlaceId")
	suspend fun attachmentsOnce(inPlaceId: Long): List<Attachment>

	/** Pièce jointe [inId], lue une fois. */
	@Query("SELECT * FROM attachments WHERE id = :inId")
	suspend fun attachmentOnce(inId: Long): Attachment?

	/** Ajoute une pièce jointe et rend son identifiant. */
	@Insert
	suspend fun insertAttachment(inAttachment: Attachment): Long

	/** Met à jour une pièce jointe. */
	@Update
	suspend fun updateAttachment(inAttachment: Attachment)

	/** Supprime une pièce jointe. */
	@Delete
	suspend fun deleteAttachment(inAttachment: Attachment)

	/** Conseils du voyage [inTripId], par thème puis dans leur ordre. */
	@Query("SELECT * FROM tips WHERE tripId = :inTripId ORDER BY category, sortOrder, id")
	fun tips(inTripId: Long): Flow<List<Tip>>

	/** Ajoute des conseils. */
	@Insert
	suspend fun insertTips(inTips: List<Tip>)

	/** Ajoute un conseil. */
	@Insert
	suspend fun insertTip(inTip: Tip): Long

	/** Met à jour un conseil. */
	@Update
	suspend fun updateTip(inTip: Tip)

	/** Supprime un conseil. */
	@Delete
	suspend fun deleteTip(inTip: Tip)
}
