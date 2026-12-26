# A07 — Cellules et cartes de stats partagées

Dossiers : `ui/cells/`, `ui/stats/`.
Chemins relatifs à `app/src/main/java/fr/harmoniamk/statsmkworld/`, sauf mention contraire.
Constats de la zone : [review-initiale.md](../review-initiale.md).

## Rôle

Bibliothèque de composables métier partagés par les écrans : cellules (war, course, joueur, équipe, profil) et cartes de stats (bilan, podiums, histogramme, Top / Bot).
Presque tout est sans état : valeurs et callbacks reçus de l'écran.
Seules les deux cellules de war ont leur ViewModel, pour résoudre équipe hôte et adversaires.

## Fonctionnalités

- **Cellule de war** : 12p = pastille V/N/D, écusson, « vs … », date, badge de tournoi, score, écart, courses gagnées ; 24p = podium des trois scores (`ui/cells/WarCell.kt`).
- **Bannière « En direct »** : adversaire, score, écart, courses restantes (`CurrentWarBanner.kt`, `CurrentWarCell.kt`).
- **Carte de score** : hôte contre adversaire, écart coloré, pénalités par équipe, total d'éclairs, badge de tournoi cliquable (`WarSummaryCells.kt:65`).
- **Courses jouées** : grille 2 colonnes, chaque tuile ouvre le détail ; **classement joueurs** avec « (n) » pour un joueur remplacé et compteur d'éclairs (`WarSummaryCells.kt:245,278`).
- **Cellule de course / circuit** : course jouée ou sélection ; tag du circuit, sauf intermission (`MKTrackCell.kt`).
- **Saisie** : tuile de position (`PositionCell.kt`), éclairs et position en ± (`PlayerShockCell.kt`).
- **Profil** : carte d'identité, informations, pastille de rôle, ligne membre / allié, ligne de réglage (`ProfileCells.kt`).
- **Stats** : bilan V/N/D, tuiles, podiums Top / Flop avec message sous 3 entrées, histogramme des positions, Top / Bot 5→2 équipe et adversaire, bouton ⓘ.
- **Classements entiers** : cadre commun, chargement, état vide, grille de 3 (`RankingListScreen.kt`, `PodiumGrid.kt`).

## Éléments clés

- `WarCell` / `WarCellViewModel` et `CurrentWarCell` / `CurrentWarCellViewModel` : VM à Factory assistée, clé `war.id`, war mise à jour en place par `onWarChanged`.
- `WarCellHeader` : partie commune des deux `State` (détails, équipes, score, écart).
- `WarScoreCard`, `WarTracksSection`, `WarPlayerRankingCard` : résumé de war (en cours et terminée).
- `MKTrackCell` + `TrackCellHeight` : hauteur uniforme, calculée en sp pour le cas maximal.
- `PlayerShockCell`, `PositionCell` : saisie et édition d'une course. `TrackHeaderCard` : en-tête de course.
- `PlayerMedallion` : médaillon joueur unique, initiales sous la photo. `TeamCrest` : écusson d'équipe.
- `MKListRow` (+ `MKListRowChevron`, `MKListRowCheck`) : ligne de liste générique ; `playerAvatarColor(id)`.
- `PlayerCell`, `TeamCell` : résultats de recherche. `OutcomeChip` : pastille V/N/D.
- `ProfilePersonCard`, `ProfileInfoCard`, `ProfileMemberRow`, `ProfileSettingRow`, `RolePill`, `MkcBadge`.
- `StatCard`, `Eyebrow`, `SectionLabel`, `StatHeaderCard`, `BalanceCard`, `WinTieLossBar`, `StatTiles`, `winrateColor` : `MKStatCard.kt`.
- `PodiumEntry`, `PodiumRow`, `PodiumCell`, `initialsOf` : `MKPodiumCell.kt` ; `PodiumSectionCard`, `PodiumOrMessage` : `MKPodiumSectionCard.kt`.
- `DistributionChart`, `DistributionFooter`, `TopBottomColumns`, `hasDisplayableTopBottom`, `mapStatsDetailSections`.
- `MKStatInfoButton`, `ProgressCard`, `podiumRows`, `RankingListScreen`, `RankingFrame`.

## Dépendances et flux

- Cellules de war : `WarDetails` ou `War` de l'écran → VM → `DataStoreRepository.mkcTeam` + `DatabaseRepository.opponentTeams(war)` → `State` → rendu.
- `WarCellHeader.of` appelle `MKCTeam.hostDisplayTeam` → `hostRoster` : toutes les listes de wars en dépendent (`ui/cells/WarCellHeader.kt:20`).
- Autres composants : `Stats`, `MapStats`, `PlayerScore`, `WarTrackDetails` calculés dans les VM, puis simple rendu.
- Utilise : `MKText`, `MKAsyncImage`, `MKTeamLogo`, `MKDialog`, `TournamentBadge`, `Colors`, `Spacing`, `MKShapes`, `TextStyles` (`ui/`), et `extension/` (couleurs, pourcentages, circuit affiché).
- Utilisé par : Accueil, Wars, période, détail de war et de course, war en cours, saisie et édition, création, Stats, Classements, fiches, Profil, Annuaire, Debug.
- Dépendance inverse : `extension/*RankingExtension.kt` et `TrackStatsExtension.kt` importent `PodiumEntry`, `initialsOf`, `playerAvatarColor` (vue côté A01).

## Données et intégrations

- Lecture seule : Room (équipes adverses) et DataStore (équipe hôte), par repositories. Aucune écriture.
- Images : logos et avatars MKCentral par `MKAsyncImage` (Coil) ; circuits, éclair et logos de tournoi embarqués.
- Aucun appel d'API direct, aucune configuration ni secret dans la zone.
