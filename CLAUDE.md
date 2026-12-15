# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

# TouristPlus

Application Android (Kotlin, Jetpack Compose Material 3, Room, MapLibre ; Android 13 / API 33 minimum) pour préparer la visite d'une ville : frise des étapes par jour, carte du parcours, conseils pratiques par pays, billets en pièce jointe consultables hors connexion, import d'un voyage complet en JSON. Un seul module, `:app`. Voir aussi [README.md](README.md).

## Commandes

- Build complet (compilation, lint, tests unitaires) : `./gradlew build`. Il ne vérifie **pas** les captures : ajouter `validateDebugScreenshotTest` (`./gradlew build validateDebugScreenshotTest`) avant de conclure une modification visuelle.
- Tests unitaires : `./gradlew :app:testDebugUnitTest` ; une classe ou un test : `--tests 'com.touristplus.app.TripJsonTest'`, `--tests '*TripJsonTest.exampleIsValid'`.
- Captures des aperçus Compose (références dans `app/src/screenshotTestDebug/reference`) : `./gradlew :app:updateDebugScreenshotTest` après un changement visuel voulu, puis regarder les PNG produits ; `--tests '*TimelineShots*'` pour un seul fichier d'aperçus.
- Visuels du README (`docs/images`) : `python ci/vitrines.py`, à relancer après `updateDebugScreenshotTest` si les écrans montrés ont changé (Pillow, Windows).
- Icône « Ombre longue » (calques `mipmap-*` et images de `docs/design/icones`, rendu par Edge sans fenêtre, Windows) : `python ci/icone.py`.
- Installation sur le téléphone : `./gradlew :app:installRelease`, seulement sur autorisation (release signée avec la clé `touristplus.keystore` / `keyAlias` / `keyPassword` de `~/.gradle/gradle.properties` ou `local.properties`, sinon la clé de debug). Ne pas lancer d'émulateur ni de fenêtre.

## Architecture

- **Dépendances** : injection manuelle. `TouristPlusApplication` crée `AppContainer` (`repository`, `placeSearch`, `session`, `settings`) et initialise MapLibre. Chaque écran crée son ViewModel avec `viewModel(factory = viewModelFactory { initializer { … } })`.
- **Données** (`data/`) : Room, base `TouristDatabase` en version 3. `TripRepository` est le seul point d'accès : il garde la base et les fichiers cohérents (supprimer un voyage ou une étape supprime les copies de ses pièces jointes et sa photo). `AttachmentStore` copie les pièces jointes dans `filesDir/attachments` et les photos de voyage dans `filesDir/photos`. Le FileProvider `${applicationId}.files` sert à l'appareil photo et au partage.
- **Migrations Room** : toute nouvelle colonne demande une `Migration` dans `TouristDatabase`, la version augmentée et un `@ColumnInfo(defaultValue = …)` identique au `DEFAULT` du SQL. Les schémas sont exportés dans `app/schemas` (à versionner).
- **Type de séjour** : jamais saisi, toujours déduit des dates par `kindFor(dayCount)` (1 jour, 2–3 jours, 4 et plus).
- **Logique pure** (`domain/`, testée dans `app/src/test`) :
  - `Itinerary` : ordre des étapes (jour, puis heure, puis `sortOrder`), frise, trajets estimés à vol d'oiseau selon le `TravelMode` de l'étape d'arrivée.
  - `Formats` : dates, heures et durées en français, avec l'espace fine insécable `Formats.kThinSpace`.
  - `TripJson` : lecture du format d'import.
- **Session** : `TripSession` retient le voyage courant (entre deux lancements) ainsi que le jour et l'étape choisis par voyage, **partagés entre la Frise et la Carte**. `TripViewModel.reorder` (glisser-déposer) garde les créneaux horaires en place et y redistribue les étapes.
- **Navigation** (`ui/TouristPlusApp.kt`, objet `Routes`) :
  - La barre du bas (Voyages, Frise, Carte, Conseils) n'existe que sur les routes renvoyées par `Routes.tabOf`. Frise, Carte et Conseils portent sur le voyage courant ; sans voyage courant, l'écran « Aucun voyage ouvert » s'affiche.
  - L'accent de destination du voyage courant (`Trip.accentColor` → `tripAccentOf`) est fourni à toute l'application par `ProvideTripAccent`.
  - Le choix d'une position sur la carte revient par `savedStateHandle` (`Routes.kPickedLatitude` / `kPickedLongitude`).
- **Écrans** (`ui/<écran>/`) : chaque écran sépare un composable avec ViewModel (`XxxScreen`) d'un composable sans état (`XxxContent`), utilisé par les aperçus de `app/src/screenshotTest/kotlin/…/*Shots.kt`. La carte MapLibre ne s'affiche pas dans les aperçus : `MapContent` la reçoit en paramètre et les aperçus passent un fond stylisé.
- **Carte** (`ui/map/`) : MapLibre Native (`TouristMap.kt`) et tuiles vectorielles OpenStreetMap d'OpenFreeMap (sans clé). Le style des maquettes, clair et sombre, est embarqué dans `assets/map/style-*.json`, généré par `python ci/carte_style.py` (ne pas modifier les JSON à la main) ; « Fond de carte » bascule sur le plan détaillé `liberty` d'OpenFreeMap. Parcours et pastilles sont des sources GeoJSON et des calques ajoutés au style chargé (`showOverlay`), les pastilles des bitmaps dessinés par `MapPins.kt` ; toucher une pastille passe par `queryRenderedFeatures`. Mention « © OpenStreetMap · OpenFreeMap » obligatoire (`MapAttribution`, licence ODbL). Release : bibliothèque native arm64-v8a seulement, compressée dans l'APK. `map/PlaceSearch` cherche d'abord avec le géocodeur du téléphone, puis avec Nominatim.
- **Mises à jour** (`update/`, `ui/update/`, même système que PatrimoinePlus) : au lancement d'une release (pas en debug, `BuildConfig.DEBUG`), `UpdateViewModel` lit la dernière release GitHub (`Maubin76/TouristPlus`, API publique), propose l'APK s'il est plus récent que `BuildConfig.VERSION_NAME` et non ignoré, le télécharge dans le cache (empreinte SHA-256 de GitHub vérifiée) et l'installe par `PackageInstaller` (`UpdateInstallReceiver` reçoit le résultat). Une seule instance par activité (`rememberUpdates`), partagée par la fenêtre (`UpdatePrompt`, à la racine de `TouristPlusApp`) et les Réglages. Interrupteur et version ignorée dans `AppSettings`. Une mise à jour n'aboutit que si les APK sont signés avec la même clé (secrets de la CI).
- **Apparence** : `AppSettings` passe le choix clair / sombre / automatique à `UiModeManager.setApplicationNightMode`. Le thème Compose suit donc simplement `isSystemInDarkTheme()`.

## Format d'import JSON

Décrit dans [docs/format-import-voyage.md](docs/format-import-voyage.md), lu par `domain/TripJson.kt` (clés en français sans accents, `"format": "touristplus-voyage"`, `"version": 1`).

- **Champ facultatif ajouté** : le format reste en version 1, puisque les anciens fichiers restent valides.
- **Mise à jour simultanée de trois endroits** à chaque changement de format :
  - le lecteur, avec les clés connues de `unknownKeys` ;
  - l'exemple `TripJson.kExample`, copié tel quel dans la documentation ;
  - la référence affichée par `TripImportScreen`.
- **Garde-fou** : le test `TripJsonTest.exampleIsValid` exige que l'exemple s'importe sans erreur **ni avertissement**.

## Design

- Suivre scrupuleusement le dossier de passation de Claude Design, `docs/design/handoff/` :
  - `README.md` : tokens, composants (section 6), écrans (section 7) ;
  - `captures/` : référence visuelle (390 × 844 dp) ;
  - `source/*.html` : valeurs exactes, avec px = dp ou sp.
- **Couleurs** : seulement par `Tourist.colors` et `Tourist.accent`. `brand` (#5784BA) sert aux surfaces et graphismes, `brandStrong` (#3F6A98) à tout ce qui porte du texte (contraste).
- **Typographie** : par `MaterialTheme.typography` (Fraunces pour les titres, Plus Jakarta Sans pour le reste).
- **Icônes** : `TouristIcons`, tracés repris des SVG des maquettes ; une icône manquante se dessine dans le même style (trait de 2 dp, bouts arrondis). Les composants partagés sont dans `ui/components/Components.kt`.
- **Écarts voulus par Mathieu** (ne pas « corriger » vers la maquette) :
  - barre du bas compactée à 59 dp ;
  - en-tête de la Frise réduit à une rangée, sans les dates (elles ne figurent que sur les étiquettes de jour) ;
  - étiquettes de jour sur une ligne (« Sam. 13 mars », 40 dp, texte réduit automatiquement) ;
  - tous les voyages à venir en grande carte sur l'accueil ;
  - écrans Réglages et Import (hors maquette, dans le même langage visuel).

## Conventions

- Constantes `kNom`, variables locales `vNom`, paramètres `inNom` (les rappels Compose restent `onXxx`), tabulations (largeur 4), KDoc sur chaque classe, fonction et propriété, commentaires et messages de commit en français.
- Textes de l'interface en français : reprendre mot pour mot ceux des maquettes ; espace fine insécable (`Formats.kThinSpace`) entre un nombre et son unité.

## Git

- Dépôt `https://github.com/Maubin76/TouristPlus`, branche `main`.
- L'adresse des commits est masquée par la configuration locale (`user.email` = adresse « noreply » GitHub) : ne jamais la remplacer par l'adresse réelle.
- Ne pousser que sur demande : chaque push sur `main` publie une release.
- **CI** (`.github/workflows/ci.yml`) : `./gradlew build` (sans les captures, dont le rendu dépend du système), puis numéro de version, APK signé (secrets `KEYSTORE_BASE64`, `KEY_ALIAS`, `KEY_PASSWORD`) et release `vX.Y.Z`. Version dans `gradle.properties` (`touristplus.version`, `touristplus.versionCode`) : publiée telle quelle si son tag n'existe pas, sinon augmentée de 0.1 (1.0.0 → 1.1.0) et commitée par la CI (« Version X.Y.Z [skip ci] ») ; faire `git pull` avant de pousser.
