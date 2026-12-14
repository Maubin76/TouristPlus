package com.touristplus.app.ui.place

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.touristplus.app.data.Attachment
import com.touristplus.app.ui.components.FieldLabel
import com.touristplus.app.ui.components.IconTile
import com.touristplus.app.ui.components.PrimaryButton
import com.touristplus.app.ui.components.SheetHandle
import com.touristplus.app.ui.components.TileTone
import com.touristplus.app.ui.components.TouristField
import com.touristplus.app.ui.components.roleIcon
import com.touristplus.app.ui.theme.Tourist
import com.touristplus.app.ui.theme.TouristIcons
import com.touristplus.app.ui.theme.kScreenPadding

/** Forme des panneaux du bas : coins hauts arrondis à 24 dp. */
private val kSheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)

/**
 * Panneau de choix d'une pièce jointe : photo prise avec l'appareil, ou PDF / image du téléphone.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AttachChoiceSheet(
	onDismiss: () -> Unit,
	onTakePhoto: () -> Unit,
	onPickDocument: () -> Unit,
) {
	val vColors = Tourist.colors
	ModalBottomSheet(
		onDismissRequest = onDismiss,
		sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
		shape = kSheetShape,
		containerColor = vColors.surface,
		dragHandle = { SheetHandle() },
	) {
		Column(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
			SheetTitle("Joindre un document")
			SheetChoice(
				inIcon = TouristIcons.Camera,
				inTitle = "Prendre une photo",
				inText = "Avec l'appareil photo du téléphone",
				onClick = onTakePhoto,
			)
			SheetChoice(
				inIcon = TouristIcons.Attach,
				inTitle = "Choisir un PDF ou une image",
				inText = "Billet, réservation, plan… gardé pour la consultation hors connexion",
				onClick = onPickDocument,
			)
		}
	}
}

/**
 * Panneau de modification d'une pièce jointe (appui long) : titre, type « billet » et suppression
 * (avec confirmation).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AttachmentEditSheet(
	inAttachment: Attachment,
	onDismiss: () -> Unit,
	onSave: (Attachment) -> Unit,
	onDelete: (Attachment) -> Unit,
) {
	val vColors = Tourist.colors
	val vFileTitle = inAttachment.name.substringBeforeLast('.')
	var vTitle by rememberSaveable(inAttachment.id) { mutableStateOf(inAttachment.displayTitle) }
	var vTicket by rememberSaveable(inAttachment.id) { mutableStateOf(inAttachment.isTicket) }
	var vConfirming by rememberSaveable(inAttachment.id) { mutableStateOf(false) }
	ModalBottomSheet(
		onDismissRequest = onDismiss,
		sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
		shape = kSheetShape,
		containerColor = vColors.surface,
		dragHandle = { SheetHandle() },
	) {
		Column(
			Modifier.fillMaxWidth().padding(start = kScreenPadding, end = kScreenPadding, bottom = 16.dp),
			verticalArrangement = Arrangement.spacedBy(16.dp),
		) {
			Text(
				"Pièce jointe",
				style = MaterialTheme.typography.titleMedium,
				color = vColors.ink,
				modifier = Modifier.padding(top = 8.dp).semantics { heading() },
			)
			Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
				FieldLabel("Titre")
				TouristField(
					inValue = vTitle,
					inIcon = inAttachment.roleIcon,
					onValueChange = { vTitle = it },
					inPlaceholder = vFileTitle,
					inLabel = "Titre de la pièce jointe",
				)
			}
			SwitchRow(
				inTitle = "C'est un billet",
				inText = "Ouvert par « Afficher le billet » sur la fiche",
				inChecked = vTicket,
				onCheckedChange = { vTicket = it },
			)
			PrimaryButton(
				"Enregistrer",
				onClick = {
					val vClean = vTitle.trim()
					// Titre identique au nom du fichier : on garde le nom du fichier comme titre par défaut.
					onSave(inAttachment.copy(title = if (vClean == vFileTitle) "" else vClean, isTicket = vTicket))
				},
				modifier = Modifier.fillMaxWidth(),
				inHeight = 52.dp,
			)
			Row(
				Modifier
					.fillMaxWidth()
					.heightIn(min = 48.dp)
					.clip(RoundedCornerShape(14.dp))
					.clickable(role = Role.Button) { vConfirming = true },
				horizontalArrangement = Arrangement.Center,
				verticalAlignment = Alignment.CenterVertically,
			) {
				Icon(PlaceIcons.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
				Spacer(Modifier.width(8.dp))
				Text(
					"Supprimer la pièce jointe",
					fontSize = 15.sp,
					fontWeight = FontWeight.Bold,
					fontFamily = MaterialTheme.typography.bodyMedium.fontFamily,
					color = MaterialTheme.colorScheme.error,
				)
			}
		}
	}
	if (vConfirming) {
		TouristConfirmDialog(
			inTitle = "Supprimer cette pièce jointe ?",
			inText = "« ${inAttachment.displayTitle} » sera supprimée de l'application, y compris sa copie hors connexion.",
			inConfirm = "Supprimer",
			onConfirm = {
				vConfirming = false
				onDelete(inAttachment)
			},
			onDismiss = { vConfirming = false },
		)
	}
}

/**
 * Titre à empattements d'un panneau du bas.
 */
@Composable
private fun SheetTitle(inText: String) {
	Text(
		inText,
		style = MaterialTheme.typography.titleMedium,
		color = Tourist.colors.ink,
		modifier = Modifier.padding(start = kScreenPadding, end = kScreenPadding, top = 8.dp, bottom = 8.dp).semantics { heading() },
	)
}

/**
 * Choix d'un panneau du bas : vignette d'icône de 40 dp, titre gras et précision discrète.
 */
@Composable
private fun SheetChoice(
	inIcon: ImageVector,
	inTitle: String,
	inText: String,
	onClick: () -> Unit,
) {
	val vColors = Tourist.colors
	Row(
		Modifier
			.fillMaxWidth()
			.heightIn(min = 64.dp)
			.clickable(role = Role.Button, onClick = onClick)
			.padding(horizontal = kScreenPadding, vertical = 10.dp),
		verticalAlignment = Alignment.CenterVertically,
		horizontalArrangement = Arrangement.spacedBy(14.dp),
	) {
		IconTile(inIcon, TileTone.BRAND)
		Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
			Text(inTitle, style = MaterialTheme.typography.titleSmall, color = vColors.ink)
			Text(inText, fontSize = 13.sp, lineHeight = 18.sp, fontFamily = MaterialTheme.typography.bodyMedium.fontFamily, color = vColors.muted)
		}
	}
}

/**
 * Ligne à interrupteur : toute la ligne bascule l'interrupteur, et TalkBack lit son libellé et son état
 * d'un seul tenant.
 */
@Composable
internal fun SwitchRow(
	inTitle: String,
	inText: String,
	inChecked: Boolean,
	onCheckedChange: (Boolean) -> Unit,
	modifier: Modifier = Modifier,
) {
	val vColors = Tourist.colors
	Row(
		modifier
			.fillMaxWidth()
			.heightIn(min = 52.dp)
			.clip(RoundedCornerShape(14.dp))
			.toggleable(value = inChecked, role = Role.Switch, onValueChange = onCheckedChange),
		verticalAlignment = Alignment.CenterVertically,
	) {
		Column(Modifier.weight(1f).padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
			Text(inTitle, style = MaterialTheme.typography.titleSmall, color = vColors.ink)
			if (inText.isNotEmpty()) {
				Text(inText, fontSize = 13.sp, lineHeight = 18.sp, fontFamily = MaterialTheme.typography.bodyMedium.fontFamily, color = vColors.muted)
			}
		}
		Switch(checked = inChecked, onCheckedChange = null, colors = touristSwitchColors())
	}
}

