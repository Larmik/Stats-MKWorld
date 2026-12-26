# A05 — Annuaire, inscription, statistiques

Dossiers : `screen/{registry,signup,stats}/`.
Chemins relatifs à `app/src/main/java/fr/harmoniamk/statsmkworld/`, sauf mention contraire.
Constats de la zone : [review-initiale.md](../review-initiale.md).

## Rôle

Trois écrans d'entrée et de consultation : parcours d'inscription Discord, annuaire MKCentral, et tout le pôle analytique.
`screen/stats/` porte le pôle Stats, le pôle Classements, les fiches Adversaire / Circuit / Joueur et leurs classements entiers.
Les calculs unitaires vivent dans `extension/ListExtension.kt` et `model/local/Stats.kt` ; ces VM filtrent, fenêtrent et assemblent.

## Fonctionnalités

- Inscription en 7 pages : présentation, ouverture des liens, notifications, Discord, recherche du profil, bienvenue, erreur avec « Recommencer » (`signup/TutorialItem.kt:14-58`). Bouton Debug en build debug.
- Un code OAuth n'est échangé qu'une fois par processus (`SignupViewModel.kt:43,67`) ; refus des notifications non bloquant.
- Annuaire Joueurs : MKCentral en ligne, dès 3 caractères, pause de 300 ms, états chargement / erreur / aucun résultat.
- Annuaire Équipes : cache Room, nom ou tag, sans casse ni accents.
- Stats Individuelles / Équipe, 12p seulement : saison globale, période (toutes / 5 / 10), Amicaux / Officiels ; bilan, indicateurs, contribution, forme, records, distribution, Top / Bot 5→2, contributeurs, baggeurs, podiums circuits et adversaires.
- Classements Joueurs (Membres / Alliés), Adversaires (un item par roster), Circuits : recherche, 3 tris, curseur d'occurrences minimum.
- Fiche Adversaire (Joueur / Équipe) : bilan, 5 dernières, séries, circuits triables, pilotes, baggeurs, historique.
- Fiche Circuit (Joueur / Équipe) : performance, scores moyens, répartition, pilotes, baggeurs, adversaires.
- Classements entiers (« Classement entier → ») : circuits, adversaires, pilotes, baggeurs.

## Éléments clés

- `RegistryViewModel` / `RegistryScreen` : deux requêtes indépendantes, `SearchStatus`, pager à 2 onglets.
- `SignupViewModel` : `login()` séquentiel (code ou token → Discord → MKCentral → `LoginUseCase`), page pilotée par `State.currentPage`.
- `SignupScreen`, `TutorialPage`, `TutorialItem` : pager non balayable, intentions Discord et réglages.
- `StatsType` : portée émise par les Classements (`PlayerStats`, `OpponentStats`, `MapStats`), traduite en route par `RootScreen`.
- `StatsFullViewModel` : agrégats sur 3 fenêtres, `OpponentPodiums`, `Contributor`, `lastComputedState` pour le chargement.
- `StatsFullScreen` : sections en cartes, tuiles `MetricTile` à hauteur figée, podiums, `BalanceCard` privée.
- `PlayerMapsRankingScreen`, `PlayerOpponentsRankingScreen` : classements entiers sur le même VM, tri local, seuil appliqué.
- `StatsRankingViewModel` : `RankingItem`, `SortType`, `RankingTab`, instantané `Rankings` re-filtré par `recompute()`.
- `StatsRankingScreen` : grille `podiumRows`, curseur `MinOccurrencesSlider`.
- `OpponentDetailViewModel` / `MapDetailViewModel` : saison et filtre figés à l'ouverture, mode Joueur / Équipe réactif.
- `Opponent*RankingScreen`, `Map*RankingScreen` : enveloppes de `RankingListScreen` (31 à 45 lignes).

## Dépendances et flux

- Repositories utilisés : `DatabaseRepository`, `DataStoreRepository`, `SeasonRepository`, `MKCentralRepository`, `DiscordRepository`, `NotificationRepository` ; `LoginUseCase`.
- Calcul : `getWars()` → `filterBySeason` → `filterByKind` → (`forRoster`) → 12p → `WarDetails` → `withFullStats` / `withFullTeamStats` / `MapStats` → `State`. `forRoster` n'est appliqué que dans Stats et Classements.
- Schéma : `combine` → `mapLatest` → `withContext(Default)` → `mergedStateIn(_state)`.
- `RootScreen` câble routes et VM ; `HomeScreen` héberge les pôles et garde `StatsRankingViewModel` vivant (`resetKindFilter` à la sortie du pôle).
- Le VM Stats est partagé entre la fiche et ses classements entiers (`rememberStatsFullOwner`). Les VM Adversaire / Circuit ne le sont **pas** : une instance par route (`RootScreen.kt:602-615`).
- Sorties : profils joueur / équipe, `Home/WarList/{userId}`, `Home/WarDetails`.
- `RankingItem` et `SortType` sont réutilisés par `stats/full` et `stats/opponent`.

## Données et intégrations

- Room en lecture : wars, joueurs, équipes, saisons. Aucune écriture depuis `stats/` ni `registry/`.
- DataStore : joueur, équipe, multi-roster (actif par défaut), mode 24p (sans setter, toujours faux), token Discord (écrit et vidé par l'inscription).
- MKCentral : `searchAllPlayers` (2 pages au plus, en séquence), `findPlayer` (id Discord), `getPlayer`.
- Discord : `DiscordApi.authorizeUrl` ouvert dans le navigateur, échange du code, `users/@me`.
- Firebase : indirect, par `LoginUseCase`. Aucun secret dans la zone ; identifiants Discord par `BuildConfig` (`local.properties`).
