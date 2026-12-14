package com.touristplus.app.ui.trips

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import com.touristplus.app.ui.components.IconTile
import com.touristplus.app.ui.components.SheetHandle
import com.touristplus.app.ui.theme.Tourist
import com.touristplus.app.ui.theme.TouristIcons
import com.touristplus.app.ui.theme.kScreenPadding

/**
 * Feuille « Modifier la photo du voyage » (section 10 du dossier) : prendre une photo, la choisir dans la
 * galerie ou revenir à l'illustration par défaut (seulement si [inHasPhoto]).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripPhotoSheet(
	inHasPhoto: Boolean,
	onDismiss: () -> Unit,
	onCamera: () -> Unit,
	onGallery: () -> Unit,
	onReset: () -> Unit,
) {
	ModalBottomSheet(
		onDismissRequest = onDismiss,
		sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
		shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
		containerColor = Tourist.colors.surface,
		contentColor = Tourist.colors.ink,
		dragHandle = { SheetHandle() },
	) {
		TripPhotoSheetContent(inHasPhoto, onCamera, onGallery, onReset)
	}
}

/**
 * Contenu de la feuille de la photo du voyage : titre et actions en lignes de 56 dp à vignette d'icône.
 */
@Composable
fun TripPhotoSheetContent(
	inHasPhoto: Boolean,
	onCamera: () -> Unit,
	onGallery: () -> Unit,
	onReset: () -> Unit,
	modifier: Modifier = Modifier,
) {
	Column(
		modifier.fillMaxWidth().padding(start = kScreenPadding, end = kScreenPadding, top = 8.dp, bottom = 24.dp),
		verticalArrangement = Arrangement.spacedBy(4.dp),
	) {
		Text(
			"Photo du voyage",
			style = MaterialTheme.typography.titleLarge,
			color = Tourist.colors.ink,
			modifier = Modifier.padding(bottom = 12.dp).semantics { heading() },
		)
		PhotoSheetAction(TouristIcons.Camera, "Prendre une photo", onCamera)
		PhotoSheetAction(TouristIcons.Image, "Choisir dans la galerie", onGallery)
		if (inHasPhoto) {
			PhotoSheetAction(TouristIcons.Sunset, "Revenir à l'illustration", onReset)
		}
	}
}

/**
 * Ligne d'action de la feuille : vignette d'icône teintée de 40 dp et libellé 15 sp demi-gras.
 */
@Composable
private fun PhotoSheetAction(
	inIcon: ImageVector,
	inText: String,
	onClick: () -> Unit,
) {
	Row(
		Modifier
			.fillMaxWidth()
			.heightIn(min = 56.dp)
			.clip(RoundedCornerShape(16.dp))
			.clickable(onClick = onClick, role = Role.Button)
			.padding(horizontal = 4.dp, vertical = 8.dp),
		verticalAlignment = Alignment.CenterVertically,
		horizontalArrangement = Arrangement.spacedBy(14.dp),
	) {
		IconTile(inIcon)
		Text(
			inText,
			fontSize = 15.sp,
			lineHeight = 20.sp,
			fontWeight = FontWeight.SemiBold,
			fontFamily = MaterialTheme.typography.bodyMedium.fontFamily,
			color = Tourist.colors.ink,
		)
	}
}
