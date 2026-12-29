---
name: viewmodel-filtres
description: Saison globale (SeasonRepository) lue par tous les écrans ; filtres WarKindFilter / 12p transmis par la route à tous les écrans enfants, inclus dans la key du VM, valeur initiale de la Factory, filtre conservé de pôle à pôle, multi-roster.
paths:
  - "app/src/main/java/fr/harmoniamk/statsmkworld/screen/RootScreen.kt"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/screen/home/HomeScreen.kt"
  - "app/src/main/java/**/*ViewModel.kt"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/model/local/WarKindFilter.kt"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/model/local/SeasonFilter.kt"
---

# Filtres d'écran propagés à tous les écrans enfants

Filtres concernés : **saison**, **Amicaux / Officiels** (`WarKindFilter`, #103) et **mode 12p**.

## Saison : sélection globale

- La saison sélectionnée est **globale** : portée par `SeasonRepository`
  (`seasonFilter: StateFlow<SeasonFilter>`, `select(filter)`), lue par tous les VM qui filtrent par
  saison (Accueil, Wars, Stats, Classements). Changer la saison dans n'importe quel écran la change
  partout. Exception : « Voir par période » a sa plage, semée une fois sur la dernière saison
  commencée.
- Un VM qui a un sélecteur de saison combine `seasonRepository.seasonFilter`
  (`SeasonRepositoryInterface` ; pas de `_seasonFilter` local ni de valeur initiale en Factory) et
  `onSeasonSelected` appelle `select(…)`.
- Une fiche sans sélecteur (adversaire, circuit) reçoit toujours la saison en segment de route
  `{season}` (`toSeasonNumber()`, `"all"` si aucun) : valeur figée à l'ouverture.
- Création d'une saison : `select(SeasonFilter.Default)` (les pôles repartent sur la saison en cours).

## Autres filtres

- Un écran qui ouvre un écran enfant (fiche, classement, « voir tout ») lui transmet ses filtres
  actifs par la route : segment `{kind}` (`WarKindFilter.routeSegment` / `fromRouteSegment`)
  et, pour une fiche sans sélecteur de saison, `{season}`.
- Ajouter un filtre ou un segment de route = l'ajouter à **toutes** les routes enfants qui
  affichent des données filtrées, pas seulement à une partie.
- La `key` du `hiltViewModel` inclut chaque segment de filtre, sinon un VM en cache garde
  l'ancien filtre (sauf VM partagé porté par l'entrée de navigation, `rememberStatsFullOwner`,
  cf. `viewmodel.md`).
- Le VM enfant reçoit le filtre `kind` comme valeur initiale (Factory) ; un sélecteur local le fait
  ensuite évoluer en état interne (cf. `ui-compose.md`). La saison fait exception (globale).
- L'état local d'une fiche ou du pôle Stats (mode Joueur / Équipe, tri, période) est transmis au
  classement entier qu'il ouvre, par la route ou par un VM partagé.
- Tri et période passés par la route : index de l'enum (`SortType`), jamais testés en 0 / 1 / 2 dans
  l'écran.
- Au passage d'un pôle à un autre, le filtre actif est transmis, pas remis à zéro.
- Multi-roster (`forRoster`) : s'applique à tout écran qui agrège des wars, fiches comprises.
- Un écran du graphe racine ouvert sans parent filtré repart du filtre `kind` par défaut ; la saison reste la saison globale.
- Le filtre 12p (`!is24p`) s'applique de la même façon au parent et à ses enfants.
- Date du DatePicker (minuit UTC) convertie en bornes locales inclusives (fin de journée pour
  « Au »).
