# TouristPlus — dossier de passation design

Ce dossier décrit le design de l'application Android **TouristPlus** (planifier la visite d'une ville sur une journée, un week-end ou des vacances). Il est destiné au développement en **Kotlin / Jetpack Compose (Material 3)**.

## Contenu

| Élément | Rôle |
|---|---|
| `captures/` | Capture de chaque écran (390 × 844 dp, échelle 1:1). **Référence visuelle principale.** |
| `theme/` | Thème Compose prêt à copier : `Color.kt`, `Type.kt`, `Shape.kt`, `Theme.kt`. |
| `source/` | Code HTML des maquettes. Utile pour lire une valeur exacte (couleur, marge, taille). Ce n'est pas du code à porter tel quel. |
| `README.md` | Cette spécification : tokens, composants, écrans, navigation. |

## Comment l'utiliser (pour Claude Code)

1. Copier `theme/*.kt` dans `ui/theme/` et adapter le `package`.
2. Ajouter les polices (voir « Typographie ») dans `res/font/`.
3. Construire d'abord les composants partagés (section « Composants »), puis les écrans dans l'ordre des captures.
4. En cas de doute sur une mesure, ouvrir le fichier correspondant dans `source/` : toutes les valeurs sont en `px`, à lire comme des `dp` (et des `sp` pour le texte).
5. Les données affichées (Lisbonne, horaires, musées…) sont des **exemples** : elles doivent venir du modèle de données de l'appli.

---

## 1. Intention

Un design **simple et épuré**, mais avec une personnalité « carnet de voyage » :

- titres en serif (Fraunces), interface en sans-serif (Plus Jakarta Sans) ;
- fond « pierre » chaud et neutre, cartes blanches ;
- **objets de voyage** reconnaissables : étiquettes de bagage (jours), ligne de métro (frise), billets perforés (pièces jointes), tampon « VISITÉ » (voyages passés) ;
- **un accent par destination** (jaune tram pour Lisbonne) en plus de la couleur de marque bleue ;
- textes chaleureux (« Bonjour, prêt à repartir ? », « C'est parti ! », « Dans la valise »).

## 2. Couleurs

Toutes les valeurs sont dans `theme/Color.kt`.

| Token | Hex | Usage |
|---|---|---|
| `Brand` | `#5784BA` | Couleur principale. **Surfaces et graphismes** : bandeau du voyage, en-tête de fiche lieu, tracé du parcours, ligne et stations de la frise, barres de progression, cases cochées, bordure de sélection. |
| `BrandStrong` | `#3F6A98` | Même teinte, plus foncée. **Tout ce qui porte du texte** : boutons pleins, liens, onglet actif de la barre du bas, numéros des points sur la carte, texte bleu sur fond clair. |
| `BrandStrongPressed` | `#2F527A` | État pressé des éléments `BrandStrong`. |
| `BrandTint` | `#E6EEF7` | Fonds teintés : boutons secondaires, pastilles d'info, pilule de l'onglet actif. |
| `BrandTint2` | `#CDDCEE` | Teinte plus soutenue (réserve). |
| `CityAccent` (Lisbonne) | `#F4C430` | Jaune tram : étiquette « Cap sur… », jour sélectionné, station / point en cours. **Toujours avec texte `Ink`.** |
| `Background` | `#F4F3F0` | Fond des écrans (« pierre »). |
| `Surface` | `#FFFFFF` | Cartes, barre du bas, champs. |
| `Border` | `#E4E1DA` | Bordures de champs et de puces, séparateur de la barre du bas. |
| `Divider` | `#ECEAE5` | Séparateurs dans les listes. |
| `Ink` | `#141B26` | Texte principal. |
| `Muted` | `#5B6577` | Texte secondaire, icônes inactives. |
| `TicketBg` / `TicketFg` | `#FBEBDD` / `#9A4A17` | Badge « Billet » et vignette des billets (le seul accent chaud fixe). |
| `CityBruges` | `#9B4A3A` | Vignette d'un voyage (exemple d'accent par ville). |
| `CityRome` | `#B5532F` | Vignette + tampon « VISITÉ ». |
| `TicketViewerBg` | `#EAE8E3` | Fond de la visionneuse de billet. |
| `MapLand` / `MapPark` / `MapWater` | `#EDECE7` / `#DAEADB` / `#CFE2E6` | Fond de carte (si carte stylisée). |

**Règle de contraste importante :** du texte blanc sur `#5784BA` ne passe pas le seuil d'accessibilité (≈ 3,9:1 pour un minimum de 4,5:1). D'où la paire `Brand` (surfaces) / `BrandStrong` (texte et boutons). Ne pas mettre de texte blanc de moins de 24 sp directement sur `Brand`.

**Accent par ville :** chaque voyage porte une couleur d'accent (`CityAccent`). Prévoir un champ `accentColor` dans le modèle `Trip` (valeur par défaut : le jaune tram) et l'exposer via `LocalTripAccent` (voir `Theme.kt`).

## 3. Typographie

Deux familles Google Fonts (licence OFL), à télécharger et placer dans `res/font/` :

- **Fraunces** : `fraunces_semibold.ttf` (600), `fraunces_bold.ttf` (700) ;
- **Plus Jakarta Sans** : `plus_jakarta_sans_regular.ttf` (400), `_medium` (500), `_semibold` (600), `_bold` (700), `_extrabold` (800).

(Alternative : polices téléchargeables via `androidx.compose.ui:ui-text-google-fonts`.)

| Style M3 | Police | Taille / interligne | Où |
|---|---|---|---|
| `headlineLarge` | Fraunces 700 | 30 / 38 | « Mes voyages » |
| `headlineMedium` | Fraunces 700 | 28 / 34 | Titre de ville (Frise), « Conseils pratiques », nom du voyage en carte |
| `headlineSmall` | Fraunces 700 | 26 / 32 | Nom d'un lieu (fiche) |
| `titleLarge` | Fraunces 700 | 20 / 26 | Titre de barre supérieure, titre du panneau de carte |
| `titleMedium` | Fraunces 700 | 18 / 24 | Titres de section (« Autres voyages », « Pièces jointes ») |
| `titleSmall` | Jakarta 700 | 15 / 20 | Titre de carte / d'étape, valeur d'une tuile |
| `bodyLarge` | Jakarta 500 | 16 / 22 | Texte de champ |
| `bodyMedium` | Jakarta 400 | 14 / 20 | Texte courant, sous-titres |
| `bodySmall` | Jakarta 400 | 13 / 18 | Méta-infos (pays · type · dates) |
| `labelLarge` | Jakarta 700 | 15 / 20 | Libellés de boutons |
| `labelMedium` | Jakarta 600 | 12 / 16 | Barre du bas, petites mentions |
| `labelSmall` | Jakarta 700 | 11 / 14 | Badges (« Billet », « VISITÉ ») |

## 4. Espacements, rayons, ombres

- **Marges d'écran** : 20 dp à gauche et à droite.
- **Espacement vertical entre blocs** : 20 dp (accueil, conseils), 16–18 dp (fiche).
- **Cibles tactiles** : 44 dp minimum (boutons icône, cases, lignes de liste).
- **Rayons** : puces et badges en pilule ; boutons 14–16 dp ; cartes 16–18 dp ; grande carte voyage et panneaux 24 dp ; tuiles d'icône 12–14 dp.
- **Ombres** : très discrètes. Bouton flottant : `0 8 20` à 28 % de `BrandStrong`. Éléments posés sur la carte : `0 2 10` à 12 % d'`Ink`. Les cartes sur fond pierre n'ont pas d'ombre.

## 5. Icônes

Les maquettes utilisent des icônes au trait (2 dp). Équivalents **Material Symbols Rounded** conseillés :

| Usage | Symbole |
|---|---|
| Barre du bas : Voyages / Frise / Carte / Conseils | `luggage` / `view_timeline` / `map` / `lightbulb` |
| Retour, fermer, plus d'options, partager | `arrow_back_ios_new` / `close` / `more_horiz` / `ios_share` |
| Rechercher, ajouter, modifier | `search` / `add` / `edit` |
| Lieu, calendrier, horloge, logement | `location_on` / `calendar_today` / `schedule` / `home` |
| Billet, pièce jointe, image, télécharger | `confirmation_number` / `attach_file` / `image` / `download` |
| Photo du voyage | `photo_camera` |
| Carte : fond de carte, ma position, itinéraire | `layers` / `my_location` / `near_me` |
| Types d'étape : café, monument, tour, restaurant, musée, coucher de soleil | `local_cafe` / `account_balance` / `fort` / `restaurant` / `museum` / `wb_twilight` |
| Trajets : à pied, tram, métro | `directions_walk` / `tram` / `subway` |
| Conseils : langue, monnaie, prise, urgences, transports, argent, sécurité | `language` / `euro` / `power` / `call` / `train` / `payments` / `shield` |
| Luminosité, hors connexion | `light_mode` / `check_circle` |

---

## 6. Composants partagés

### 6.1 Barre de navigation du bas (`TouristBottomBar`)
- Hauteur 76 dp, fond `Surface`, bordure haute 1 dp `Border`.
- 4 destinations : **Voyages**, **Frise**, **Carte**, **Conseils**.
- Élément actif : pilule 56 × 30 dp `BrandTint` derrière l'icône ; icône et libellé `BrandStrong`, libellé 12 sp gras. Inactif : `Muted`, 12 sp semi-gras.
- Présente sur : Mes voyages, Frise, Carte, Conseils. Absente sur : Nouveau voyage, Fiche lieu, Billet.

### 6.2 Bouton flottant « Nouveau voyage »
- Cercle 56 dp, `BrandStrong`, icône `add` blanche 26 dp, **sans libellé visible** (`contentDescription = "Nouveau voyage"`).
- Ancré à 20 dp du bord droit et 20 dp au-dessus de la barre du bas.

### 6.3 Carte « Prochain voyage » (`TripHeroCard`)
- Carte blanche, rayon 24 dp, sans ombre.
- **Haut (140 dp)** : photo du voyage en plein cadre (`ContentScale.Crop`). **Par défaut** (aucune photo choisie), illustration vectorielle sur fond `Brand` : colline `#4B78AE`, soleil `#F2C48D` qui se couche derrière la colline, trajet en pointillés blancs. Voir `source/Main.dc.html` pour les tracés SVG exacts (à convertir en `ImageVector`).
- Dans le haut : à gauche, étiquette pilule `CityAccent` « Cap sur {ville} dans {n} jours » (texte `Ink` 12 sp gras) ; à droite, bouton rond 44 dp blanc (94 % d'opacité) avec `photo_camera` `BrandStrong` → **modifier la photo du voyage** (prendre une photo, choisir dans la galerie, revenir à l'illustration par défaut).
- **Bas** (padding 14/20/18) : nom de ville en `headlineMedium`, ligne « Pays · Type · dates » (`bodyMedium`, `Muted`), puis 3 pastilles `BrandTint` / `BrandStrong` : nombre de jours, nombre d'étapes, nombre de billets.
- Toute la carte, sauf le bouton photo, ouvre la Frise du voyage.

### 6.4 Ligne de voyage (`TripListRow`)
- Carte blanche rayon 18 dp, padding 14 dp, hauteur ≈ 76 dp.
- Vignette 48 dp rayon 14 dp, couleur d'accent de la ville, initiale en Fraunces 22 sp blanche.
- Nom (15–16 sp gras) + « Pays · Type · Date » (13 sp `Muted`) + chevron.
- **Voyage passé** : tampon « VISITÉ » avant le chevron. Bordure 2 dp et texte couleur d'accent, rayon 6 dp, 11 sp extra-gras, espacement des lettres 1,2, **rotation −8°**.

### 6.5 Puces de filtre
- Hauteur 36 dp, pilule. Sélectionnée : fond `BrandStrong`, texte blanc gras. Non sélectionnée : fond blanc, bordure 1 dp `Border`, texte `Ink`.
- Accueil : « Tous », « À venir », « Passés ».

### 6.6 Onglets de jours en étiquettes de bagage (`DayTagTabs`)
- 3 onglets ou plus (défilement horizontal au-delà), hauteur 56 dp, répartis en largeur avec 8 dp d'écart.
- **Forme** : rectangle dont les deux coins gauches sont coupés à 45° sur 14 dp (`GenericShape` : (14,0) → (w,0) → (w,h) → (14,h) → (0,h−14) → (0,14)), coins droits arrondis à 14 dp.
- **Œillet** : cercle 10 dp à 16 dp du bord gauche, centré verticalement, fond `Background`, bordure 2 dp (`#C9C6BE`, ou `#B8921A` si sélectionné).
- Texte : ligne 1 jour abrégé (« Sam. », 12 sp semi-gras) ; ligne 2 date (« 13 mars », 15 sp gras).
- Sélectionné : fond `CityAccent`, texte `Ink` (ligne 1 `#3D3510`). Sinon fond blanc.

### 6.7 Frise « ligne de métro » (`MetroTimeline`)
- Trois colonnes : **heure** (48 dp, 13 sp gras) | **station** (36 dp) | **carte d'étape** (reste, 10 dp de marge gauche).
- **Ligne** : trait vertical continu de 6 dp, couleur `Brand`, bouts arrondis, centré sur la colonne des stations, de la première à la dernière station.
- **Station** : cercle 32 dp, fond blanc, bordure 3 dp `Brand`, icône du type d'étape 16 dp `BrandStrong`.
- **Station en cours / sélectionnée** : fond `CityAccent`, icône `Ink`, anneau extérieur 4 dp `Brand`. L'heure passe en `BrandStrong`.
- **Carte d'étape** : blanche, rayon 16 dp, hauteur 56 dp, padding 9/14 ; titre `titleSmall` sur une ligne (ellipse) ; sous-titre « Catégorie · durée » 12,5 sp `Muted`, suivi si besoin du badge « Billet ». Étape sélectionnée : bordure 1,5 dp `Brand`.
- **Trajet entre deux étapes** : ligne de 26 dp alignée sur la colonne des cartes, icône 14 dp + « 10 min à pied » / « 25 min en tram » (12 sp `Muted`).
- Toucher une carte d'étape ouvre la Fiche lieu.

### 6.8 Badge « Billet »
- Pilule 18 dp de haut, fond `TicketBg`, texte et icône `TicketFg`, 11 sp gras, icône `confirmation_number` 11 dp.
- Affiché quand l'étape a au moins une pièce jointe de type billet.

### 6.9 Pièce jointe (`AttachmentRow`)
- Carte blanche rayon 16 dp, padding 12 dp ; vignette 44 dp rayon 12 dp (billet : `TicketBg` / `TicketFg` ; image : `BrandTint` / `BrandStrong`) ; titre 15 sp gras ; méta « PDF · 2 pages · hors connexion » 12,5 sp `Muted` ; chevron.
- **Variante billet** : encoches semi-circulaires de 16 dp (couleur `Background`) au milieu des bords gauche et droit, et pointillé vertical 1,5 dp `Border` entre la vignette et le texte (talon de billet).
- Bouton « Joindre un billet, un PDF ou une photo » : hauteur 52 dp, bordure pointillée 1,5 dp `#A9BCD6`, rayon 16 dp, texte `BrandStrong` avec `attach_file`.

### 6.10 Pastilles de carte (`MapPin`)
- Point : cercle 32 dp `BrandStrong`, bordure blanche 3 dp, numéro d'ordre blanc 13 sp extra-gras.
- Point sélectionné : 44 dp, fond `CityAccent`, numéro `Ink` 16 sp, halo 6 dp `BrandStrong` à 22 %, étiquette blanche avec le nom court à côté.
- **Parcours** : trait 4 dp `Brand`. **Plein** pour la marche, **pointillé** (points ronds, motif 1/9) pour les transports.

### 6.11 Tuile d'info (`InfoTile`)
- Carte blanche rayon 16–18 dp, padding 12–14 dp. Libellé 12 sp `Muted` + valeur 15–17 sp gras. Variante avec vignette d'icône 40 dp `BrandTint` (Conseils ; « Urgences » en `TicketBg` / `TicketFg`).

---

## 7. Écrans

### 7.1 Mes voyages — `captures/01-mes-voyages.png`
De haut en bas (padding haut 28 dp) :
1. « Bonjour, prêt à repartir ? » (14 sp `Muted`), titre « Mes voyages » (`headlineLarge`), bouton recherche rond 44 dp à droite.
2. Puces de filtre « Tous / À venir / Passés ».
3. `TripHeroCard` du prochain voyage (6.3).
4. Section « Autres voyages » (titre `titleMedium` + lien « Tout voir ») avec des `TripListRow` (6.4) ; tampon « VISITÉ » sur les voyages passés.
5. Bouton flottant « + » (6.2) → Nouveau voyage. Barre du bas, Voyages actif.

### 7.2 Nouveau voyage — `captures/02-nouveau-voyage.png`
- Barre supérieure : retour + « Nouveau voyage » (`titleLarge`).
- Champs (hauteur 52 dp, rayon 14 dp, bordure 1,5 dp `Border`, icône à gauche) :
  - **Où allez-vous ?** : ville, avec suggestions. Le champ actif prend une bordure `Brand`.
  - **Arrivée** / **Départ** côte à côte : sélecteur de date.
  - Sous les dates, durée calculée « 3 jours, 2 nuits » (13 sp gras `BrandStrong`, icône horloge).
  - **Point de départ (facultatif)** : adresse du logement, avec l'aide « Il servira de départ et d'arrivée à vos parcours sur la carte. »
- **Il n'y a pas de choix de « type de séjour »** : il est déduit des dates (1 jour = Journée, 2–3 jours = Week-end, 4 jours et plus = Vacances) et affiché ailleurs.
- Bouton plein en bas « C'est parti ! » (56 dp, `BrandStrong`) → crée le voyage et ouvre sa Frise.

### 7.3 Frise chronologique — `captures/03-frise.png`
1. Barre : retour (→ Mes voyages), partager, plus d'options.
2. Titre ville (`headlineMedium`) + « Week-end · 12–14 mars 2027 ».
3. `DayTagTabs` (6.6), un onglet par jour du voyage.
4. Ligne résumé : « 6 étapes, de Belém à Graça » (14 sp semi-gras `Muted`) + bouton « + Étape » (pilule 36 dp `BrandTint` / `BrandStrong`).
5. `MetroTimeline` (6.7) des étapes du jour sélectionné, triées par heure.
6. Barre du bas, Frise active.
- À prévoir : réordonner les étapes (glisser-déposer) et recalcul automatique des trajets.

### 7.4 Carte & parcours — `captures/04-carte.png`
- Carte interactive plein écran (Google Maps Compose ou MapLibre), style clair et désaturé si possible.
- En surimpression en haut (16 dp) : bouton retour rond 48 dp + champ de recherche pilule 48 dp « Ajouter un lieu… » ; dessous, puces de jour (« Ven. 12 », « Sam. 13 », « Dim. 14 »), le jour actif en `BrandStrong`.
- À droite : boutons carrés arrondis 44 dp « Fond de carte » et « Ma position ».
- Points numérotés et parcours du jour (6.10).
- **Panneau du bas** (bottom sheet, rayon 24 dp, hauteur repliée ≈ 208 dp) pour le point sélectionné : poignée, « ÉTAPE 5 SUR 6 · 15:30 » (12 sp gras `BrandStrong`, majuscules), nom du lieu (`titleLarge`), « Musée · 2 h · 20 min de métro » + badge Billet, puis deux boutons de 48 dp : « Voir la fiche » (plein) et « Itinéraire » (teinté, ouvre la navigation).
- Barre du bas, Carte active.

### 7.5 Fiche lieu & pièces jointes — `captures/05-point-interet.png`
1. En-tête 200 dp fond `Brand` avec grande icône du type de lieu en filigrane (`#7A9FCB`). Boutons ronds 44 dp translucides : retour (→ Frise) et modifier. En bas à gauche, pilule blanche « Étape 5 · Sam. 13 mars » (texte `BrandStrong`).
2. Puce catégorie (« Musée »), nom (`headlineSmall`, 2 lignes max), adresse avec icône.
3. Trois `InfoTile` : Arrivée, Durée, Trajet.
4. Section « Pièces jointes » + compteur + bouton « Ajouter ». Liste d'`AttachmentRow` (6.9) puis le bouton pointillé « Joindre… ».
   - Types acceptés : PDF, images, photo prise avec l'appareil.
   - **Stocker une copie locale** de chaque fichier pour la consultation hors connexion.
5. Barre d'actions basse (fond blanc, bordure haute) : « Sur la carte » (teinté) et « Afficher le billet » (plein, ouvre directement le premier billet).

### 7.6 Visionneuse de billet — `captures/06-billet.png`
- Plein écran sans barre du bas. Barre : fermer, titre « Billet d'entrée » + « nom_du_fichier.pdf · page 1 sur 2 », télécharger.
- Bandeau info « Luminosité maximale pour faciliter le scan ». **Comportement : passer la luminosité de la fenêtre au maximum** à l'ouverture (`WindowManager.LayoutParams.screenBrightness = 1f`) et la rétablir en sortant.
- Le document (rendu PDF via `PdfRenderer`, ou image) dans une carte blanche rayon 14 dp. Pagination par balayage horizontal, indicateur de pages (point actif 18 × 6 dp `Brand`).
- La carte montre des **perforations** : pointillé horizontal avec encoches de 24 dp couleur `TicketViewerBg` sur les bords (habillage du cadre, le PDF reste affiché tel quel à l'intérieur).
- Bas : « Disponible hors connexion » (`check_circle`, `BrandStrong`) + bouton « Partager ».
- Le contenu du billet sur la capture (QR code, numéro `[N° DE RÉSA]`) est **fictif**.

### 7.7 Conseils pratiques — `captures/07-conseils.png`
1. « Lisbonne · Portugal » (14 sp `BrandStrong`) + titre « Conseils pratiques ».
2. Grille 2 × 2 d'`InfoTile` : Langue, Monnaie, Prises, Urgences.
3. « Bon à savoir sur place » : liste groupée dans une carte blanche (rayon 20 dp, lignes de 64 dp séparées par `Divider` en retrait de 66 dp) : Transports, Argent & pourboires, Sécurité & santé, chacune vers une page de détail.
4. Carte « Dans la valise » : checklist modifiable, compteur « 2 / 3 prêts », barre de progression **segmentée** (un segment de 6 dp par élément, `Brand` si coché, sinon `BrandTint`), cases à cocher couleur `Brand`, lignes de 44 dp minimum.
5. Barre du bas, Conseils active.
- Les conseils sont propres à chaque pays ou ville : prévoir une source de données (fichiers embarqués ou API).

---

## 8. Navigation

```
Mes voyages ──(+)──────────────▶ Nouveau voyage ──(C'est parti !)──▶ Frise
     │
     └──(carte / ligne de voyage)──▶ Frise ──(carte d'étape)──▶ Fiche lieu ──(pièce jointe / Afficher le billet)──▶ Billet
                                     │                              │
                                     ◀────────── barre du bas ──────┼──▶ Carte ──(Voir la fiche)──▶ Fiche lieu
                                                                    └──(Sur la carte)──▶ Carte (point sélectionné)
Barre du bas (dans un voyage) : Voyages · Frise · Carte · Conseils
```

- Frise, Carte et Conseils portent sur le **voyage courant**.
- Le jour sélectionné est partagé entre la Frise et la Carte.

## 9. Accessibilité

- Contraste du texte ≥ 4,5:1 (voir la règle `Brand` / `BrandStrong`).
- `contentDescription` sur tous les boutons icône : « Nouveau voyage », « Modifier la photo du voyage », « Retour », « Rechercher un voyage », « Ma position », etc.
- Cibles tactiles ≥ 44 dp.
- Les onglets de jours sont des `Tab` et la checklist des `Checkbox` avec libellé cliquable.
- Respecter la taille de police système : pas de hauteurs fixes sur les textes qui peuvent passer à la ligne.

## 10. Hors maquette / à définir

- Écran (ou feuille) « Modifier la photo du voyage » : appareil photo, galerie, rétablir l'illustration.
- Création et modification d'une étape (lieu, heure, durée, pièces jointes).
- Pages de détail des conseils.
- Thème sombre (une version « bleu nuit » a été esquissée : fond `#121823`, cartes `#1D2532`, texte `#F2F4F8`, secondaire `#A3AEC0`).
- Illustration par défaut propre à chaque ville (tram et azulejos pour Lisbonne…).
