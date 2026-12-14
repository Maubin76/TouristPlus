# TouristPlus

Application Android pour préparer la visite d'une ville, sur une journée, un week-end ou des vacances.

- **Frise chronologique** : une section par jour, chaque lieu avec son heure d'arrivée, sa durée, le trajet à pied estimé depuis le lieu précédent et une alerte si l'horaire est trop serré.
- **Carte interactive** (OpenStreetMap, sans clé d'API) : lieux numérotés dans l'ordre de la visite, parcours coloré par journée, recherche d'adresses, ajout d'un lieu par appui long.
- **Conseils pratiques** : liste à cocher par thème (papiers, argent, transports, santé, sécurité, bagages, usages), adaptée à la durée du voyage et modifiable.
- **Billets en pièce jointe** : PDF et images copiés dans l'application, consultables sans connexion avec zoom, écran maintenu allumé et luminosité maximale pour les contrôles.

- **Import JSON** : un voyage complet (destination, dates, étapes, pièces jointes, valise) s'importe depuis « Nouveau voyage » → « Importer », au format décrit dans [docs/format-import-voyage.md](docs/format-import-voyage.md) ; l'exemple est copiable depuis l'application.

## Commandes

- Build complet et tests : `./gradlew build`
- Tests unitaires : `./gradlew :app:testDebugUnitTest`
- Captures des aperçus (`app/src/screenshotTestDebug/reference`) : `./gradlew :app:updateDebugScreenshotTest`
- Icône (calques Android et images de `docs/design/icones`) : `python ci/icone.py`

## Pile

Kotlin, Jetpack Compose Material 3, Room, Navigation Compose, osmdroid. Android 13 (API 33) minimum.

## Design

Design de Claude Design, dossier de passation dans `docs/design/handoff/` (spécification `README.md`, captures de référence, sources HTML) : personnalité « carnet de voyage », fond « pierre » `#F4F3F0`, cartes blanches, bleu de marque `#5784BA` (surfaces et graphismes, aussi fond de l'icône) et `#3F6A98` (texte et boutons), un accent par destination (jaune tram par défaut), titres en Fraunces et interface en Plus Jakarta Sans (polices libres OFL, licences dans `docs/licences`). Objets de voyage : étiquettes de bagage pour les jours, ligne de métro pour la frise, billets perforés, tampon « VISITÉ ». Navigation par la barre du bas : Voyages, Frise, Carte, Conseils (voyage courant).
