package com.touristplus.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * Base locale de TouristPlus : voyages, lieux, pièces jointes et conseils.
 */
@Database(entities = [Trip::class, Place::class, Attachment::class, Tip::class], version = 3)
abstract class TouristDatabase : RoomDatabase() {
	/** Accès aux données. */
	abstract fun dao(): TouristDao

	companion object {
		/** Nom du fichier de la base. */
		private const val kFileName = "touristplus.db"

		/**
		 * Version 1 → 2 (refonte de Claude Design) : pays, accent, photo et logement du voyage, moyen de
		 * transport des étapes, titre, type « billet » et nombre de pages des pièces jointes.
		 */
		val kMigration1To2 = object : Migration(1, 2) {
			/**
			 * Ajoute les nouvelles colonnes, avec leurs valeurs par défaut.
			 */
			override fun migrate(db: SupportSQLiteDatabase) {
				db.execSQL("ALTER TABLE trips ADD COLUMN country TEXT NOT NULL DEFAULT ''")
				db.execSQL("ALTER TABLE trips ADD COLUMN countryCode TEXT NOT NULL DEFAULT ''")
				db.execSQL("ALTER TABLE trips ADD COLUMN accentColor INTEGER NOT NULL DEFAULT $kDefaultAccent")
				db.execSQL("ALTER TABLE trips ADD COLUMN photoFileName TEXT")
				db.execSQL("ALTER TABLE trips ADD COLUMN homeAddress TEXT NOT NULL DEFAULT ''")
				db.execSQL("ALTER TABLE trips ADD COLUMN homeLatitude REAL")
				db.execSQL("ALTER TABLE trips ADD COLUMN homeLongitude REAL")
				db.execSQL("ALTER TABLE places ADD COLUMN travelMode TEXT NOT NULL DEFAULT 'WALK'")
				db.execSQL("ALTER TABLE attachments ADD COLUMN title TEXT NOT NULL DEFAULT ''")
				db.execSQL("ALTER TABLE attachments ADD COLUMN isTicket INTEGER NOT NULL DEFAULT 0")
				db.execSQL("ALTER TABLE attachments ADD COLUMN pageCount INTEGER NOT NULL DEFAULT 0")
				// Les PDF déjà joints sont le plus souvent des billets.
				db.execSQL("UPDATE attachments SET isTicket = 1 WHERE mimeType = 'application/pdf'")
			}
		}

		/**
		 * Version 2 → 3 : description des étapes.
		 */
		val kMigration2To3 = object : Migration(2, 3) {
			/**
			 * Ajoute la colonne de la description, vide pour les étapes existantes.
			 */
			override fun migrate(db: SupportSQLiteDatabase) {
				db.execSQL("ALTER TABLE places ADD COLUMN description TEXT NOT NULL DEFAULT ''")
			}
		}

		/**
		 * Ouvre la base de l'application.
		 */
		fun open(inContext: Context): TouristDatabase =
			Room.databaseBuilder(inContext, TouristDatabase::class.java, kFileName)
				.addMigrations(kMigration1To2, kMigration2To3)
				.build()
	}
}
