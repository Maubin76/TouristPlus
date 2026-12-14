package com.touristplus.app.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Article
import androidx.compose.material.icons.outlined.Church
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.Hotel
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.automirrored.outlined.DirectionsBike
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Luggage
import androidx.compose.material.icons.outlined.Park
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.TheaterComedy
import androidx.compose.material.icons.outlined.TipsAndUpdates
import androidx.compose.material.icons.outlined.Train
import androidx.compose.ui.graphics.vector.ImageVector
import com.touristplus.app.data.Attachment
import com.touristplus.app.data.PlaceCategory
import com.touristplus.app.data.TipCategory
import com.touristplus.app.data.TravelMode
import com.touristplus.app.ui.theme.TouristIcons
import com.touristplus.app.data.TripKind

/** Nom affiché de la catégorie de lieu. */
val PlaceCategory.label: String
	get() = when (this) {
		PlaceCategory.MUSEUM -> "Musée"
		PlaceCategory.MONUMENT -> "Monument"
		PlaceCategory.WORSHIP -> "Lieu de culte"
		PlaceCategory.PARK -> "Parc, jardin"
		PlaceCategory.VIEWPOINT -> "Point de vue"
		PlaceCategory.RESTAURANT -> "Restaurant"
		PlaceCategory.CAFE -> "Café"
		PlaceCategory.SHOPPING -> "Boutiques, marché"
		PlaceCategory.SHOW -> "Spectacle"
		PlaceCategory.HOTEL -> "Hébergement"
		PlaceCategory.TRANSPORT -> "Transport"
		PlaceCategory.OTHER -> "Autre"
	}

/** Icône de la catégorie de lieu. */
val PlaceCategory.icon: ImageVector
	get() = when (this) {
		PlaceCategory.MUSEUM -> TouristIcons.Monument
		PlaceCategory.MONUMENT -> TouristIcons.Monument
		PlaceCategory.WORSHIP -> Icons.Outlined.Church
		PlaceCategory.PARK -> Icons.Outlined.Park
		PlaceCategory.VIEWPOINT -> TouristIcons.Sunset
		PlaceCategory.RESTAURANT -> TouristIcons.Restaurant
		PlaceCategory.CAFE -> TouristIcons.Cafe
		PlaceCategory.SHOPPING -> Icons.Outlined.ShoppingBag
		PlaceCategory.SHOW -> Icons.Outlined.TheaterComedy
		PlaceCategory.HOTEL -> Icons.Outlined.Hotel
		PlaceCategory.TRANSPORT -> TouristIcons.Transit
		PlaceCategory.OTHER -> TouristIcons.Pin
	}

/** Vrai si la catégorie demande en général un billet (proposé à la création du lieu). */
val PlaceCategory.usuallyTicketed: Boolean
	get() = this == PlaceCategory.MUSEUM || this == PlaceCategory.SHOW || this == PlaceCategory.MONUMENT

/** Nom affiché du thème de conseil. */
val TipCategory.label: String
	get() = when (this) {
		TipCategory.DOCUMENTS -> "Papiers et réservations"
		TipCategory.MONEY -> "Argent"
		TipCategory.TRANSPORT -> "Transports"
		TipCategory.HEALTH -> "Santé"
		TipCategory.SAFETY -> "Sécurité"
		TipCategory.LUGGAGE -> "Bagages"
		TipCategory.CULTURE -> "Culture et usages"
		TipCategory.OTHER -> "Autres"
	}

/** Icône du thème de conseil. */
val TipCategory.icon: ImageVector
	get() = when (this) {
		TipCategory.DOCUMENTS -> Icons.Outlined.Description
		TipCategory.MONEY -> Icons.Outlined.Payments
		TipCategory.TRANSPORT -> Icons.Outlined.DirectionsBus
		TipCategory.HEALTH -> Icons.Outlined.HealthAndSafety
		TipCategory.SAFETY -> Icons.Outlined.Shield
		TipCategory.LUGGAGE -> Icons.Outlined.Luggage
		TipCategory.CULTURE -> Icons.Outlined.Language
		TipCategory.OTHER -> Icons.Outlined.TipsAndUpdates
	}

/** Nom affiché du type de voyage (journée, week-end, vacances). */
val TripKind.label: String
	get() = when (this) {
		TripKind.DAY -> "Journée"
		TripKind.WEEKEND -> "Week-end"
		TripKind.VACATION -> "Vacances"
	}

/** Icône du type de pièce jointe. */
val Attachment.icon: ImageVector
	get() = when {
		isPdf -> Icons.Outlined.PictureAsPdf
		mimeType.startsWith("image/") -> Icons.Outlined.Image
		else -> Icons.AutoMirrored.Outlined.Article
	}

/** Espace insécable entre un nombre et son nom, pour ne pas les séparer en fin de ligne. */
const val kNoBreak = ' '

/**
 * Nombre de lieux en toutes lettres : « aucun lieu », « 1 lieu », « 6 lieux » ; [inCapitalize] met
 * une majuscule en début de texte.
 */
fun placesLabel(inCount: Int, inCapitalize: Boolean = false): String {
	val vText = when (inCount) {
		0 -> "aucun lieu"
		1 -> "1${kNoBreak}lieu"
		else -> "$inCount${kNoBreak}lieux"
	}
	return if (inCapitalize) vText.replaceFirstChar { it.uppercase() } else vText
}

/**
 * Nombre de jours : « 1 jour », « 3 jours ».
 */
fun daysLabel(inCount: Int): String = if (inCount == 1) "1${kNoBreak}jour" else "$inCount${kNoBreak}jours"

/**
 * Nombre de nuits : « aucune nuit », « 1 nuit », « 6 nuits ».
 */
fun nightsLabel(inCount: Int): String = when {
	inCount <= 0 -> "aucune nuit"
	inCount == 1 -> "1${kNoBreak}nuit"
	else -> "$inCount${kNoBreak}nuits"
}

/**
 * Nombre de documents joints (billets, plans, réservations) : « 1 document », « 3 documents ».
 */
fun documentsLabel(inCount: Int): String = if (inCount == 1) "1${kNoBreak}document" else "$inCount${kNoBreak}documents"

/** Nom court du moyen de transport (« À pied », « Tram »). */
val TravelMode.label: String
	get() = when (this) {
		TravelMode.WALK -> "À pied"
		TravelMode.TRAM -> "Tram"
		TravelMode.METRO -> "Métro"
		TravelMode.BUS -> "Bus"
		TravelMode.TRAIN -> "Train"
		TravelMode.CAR -> "Voiture"
		TravelMode.BIKE -> "Vélo"
	}

/** Fin de phrase d'un trajet (« à pied », « en tram ») : « 25 min en tram ». */
val TravelMode.phrase: String
	get() = when (this) {
		TravelMode.WALK -> "à pied"
		TravelMode.TRAM -> "en tram"
		TravelMode.METRO -> "en métro"
		TravelMode.BUS -> "en bus"
		TravelMode.TRAIN -> "en train"
		TravelMode.CAR -> "en voiture"
		TravelMode.BIKE -> "à vélo"
	}

/** Icône du moyen de transport. */
val TravelMode.icon: ImageVector
	get() = when (this) {
		TravelMode.WALK -> TouristIcons.Walk
		TravelMode.TRAM, TravelMode.METRO, TravelMode.BUS, TravelMode.TRAIN -> TouristIcons.Transit
		TravelMode.CAR -> Icons.Outlined.DirectionsCar
		TravelMode.BIKE -> Icons.AutoMirrored.Outlined.DirectionsBike
	}

/** Icône d'une pièce jointe selon son rôle : billet, image ou document. */
val Attachment.roleIcon: ImageVector
	get() = when {
		isTicket -> TouristIcons.Ticket
		isImage -> TouristIcons.Image
		else -> Icons.Outlined.Description
	}
