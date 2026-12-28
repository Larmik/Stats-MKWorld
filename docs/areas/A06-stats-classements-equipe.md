# A06 — Stats, classements, fiches circuit et adversaire, profil d'équipe

Dossiers : `screen/{stats,teamProfile}/`.
Chemins relatifs à `app/src/main/java/fr/harmoniamk/statsmkworld/`, sauf mention contraire.
Constats de la zone : [review-initiale.md](../review-initiale.md).

## Rôle

Restitue les statistiques calculées à partir des wars : pôle Stats, pôle Classements, fiches circuit et adversaire, classements entiers.
Porte aussi le profil d'équipe (membres, alliés, nouvelle saison), affiché dans le pôle Profil et en écran autonome pour une autre équipe.
Aucune stat n'est stockée : tout est recalculé en mémoire depuis Room, hors thread UI.

## Fonctionnalités

- **Pôle Stats** : vues Individuelles / Équipe ; saison, Amicaux / Officiels, fenêtre « tout / 5 dern. / 10 dern. » ; bilan V/N/D, indicateurs, forme et séries, records, podiums de circuits et d'adversaires, répartition des positions, contributeurs et baggeurs (Équipe).
- **Fiche stats d'un joueur** : même écran, sans onglets.
- **Classements entiers** circuits et adversaires, depuis Stats, avec tri local.
- **Pôle Classements** : Joueurs, Adversaires, Circuits ; recherche, tri, curseur du nombre minimal d'occurrences.
- **Fiche circuit** et **fiche adversaire** : mode Joueur / Équipe, bilan, podiums pilotes, baggeurs, adversaires ou circuits, liens vers les classements entiers.
- **Profil d'équipe** : membres avec rôle, alliés ; ajout d'un allié (recherche MKCentral) et nouvelle saison (Leader) depuis le pôle Profil.

## Éléments clés

- `screen/stats/StatsType.kt` — `PlayerStats`, `OpponentStats`, `MapStats` : cible d'une fiche et ses filtres, traduite en route.
- `screen/stats/full/StatsFullViewModel` — stats par fenêtre (joueur, équipe, circuits), podiums d'adversaires, contributeurs ; partagé avec les classements entiers.
- `screen/stats/full/StatsFullScreen` — `individualSections`, `teamSections` et leurs cartes.
- `screen/stats/full/PlayerMapsRankingScreen`, `PlayerOpponentsRankingScreen` — classements entiers, tri local.
- `screen/stats/ranking/StatsRankingViewModel` — `RankingTab`, `SortType`, `RankingItem`, `Rankings`, `recompute` / `finalize`.
- `screen/stats/ranking/StatsRankingScreen` — pôle Classements, `MinOccurrencesSlider`.
- `screen/stats/map/MapDetailViewModel` / `MapDetailScreen` — fiche circuit ; `Map{Pilots,Baggers,Opponents}RankingScreen` pour les listes entières.
- `screen/stats/opponent/OpponentDetailViewModel` / `OpponentDetailScreen` — fiche adversaire ; `Opponent{Tracks,Pilots,Baggers}RankingScreen`.
- `screen/teamProfile/TeamProfileViewModel` — membres, alliés, recherche, ajout, nouvelle saison.
- `screen/teamProfile/TeamProfileScreen` — `TeamProfileContent` et `AddAllySheet`, partagés avec `ProfileScreen`.

## Dépendances et flux

- **Utilise** : `DatabaseRepository`, `DataStoreRepository`, `FirebaseRepository`, `SeasonRepository`, `AllyRepository`, `MKCentralRepository`, `CurrentRoleUseCase` ; moteur `extension/ListExtension.kt`, `extension/TrackStatsExtension.kt`, `model/local/{Stats,WarDetails,SeasonFilter}.kt` ; composants `ui/stats/`, `ui/cells/`.
- **Utilisée par** : `screen/home/HomeScreen` (pôles Stats et Classements), `RootScreen` (fiches et classements entiers), `screen/profile/ProfileScreen` (contenu de l'équipe).
- **Routes** : `Statsfull/{userId}/{kind}` (+ `/Maps|Opponents/{isTeam}/{window}/{sort}`), `Map/{trackIndex}/…` (+ `/Pilots`, `/Baggers`, `/Opponents`), `Opponent/{teamId}/{userId}/{season}/{kind}` (+ `/Tracks`, `/Pilots`, `/Baggers`), `Team/Profile/{id}`.
- **Calcul** : Room `War` → filtres saison, Amicaux / Officiels, roster, 12p → `WarDetails` → `withFullStats` / `withTrackStats` (`Dispatchers.Default`, annulable) → `State` → écran.
- **Saison** : globale dans les pôles (`SeasonRepository`), figée dans la route pour les fiches.
- **Équipe** : Room s'affiche, puis complété par les rôles RTDB et les avatars MKCentral.

## Données et intégrations

- **Room** (lecture) : `War`, `Player`, `Team`, `Season` ; écriture indirecte des alliés et saisons.
- **DataStore** : `mkcPlayer`, `mkcTeam`, `multiRosterEnabled`, `is24PEnabled`.
- **RTDB** : `users/{teamId}` (rôles), `newAllies/{teamId}`, `seasons/{teamId}`, `currentWars` (contrôle avant nouvelle saison).
- **MKCentral** : équipe, avatars, recherche de joueurs, via `MKCentralRepository`.
- **Configuration / secrets** : aucun dans la zone.
