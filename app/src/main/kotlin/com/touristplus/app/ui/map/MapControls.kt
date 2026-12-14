package com.touristplus.app.ui.map

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.touristplus.app.domain.Formats
import com.touristplus.app.map.SearchResult
import com.touristplus.app.ui.components.IconTile
import com.touristplus.app.ui.theme.Tourist
import com.touristplus.app.ui.theme.TouristIcons

// Commandes posées sur la carte (dossier de passation, 7.4) : recherche, puces de jour, boutons carrés.

/** Forme pilule des champs et puces posés sur la carte. */
private val kPillShape = RoundedCornerShape(50)

/** Forme des boutons carrés arrondis de la carte (« Fond de carte », « Ma position »). */
private val kSquareShape = RoundedCornerShape(14.dp)

/** Forme de la carte des résultats de recherche. */
private val kResultsShape = RoundedCornerShape(16.dp)

/** Hauteur maximale de la liste des résultats de recherche. */
private val kResultsMaxHeight = 300.dp

/**
 * Ombre douce des éléments posés sur la carte (README, section 4) : décalage vertical [inY], flou [inBlur],
 * couleur [inColor] (Ink à 10–14 % dans les maquettes).
 */
fun Modifier.mapShadow(
	inShape: Shape,
	inColor: Color,
	inBlur: Dp = 10.dp,
	inY: Dp = 2.dp,
): Modifier = this.dropShadow(inShape, Shadow(radius = inBlur, color = inColor, offset = DpOffset(0.dp, inY)))

/**
 * Champ de recherche pilule de 48 dp posé sur la carte (loupe, saisie, effacement) et, dessous, les
 * résultats dans une carte blanche arrondie. [onSearch] est appelé par la touche « Rechercher » du clavier.
 */
@Composable
fun MapSearchField(
	inQuery: String,
	inPlaceholder: String,
	inRunning: Boolean,
	inResults: List<SearchResult>?,
	onQueryChange: (String) -> Unit,
	onSearch: () -> Unit,
	onPick: (SearchResult) -> Unit,
	onClear: () -> Unit,
	modifier: Modifier = Modifier,
	inLabel: String = inPlaceholder,
) {
	val vColors = Tourist.colors
	val vFocus = LocalFocusManager.current
	val vStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, color = vColors.ink)
	Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
		Row(
			Modifier
				.fillMaxWidth()
				.height(48.dp)
				.mapShadow(kPillShape, vColors.ink.copy(alpha = 0.12f))
				.clip(kPillShape)
				.background(vColors.surface)
				.padding(start = 16.dp, end = 2.dp),
			verticalAlignment = Alignment.CenterVertically,
		) {
			Icon(TouristIcons.Search, contentDescription = null, tint = vColors.muted, modifier = Modifier.size(20.dp))
			Spacer(Modifier.width(10.dp))
			BasicTextField(
				value = inQuery,
				onValueChange = onQueryChange,
				singleLine = true,
				textStyle = vStyle,
				cursorBrush = SolidColor(vColors.brand),
				keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Search),
				keyboardActions = KeyboardActions(onSearch = {
					if (inQuery.isNotBlank()) {
						vFocus.clearFocus()
						onSearch()
					}
				}),
				modifier = Modifier.weight(1f).semantics { contentDescription = inLabel },
				decorationBox = { vInner ->
					Box(contentAlignment = Alignment.CenterStart) {
						if (inQuery.isEmpty()) {
							Text(inPlaceholder, style = vStyle, color = vColors.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
						}
						vInner()
					}
				},
			)
			when {
				inRunning -> Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
					CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = vColors.brandStrong)
				}
				inQuery.isNotEmpty() || inResults != null -> Box(
					Modifier
						.size(44.dp)
						.clip(kPillShape)
						.clickable(role = Role.Button, onClick = {
							vFocus.clearFocus()
							onClear()
						})
						.semantics { contentDescription = "Effacer la recherche" },
					contentAlignment = Alignment.Center,
				) {
					Icon(TouristIcons.Close, contentDescription = null, tint = vColors.muted, modifier = Modifier.size(18.dp))
				}
				else -> Spacer(Modifier.width(14.dp))
			}
		}
		if (inResults != null) {
			SearchResults(inResults, onPick)
		}
	}
}

/**
 * Résultats de la recherche dans une carte blanche arrondie et ombrée ; message d'aide s'il n'y en a aucun.
 */
@Composable
private fun SearchResults(
	inResults: List<SearchResult>,
	onPick: (SearchResult) -> Unit,
) {
	val vColors = Tourist.colors
	Box(
		Modifier
			.fillMaxWidth()
			.mapShadow(kResultsShape, vColors.ink.copy(alpha = 0.12f))
			.clip(kResultsShape)
			.background(vColors.surface),
	) {
		if (inResults.isEmpty()) {
			Text(
				"Aucun résultat. Essaie avec le nom de la rue ou un autre nom du lieu.",
				style = MaterialTheme.typography.bodyMedium,
				color = vColors.muted,
				modifier = Modifier.padding(16.dp),
			)
		} else {
			LazyColumn(Modifier.heightIn(max = kResultsMaxHeight)) {
				itemsIndexed(inResults) { vIndex, vResult ->
					if (vIndex > 0) HorizontalDivider(color = vColors.divider, modifier = Modifier.padding(start = 64.dp))
					Row(
						Modifier
							.fillMaxWidth()
							.heightIn(min = 56.dp)
							.clickable(role = Role.Button) { onPick(vResult) }
							.padding(horizontal = 16.dp, vertical = 10.dp),
						verticalAlignment = Alignment.CenterVertically,
						horizontalArrangement = Arrangement.spacedBy(12.dp),
					) {
						IconTile(TouristIcons.Pin, inSize = 36.dp)
						Column(Modifier.weight(1f)) {
							Text(vResult.name, style = MaterialTheme.typography.titleSmall, color = vColors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
							if (vResult.address.isNotBlank() && vResult.address != vResult.name) {
								Text(vResult.address, style = MaterialTheme.typography.bodySmall, color = vColors.muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
							}
						}
					}
				}
			}
		}
	}
}

/**
 * Puces de jour de la carte (« Ven. 12 », « Sam. 13 ») : 36 dp, pilule blanche ombrée, le jour actif en
 * BrandStrong texte blanc gras. Défilement horizontal au-delà de la largeur ; [inEdge] est la marge des bords.
 */
@Composable
fun MapDayPills(
	inFirstEpochDay: Long,
	inDayCount: Int,
	inSelected: Int,
	onSelect: (Int) -> Unit,
	modifier: Modifier = Modifier,
	inEdge: Dp = 16.dp,
) {
	val vColors = Tourist.colors
	Row(
		modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = inEdge),
		horizontalArrangement = Arrangement.spacedBy(8.dp),
	) {
		(0 until inDayCount).forEach { vIndex ->
			val vActive = vIndex == inSelected
			Box(
				Modifier
					.heightIn(min = 36.dp)
					.mapShadow(kPillShape, vColors.ink.copy(alpha = if (vActive) 0.14f else 0.1f), inBlur = 8.dp)
					.clip(kPillShape)
					.background(if (vActive) vColors.brandStrong else vColors.surface)
					.selectable(selected = vActive, onClick = { onSelect(vIndex) }, role = Role.Tab)
					.padding(horizontal = 14.dp, vertical = 8.dp),
				contentAlignment = Alignment.Center,
			) {
				Text(
					Formats.weekDayNumber(inFirstEpochDay + vIndex),
					fontSize = 13.sp,
					lineHeight = 20.sp,
					fontWeight = if (vActive) FontWeight.Bold else FontWeight.SemiBold,
					fontFamily = MaterialTheme.typography.bodyMedium.fontFamily,
					color = if (vActive) vColors.onBrandStrong else vColors.ink,
					maxLines = 1,
				)
			}
		}
	}
}

/**
 * Bouton carré arrondi de 44 dp posé sur la carte (« Fond de carte », « Ma position ») : fond blanc, rayon
 * 14 dp, ombre « 0 2 8 » à 12 % d'Ink, icône de 20 dp. [inState] est lu par TalkBack après le libellé.
 */
@Composable
fun MapSquareButton(
	inIcon: ImageVector,
	inDescription: String,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
	inTint: Color = Tourist.colors.ink,
	inState: String? = null,
) {
	val vColors = Tourist.colors
	Box(
		modifier
			.size(44.dp)
			.mapShadow(kSquareShape, vColors.ink.copy(alpha = 0.12f), inBlur = 8.dp)
			.clip(kSquareShape)
			.background(vColors.surface)
			.clickable(role = Role.Button, onClick = onClick)
			.semantics {
				contentDescription = inDescription
				if (inState != null) stateDescription = inState
			},
		contentAlignment = Alignment.Center,
	) {
		Icon(inIcon, contentDescription = null, tint = inTint, modifier = Modifier.size(20.dp))
	}
}
