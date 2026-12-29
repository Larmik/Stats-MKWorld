# A08 — Cellules et composants de stats partagés

Dossiers : `ui/cells/`, `ui/stats/`.
Chemins relatifs à `app/src/main/java/fr/harmoniamk/statsmkworld/`, sauf mention contraire.
Constats de la zone : [review-initiale.md](../review-initiale.md).

## Rôle

Composants Compose partagés par les écrans : cellules de war, de course, de joueur et de profil (`cells/`).
Cartes, podiums, histogramme et squelette de classement des écrans de statistiques (`stats/`).
Affichage seulement : les valeurs viennent des VM et de `model/local`, sauf deux VM de cellule de war et le pied Top 6 / Bot 6.

## Fonctionnalités

- **Résultat de war** : ligne 12p (pastille V/N/D, adversaire, date, badge de tournoi, score net, écart, « Courses gagnées : n/12 ») ; variante 24p en podium de 3 équipes, bordure selon l'issue.
- **War en cours** : bannière « En direct · 12 joueurs » de l'Accueil, score, écart, courses restantes.
- **Résumé de war** : carte de score (pénalités, écart coloré, badge de tournoi cliquable, total de shocks) et grille des courses jouées.
- **Course / circuit** : cellule à hauteur fixe (image, nom, tag, éclairs, score) ou en sélection ; en-tête de course ; intermission réduite au circuit d'arrivée.
- **Saisie joueur** : position et éclairs par boutons − / + bornés (éclairs 0 à 3).
- **Listes et profil** : ligne générique, sélection ✓, médaillon photo / initiales, pastille de rôle, carte Informations, ligne de réglage ou d'interrupteur.
- **Stats** : bilan V/N/D, tuiles, bouton ⓘ, distribution des positions, Top / Bot 5→2 équipe et adversaire, podiums Top 3 / Flop 3, grille et écran de classement entier.

## Éléments clés

- `WarCell` / `WarCellViewModel` : cellule d'historique ; le VM suit la war reçue, l'équipe hôte et la table des équipes.
- `CurrentWarBanner` / `CurrentWarCell` / `CurrentWarCellViewModel` : bannière de la war en cours.
- `WarCellHeader` : partie d'état commune aux deux VM (`pending` avant résolution des équipes, `of` après).
- `WarScoreCard`, `WarTracksSection` (`WarSummaryCells.kt`) : résumé commun à la war en cours et au détail.
- `MKTrackCell`, `TrackCellHeight`, `TrackHeaderCard` : représentation d'une course.
- `PlayerShockCell` : steppers position / éclairs, cibles de 48 dp.
- `MKListRow` (+ `MKListRowChevron`, `MKListRowCheck`), `playerAvatarColor` : ligne de liste unique.
- `PlayerMedallion`, `TeamCrest`, `OutcomeChip`, `PlayerCell` : briques d'identité.
- `ProfileCells.kt` : `RolePill`, `ProfilePersonCard`, `ProfileInfoCard`, `ProfileMemberRow`, `ProfileSettingRow`.
- `MKStatCard.kt` : `StatCard`, `Eyebrow`, `SectionLabel`, `StatHeaderCard`, `BalanceCard`, `StatTileCell`.
- `MKPodiumCell.kt` : `PodiumEntry`, `PodiumRow`, `PodiumCell`, `initialsOf` ; `MKPodiumSectionCard.kt` : `PodiumSectionCard`, `PodiumOrMessage`, `SeeAllLink`.
- `MKDistributionCard.kt`, `MKTopBottomStatsCard.kt`, `MapStatsSections.kt` : distribution et Top / Bot.
- `PodiumGrid.kt` (`podiumRows`), `RankingListScreen.kt` (`RankingFrame`, `RankingListScreen`) : classements entiers.
- `MKStatInfoButton`, `ProgressCard` : explication ⓘ et jauge des assistants.

## Dépendances et flux

- **Utilise** : `WarDetails`, `WarTrackDetails`, `MapStats`, `Tournament`, `Maps`, `ScoringConstants` ; extensions (`diffColor`, `positionColor`, `toTeamColor`, `percentShares`, `toPercentString`, `displayedMap`, `opponentTeam`, `hostDisplayTeam`) ; `ui/` (`MKText`, `MKAsyncImage`, `MKDialog`, `TournamentBadge`, `BaseScreen`, jetons de `Resources.kt`).
- **Repositories** : seulement par les deux VM de cellule (`DatabaseRepository.observedTeams`, `DataStoreRepository.mkcTeam`).
- **Utilisé par** : Accueil, Wars, Période, détail de war et de course, war en cours et actions, AddWar, AddTrack, EditTrack, Stats, Classements, fiches adversaire / circuit, Profil, Équipe, Annuaire, Debug. `extension/*RankingExtension.kt` et `TrackStatsExtension.kt` construisent les `PodiumEntry`.
- **Flux d'une cellule de war** : état initial calculé sur la war reçue → `LaunchedEffect` + `onWarChanged` → `combine` avec équipe hôte et table des équipes → en-tête complet. Clés `war-{id}` et `current-{id}`.
- **Exactitude (pôle 25)** : scores et écarts nets lus dans `WarDetails` ; issue par `outcome()` ; pourcentages du pied de distribution par `percentShares` (somme 100 %) ; aucune division entière ni arrondi local dans la zone.

## Données et intégrations

- Aucune écriture, aucun appel réseau direct, aucun secret.
- Lecture : table Room des équipes et proto DataStore de l'équipe, par les repositories.
- Images MKCentral (logos, photos) via `MKAsyncImage` (Coil), chemin relatif préfixé par `mkcentralUrl` ; circuits, tournois et éclair en drawables embarqués.
