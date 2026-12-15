<p align="center">
  <img src="docs/images/logo.png" alt="Logo TouristPlus" width="112">
</p>

<h1 align="center">TouristPlus</h1>

<p align="center">
  Vos visites de ville, <b>prêtes avant de partir</b>.<br>
  Une journée, un week-end ou des vacances : les étapes, la carte et vos billets dans la poche.<br>
  Pas de compte, pas de publicité, et vos billets même sans réseau.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-13%2B-3DDC84" alt="Android 13 et plus">
  <img src="https://img.shields.io/badge/carte-OpenStreetMap-5784BA" alt="Carte OpenStreetMap">
  <img src="https://img.shields.io/badge/billets-hors%20connexion-5784BA" alt="Billets hors connexion">
  <img src="https://img.shields.io/badge/import-JSON-5784BA" alt="Import JSON">
</p>

<p align="center">
  <img src="docs/images/vitrine-telephone.png" alt="TouristPlus sur le téléphone : la liste des voyages et la frise d'une journée à Lisbonne" width="100%">
</p>

## En bref

TouristPlus est un carnet de voyage de poche : on y prépare la visite d'une ville, jour par
jour, puis on le garde en main une fois sur place.

- **Une journée claire** : chaque étape a son heure, sa durée et le trajet depuis la
  précédente (« 10 min à pied », « 25 min en tram »), le long d'une ligne de métro.
- **Le parcours sur la carte** : les étapes du jour, numérotées dans l'ordre de la visite,
  reliées par le chemin à parcourir.
- **Les billets sous la main** : PDF, captures d'écran ou photos rangés avec leur étape,
  copiés dans le téléphone et consultables sans réseau, écran à pleine luminosité pour le
  contrôle.
- **Des conseils pour le pays** : langue, monnaie, prises, numéro d'urgence, transports,
  pourboires et sécurité, et une valise à cocher.
- **Prêt en quelques minutes** : un voyage complet s'importe d'un fichier JSON, rédigé à la
  main ou par l'outil de votre choix.

## Organiser la visite

<p align="center">
  <img src="docs/images/telephone-visite.png" alt="La frise du samedi, le parcours du jour sur la carte, la fiche du musée Gulbenkian avec sa description" width="100%">
</p>

Les jours du voyage sont des étiquettes de bagage : touchez-en une, la frise de la journée
apparaît.

- **La frise** : les étapes triées par heure, avec leur type, leur durée et un badge
  « Billet » quand il y en a un. L'étape en cours est mise en avant.
- **Réorganiser d'un geste** : un appui long sur une étape la déplace ; les horaires restent
  en place et les trajets se recalculent.
- **La carte** : le même jour, ses étapes numérotées et le parcours, plein à pied et en
  pointillés en transport, sur un plan épuré aux couleurs de l'application (en bleu nuit le
  soir). Cherchez un lieu ou faites un appui long sur la carte pour
  l'ajouter. « Itinéraire » ouvre la navigation vers l'étape.
- **La fiche d'un lieu** : arrivée, durée et trajet, une description pour savoir ce qu'on va
  voir, vos notes et vos pièces jointes. « Sur la carte » la montre sur le parcours.
- **Partager** : l'itinéraire du voyage s'envoie en texte à vos compagnons de route.

## Vos billets, même sans réseau

<p align="center">
  <img src="docs/images/telephone-billets.png" alt="Les pièces jointes d'une étape, la visionneuse de billet, la modification d'une étape" width="100%">
</p>

- **Tout au même endroit** : chaque étape garde ses billets, réservations et plans. Un PDF,
  une image ou une photo prise sur le moment ; le fichier est copié dans le téléphone.
- **Prêt pour le contrôle** : « Afficher le billet » ouvre directement le premier billet de
  l'étape, à pleine luminosité, écran maintenu allumé. Les pages défilent du doigt, avec un
  zoom pour les petits codes.
- **Talon de billet** : les billets se reconnaissent au premier coup d'œil, et la frise les
  signale.
- **Garder une copie** : téléchargez le fichier ou partagez-le depuis la visionneuse.

## Préparer en quelques minutes

<p align="center">
  <img src="docs/images/telephone-preparer.png" alt="Nouveau voyage, import d'un voyage au format JSON, conseils pratiques pour le Portugal" width="100%">
</p>

- **Nouveau voyage** : la ville (avec suggestions), l'arrivée et le départ, et c'est parti.
  Journée, week-end ou vacances se déduisent des dates. Le logement, facultatif, sert de
  point de départ aux parcours.
- **Importer un voyage** : collez ou choisissez un fichier JSON au format TouristPlus. Il est
  vérifié au fil de la saisie, chaque erreur indique son emplacement, et un exemple complet
  se copie depuis l'application. Le format est décrit dans
  [docs/format-import-voyage.md](docs/format-import-voyage.md).
- **Conseils pratiques** : pour une trentaine de pays, langue, monnaie, prises et urgences
  d'un coup d'œil, puis transports, argent et pourboires, sécurité et santé en détail.
- **Dans la valise** : une liste à cocher adaptée à la durée du séjour et au pays
  (adaptateur de prise, carte de transport…), que vous complétez à votre façon.

## Le soir, en bleu nuit

<p align="center">
  <img src="docs/images/telephone-sombre.png" alt="L'accueil, la frise et les réglages en thème sombre bleu nuit" width="100%">
</p>

Le thème suit celui du téléphone, ou reste clair ou sombre selon votre choix dans les
réglages.

## Fonctionnalités

| Fonctionnalité | Description |
|---|---|
| **Mes voyages** | Les voyages à venir en grande carte, avec le compte à rebours ; les voyages passés marqués « VISITÉ » ; filtres et recherche |
| **Photo du voyage** | Prise sur le moment ou choisie dans la galerie, à la place de l'illustration |
| **Accent de la ville** | Chaque destination a sa couleur, reprise par le jour choisi et l'étape en cours |
| **Frise** | Étapes du jour par heure, durée et trajet depuis la précédente, selon le moyen de transport |
| **Réorganisation** | Glisser-déposer des étapes, horaires conservés |
| **Carte** | Plan vectoriel OpenStreetMap épuré (clair ou bleu nuit) ou détaillé, étapes numérotées et parcours du jour, « Ma position » |
| **Ajouter un lieu** | Recherche d'une adresse, appui long sur la carte ou fiche à remplir |
| **Fiche d'une étape** | Catégorie, description, adresse, heure, durée, trajet, notes et pièces jointes |
| **Billets et documents** | PDF, images et photos copiés dans le téléphone, consultables hors connexion |
| **Visionneuse** | Pages à faire défiler, zoom, luminosité maximale, téléchargement et partage |
| **Conseils pratiques** | Langue, monnaie, prises, urgences, transports, argent, sécurité, pour une trentaine de pays |
| **Valise** | Liste à cocher adaptée au séjour et au pays, modifiable |
| **Import JSON** | Un voyage complet (étapes, pièces jointes, valise) depuis un fichier, vérifié avant l'import |
| **Partage** | L'itinéraire en texte, à envoyer à vos compagnons de voyage |
| **Apparence** | Thème clair, sombre « bleu nuit » ou celui du téléphone |
| **Mises à jour** | Nouvelle version proposée au lancement, téléchargée, vérifiée et installée depuis l'application |

Les données restent dans le téléphone, sans compte. Internet sert à afficher la carte, à
chercher les adresses, à télécharger les pièces jointes d'un voyage importé et à vérifier
s'il existe une nouvelle version (GitHub ne reçoit rien d'autre que l'adresse IP du
téléphone ; la vérification se coupe dans les réglages).

## Installation

Téléchargez l'APK de la [dernière release](https://github.com/Maubin76/TouristPlus/releases/latest),
puis installez-le sur un téléphone sous Android 13 ou plus récent (autorisez l'installation
d'applications depuis votre navigateur ou votre gestionnaire de fichiers).

Créez votre premier voyage avec le bouton « + », ou importez-en un depuis « Nouveau voyage »
› « Importer ».

## Pour les développeurs

TouristPlus est écrit en **Kotlin**, avec **Jetpack Compose Material 3** pour l'interface,
**Room** pour les données et **MapLibre** pour la carte, dans un seul module `:app`.

| Paquet | Rôle |
|---|---|
| `data` | Base Room (voyages, étapes, pièces jointes, valise), copies des fichiers, conseils par pays |
| `domain` | Ordre des étapes, trajets, dates et heures en français, lecture du format JSON |
| `map` | Recherche d'adresses : géocodeur du téléphone, puis Nominatim |
| `update` | Mises à jour : dernière release GitHub, téléchargement vérifié, installation |
| `ui` | Écrans, navigation, thème et composants du design |

Prérequis : JDK 21, SDK Android (compileSdk 37).

```bash
./gradlew build validateDebugScreenshotTest   # compilation, lint, tests et captures de référence
./gradlew :app:testDebugUnitTest               # tests unitaires
./gradlew :app:updateDebugScreenshotTest       # régénère les captures de référence
./gradlew :app:assembleRelease                 # APK (clé de signature locale, sinon clé de debug)
```

- **CI** (`.github/workflows/ci.yml`) : à chaque push sur `main`, compilation, lint et tests
  unitaires, puis APK signé et release GitHub `vX.Y.Z`. La version augmente de 0.1 à chaque
  release (1.0.0, 1.1.0, 1.2.0…), commitée sur `main` par la CI : faire `git pull` avant le
  push suivant.
- **Signature** : trois secrets du dépôt, `KEYSTORE_BASE64` (`base64 -w0 touristplus.jks`),
  `KEY_ALIAS` et `KEY_PASSWORD` (identique pour le fichier et la clé). Sans eux, l'APK est
  signé avec une clé jetable et ne peut pas mettre à jour l'application installée. En local,
  les mêmes valeurs vont dans `~/.gradle/gradle.properties` (`touristplus.keystore`,
  `touristplus.keyAlias`, `touristplus.keyPassword`). Création de la clé pas à pas :
  [docs/cle-de-signature.md](docs/cle-de-signature.md).

- **Design** : réalisé avec Claude Design ; le dossier de passation (spécification,
  captures, maquettes) est dans [docs/design/handoff](docs/design/handoff).
- **Visuels de ce README** : `python ci/vitrines.py` pose les captures de référence dans
  leurs cadres (`docs/images`) ; `python ci/icone.py` génère l'icône de l'application.
- **Style de la carte** : `python ci/carte_style.py` génère les styles clair et sombre
  (`app/src/main/assets/map`).
- **Format d'import** : [docs/format-import-voyage.md](docs/format-import-voyage.md).

## Ressources tierces

| Ressource | Auteur | Licence |
| --- | --- | --- |
| Données de la carte, recherche d'adresses (Nominatim) | Contributeurs OpenStreetMap | ODbL |
| Tuiles vectorielles et polices de la carte | OpenFreeMap (schéma OpenMapTiles) | ODbL, OFL |
| MapLibre Native Android (dépendance) | MapLibre | BSD 2 clauses |
| Jetpack Compose, Room, AndroidX (dépendances) | Google | Apache 2.0 |
| kotlinx-serialization-json (dépendance) | JetBrains | Apache 2.0 |
| Police Fraunces (`app/src/main/res/font/fraunces_*.ttf`) | The Fraunces Project Authors | SIL Open Font License 1.1 |
| Police Plus Jakarta Sans (`app/src/main/res/font/plus_jakarta_sans_*.ttf`) | The Plus Jakarta Sans Project Authors | SIL Open Font License 1.1 |
| Design, icônes au trait et illustrations | création TouristPlus (Claude Design) | — |
| Icône de l'application « Ombre longue » | création TouristPlus | — |
| Conseils par pays (`data/CountryInfo.kt`) | création TouristPlus | — |
