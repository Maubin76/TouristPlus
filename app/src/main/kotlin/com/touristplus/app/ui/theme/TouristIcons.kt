package com.touristplus.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * Élément d'une icône au trait, comme dans le SVG des maquettes.
 */
private sealed interface Shape24 {
	/**
	 * Tracé SVG.
	 *
	 * @property d données du tracé.
	 */
	data class P(val d: String) : Shape24

	/**
	 * Cercle.
	 *
	 * @property cx abscisse du centre.
	 * @property cy ordonnée du centre.
	 * @property r rayon.
	 */
	data class C(val cx: Float, val cy: Float, val r: Float) : Shape24

	/**
	 * Rectangle arrondi.
	 *
	 * @property x gauche.
	 * @property y haut.
	 * @property w largeur.
	 * @property h hauteur.
	 * @property rx rayon des coins.
	 */
	data class R(val x: Float, val y: Float, val w: Float, val h: Float, val rx: Float = 0f) : Shape24
}

/**
 * Tracé SVG équivalent à l'élément [inShape].
 */
private fun pathOf(inShape: Shape24): String = when (inShape) {
	is Shape24.P -> inShape.d
	is Shape24.C -> with(inShape) { "M${cx - r} ${cy}a$r $r 0 1 0 ${2 * r} 0a$r $r 0 1 0 ${-2 * r} 0" }
	is Shape24.R -> with(inShape) {
		if (rx <= 0f) {
			"M$x ${y}h${w}v${h}h${-w}z"
		} else {
			"M${x + rx} ${y}h${w - 2 * rx}a$rx $rx 0 0 1 $rx ${rx}v${h - 2 * rx}a$rx $rx 0 0 1 ${-rx} ${rx}h${-(w - 2 * rx)}a$rx $rx 0 0 1 ${-rx} ${-rx}v${-(h - 2 * rx)}a$rx $rx 0 0 1 $rx ${-rx}z"
		}
	}
}

/**
 * Icône au trait 24 × 24 (bouts et angles arrondis), d'épaisseur [inStroke], faite des éléments [inShapes].
 * La couleur est donnée par la teinte de l'Icon.
 */
private fun strokeIcon(inName: String, inStroke: Float, vararg inShapes: Shape24): ImageVector {
	val vBuilder = ImageVector.Builder(name = inName, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
	inShapes.forEach { vShape ->
		vBuilder.addPath(
			pathData = PathParser().parsePathString(pathOf(vShape)).toNodes(),
			fill = null,
			stroke = SolidColor(Color.Black),
			strokeLineWidth = inStroke,
			strokeLineCap = StrokeCap.Round,
			strokeLineJoin = StrokeJoin.Round,
		)
	}
	return vBuilder.build()
}

/**
 * Icônes au trait des maquettes de Claude Design (docs/design/handoff/source), reprises à l'identique.
 */
object TouristIcons {
	/** Retour (chevron gauche). */
	val Back: ImageVector by lazy { strokeIcon("Back", 2f, Shape24.P("m15 18-6-6 6-6")) }

	/** Chevron droit des lignes de liste. */
	val ChevronRight: ImageVector by lazy { strokeIcon("ChevronRight", 2f, Shape24.P("m9 18 6-6-6-6")) }

	/** Fermer. */
	val Close: ImageVector by lazy { strokeIcon("Close", 2f, Shape24.P("M6 6l12 12M18 6 6 18")) }

	/** Plus d'options (trois points). */
	val More: ImageVector by lazy { strokeIcon("More", 2.6f, Shape24.P("M5 12h.01M12 12h.01M19 12h.01")) }

	/** Ajouter. */
	val Add: ImageVector by lazy { strokeIcon("Add", 2.2f, Shape24.P("M12 5v14M5 12h14")) }

	/** Ajouter, trait épais (bouton flottant). */
	val AddBold: ImageVector by lazy { strokeIcon("AddBold", 2.4f, Shape24.P("M12 5v14M5 12h14")) }

	/** Rechercher. */
	val Search: ImageVector by lazy { strokeIcon("Search", 2f, Shape24.C(11f, 11f, 7f), Shape24.P("m20 20-3.5-3.5")) }

	/** Modifier (crayon). */
	val Edit: ImageVector by lazy { strokeIcon("Edit", 2f, Shape24.P("M4 20h4L19 9l-4-4L4 16z"), Shape24.P("m14 6 4 4")) }

	/** Partager. */
	val Share: ImageVector by lazy {
		strokeIcon("Share", 2f, Shape24.P("M12 3v13"), Shape24.P("m7 8 5-5 5 5"), Shape24.P("M5 14v5a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2v-5"))
	}

	/** Télécharger. */
	val Download: ImageVector by lazy { strokeIcon("Download", 2f, Shape24.P("M12 4v12"), Shape24.P("m7 11 5 5 5-5"), Shape24.P("M5 20h14")) }

	/** Luminosité. */
	val Sun: ImageVector by lazy {
		strokeIcon("Sun", 2f, Shape24.C(12f, 12f, 4f), Shape24.P("M12 2v2M12 20v2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M2 12h2M20 12h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4"))
	}

	/** Coche dans un cercle (« Disponible hors connexion »). */
	val CheckCircle: ImageVector by lazy { strokeIcon("CheckCircle", 2f, Shape24.C(12f, 12f, 9f), Shape24.P("m8 12 3 3 5-6")) }

	/** Fond de carte (calques). */
	val Layers: ImageVector by lazy { strokeIcon("Layers", 2f, Shape24.P("m12 3 9 5-9 5-9-5z"), Shape24.P("m3 13 9 5 9-5")) }

	/** Ma position. */
	val MyLocation: ImageVector by lazy {
		strokeIcon("MyLocation", 2f, Shape24.C(12f, 12f, 3f), Shape24.C(12f, 12f, 7f), Shape24.P("M12 2v3M12 19v3M2 12h3M19 12h3"))
	}

	/** Itinéraire (flèche de navigation). */
	val Navigate: ImageVector by lazy { strokeIcon("Navigate", 2f, Shape24.P("m3 11 18-8-8 18-2-8z")) }

	/** Billet (badge, trait épais). */
	val TicketBadge: ImageVector by lazy { strokeIcon("TicketBadge", 2.4f, Shape24.P("M3 7h18v3a2 2 0 0 0 0 4v3H3v-3a2 2 0 0 0 0-4z")) }

	/** Billet avec talon. */
	val Ticket: ImageVector by lazy { strokeIcon("Ticket", 2f, Shape24.P("M3 7h18v3a2 2 0 0 0 0 4v3H3v-3a2 2 0 0 0 0-4z"), Shape24.P("M14 7v10")) }

	/** Calendrier. */
	val Calendar: ImageVector by lazy { strokeIcon("Calendar", 2f, Shape24.R(3f, 5f, 18f, 16f, 2f), Shape24.P("M3 10h18M8 3v4M16 3v4")) }

	/** Repère de lieu. */
	val Pin: ImageVector by lazy { strokeIcon("Pin", 2f, Shape24.P("M12 21s-7-6.2-7-11a7 7 0 0 1 14 0c0 4.8-7 11-7 11z"), Shape24.C(12f, 10f, 2.5f)) }

	/** Appareil photo. */
	val Camera: ImageVector by lazy {
		strokeIcon("Camera", 2f, Shape24.P("M4 8h3l2-3h6l2 3h3a1 1 0 0 1 1 1v10a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1V9a1 1 0 0 1 1-1z"), Shape24.C(12f, 13.5f, 3.5f))
	}

	/** Horloge. */
	val Clock: ImageVector by lazy { strokeIcon("Clock", 2f, Shape24.C(12f, 12f, 9f), Shape24.P("M12 7v5l3 2")) }

	/** Logement. */
	val Home: ImageVector by lazy { strokeIcon("Home", 2f, Shape24.P("M3 11 12 4l9 7"), Shape24.P("M5 10v10h14V10"), Shape24.P("M10 20v-5h4v5")) }

	/** Image. */
	val Image: ImageVector by lazy { strokeIcon("Image", 2f, Shape24.R(3f, 4f, 18f, 16f, 2f), Shape24.C(9f, 10f, 2f), Shape24.P("m21 16-5-5-9 9")) }

	/** Trombone (joindre). */
	val Attach: ImageVector by lazy {
		strokeIcon("Attach", 2f, Shape24.P("m21 11-8.6 8.6a5 5 0 0 1-7-7l8.5-8.6a3.3 3.3 0 0 1 4.7 4.7l-8.6 8.6a1.7 1.7 0 0 1-2.4-2.4l7.9-7.9"))
	}

	/** Barre du bas : Voyages (valise). */
	val Trips: ImageVector by lazy {
		strokeIcon("Trips", 1.9f, Shape24.R(3f, 7f, 18f, 13f, 2f), Shape24.P("M8 7V5a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"), Shape24.P("M3 13h18"))
	}

	/** Barre du bas : Frise. */
	val Timeline: ImageVector by lazy {
		strokeIcon("Timeline", 1.9f, Shape24.C(6f, 6f, 2f), Shape24.C(6f, 18f, 2f), Shape24.P("M6 8v8M11 6h9M11 12h6M11 18h9"))
	}

	/** Barre du bas : Carte. */
	val Map: ImageVector by lazy { strokeIcon("Map", 1.9f, Shape24.P("M9 4 3 6v14l6-2 6 2 6-2V4l-6 2-6-2z"), Shape24.P("M9 4v14M15 6v14")) }

	/** Carte, trait normal (bouton « Sur la carte »). */
	val MapRegular: ImageVector by lazy { strokeIcon("MapRegular", 2f, Shape24.P("M9 4 3 6v14l6-2 6 2 6-2V4l-6 2-6-2z"), Shape24.P("M9 4v14M15 6v14")) }

	/** Barre du bas : Conseils (ampoule). */
	val Tips: ImageVector by lazy {
		strokeIcon("Tips", 1.9f, Shape24.P("M9 18h6M10 21h4"), Shape24.P("M12 3a6 6 0 0 0-4 10.5c.7.7 1 1.5 1 2.5h6c0-1 .3-1.8 1-2.5A6 6 0 0 0 12 3z"))
	}

	/** Langue (globe). */
	val Globe: ImageVector by lazy { strokeIcon("Globe", 2f, Shape24.C(12f, 12f, 9f), Shape24.P("M3 12h18M12 3a14 14 0 0 1 0 18M12 3a14 14 0 0 0 0 18")) }

	/** Monnaie (euro). */
	val Euro: ImageVector by lazy { strokeIcon("Euro", 2f, Shape24.P("M17 6.5A7 7 0 1 0 17 17.5"), Shape24.P("M4 10h9M4 14h9")) }

	/** Prise électrique. */
	val Plug: ImageVector by lazy { strokeIcon("Plug", 2f, Shape24.P("M9 2v5M15 2v5"), Shape24.P("M6 7h12v4a6 6 0 0 1-12 0z"), Shape24.P("M12 17v5")) }

	/** Téléphone (urgences). */
	val Phone: ImageVector by lazy {
		strokeIcon("Phone", 2f, Shape24.P("M5 4h4l2 5-2.5 1.5a11 11 0 0 0 5 5L15 13l5 2v4a2 2 0 0 1-2 2A16 16 0 0 1 3 6a2 2 0 0 1 2-2"))
	}

	/** Transports en commun (tram, métro, bus, train). */
	val Transit: ImageVector by lazy { strokeIcon("Transit", 2f, Shape24.R(5f, 3f, 14f, 14f, 3f), Shape24.P("M5 11h14M8 21l2-4M16 21l-2-4")) }

	/** Argent (carte bancaire). */
	val Card: ImageVector by lazy { strokeIcon("Card", 2f, Shape24.R(3f, 6f, 18f, 14f, 2f), Shape24.P("M3 10h18M16 15h2")) }

	/** Sécurité (bouclier). */
	val Shield: ImageVector by lazy { strokeIcon("Shield", 2f, Shape24.P("M12 3 4 6v6c0 5 3.5 8 8 9 4.5-1 8-4 8-9V6z")) }

	/** À pied. */
	val Walk: ImageVector by lazy { strokeIcon("Walk", 2f, Shape24.C(13f, 4f, 2f), Shape24.P("m9 21 3-7 3 3v4"), Shape24.P("m7 12 3-5 4 1 2 4")) }

	/** Étape : café. */
	val Cafe: ImageVector by lazy {
		strokeIcon("Cafe", 2f, Shape24.P("M4 9h13v5a5 5 0 0 1-5 5H9a5 5 0 0 1-5-5z"), Shape24.P("M17 11h1.5a2.5 2.5 0 0 1 0 5H17"), Shape24.P("M8 3v3M12 3v3"))
	}

	/** Étape : monument, musée (colonnes). */
	val Monument: ImageVector by lazy { strokeIcon("Monument", 2f, Shape24.P("M3 10 12 4l9 6"), Shape24.P("M5 10v8M9.5 10v8M14.5 10v8M19 10v8"), Shape24.P("M3 20h18")) }

	/** Étape : tour. */
	val Tower: ImageVector by lazy { strokeIcon("Tower", 2f, Shape24.P("M9 21V9l3-5 3 5v12"), Shape24.P("M7 21h10M9 13h6")) }

	/** Étape : restaurant. */
	val Restaurant: ImageVector by lazy { strokeIcon("Restaurant", 2f, Shape24.P("M7 3v8M5 3v5a2 2 0 0 0 4 0V3M7 11v10"), Shape24.P("M17 3c-2 1-3 3-3 6v3h3v9")) }

	/** Étape : coucher de soleil, point de vue. */
	val Sunset: ImageVector by lazy { strokeIcon("Sunset", 2f, Shape24.P("M17 18a5 5 0 0 0-10 0"), Shape24.P("M3 18h18M12 6v4M5.6 11.6l1.4 1.4M18.4 11.6 17 13")) }

	/** Réglages (curseurs), dans le style des icônes des maquettes. */
	val Settings: ImageVector by lazy {
		strokeIcon(
			"Settings",
			2f,
			Shape24.P("M4 21v-7M4 10V3M12 21v-9M12 8V3M20 21v-5M20 12V3"),
			Shape24.P("M1 14h6M9 8h6M17 16h6"),
		)
	}

	/** Thème sombre (lune), dans le style des icônes des maquettes. */
	val Moon: ImageVector by lazy { strokeIcon("Moon", 2f, Shape24.P("M21 12.8A9 9 0 1 1 11.2 3a7 7 0 0 0 9.8 9.8z")) }

	/** Thème automatique (cercle partagé), dans le style des icônes des maquettes. */
	val Contrast: ImageVector by lazy { strokeIcon("Contrast", 2f, Shape24.C(12f, 12f, 9f), Shape24.P("M12 3v18M12 8l5-3.5M12 13l8-5M12 18l7-3")) }

	/** Informations (« À propos »). */
	val Info: ImageVector by lazy { strokeIcon("Info", 2f, Shape24.C(12f, 12f, 9f), Shape24.P("M12 11v6M12 7.5h.01")) }

	/** Importer un fichier (document et flèche), dans le style des icônes des maquettes. */
	val Import: ImageVector by lazy {
		strokeIcon("Import", 2f, Shape24.P("M14 3H7a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V8z"), Shape24.P("M14 3v5h5"), Shape24.P("M12 11v6M9 14l3 3 3-3"))
	}

	/** Copier, dans le style des icônes des maquettes. */
	val Copy: ImageVector by lazy { strokeIcon("Copy", 2f, Shape24.R(9f, 9f, 12f, 12f, 2f), Shape24.P("M5 15V5a2 2 0 0 1 2-2h10")) }

	/** Coller (presse-papiers), dans le style des icônes des maquettes. */
	val Paste: ImageVector by lazy {
		strokeIcon("Paste", 2f, Shape24.R(8f, 2f, 8f, 4f, 1f), Shape24.P("M16 4h2a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2h2"))
	}

	/** Alerte (erreurs d'import). */
	val Alert: ImageVector by lazy { strokeIcon("Alert", 2f, Shape24.C(12f, 12f, 9f), Shape24.P("M12 7.5v5.5M12 16.5h.01")) }
}
