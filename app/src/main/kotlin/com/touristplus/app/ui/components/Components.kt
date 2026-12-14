package com.touristplus.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.touristplus.app.data.Attachment
import com.touristplus.app.domain.Formats
import com.touristplus.app.ui.theme.LuggageTagShape
import com.touristplus.app.ui.theme.Tourist
import com.touristplus.app.ui.theme.TouristIcons
import com.touristplus.app.ui.theme.kFraunces
import com.touristplus.app.ui.theme.kScreenPadding

// Composants partagés du dossier de passation de Claude Design (README, section 6).

/**
 * Destination de la barre du bas.
 *
 * @property label libellé affiché.
 * @property icon icône au trait.
 */
enum class AppTab(val label: String, val icon: ImageVector) {
	/** Mes voyages. */
	TRIPS("Voyages", TouristIcons.Trips),

	/** Frise du voyage courant. */
	TIMELINE("Frise", TouristIcons.Timeline),

	/** Carte du voyage courant. */
	MAP("Carte", TouristIcons.Map),

	/** Conseils pratiques du voyage courant. */
	TIPS("Conseils", TouristIcons.Tips),
}

/**
 * Barre de navigation du bas (6.1), compactée à la demande de Mathieu (59 dp au lieu de 76) : fond blanc,
 * bordure haute ; élément actif sur une pilule 56 × 28 dp teintée, icône et libellé en bleu foncé.
 */
@Composable
fun TouristBottomBar(
	inSelected: AppTab,
	onSelect: (AppTab) -> Unit,
	modifier: Modifier = Modifier,
) {
	val vColors = Tourist.colors
	Column(modifier.fillMaxWidth().background(vColors.surface)) {
		Box(Modifier.fillMaxWidth().height(1.dp).background(vColors.border))
		Row(
			Modifier.fillMaxWidth().heightIn(min = 58.dp).padding(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
			horizontalArrangement = Arrangement.SpaceAround,
			verticalAlignment = Alignment.Top,
		) {
			AppTab.entries.forEach { vTab ->
				val vActive = vTab == inSelected
				val vTint = if (vActive) vColors.brandStrong else vColors.muted
				Column(
					Modifier
						.widthIn(min = 72.dp)
						.clip(RoundedCornerShape(12.dp))
						.selectable(selected = vActive, onClick = { onSelect(vTab) }, role = Role.Tab),
					horizontalAlignment = Alignment.CenterHorizontally,
					verticalArrangement = Arrangement.spacedBy(2.dp),
				) {
					Box(
						Modifier.size(width = 56.dp, height = 28.dp).clip(RoundedCornerShape(14.dp)).background(if (vActive) vColors.brandTint else Color.Transparent),
						contentAlignment = Alignment.Center,
					) {
						Icon(vTab.icon, contentDescription = null, tint = vTint, modifier = Modifier.size(22.dp))
					}
					Text(
						vTab.label,
						style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (vActive) FontWeight.Bold else FontWeight.SemiBold),
						color = vTint,
					)
				}
			}
		}
		Spacer(Modifier.navigationBarsPadding())
	}
}

/**
 * Bouton flottant rond (6.2) : 56 dp, bleu foncé, icône blanche de 26 dp, ombre bleue douce, sans libellé
 * visible ([inDescription] est lu par TalkBack).
 */
@Composable
fun RoundFab(
	inDescription: String,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
	inIcon: ImageVector = TouristIcons.AddBold,
) {
	val vColors = Tourist.colors
	Surface(
		onClick = onClick,
		shape = CircleShape,
		color = vColors.brandStrong,
		modifier = modifier
			.size(56.dp)
			.shadow(20.dp, CircleShape, ambientColor = vColors.brandStrong.copy(alpha = 0.28f), spotColor = vColors.brandStrong.copy(alpha = 0.28f))
			.semantics { contentDescription = inDescription },
	) {
		Box(contentAlignment = Alignment.Center) {
			Icon(inIcon, contentDescription = null, tint = vColors.onBrandStrong, modifier = Modifier.size(26.dp))
		}
	}
}

/**
 * Apparence d'un bouton rond à icône.
 */
enum class CircleStyle {
	/** Sans fond (barres supérieures). */
	PLAIN,

	/** Blanc bordé (« Rechercher » de l'accueil). */
	OUTLINED,

	/** Blanc avec ombre légère (posé sur la carte ou sur une photo). */
	FLOATING,

	/** Blanc translucide sur le bleu de marque (en-tête de fiche lieu). */
	TRANSLUCENT,
}

/**
 * Bouton rond à icône, 44 dp par défaut (cible tactile minimale).
 */
@Composable
fun CircleIconButton(
	inIcon: ImageVector,
	inDescription: String,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
	inStyle: CircleStyle = CircleStyle.PLAIN,
	inSize: Dp = 44.dp,
	inIconSize: Dp = 22.dp,
	inTint: Color = Tourist.colors.ink,
) {
	val vColors = Tourist.colors
	val vBackground = when (inStyle) {
		CircleStyle.PLAIN -> Color.Transparent
		CircleStyle.OUTLINED -> vColors.surface
		CircleStyle.FLOATING -> vColors.surface.copy(alpha = 0.96f)
		CircleStyle.TRANSLUCENT -> Color.White.copy(alpha = 0.16f)
	}
	Surface(
		onClick = onClick,
		shape = CircleShape,
		color = vBackground,
		border = if (inStyle == CircleStyle.OUTLINED) BorderStroke(1.dp, vColors.border) else null,
		shadowElevation = if (inStyle == CircleStyle.FLOATING) 4.dp else 0.dp,
		modifier = modifier.size(inSize).semantics { contentDescription = inDescription },
	) {
		Box(contentAlignment = Alignment.Center) {
			Icon(inIcon, contentDescription = null, tint = inTint, modifier = Modifier.size(inIconSize))
		}
	}
}

/**
 * Barre supérieure (Nouveau voyage, Frise) : retour à gauche, titre à empattements, actions à droite.
 */
@Composable
fun TopBar(
	onBack: () -> Unit,
	modifier: Modifier = Modifier,
	inTitle: String = "",
	inBackDescription: String = "Retour",
	inActions: @Composable RowScope.() -> Unit = {},
) {
	Row(
		modifier.fillMaxWidth().height(72.dp).padding(start = 12.dp, end = 12.dp, top = 16.dp, bottom = 8.dp),
		verticalAlignment = Alignment.CenterVertically,
		horizontalArrangement = Arrangement.spacedBy(8.dp),
	) {
		CircleIconButton(TouristIcons.Back, inBackDescription, onBack, inIconSize = 24.dp)
		Text(
			inTitle,
			style = MaterialTheme.typography.titleLarge.copy(lineHeight = 28.sp),
			color = Tourist.colors.ink,
			maxLines = 1,
			overflow = TextOverflow.Ellipsis,
			modifier = Modifier.weight(1f).semantics { heading() },
		)
		inActions()
	}
}

/**
 * Puce de filtre (6.5) : 36 dp, pilule ; choisie en bleu foncé texte blanc gras, sinon blanche bordée.
 */
@Composable
fun TouristFilterChip(
	inText: String,
	inSelected: Boolean,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
) {
	val vColors = Tourist.colors
	Box(
		modifier
			.heightIn(min = 36.dp)
			.clip(RoundedCornerShape(18.dp))
			.background(if (inSelected) vColors.brandStrong else vColors.surface)
			.then(if (inSelected) Modifier else Modifier.border(1.dp, vColors.border, RoundedCornerShape(18.dp)))
			.selectable(selected = inSelected, onClick = onClick, role = Role.Tab)
			.padding(horizontal = 16.dp, vertical = 8.dp),
		contentAlignment = Alignment.Center,
	) {
		Text(
			inText,
			fontSize = 14.sp,
			lineHeight = 20.sp,
			fontWeight = if (inSelected) FontWeight.Bold else FontWeight.SemiBold,
			fontFamily = MaterialTheme.typography.bodyMedium.fontFamily,
			color = if (inSelected) vColors.onBrandStrong else vColors.ink,
			maxLines = 1,
		)
	}
}

/**
 * Bouton plein bleu foncé (« C'est parti ! », « Voir la fiche », « Afficher le billet »).
 */
@Composable
fun PrimaryButton(
	inText: String,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
	inIcon: ImageVector? = null,
	inHeight: Dp = 56.dp,
	inEnabled: Boolean = true,
) {
	val vColors = Tourist.colors
	val vInteraction = remember { MutableInteractionSource() }
	val vPressed by vInteraction.collectIsPressedAsState()
	Surface(
		onClick = onClick,
		enabled = inEnabled,
		shape = RoundedCornerShape(16.dp),
		color = when {
			!inEnabled -> vColors.brandStrong.copy(alpha = 0.4f)
			vPressed -> vColors.brandStrongPressed
			else -> vColors.brandStrong
		},
		interactionSource = vInteraction,
		modifier = modifier.heightIn(min = inHeight),
	) {
		ButtonContent(inText, inIcon, vColors.onBrandStrong, if (inHeight >= 56.dp) 17.sp else 15.sp)
	}
}

/**
 * Bouton teinté (« Sur la carte », « Itinéraire », « Partager »).
 */
@Composable
fun TonalButton(
	inText: String,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
	inIcon: ImageVector? = null,
	inHeight: Dp = 52.dp,
) {
	val vColors = Tourist.colors
	Surface(onClick = onClick, shape = RoundedCornerShape(16.dp), color = vColors.brandTint, modifier = modifier.heightIn(min = inHeight)) {
		ButtonContent(inText, inIcon, vColors.brandStrong, 15.sp)
	}
}

/**
 * Contenu centré d'un bouton : icône de 18 dp et libellé gras.
 */
@Composable
private fun ButtonContent(
	inText: String,
	inIcon: ImageVector?,
	inColor: Color,
	inFontSize: androidx.compose.ui.unit.TextUnit,
) {
	Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
		if (inIcon != null) {
			Icon(inIcon, contentDescription = null, tint = inColor, modifier = Modifier.size(18.dp))
			Spacer(Modifier.width(8.dp))
		}
		Text(inText, style = MaterialTheme.typography.labelLarge.copy(fontSize = inFontSize), color = inColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
	}
}

/**
 * Pilule teintée d'action courte (« + Étape », « + Ajouter »), 36 dp ; transparente si [inFilled] est faux.
 */
@Composable
fun SmallActionPill(
	inText: String,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
	inIcon: ImageVector? = TouristIcons.Add,
	inFilled: Boolean = true,
) {
	val vColors = Tourist.colors
	Row(
		modifier
			.heightIn(min = 36.dp)
			.clip(RoundedCornerShape(18.dp))
			.background(if (inFilled) vColors.brandTint else Color.Transparent)
			.clickable(onClick = onClick, role = Role.Button)
			// Maquettes : « + Étape » (teinté) 10/14 dp et 6 dp d'écart, « + Ajouter » (transparent) 8/12 dp et 4 dp.
			.padding(start = if (inFilled) 10.dp else 8.dp, end = if (inFilled) 14.dp else 12.dp, top = 8.dp, bottom = 8.dp),
		verticalAlignment = Alignment.CenterVertically,
		horizontalArrangement = Arrangement.spacedBy(if (inFilled) 6.dp else 4.dp),
	) {
		if (inIcon != null) Icon(inIcon, contentDescription = null, tint = vColors.brandStrong, modifier = Modifier.size(18.dp))
		Text(inText, fontSize = 14.sp, fontWeight = FontWeight.Bold, fontFamily = MaterialTheme.typography.bodyMedium.fontFamily, color = vColors.brandStrong)
	}
}

/**
 * Pastille d'information teintée (« 3 jours », « 14 étapes ») : 30 dp, rayon 10 dp.
 */
@Composable
fun InfoPill(
	inIcon: ImageVector,
	inText: String,
	modifier: Modifier = Modifier,
) {
	val vColors = Tourist.colors
	Row(
		modifier.height(30.dp).clip(RoundedCornerShape(10.dp)).background(vColors.brandTint).padding(horizontal = 10.dp),
		verticalAlignment = Alignment.CenterVertically,
		horizontalArrangement = Arrangement.spacedBy(6.dp),
	) {
		Icon(inIcon, contentDescription = null, tint = vColors.brandStrong, modifier = Modifier.size(15.dp))
		Text(inText, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, fontFamily = MaterialTheme.typography.bodyMedium.fontFamily, color = vColors.brandStrong, maxLines = 1)
	}
}

/**
 * Étiquette pilule teintée de catégorie (« Musée ») : 26 dp, texte bleu foncé 12 sp gras.
 */
@Composable
fun CategoryTag(
	inText: String,
	modifier: Modifier = Modifier,
) {
	val vColors = Tourist.colors
	Box(modifier.height(26.dp).clip(RoundedCornerShape(13.dp)).background(vColors.brandTint).padding(horizontal = 10.dp), contentAlignment = Alignment.Center) {
		Text(inText, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = MaterialTheme.typography.bodyMedium.fontFamily, color = vColors.brandStrong)
	}
}

/**
 * Pastille de nombre (compteur de pièces jointes) : 22 dp, teintée, 12 sp extra-gras.
 */
@Composable
fun CountBadge(
	inCount: Int,
	modifier: Modifier = Modifier,
) {
	val vColors = Tourist.colors
	Box(
		modifier.heightIn(min = 22.dp).widthIn(min = 22.dp).clip(RoundedCornerShape(11.dp)).background(vColors.brandTint).padding(horizontal = 6.dp),
		contentAlignment = Alignment.Center,
	) {
		Text("$inCount", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, fontFamily = MaterialTheme.typography.bodyMedium.fontFamily, color = vColors.brandStrong)
	}
}

/**
 * Étiquette d'accent de destination (« Cap sur Lisbonne dans 88 jours ») : 28 dp, couleur de la ville.
 */
@Composable
fun AccentLabel(
	inText: String,
	modifier: Modifier = Modifier,
) {
	val vAccent = Tourist.accent
	Box(modifier.height(28.dp).clip(RoundedCornerShape(14.dp)).background(vAccent.color).padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
		Text(
			inText,
			fontSize = 12.sp,
			fontWeight = FontWeight.Bold,
			letterSpacing = 0.2.sp,
			fontFamily = MaterialTheme.typography.bodyMedium.fontFamily,
			color = vAccent.onColor,
			maxLines = 1,
			overflow = TextOverflow.Ellipsis,
		)
	}
}

/**
 * Badge « Billet » (6.8) : pilule de 18 dp, fond et texte des billets, icône de 11 dp.
 */
@Composable
fun TicketBadge(modifier: Modifier = Modifier) {
	val vColors = Tourist.colors
	Row(
		modifier.height(18.dp).clip(RoundedCornerShape(9.dp)).background(vColors.ticketBg).padding(horizontal = 7.dp),
		verticalAlignment = Alignment.CenterVertically,
		horizontalArrangement = Arrangement.spacedBy(4.dp),
	) {
		Icon(TouristIcons.TicketBadge, contentDescription = null, tint = vColors.ticketFg, modifier = Modifier.size(11.dp))
		Text("Billet", fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold, fontFamily = MaterialTheme.typography.bodyMedium.fontFamily, color = vColors.ticketFg)
	}
}

/**
 * Tampon « VISITÉ » (6.4) des voyages passés : bordure de 2 dp et texte de la couleur [inColor], tourné de −8°.
 */
@Composable
fun VisitedStamp(
	inColor: Color,
	modifier: Modifier = Modifier,
) {
	Box(
		modifier
			.rotate(-8f)
			.height(26.dp)
			.border(2.dp, inColor, RoundedCornerShape(6.dp))
			.padding(horizontal = 8.dp)
			.semantics { contentDescription = "Voyage terminé" },
		contentAlignment = Alignment.Center,
	) {
		Text("VISITÉ", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp, fontFamily = MaterialTheme.typography.bodyMedium.fontFamily, color = inColor)
	}
}

/**
 * Onglets de jours en étiquettes de bagage (6.6) : [inHeight] de haut, répartis en largeur (défilement au-delà
 * de 3), coins gauches coupés, œillet, date sur une ligne (« Sam. 13 mars ») ; le jour choisi prend l'accent
 * de la destination.
 */
@Composable
fun DayTagTabs(
	inFirstEpochDay: Long,
	inDayCount: Int,
	inSelected: Int,
	onSelect: (Int) -> Unit,
	modifier: Modifier = Modifier,
	inHeight: Dp = 40.dp,
) {
	val vTabs: @Composable (Modifier) -> Unit = { vItemModifier ->
		(0 until inDayCount).forEach { vIndex ->
			DayTag(inFirstEpochDay + vIndex, vIndex == inSelected, onClick = { onSelect(vIndex) }, modifier = vItemModifier.height(inHeight))
		}
	}
	if (inDayCount <= 3) {
		Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { vTabs(Modifier.weight(1f)) }
	} else {
		Row(modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) { vTabs(Modifier.width(112.dp)) }
	}
}

/**
 * Étiquette de bagage d'un jour : œillet, jour abrégé (« Sam. ») et date (« 13 mars »).
 */
@Composable
private fun DayTag(
	inEpochDay: Long,
	inSelected: Boolean,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
) {
	val vColors = Tourist.colors
	val vAccent = Tourist.accent
	val vShape = remember { LuggageTagShape() }
	Row(
		modifier
			.clip(vShape)
			.background(if (inSelected) vAccent.color else vColors.surface)
			.selectable(selected = inSelected, onClick = onClick, role = Role.Tab)
			.padding(start = 12.dp, end = 6.dp),
		verticalAlignment = Alignment.CenterVertically,
		horizontalArrangement = Arrangement.spacedBy(6.dp),
	) {
		Box(
			Modifier
				.size(8.dp)
				.clip(CircleShape)
				.background(vColors.background)
				.border(2.dp, if (inSelected) vAccent.ring else vColors.tagEyelet, CircleShape),
		)
		// Date sur une seule ligne (demande de Mathieu) : « Sam. » discret puis « 13 mars » en gras. Le texte
		// se réduit de 14 à 11 sp pour les mois les plus longs (« Mer. 30 sept. ») plutôt que d'être coupé.
		BasicText(
			buildAnnotatedString {
				withStyle(SpanStyle(fontWeight = FontWeight.SemiBold, color = if (inSelected) vAccent.onColorSubtle else vColors.muted)) {
					append(Formats.weekDay(inEpochDay))
				}
				append(' ')
				withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = if (inSelected) vAccent.onColor else vColors.ink)) {
					append(Formats.dayMonth(inEpochDay))
				}
			},
			style = TextStyle(fontFamily = MaterialTheme.typography.bodyMedium.fontFamily, fontSize = 14.sp, lineHeight = 18.sp),
			maxLines = 1,
			softWrap = false,
			autoSize = TextAutoSize.StepBased(minFontSize = 11.sp, maxFontSize = 14.sp, stepSize = 0.5.sp),
		)
	}
}

/**
 * Puces de jour de la carte (« Ven. 12 », « Sam. 13 ») : le jour actif en bleu foncé.
 */
@Composable
fun DayPills(
	inFirstEpochDay: Long,
	inDayCount: Int,
	inSelected: Int,
	onSelect: (Int) -> Unit,
	modifier: Modifier = Modifier,
) {
	Row(modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
		(0 until inDayCount).forEach { vIndex ->
			TouristFilterChip(Formats.weekDayNumber(inFirstEpochDay + vIndex), vIndex == inSelected, onClick = { onSelect(vIndex) })
		}
	}
}

/**
 * Style de la vignette d'icône d'une tuile.
 */
enum class TileTone {
	/** Teinte de marque. */
	BRAND,

	/** Teinte des billets (« Urgences »). */
	TICKET,
}

/**
 * Tuile d'info (6.11) : carte blanche, libellé discret et valeur grasse, avec une vignette d'icône de 40 dp
 * si [inIcon] est donné.
 */
@Composable
fun InfoTile(
	inLabel: String,
	inValue: String,
	modifier: Modifier = Modifier,
	inIcon: ImageVector? = null,
	inTone: TileTone = TileTone.BRAND,
	inValueSize: Float = 17f,
) {
	val vColors = Tourist.colors
	Row(
		modifier.clip(RoundedCornerShape(if (inIcon != null) 18.dp else 16.dp)).background(vColors.surface).padding(horizontal = if (inIcon != null) 14.dp else 14.dp, vertical = 12.dp),
		verticalAlignment = Alignment.CenterVertically,
		horizontalArrangement = Arrangement.spacedBy(12.dp),
	) {
		if (inIcon != null) {
			IconTile(inIcon, inTone)
		}
		Column(verticalArrangement = Arrangement.spacedBy(if (inIcon != null) 2.dp else 4.dp)) {
			Text(inLabel, fontSize = 12.sp, lineHeight = 16.sp, fontFamily = MaterialTheme.typography.bodyMedium.fontFamily, color = vColors.muted)
			Text(
				inValue,
				fontSize = inValueSize.sp,
				lineHeight = (inValueSize + 5).sp,
				fontWeight = FontWeight.Bold,
				fontFamily = MaterialTheme.typography.bodyMedium.fontFamily,
				color = vColors.ink,
				maxLines = 2,
				overflow = TextOverflow.Ellipsis,
			)
		}
	}
}

/**
 * Vignette d'icône carrée arrondie de 40 dp (tuiles, lignes de conseils).
 */
@Composable
fun IconTile(
	inIcon: ImageVector,
	inTone: TileTone = TileTone.BRAND,
	modifier: Modifier = Modifier,
	inSize: Dp = 40.dp,
) {
	val vColors = Tourist.colors
	Box(
		modifier.size(inSize).clip(RoundedCornerShape(12.dp)).background(if (inTone == TileTone.TICKET) vColors.ticketBg else vColors.brandTint),
		contentAlignment = Alignment.Center,
	) {
		Icon(inIcon, contentDescription = null, tint = if (inTone == TileTone.TICKET) vColors.ticketFg else vColors.brandStrong, modifier = Modifier.size(inSize * 0.5f))
	}
}

/**
 * Description courte d'une pièce jointe : « PDF · 2 pages · hors connexion », « Image · hors connexion ».
 */
fun attachmentMeta(inAttachment: Attachment): String = buildString {
	append(
		when {
			inAttachment.isPdf -> "PDF"
			inAttachment.isImage -> "Image"
			else -> "Document"
		},
	)
	if (inAttachment.pageCount > 0) append(if (inAttachment.pageCount == 1) " · 1 page" else " · ${inAttachment.pageCount} pages")
	append(" · hors connexion")
}

/**
 * Pièce jointe (6.9) : carte blanche, vignette de 44 dp, titre et description, chevron. Variante billet :
 * encoches semi-circulaires au milieu des bords et talon pointillé entre la vignette et le texte.
 */
@Composable
fun AttachmentRow(
	inAttachment: Attachment,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
	inMeta: String = attachmentMeta(inAttachment),
) {
	val vColors = Tourist.colors
	val vTicket = inAttachment.isTicket
	Box(modifier.fillMaxWidth()) {
		Row(
			Modifier
				.fillMaxWidth()
				.clip(RoundedCornerShape(16.dp))
				.background(vColors.surface)
				.clickable(onClick = onClick)
				.padding(12.dp),
			verticalAlignment = Alignment.CenterVertically,
			horizontalArrangement = Arrangement.spacedBy(12.dp),
		) {
			Box(
				Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(if (vTicket) vColors.ticketBg else vColors.brandTint),
				contentAlignment = Alignment.Center,
			) {
				Icon(inAttachment.roleIcon, contentDescription = null, tint = if (vTicket) vColors.ticketFg else vColors.brandStrong, modifier = Modifier.size(22.dp))
			}
			if (vTicket) {
				DashedLine(vColors.border, Modifier.height(48.dp), inVertical = true, inThickness = 1.5.dp)
			}
			Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
				Text(inAttachment.displayTitle, style = MaterialTheme.typography.titleSmall, color = vColors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
				Text(inMeta, fontSize = 12.5.sp, lineHeight = 18.sp, fontFamily = MaterialTheme.typography.bodyMedium.fontFamily, color = vColors.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
			}
			Icon(TouristIcons.ChevronRight, contentDescription = null, tint = vColors.muted, modifier = Modifier.size(20.dp))
		}
		if (vTicket) {
			Box(Modifier.align(Alignment.CenterStart).offset(x = (-8).dp).size(16.dp).clip(CircleShape).background(vColors.background))
			Box(Modifier.align(Alignment.CenterEnd).offset(x = 8.dp).size(16.dp).clip(CircleShape).background(vColors.background))
		}
	}
}

/**
 * Bouton « Joindre un billet, un PDF ou une photo » (6.9) : 52 dp, bordure pointillée, texte bleu foncé.
 */
@Composable
fun AttachButton(
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
	inText: String = "Joindre un billet, un PDF ou une photo",
) {
	val vColors = Tourist.colors
	Row(
		modifier
			.fillMaxWidth()
			.height(52.dp)
			.clip(RoundedCornerShape(16.dp))
			.drawBehind {
				drawRoundRect(
					color = vColors.dashedBorder,
					cornerRadius = CornerRadius(16.dp.toPx()),
					style = Stroke(width = 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))),
				)
			}
			.clickable(onClick = onClick, role = Role.Button),
		horizontalArrangement = Arrangement.Center,
		verticalAlignment = Alignment.CenterVertically,
	) {
		Icon(TouristIcons.Attach, contentDescription = null, tint = vColors.brandStrong, modifier = Modifier.size(18.dp))
		Spacer(Modifier.width(8.dp))
		Text(inText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = MaterialTheme.typography.bodyMedium.fontFamily, color = vColors.brandStrong)
	}
}

/**
 * Libellé d'un champ (« Où allez-vous ? »), 14 sp demi-gras, avec un complément discret (« (facultatif) »).
 */
@Composable
fun FieldLabel(
	inText: String,
	modifier: Modifier = Modifier,
	inHint: String = "",
) {
	val vColors = Tourist.colors
	Row(modifier) {
		Text(inText, fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, fontFamily = MaterialTheme.typography.bodyMedium.fontFamily, color = vColors.ink)
		if (inHint.isNotEmpty()) {
			Text(" $inHint", fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, fontFamily = MaterialTheme.typography.bodyMedium.fontFamily, color = vColors.muted)
		}
	}
}

/**
 * Champ des maquettes : 52 dp, rayon 14 dp, bordure de 1,5 dp (bleue une fois actif), icône à gauche.
 * Sans [onValueChange], le champ est en lecture seule et cliquable ([onClick], ex. sélecteur de date).
 */
@Composable
fun TouristField(
	inValue: String,
	inIcon: ImageVector,
	modifier: Modifier = Modifier,
	onValueChange: ((String) -> Unit)? = null,
	onClick: (() -> Unit)? = null,
	inPlaceholder: String = "",
	inLabel: String = inPlaceholder,
	inIconTint: Color? = null,
	inCapitalization: KeyboardCapitalization = KeyboardCapitalization.Sentences,
	inImeAction: ImeAction = ImeAction.Done,
	onImeAction: () -> Unit = {},
	inTextStyle: TextStyle = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
	inSingleLine: Boolean = true,
	inMinHeight: Dp = 52.dp,
) {
	val vColors = Tourist.colors
	val vInteraction = remember { MutableInteractionSource() }
	val vFocused by vInteraction.collectIsFocusedAsState()
	val vStyle = inTextStyle.copy(fontFamily = MaterialTheme.typography.bodyMedium.fontFamily, color = vColors.ink)
	val vShape = RoundedCornerShape(14.dp)
	Row(
		modifier
			.fillMaxWidth()
			.heightIn(min = inMinHeight)
			.clip(vShape)
			.background(vColors.surface)
			.border(1.5.dp, if (vFocused) vColors.brand else vColors.border, vShape)
			.then(if (onValueChange == null && onClick != null) Modifier.clickable(onClick = onClick, role = Role.Button) else Modifier)
			.padding(horizontal = 14.dp)
			.semantics { contentDescription = inLabel },
		verticalAlignment = Alignment.CenterVertically,
		horizontalArrangement = Arrangement.spacedBy(10.dp),
	) {
		Icon(inIcon, contentDescription = null, tint = inIconTint ?: if (vFocused) vColors.brandStrong else vColors.muted, modifier = Modifier.size(20.dp))
		if (onValueChange != null) {
			BasicTextField(
				value = inValue,
				onValueChange = onValueChange,
				singleLine = inSingleLine,
				textStyle = vStyle,
				cursorBrush = SolidColor(vColors.brand),
				interactionSource = vInteraction,
				keyboardOptions = KeyboardOptions(capitalization = inCapitalization, imeAction = inImeAction),
				keyboardActions = KeyboardActions(onAny = { onImeAction() }),
				modifier = Modifier.weight(1f).padding(vertical = 14.dp),
				decorationBox = { vInner ->
					Box {
						if (inValue.isEmpty()) Text(inPlaceholder, style = vStyle.copy(fontWeight = FontWeight.Medium), color = Color(0xFF6B7486))
						vInner()
					}
				},
			)
		} else {
			Text(
				inValue.ifEmpty { inPlaceholder },
				style = vStyle,
				color = if (inValue.isEmpty()) vColors.muted else vColors.ink,
				maxLines = 1,
				overflow = TextOverflow.Ellipsis,
				modifier = Modifier.weight(1f),
			)
		}
	}
}

/**
 * Titre de section à empattements (« Autres voyages », « Pièces jointes »), avec un compteur et une
 * action à droite.
 */
@Composable
fun SectionHeader(
	inTitle: String,
	modifier: Modifier = Modifier,
	inCount: Int? = null,
	inSize: Float = 18f,
	inEnd: @Composable RowScope.() -> Unit = {},
) {
	Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
		Text(
			inTitle,
			style = MaterialTheme.typography.titleMedium.copy(fontSize = inSize.sp),
			color = Tourist.colors.ink,
			modifier = Modifier.semantics { heading() },
		)
		if (inCount != null) {
			Spacer(Modifier.width(8.dp))
			CountBadge(inCount)
		}
		Spacer(Modifier.weight(1f))
		inEnd()
	}
}

/**
 * Lien d'action (« Tout voir »), 14 sp demi-gras bleu foncé, avec une cible tactile suffisante.
 */
@Composable
fun TextLink(
	inText: String,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
) {
	Box(modifier.heightIn(min = 44.dp).clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick, role = Role.Button).padding(horizontal = 4.dp), contentAlignment = Alignment.Center) {
		Text(inText, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, fontFamily = MaterialTheme.typography.bodyMedium.fontFamily, color = Tourist.colors.brandStrong)
	}
}

/**
 * Poignée de panneau (bottom sheet).
 */
@Composable
fun SheetHandle(modifier: Modifier = Modifier) {
	Box(modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp), contentAlignment = Alignment.Center) {
		Box(Modifier.size(width = 36.dp, height = 4.dp).clip(RoundedCornerShape(2.dp)).background(Tourist.colors.sheetHandle))
	}
}

/**
 * Trait pointillé, horizontal ou vertical.
 */
@Composable
fun DashedLine(
	inColor: Color,
	modifier: Modifier = Modifier,
	inVertical: Boolean = false,
	inThickness: Dp = 1.5.dp,
) {
	Canvas(if (inVertical) modifier.width(inThickness).fillMaxHeight() else modifier.height(inThickness).fillMaxWidth()) {
		val vEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))
		if (inVertical) {
			drawLine(inColor, Offset(size.width / 2, 0f), Offset(size.width / 2, size.height), size.width, pathEffect = vEffect)
		} else {
			drawLine(inColor, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), size.height, pathEffect = vEffect)
		}
	}
}

/**
 * État vide d'un écran : titre à empattements, explication et action éventuelle.
 */
@Composable
fun EmptyState(
	inTitle: String,
	inText: String,
	modifier: Modifier = Modifier,
	inIcon: ImageVector = TouristIcons.Trips,
	inAction: (@Composable () -> Unit)? = null,
) {
	Column(
		modifier.fillMaxSize().padding(horizontal = kScreenPadding, vertical = 32.dp),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
	) {
		IconTile(inIcon, inSize = 64.dp)
		Text(inTitle, style = MaterialTheme.typography.titleLarge, color = Tourist.colors.ink, textAlign = TextAlign.Center)
		Text(inText, style = MaterialTheme.typography.bodyMedium, color = Tourist.colors.muted, textAlign = TextAlign.Center)
		inAction?.invoke()
	}
}

/**
 * Initiale d'une ville sur la vignette d'un voyage (6.4) : 48 dp, rayon 14 dp, Fraunces 22 sp.
 */
@Composable
fun CityInitial(
	inCity: String,
	inColor: Color,
	inTextColor: Color,
	modifier: Modifier = Modifier,
) {
	Box(modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(inColor), contentAlignment = Alignment.Center) {
		Text(inCity.trim().take(1).uppercase(), fontFamily = kFraunces, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = inTextColor)
	}
}
