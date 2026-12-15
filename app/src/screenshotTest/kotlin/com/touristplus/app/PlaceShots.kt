package com.touristplus.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.android.tools.screenshot.PreviewTest
import com.touristplus.app.data.Attachment
import com.touristplus.app.data.Place
import com.touristplus.app.data.PlaceCategory
import com.touristplus.app.data.TravelMode
import com.touristplus.app.data.Trip
import com.touristplus.app.data.TripKind
import com.touristplus.app.ui.attachment.AttachmentViewerContent
import com.touristplus.app.ui.components.attachmentMeta
import com.touristplus.app.ui.place.PlaceDetailContent
import com.touristplus.app.ui.place.PlaceEditorActions
import com.touristplus.app.ui.place.PlaceEditorContent
import com.touristplus.app.ui.theme.Tourist
import com.touristplus.app.ui.theme.TouristPlusTheme
import java.time.LocalDate

// Aperçus de la fiche lieu (capture 05), de l'éditeur d'étape et de la visionneuse de billet (capture 06).

/** Premier jour du voyage d'exemple : vendredi 12 mars 2027. */
private val kLisbonStart = LocalDate.of(2027, 3, 12).toEpochDay()

/** Voyage d'exemple : un week-end à Lisbonne. */
private val kLisbon = Trip(
	id = 1,
	name = "Week-end à Lisbonne",
	city = "Lisbonne",
	kind = TripKind.WEEKEND,
	startEpochDay = kLisbonStart,
	endEpochDay = kLisbonStart + 2,
	country = "Portugal",
	countryCode = "PT",
)

/** Étape d'exemple : le musée Gulbenkian, samedi à 15:30, 2 h. */
private val kGulbenkian = Place(
	id = 5,
	tripId = 1,
	name = "Musée Calouste Gulbenkian",
	category = PlaceCategory.MUSEUM,
	address = "Av. de Berna 45A, 1067-001 Lisboa",
	latitude = 38.7375,
	longitude = -9.1545,
	dayIndex = 1,
	startMinutes = 15 * 60 + 30,
	durationMinutes = 120,
	ticketNeeded = true,
	travelMode = TravelMode.METRO,
)

/** Pièces jointes de l'étape d'exemple : un billet PDF de 2 pages et une capture d'écran. */
private val kGulbenkianAttachments = listOf(
	Attachment(
		id = 1,
		placeId = 5,
		name = "billet_gulbenkian.pdf",
		mimeType = "application/pdf",
		fileName = "a.pdf",
		sizeBytes = 182_000,
		title = "Billet d'entrée · 2 adultes",
		isTicket = true,
		pageCount = 2,
	),
	Attachment(
		id = 2,
		placeId = 5,
		name = "confirmation.png",
		mimeType = "image/png",
		fileName = "b.png",
		sizeBytes = 320_000,
		title = "Confirmation de réservation",
	),
)

/** Fiche lieu (capture 05-point-interet). */
@PreviewTest
@Preview(widthDp = 390, heightDp = 844)
@Composable
fun PlaceDetailShot() {
	TouristPlusTheme(inDark = false) {
		PlaceDetailContent(
			inPlace = kGulbenkian,
			inStepNumber = 5,
			inEpochDay = kLisbonStart + 1,
			inLegMinutes = 20,
			inAttachments = kGulbenkianAttachments,
			onBack = {},
			onEdit = {},
			onShowOnMap = {},
			onOpenAttachment = {},
			onAttachmentMenu = {},
			onAdd = {},
			// Description de la capture pour l'image (« capture d'écran »).
			inMetaOf = { vAttachment -> if (vAttachment.isImage) "Image · capture d'écran" else attachmentMeta(vAttachment) },
		)
	}
}

/** Fiche lieu avec une description (repliée après 5 lignes) et des notes, sur toute sa hauteur. */
@PreviewTest
@Preview(widthDp = 390, heightDp = 1250)
@Composable
fun PlaceDetailDescriptionShot() {
	TouristPlusTheme(inDark = false) {
		PlaceDetailContent(
			inPlace = kGulbenkian.copy(
				description = "Collection d'art de l'Égypte antique aux bijoux de Lalique, réunie par l'homme d'affaires Calouste " +
					"Gulbenkian et léguée au Portugal. Les salles suivent un parcours chronologique : antiquités, arts de " +
					"l'Islam, peinture européenne (Rembrandt, Rubens, Turner), mobilier français du XVIIIe siècle. Le musée " +
					"est entouré d'un jardin moderniste des années 1960, avec bassins et sentiers ombragés, très agréable " +
					"pour une pause après la visite. Le centre d'art moderne, au bout du jardin, complète la visite.",
				notes = "Prévoir 2 h pour la collection permanente, et du temps pour le jardin.",
			),
			inStepNumber = 5,
			inEpochDay = kLisbonStart + 1,
			inLegMinutes = 20,
			inAttachments = kGulbenkianAttachments,
			onBack = {},
			onEdit = {},
			onShowOnMap = {},
			onOpenAttachment = {},
			onAttachmentMenu = {},
			onAdd = {},
		)
	}
}

/** Fiche lieu d'une étape sans pièce jointe : « Joindre un billet » dans la barre d'actions. */
@PreviewTest
@Preview(widthDp = 390, heightDp = 844)
@Composable
fun PlaceDetailEmptyShot() {
	TouristPlusTheme(inDark = false) {
		PlaceDetailContent(
			inPlace = kGulbenkian.copy(name = "Miradouro da Senhora do Monte", category = PlaceCategory.VIEWPOINT, address = "", startMinutes = null),
			inStepNumber = 1,
			inEpochDay = kLisbonStart + 1,
			inLegMinutes = null,
			inAttachments = emptyList(),
			onBack = {},
			onEdit = {},
			onShowOnMap = {},
			onOpenAttachment = {},
			onAttachmentMenu = {},
			onAdd = {},
		)
	}
}

/** Modification d'une étape (hors maquette, style de « Nouveau voyage »). */
@PreviewTest
@Preview(widthDp = 390, heightDp = 844)
@Composable
fun PlaceEditorShot() {
	TouristPlusTheme(inDark = false) {
		PlaceEditorContent(inPlace = kGulbenkian, inTrip = kLisbon, inLocating = false, inActions = PlaceEditorActions())
	}
}

/** Modification d'une étape, formulaire entier. */
@PreviewTest
@Preview(widthDp = 390, heightDp = 1500)
@Composable
fun PlaceEditorFullShot() {
	TouristPlusTheme(inDark = false) {
		PlaceEditorContent(inPlace = kGulbenkian, inTrip = kLisbon, inLocating = false, inActions = PlaceEditorActions())
	}
}

/** Visionneuse de billet (capture 06-billet), avec un faux billet à la place du rendu PDF. */
@PreviewTest
@Preview(widthDp = 390, heightDp = 844)
@Composable
fun TicketViewerShot() {
	TouristPlusTheme(inDark = false) {
		AttachmentViewerContent(
			inTitle = "Billet d'entrée",
			inFileName = "billet_gulbenkian.pdf",
			inPageCount = 2,
			onClose = {},
			onDownload = {},
			onShare = {},
		) {
			FakeTicketPage()
		}
	}
}

/**
 * Faux billet des aperçus (PdfRenderer ne tourne pas hors appareil), repris de la maquette : intitulé,
 * titre, date et créneau, code à scanner. Son contenu est fictif.
 */
@Composable
private fun FakeTicketPage() {
	val vColors = Tourist.colors
	val vSans = MaterialTheme.typography.bodyMedium.fontFamily
	Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
		Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
			Text("BILLET D'ENTRÉE", fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.5.sp, fontFamily = vSans, color = vColors.brandStrong)
			Spacer(Modifier.weight(1f))
			Text("E-billet", fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold, fontFamily = vSans, color = vColors.muted)
		}
		Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
			Text("Collection permanente", style = MaterialTheme.typography.titleLarge.copy(fontSize = 22.sp, lineHeight = 28.sp), color = vColors.ink)
			Text("Musée Calouste Gulbenkian · Lisbonne", fontSize = 14.sp, lineHeight = 20.sp, fontFamily = vSans, color = vColors.muted)
		}
		Spacer(Modifier.height(0.dp))
		Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
			Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
				TicketDetail("Date", "Sam. 13 mars 2027", Modifier.weight(1f))
				TicketDetail("Créneau", "15:30", Modifier.weight(1f))
			}
			Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
				TicketDetail("Visiteurs", "2 adultes", Modifier.weight(1f))
				TicketDetail("Réservation", "[N° DE RÉSA]", Modifier.weight(1f))
			}
		}
		Spacer(Modifier.height(0.dp))
		Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
			FakeQrCode()
			Text("Présentez ce code à l'entrée", fontSize = 12.sp, lineHeight = 16.sp, fontFamily = vSans, color = vColors.muted)
		}
	}
}

/**
 * Information du faux billet : libellé discret [inLabel] et valeur grasse [inValue].
 */
@Composable
private fun TicketDetail(
	inLabel: String,
	inValue: String,
	modifier: Modifier = Modifier,
) {
	val vColors = Tourist.colors
	val vSans = MaterialTheme.typography.bodyMedium.fontFamily
	Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
		Text(inLabel, fontSize = 12.sp, lineHeight = 16.sp, fontFamily = vSans, color = vColors.muted)
		Text(inValue, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, fontFamily = vSans, color = vColors.ink)
	}
}

/**
 * Faux code QR de 175 dp (25 × 25 modules de 7 dp) : trois repères d'angle et des modules pseudo-aléatoires.
 */
@Composable
private fun FakeQrCode() {
	val vInk = Tourist.colors.ink
	Canvas(Modifier.size(175.dp)) {
		val vModule = size.width / 25f
		/** Vrai si le module (x, y) appartient à un repère d'angle (carré 7 × 7, anneau et centre 3 × 3). */
		fun finder(inX: Int, inY: Int): Boolean? {
			val vCorners = listOf(0 to 0, 18 to 0, 0 to 18)
			for ((vLeft, vTop) in vCorners) {
				val vDx = inX - vLeft
				val vDy = inY - vTop
				if (vDx in -1..7 && vDy in -1..7) {
					if (vDx !in 0..6 || vDy !in 0..6) return false
					val vRing = vDx == 0 || vDx == 6 || vDy == 0 || vDy == 6
					val vCenter = vDx in 2..4 && vDy in 2..4
					return vRing || vCenter
				}
			}
			return null
		}
		for (vY in 0 until 25) {
			for (vX in 0 until 25) {
				val vDark = finder(vX, vY) ?: ((vX * 31 + vY * 17 + vX * vY * 7) % 5 < 2)
				if (vDark) {
					drawRect(vInk, topLeft = Offset(vX * vModule, vY * vModule), size = Size(vModule, vModule))
				}
			}
		}
	}
}
