# A10 — Composants UI partagés : cellules (`ui/cells/`) et cartes de stats (`ui/stats/`)

Synthèse descriptive issue de la revue initiale (2026-12) ; constats dans `docs/review-initiale.md`.

## Rôle

Bibliothèque de composables partagés entre écrans : cellules de liste (war, war en cours, course, joueur,
équipe, position, shocks), cartes du résumé de war, cellules du pôle Profil, et briques du pôle Stats
(carte translucide, podiums, histogramme, Top/Bot, bilan V/N/D, bouton d'info). Deux mini-VM de cellule.

## Fonctionnalités

- Cellule de résultat de war : pastille V/N/D, adversaire (roster), date, badge de tournoi, score, écart, « Maps gagnées x/12 » ; rendu 24p en podium de 3 scores (`WarCell.kt`).
- Bannière « War en cours » (Accueil) : pastille « En direct », nombre de joueurs 12/24, courses restantes, appel à l'action (`CurrentWarBanner.kt`, `CurrentWarCell.kt`).
- Résumé de war (war en cours et détail) : carte score hôte VS adversaire(s) avec pénalités par équipe, écart colorisé, badge tournoi cliquable (fiche tournoi), total de shocks ; grille 2 colonnes des courses ; classement des joueurs par points avec shocks (`WarSummaryCells.kt`).
- Cellule de course : circuit affiché (dernier en intermission, tag sinon), liseré vert/rouge selon la course, icônes de shocks, score et écart ; mode sélection de circuit (`MKTrackCell.kt`) ; en-tête de course (`TrackHeaderCard.kt`).
- Saisie de course : cellule de position (grille AddTrack / EditTrack) et cellule joueur avec steppers ± de shocks et de position bornée (`PositionCell.kt`, `PlayerShockCell.kt`).
- Annuaire / ajout d'allié : cellule joueur (drapeau + premier pseudo) et cellule équipe (logo, nom, tag coloré) (`PlayerCell.kt`, `TeamCell.kt`).
- Pôle Profil : pastille de rôle Leader/Admin/Membre/Allié, badge MKCentral, carte personne (médaillon, méta, bio), carte Informations 2 colonnes, ligne membre, ligne de réglage (danger, séparateur) (`ProfileCells.kt`).
- Ligne de liste générique (Profil, wizard AddWar) avec médaillon, chevron, case de sélection ; médaillon joueur unique photo/initiales (`MKListRow.kt`, `PlayerMedallion.kt`).
- Stats : carte et eyebrow standard, en-tête de fiche, bilan winrate + barre V/N/D, tuiles valeur/libellé, couleur de winrate (< 50 rouge, = 50 blanc, > 50 vert) (`MKStatCard.kt`).
- Podiums : entrée générique circuit/adversaire/joueur, lignes de 3 à hauteur égale, carte Top3/Flop3 avec message « pas assez de données » sous 3 entrées, grille de classement dans une `LazyColumn` (`MKPodiumCell.kt`, `MKPodiumSectionCard.kt`, `PodiumGrid.kt`).
- Histogramme de répartition des positions + pied Top 6 / Bot 6 en pourcentages (plus grand reste) ; colonnes Tops/Bottoms (lignes N=6 et zéros masqués en vue équipe) ; sections détaillées des fiches Adversaire/Circuit (`MKDistributionCard.kt`, `MKTopBottomStatsCard.kt`, `MapStatsSections.kt`).
- Bouton ⓘ ouvrant un `MKDialog` d'explication d'indicateur, état conservé en rotation (`MKStatInfoButton.kt`).

## Éléments clés

- `WarCell` / `WarCellViewModel` — cellule de war 12p/24p ; VM assisté (`WarDetails`) qui résout adversaires et roster hôte.
- `CurrentWarBanner` / `CurrentWarCell` / `CurrentWarCellViewModel` — bannière live ; VM assisté (`War?`) qui construit `WarDetails` et compte les courses restantes.
- `WarScoreCard`, `WarTeamSide`, `WarTeamCrest`, `WarTracksSection`, `WarPlayerRankingCard`, `WarDashboardCard`, `WarEyebrow` — résumé de war (`WarSummaryCells.kt`).
- `MKTrackCell` + `TrackCellHeight` — cellule de course à hauteur fixe calculée (Nunito 1,364).
- `TrackHeaderCard` — en-tête de course.
- `PlayerShockCell`, `PositionCell` — saisie de course.
- `PlayerCell`, `TeamCell` — cellules d'annuaire.
- `MapCell` — cellule de circuit historique (aucun appelant).
- `MKListRow`, `MKListRowChevron`, `MKListRowCheck`, `playerAvatarColor` — ligne générique et couleur stable d'un joueur.
- `PlayerMedallion` — médaillon joueur unique (initiales sous la photo Coil).
- `Role` (`model/firebase`, remplace `ProfileRole`), `RolePill`, `MkcBadge`, `ProfilePersonCard`, `ProfileInfo`/`ProfileInfoCard`, `ProfileMemberRow`, `ProfileSettingRow` — pôle Profil.
- `StatCard`, `Eyebrow`, `StatHeaderCard`, `WinTieLossBar`, `BalanceCard`, `StatTiles`/`StatTile`, `winrateColor`, `StatCardRadius` — briques Stats.
- `PodiumEntry`, `PodiumRow`, `PodiumCell`, `initialsOf` — podiums ; `PodiumSectionCard`, `PodiumOrMessage` ; `podiumRows` (extension `LazyListScope`).
- `DistributionChart`, `DistributionFooter` ; `TopBottomColumns`, `displayableTopBottomRows`, `hasDisplayableTopBottom` ; `mapStatsDetailSections` (extension `LazyListScope`).
- `MKStatInfoButton` — bouton d'info + dialogue.

## Dépendances et flux

- Utilise : Compose Foundation / Material3 (`Icon`), Coil 3 (`AsyncImage`), Hilt (`hiltViewModel`, `@AssistedInject`), composants `ui/` (`MKText`, `MKDialog`, `Colors`, `Fonts`, `TournamentBadge`), ressources `R.string` / `R.drawable`.
- Modèles : `War`, `WarDetails`, `WarTrackDetails`, `PlayerScore`, `Maps`, `Tournament`, `TeamEntity`, `PlayerEntity`, `RankingItem`, `MapStats`, `Stats`.
- Extensions : `displayedMap` / `displayedTag`, `positionColor`, `diffColor`, `toTeamColor`, `percentShares`, `toPercentString`, `displayName`, `countryFlag`, `mkcentralUrl`, `opponentTeams`, `displayedString`.
- VM de cellule → `DataStoreRepository.mkcTeam` (équipe hôte et ses rosters) + `DatabaseRepository.getTeam` via `War.opponentTeams` (adversaire non résolu → `TeamEntity.unknown`).
- Utilisé par : Welcome, WarList, Period, WarDetails, CurrentWar, CurrentWarActions, AddWar, AddTrack, EditTrack, TrackDetails, StatsFull, StatsRanking, fiches Map/Opponent/Player/Team, 8 écrans de classement détaillés, Profile, Registry, Debug.
- Flux typique : écran → `hiltViewModel(key = war.id…, creationCallback = factory.create(details))` → VM combine `mkcTeam` + résolution Room → `State` (score, diff, date, tournoi) → rendu 12p ou 24p selon `teamOpponent.size > 1`.
- Les cartes Stats sont sans état : elles reçoivent des valeurs déjà calculées (`MapStats`, `PodiumEntry`, listes `Pair`), seul `DistributionFooter` calcule des parts (`percentShares`).

## Données et intégrations

- Aucun stockage propre ; lecture DataStore (`mkcTeam`) et Room (`TeamEntity`) via les deux VM de cellule.
- Réseau : images MKCentral chargées par Coil (`https://mkcentral.com` + chemin relatif de `TeamEntity.logo` / `PodiumEntry.logo`, ou `String.mkcentralUrl` dans `PlayerMedallion`).
- Ressources embarquées : illustrations de circuits (`Maps.picture`), `default_logo`, `shock`, `ic_chevron_right`, `ic_info`, logos de tournoi (`TournamentBadge`).
- Aucun secret ni configuration.
