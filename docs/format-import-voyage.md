# Format d'import d'un voyage TouristPlus (version 1)

Ce format décrit un voyage complet : la destination et les dates, les étapes de chaque jour (horaires, durées, positions, moyens de transport, billets et pièces jointes) et la valise. Il s'importe depuis l'écran « Nouveau voyage » → « Importer ». L'application montre le même exemple, copiable, et vérifie le fichier au fil de la saisie.

Le fichier est un document JSON standard, encodé en UTF-8, sans commentaires ni virgules finales. Les clés sont en français, sans accents ni espaces (camelCase).

## Structure

```text
{
  "format": "touristplus-voyage",   obligatoire
  "version": 1,                     obligatoire
  "voyage": { … },                  obligatoire
  "etapes": [ … ],                  facultatif
  "valise": [ … ]                   facultatif
}
```

## `voyage` (objet, obligatoire)

| Clé | Type | Obligatoire | Description |
| --- | --- | --- | --- |
| `ville` | texte | oui | Ville visitée (« Lisbonne »). |
| `debut` | date `AAAA-MM-JJ` | oui | Premier jour du voyage. |
| `fin` | date `AAAA-MM-JJ` | non | Dernier jour, inclus (par défaut : `debut`). 60 jours au plus. |
| `nom` | texte | non | Nom du voyage (par défaut : la ville). |
| `pays` | texte | non | Pays (« Portugal »). Complété automatiquement s'il manque. |
| `codePays` | texte | non | Code ISO 3166-1 alpha-2 (« PT ») : choisit les conseils pratiques du pays. |
| `accent` | texte `#RRVVBB` | non | Couleur de la destination (par défaut : couleur attribuée à la ville). |
| `centre` | objet `{ latitude, longitude }` | non | Centre de la ville (trouvé automatiquement s'il manque). |
| `logement` | objet `{ adresse, latitude, longitude }` | non | Point de départ et d'arrivée des parcours sur la carte. |

Le type de séjour n'est pas demandé : il découle des dates (1 jour : journée, 2 ou 3 jours : week-end, 4 jours et plus : vacances).

## `etapes` (tableau d'objets, facultatif)

| Clé | Type | Obligatoire | Description |
| --- | --- | --- | --- |
| `nom` | texte | oui | Nom du lieu. |
| `description` | texte | non | Présentation du lieu, plus détaillée que son nom (histoire, ce qu'on y voit). Affichée sur la fiche du lieu. |
| `jour` | entier | non | Jour de l'étape : 1 = premier jour du voyage (par défaut : 1). |
| `date` | date `AAAA-MM-JJ` | non | Remplace `jour` si elle est donnée ; doit être comprise dans le voyage. |
| `heure` | texte `HH:MM` | non | Heure d'arrivée (« 09:30 »). Sans heure, l'étape suit l'ordre du fichier. |
| `duree` | entier | non | Durée de la visite en minutes, de 5 à 1440 (par défaut : 60). |
| `categorie` | texte | non | Voir les valeurs ci-dessous (par défaut : `autre`). |
| `transport` | texte | non | Moyen de transport pour venir de l'étape précédente (par défaut : `a_pied`). |
| `adresse` | texte | non | Adresse du lieu. |
| `latitude`, `longitude` | nombres | non | Position sur la carte, toujours ensemble (degrés décimaux, WGS 84). |
| `billetNecessaire` | booléen | non | `true` si le lieu demande un billet (rappel sur la frise). |
| `notes` | texte | non | Pense-bête personnel (horaires, tarifs, conseils), affiché sur la fiche du lieu. |
| `piecesJointes` | tableau d'objets | non | Billets et documents, voir ci-dessous. |

Dans une journée, les étapes sont triées par heure, puis dans l'ordre du fichier pour celles sans heure.

### Valeurs de `categorie`

`musee`, `monument`, `culte`, `parc`, `point_de_vue`, `restaurant`, `cafe`, `shopping`, `spectacle`, `hebergement`, `transport`, `autre`.

### Valeurs de `transport`

`a_pied`, `tram`, `metro`, `bus`, `train`, `voiture`, `velo`.

Les valeurs sont aussi acceptées avec accents, majuscules et espaces (« Point de vue », « à pied », « Métro »). Une valeur inconnue est remplacée par la valeur par défaut, avec un avertissement.

### `piecesJointes`

| Clé | Type | Obligatoire | Description |
| --- | --- | --- | --- |
| `url` | texte | `url` ou `contenuBase64` | Adresse web du fichier (https://…), téléchargé pendant l'import (25 Mo au plus). |
| `contenuBase64` | texte | `url` ou `contenuBase64` | Contenu du fichier encodé en base64 (un préfixe `data:…;base64,` est accepté). |
| `titre` | texte | non | Titre affiché (« Billet d'entrée · 2 adultes »). |
| `billet` | booléen | non | `true` pour un billet (talon perforé, bouton « Afficher le billet »). |
| `type` | texte | non | Type MIME (`application/pdf`, `image/jpeg`…), déduit s'il manque. |
| `nomFichier` | texte | non | Nom du fichier (`billet_gulbenkian.pdf`), déduit s'il manque. |

Les pièces jointes sont copiées dans l'application et restent consultables hors connexion. Une pièce jointe qui ne peut pas être téléchargée n'empêche pas l'import : l'application le signale.

## `valise` (tableau, facultatif)

Chaque élément est soit un texte (« Pièce d'identité valide »), soit un objet :

| Clé | Type | Obligatoire | Description |
| --- | --- | --- | --- |
| `libelle` | texte | oui | Élément à préparer. |
| `fait` | booléen | non | `true` s'il est déjà prêt (par défaut : `false`). |
| `detail` | texte | non | Précision. |

Sans `valise`, l'application crée la valise proposée pour la durée du séjour et le pays.

## Vérification

L'import est refusé tant qu'il reste une erreur ; chaque erreur indique son emplacement (`etapes[3].heure : heure attendue au format HH:MM`). Les champs inconnus sont ignorés avec un avertissement, pour repérer les fautes de frappe.

## Exemple complet

```json
{
  "format": "touristplus-voyage",
  "version": 1,
  "voyage": {
    "nom": "Week-end à Lisbonne",
    "ville": "Lisbonne",
    "pays": "Portugal",
    "codePays": "PT",
    "debut": "2027-03-12",
    "fin": "2027-03-14",
    "accent": "#F4C430",
    "centre": { "latitude": 38.7223, "longitude": -9.1393 },
    "logement": {
      "adresse": "Rua Augusta 100, 1100-053 Lisboa",
      "latitude": 38.7103,
      "longitude": -9.1373
    }
  },
  "etapes": [
    {
      "jour": 1,
      "nom": "Praça do Comércio",
      "description": "Grande place royale ouverte sur le Tage, au bout de la Rua Augusta et de son arc de triomphe.",
      "heure": "16:00",
      "duree": 60,
      "categorie": "monument",
      "transport": "a_pied",
      "adresse": "Praça do Comércio, 1100-148 Lisboa",
      "latitude": 38.7075,
      "longitude": -9.1364
    },
    {
      "jour": 1,
      "nom": "Cervejaria Ramiro",
      "description": "Brasserie de fruits de mer réputée, institution lisboète depuis 1956.",
      "heure": "20:00",
      "duree": 90,
      "categorie": "restaurant",
      "transport": "metro",
      "adresse": "Av. Almirante Reis 1, 1150-007 Lisboa",
      "latitude": 38.7208,
      "longitude": -9.1357,
      "notes": "Réservation conseillée le week-end."
    },
    {
      "jour": 2,
      "nom": "Pastéis de Belém",
      "description": "La pâtisserie historique des pastéis de nata, servis tièdes avec cannelle et sucre glace depuis 1837.",
      "heure": "09:30",
      "duree": 45,
      "categorie": "cafe",
      "transport": "tram",
      "adresse": "R. de Belém 84-92, 1300-085 Lisboa",
      "latitude": 38.6975,
      "longitude": -9.2032
    },
    {
      "jour": 2,
      "nom": "Mosteiro dos Jerónimos",
      "description": "Monastère manuélin du XVIe siècle, classé au patrimoine mondial de l'UNESCO, où repose Vasco de Gama.",
      "heure": "10:30",
      "duree": 90,
      "categorie": "monument",
      "transport": "a_pied",
      "adresse": "Praça do Império, 1400-206 Lisboa",
      "latitude": 38.6979,
      "longitude": -9.2068,
      "billetNecessaire": true
    },
    {
      "jour": 2,
      "nom": "Tour de Belém",
      "description": "Tour fortifiée du XVIe siècle au bord du Tage, symbole des Grandes Découvertes.",
      "heure": "12:15",
      "duree": 45,
      "categorie": "monument",
      "transport": "a_pied",
      "adresse": "Av. Brasília, 1400-038 Lisboa",
      "latitude": 38.6916,
      "longitude": -9.2160,
      "billetNecessaire": true
    },
    {
      "jour": 2,
      "nom": "Time Out Market",
      "description": "Halle du marché de la Ribeira réunissant des comptoirs de chefs et de producteurs locaux.",
      "heure": "13:45",
      "duree": 75,
      "categorie": "restaurant",
      "transport": "tram",
      "adresse": "Av. 24 de Julho 49, 1200-479 Lisboa",
      "latitude": 38.7069,
      "longitude": -9.1459
    },
    {
      "jour": 2,
      "nom": "Musée Calouste Gulbenkian",
      "description": "Collection d'art de l'Égypte antique aux bijoux de Lalique, réunie par Calouste Gulbenkian, au milieu d'un jardin moderniste.",
      "heure": "15:30",
      "duree": 120,
      "categorie": "musee",
      "transport": "metro",
      "adresse": "Av. de Berna 45A, 1067-001 Lisboa",
      "latitude": 38.7375,
      "longitude": -9.1545,
      "billetNecessaire": true,
      "notes": "Collection permanente, entrée par le jardin."
    },
    {
      "jour": 2,
      "nom": "Miradouro da Graça",
      "description": "Belvédère sur le château, la Baixa et le Tage, idéal au coucher du soleil.",
      "heure": "18:00",
      "duree": 45,
      "categorie": "point_de_vue",
      "transport": "metro",
      "adresse": "Largo da Graça, 1170-165 Lisboa",
      "latitude": 38.7163,
      "longitude": -9.1313
    },
    {
      "date": "2027-03-14",
      "nom": "Castelo de São Jorge",
      "description": "Château mauresque qui domine la ville : remparts, jardins et vue panoramique.",
      "heure": "10:00",
      "duree": 120,
      "categorie": "monument",
      "transport": "tram",
      "adresse": "R. de Santa Cruz do Castelo, 1100-129 Lisboa",
      "latitude": 38.7139,
      "longitude": -9.1335,
      "billetNecessaire": true
    },
    {
      "date": "2027-03-14",
      "nom": "LX Factory",
      "description": "Ancien complexe industriel reconverti en quartier créatif, au pied du pont du 25-Avril.",
      "heure": "13:00",
      "duree": 90,
      "categorie": "shopping",
      "transport": "tram",
      "adresse": "R. Rodrigues de Faria 103, 1300-501 Lisboa",
      "latitude": 38.7037,
      "longitude": -9.1784,
      "notes": "Ouvert le dimanche ; la librairie Ler Devagar vaut le détour."
    }
  ],
  "valise": [
    { "libelle": "Pièce d'identité valide", "fait": true },
    { "libelle": "Billets de musées enregistrés", "fait": true },
    "Carte Viva Viagem à charger",
    { "libelle": "Chaussures confortables", "detail": "Les rues de l'Alfama sont en pente et pavées." }
  ]
}
```
