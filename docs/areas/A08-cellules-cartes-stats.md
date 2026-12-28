# A08 — Cellules métier et cartes de stats

Dossiers : `ui/cells/`, `ui/stats/`.
Chemins relatifs à `app/src/main/java/fr/harmoniamk/statsmkworld/`, sauf mention contraire.
Constats de la zone : [review-initiale.md](../review-initiale.md).

## Rôle

Bibliothèque de composants métier partagés entre écrans : cellules de war, de course, de joueur, d'équipe et de profil (`ui/cells/`), cartes et grilles de statistiques (`ui/stats/`).
Presque tout est sans état (valeurs + callbacks). Seules exceptions : deux ViewModels de cellule de war, et l'état d'ouverture du bouton ⓘ.
Aucune navigation ni agrégation de stats ici : les écrans et leurs ViewModels fournissent des valeurs déjà calculées.

## Fonctionnalités

- Résultat de war : ligne 12p (V/N/D, adversaire, date, tournoi, score net, écart, maps gagnées) ou podium 24p.
- Bannière « En direct » de l'Accueil, avec score et courses restantes.
- Carte de score d'une war (pénalités, écart coloré, total d'éclairs, badge de tournoi cliquable), grille des courses jouées, classement des joueurs avec « (n) » pour un remplacé.
- Tuile de course ou de circuit (jouée ou à sélectionner), en-tête de course, place d'arrivée à saisir, ajustement position / éclairs par joueur (0 à 3 éclairs).
- Lignes et cartes du Profil : identité, informations, membres, réglages, pastille de rôle.
- Cellules joueur et équipe de l'Annuaire et de l'ajout d'allié.
- Statistiques : bilan V/N/D, tuiles, histogramme des positions avec Top 6 / Bot 6, tables Top / Bot 5→2, podiums Top 3 / Flop 3, grilles et squelette des classements entiers, explication ⓘ.
- Jauge de progression des assistants (création de war, saisie de course).

## Éléments clés

| Élément | Rôle |
|---|---|
| `WarCell` + `WarCellViewModel` | Cellule de résultat ; VM en cache par `war.id`, mis à jour par `onWarChanged` |
| `CurrentWarBanner` / `CurrentWarCell` + `CurrentWarCellViewModel` | War en cours sur l'Accueil |
| `WarCellHeader` | Partie commune des deux `State` : `pending` (avant résolution des équipes), `of` (après) |
| `ui/cells/WarSummaryCells.kt` | `WarScoreCard`, `WarTracksSection`, `WarPlayerRankingCard` |
| `MKTrackCell` / `TrackCellHeight` | Tuile de course ou de circuit, hauteur calculée en sp |
| `TrackHeaderCard`, `PositionCell`, `PlayerShockCell` | En-tête de course, place à choisir, réglage position / éclairs |
| `MKListRow` (+ `Chevron`, `Check`), `playerAvatarColor` | Ligne de liste générique, couleur stable d'un joueur |
| `PlayerMedallion`, `TeamCrest`, `OutcomeChip` | Médaillon joueur, écusson d'équipe, pastille V/N/D |
| `PlayerCell`, `TeamCell` | Cellules de grille de recherche |
| `ui/cells/ProfileCells.kt` | `RolePill`, `MkcBadge`, `ProfilePersonCard`, `ProfileInfoCard`, `ProfileMemberRow`, `ProfileSettingRow` |
| `ui/stats/MKStatCard.kt` | `StatCard`, `Eyebrow`, `SectionLabel`, `StatHeaderCard`, `BalanceCard`, `WinTieLossBar`, `StatTiles`, `StatTileCell` |
| `ui/stats/MKPodiumCell.kt`, `ui/stats/MKPodiumSectionCard.kt`, `ui/stats/PodiumGrid.kt` | `PodiumEntry`, `PodiumRow`, `PodiumCell`, `initialsOf` ; carte Top / Flop ; `podiumRows` |
| `ui/stats/MKDistributionCard.kt`, `ui/stats/MKTopBottomStatsCard.kt`, `ui/stats/MapStatsSections.kt` | Histogramme et pied, tables Top / Bot, sections communes des fiches |
| `ui/stats/RankingListScreen.kt`, `ProgressCard`, `MKStatInfoButton` | Squelette des classements, jauge, bouton ⓘ |

## Dépendances et flux

- **Utilise** : `ui/` (`MKText`, `MKAsyncImage`, `MKTeamLogo`, `MKDialog`, `BaseScreen`, `TournamentBadge`, tokens de `ui/Resources.kt`), `extension/` (`mkCard`, `positionColor`, `diffColor`, `percentShares`, `toPercentString`, `displayedMap` / `displayedTag`, `hostDisplayTeam`), `model/local` (`WarDetails`, `WarTrackDetails`, `MapStats`, `PlayerScore`, `Maps`, `Tournament`), `ScoringConstants`.
- **Repositories**, par les deux VM de cellule seulement : `DatabaseRepositoryInterface` (`observedTeams`, `unknownTeamName`) et `DataStoreRepositoryInterface` (`mkcTeam`).
- **Utilisé par** : Welcome, WarList, Period, WarDetails, TrackDetails, CurrentWar et ses actions, AddWar, AddTrack, EditTrack, StatsFull, StatsRanking, fiches Adversaire / Circuit et leurs classements, profils, Registry, Tournament, Debug. Aussi `ui/MKCheckbox` (`MKListRowCheck`) et `extension/*RankingExtension.kt`, `extension/TrackStatsExtension.kt` (`PodiumEntry`, `initialsOf`, `playerAvatarColor`).
- **Flux d'une cellule de war** : l'écran passe `WarDetails` → la Factory crée le VM (état initial sans équipes) → `mkcTeam` et une lecture unique des équipes Room complètent l'en-tête → `LaunchedEffect(details)` repousse toute nouvelle version de la war.
- **Flux des podiums** : ranking → `toPodiumEntry()` (`extension/`) → `PodiumRow` ou `podiumRows` → clic renvoyé avec l'entrée métier.

## Données et intégrations

- Lecture seule : Room (équipes, via repository), DataStore (équipe du compte). Aucune écriture.
- Images MKCentral par `MKAsyncImage` (Coil), chemin relatif préfixé dans le composant ; circuits et logos de tournoi embarqués.
- Aucun appel réseau direct, SDK, configuration ni secret dans la zone.
