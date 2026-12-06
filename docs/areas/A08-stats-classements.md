# A08 — screen/stats/ (pôle Stats, Classements, fiches circuit / adversaire)

Synthèse descriptive issue de la revue initiale (2026-12) ; constats dans `docs/review-initiale.md`.

## Rôle

Couche présentation de toutes les statistiques agrégées : pôle Stats (Individuelles / Équipe), pôle
Classements (Joueurs / Adversaires / Circuits), fiches détail Circuit et Adversaire et leurs
« classements entiers ». Agrège les wars Room en mémoire (12p) via les extensions de `extension/`.

## Fonctionnalités

- **Pôle Stats** (`full/StatsFullScreen.kt`) : onglets Individuelles / Équipe (ou vue d'un joueur
  donné, route `Statsfull/{userId}/{kind}`), sélecteur de saison, période globale Saison|Tout / 5 / 10
  dernières, filtre Amicaux / Officiels. Sections : en-tête, Bilan (winrate + V/N/D, lien « Résultats »
  → historique filtré), Indicateurs (points/war, position moy., participation, maps gagnées,
  régularité, marges, pénalités, shocks/war, deltas vs all-time), Ta contribution (part de points et
  de shocks + rang), Forme & séries, Records (amplitude, séries, Top6/Bot6), Répartition des
  positions, Top/Bot 2→6 équipe et adversaire, Contributeurs, Meilleurs baggeurs, podiums Circuits et
  Adversaires (tri occurrences / winrate / score, Top3 / Flop3, « Classement entier »).
- **Classements entiers** joueur/équipe : `PlayerMapsRankingScreen`, `PlayerOpponentsRankingScreen`
  (fenêtre all-time uniquement, tri local).
- **Pôle Classements** (`ranking/`) : onglets Joueurs (sections Membres / Alliés, tri participation /
  winrate / score), Adversaires, Circuits ; recherche, curseur « occurrences minimum », saison,
  Amicaux / Officiels ; un clic ouvre la fiche (`StatsType` → `RootScreen`).
- **Fiche circuit** (`map/`) : mode Indiv / Équipe, Performance (winrate de manche), scores moyens,
  shocks, répartition + Top/Bot, podiums Pilotes / Baggeurs / Adversaires (mode Équipe) + 3
  classements entiers.
- **Fiche adversaire** (`opponent/`) : mode Indiv / Équipe, bilan, 5 dernières, séries & scores
  (écart moyen, shocks/war), podium circuits triable, Pilotes / Baggeurs, sections détaillées,
  historique des wars (→ `WarDetails`) + 3 classements entiers.

## Éléments clés

- `StatsType.kt` — sealed `Serializable` (PlayerStats / OpponentStats / MapStats) : portée d'une fiche émise par Classements.
- `full/StatsFullViewModel.kt` — VM assisté (`userId`, `showTabs`, `initialKindFilter`) : tout le pôle Stats précalculé par fenêtre (0/1/2) ; `Contributor`, `OpponentPodiums`.
- `full/StatsFullScreen.kt` — rendu du pôle Stats (sections `LazyListScope`, `MetricTile`, `ContributorsCard`, `SortSelector`…).
- `full/PlayerMapsRankingScreen.kt`, `full/PlayerOpponentsRankingScreen.kt` — classements entiers réutilisant un nouveau `StatsFullViewModel`.
- `ranking/StatsRankingViewModel.kt` — VM `@Inject` des Classements ; `RankingTab`, `SortType`, `RankingItem` (Player/Opponent/TrackRanking) ; caches `var` + `recompute()` synchrone.
- `ranking/StatsRankingScreen.kt` — pôle Classements (`podiumRows`, slider `MinOccurrencesSlider`).
- `map/MapDetailViewModel.kt` — VM assisté (`trackIndex`, `initialUserId`, `seasonNumber`, `kindFilter`) : `PilotRanking`, `BaggerRanking`, `OpponentRanking` du circuit.
- `map/MapDetailScreen.kt` — fiche circuit + extensions `toPodiumEntry()` partagées avec les 3 écrans `Map*RankingScreen`.
- `opponent/OpponentDetailViewModel.kt` — VM assisté (`teamId`, …) : stats face à un roster, tri circuits (`SortType`), pilotes, baggeurs, historique.
- `opponent/OpponentDetailScreen.kt` — fiche adversaire + `TracksSortSelector`, `toPodiumEntry()` partagés avec les 3 écrans `Opponent*RankingScreen`.

## Dépendances et flux

- **Utilise** : `DatabaseRepositoryInterface` (`getWars`, `getSeasons`, `getPlayers`, `getTeams`,
  `getTeam`, `getPlayer`), `DataStoreRepositoryInterface` (`mkcPlayer`, `mkcTeam`,
  `multiRosterEnabled`, `is24PEnabled`) ; extensions `withFullStats`, `withFullTeamStats`,
  `withTrackStats`, `filterBySeason`, `filterByKind`, `percentOf`, `percentShares`,
  `toPercentString`, `flopExcludingTop`, `displayedMap`, `trackScoreToDiff`, `mergeWith` ;
  modèles `Stats`, `MapStats`, `TrackStats`, `WarDetails`, `SeasonFilter`, `WarKindFilter` ;
  UI `BaseScreen`, `MKSegmentedSelector`, `MKSeasonDropdown`, `MKWarKindFilterRow`, `ui/stats/*`
  (`StatCard`, `PodiumSectionCard`, `podiumRows`, `StatHeaderCard`, `BalanceCard`…), `WarCell`.
- **Utilisé par** : `screen/home/HomeScreen.kt` (routes `Home/Stats`, `Home/Rankings`) et
  `screen/RootScreen.kt` (routes `Statsfull/…`, `Opponent/…`, `Map/…`, câblage des Factory, l.125-460) ;
  `RootScreen.kt:619` ouvre aussi la fiche adversaire (hors zone).
- **Flux** : Room `getWars()` + saisons + filtres (`MutableStateFlow`) → `combine` en `Sources` →
  `mapLatest` → filtre saison / type / hôte / 12p → `WarDetails(War(it))` et agrégats dans
  `withContext(Dispatchers.Default)` → `State` fusionné avec `_state` (`mergeWith`) → `stateIn`
  → `collectAsStateWithLifecycle` (sauf Classements). Navigation enfant : filtres en segments de
  route (`{season}`, `{kind}`) pour Opponent/Map ; `{kind}` seul pour Statsfull.

## Données et intégrations

- Lecture seule : Room (`WarEntity`, `PlayerEntity`, `TeamEntity`, `SeasonEntity`), DataStore
  proto (`mkc_player.pb`, `mkc_team.pb`) et préférences (`multiRosterEnabled`, `is24PEnabled`).
- Aucune écriture, aucun appel réseau direct. URLs d'images MKCentral construites localement
  (`"https://mkcentral.com$…"`) et chargées par Coil (`AsyncImage` importé dans StatsFullScreen).
- `StatsRankingViewModel` injecte `@ApplicationContext` pour résoudre les libellés de circuits
  (recherche).
- Aucun secret ni configuration dans la zone.
