# TouristPlus

Application Android de préparation de visites de villes (frise, carte, conseils pratiques, billets en pièce jointe). Voir [README.md](README.md).

## Commandes

- Build complet, tests et vérification des captures : `./gradlew build validateDebugScreenshotTest`
- Captures de référence après un changement visuel voulu : `./gradlew :app:updateDebugScreenshotTest`
- Icône « Ombre longue » (manuel) : `python ci/icone.py`

## Règles essentielles

- Conventions de ChessPlus : constantes `kNom`, variables locales `vNom`, paramètres `inNom`, tabulations (largeur 4), KDoc sur chaque classe et fonction, commentaires en français.
- Textes de l'application en français, tutoiement, espace fine insécable (U+202F, `Formats.kThinSpace`) avant les unités, pas de point d'exclamation.
- Design : suivre scrupuleusement `docs/design/handoff/` (README, captures, sources HTML : px = dp/sp). Couleurs par `Tourist.colors` et `Tourist.accent` (accent de la destination), typographie par `MaterialTheme.typography` (Fraunces, Plus Jakarta Sans), icônes au trait des maquettes par `TouristIcons` (`ui/theme/`).
- Écrans construits avec les composants de `ui/components/Components.kt` (section 6 du dossier : `TouristBottomBar`, `RoundFab`, `DayTagTabs`, `TicketBadge`, `AttachmentRow`, `InfoTile`, `TouristField`…), jamais avec des valeurs en dur. Voyage courant, jour et étape choisis partagés par `TripSession`.
- Logique pure (ordre, trajets, formats) dans `domain/`, testée dans `app/src/test`.
- Pas d'émulateur ni d'installation sur le téléphone sans autorisation.
