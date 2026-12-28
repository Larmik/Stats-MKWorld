# A08 — Cellules et composants de stats partagés (`ui/cells/`, `ui/stats/`)

Dossiers : `ui/cells/`, `ui/stats/`.
Chemins relatifs à `app/src/main/java/fr/harmoniamk/statsmkworld/`, sauf mention contraire.
Constats de la zone : [review-initiale.md](../review-initiale.md).

## Rôle

Bibliothèque de composables métier partagés : cellules (war, course, joueur, équipe, profil) et cartes de stats (bilan, podium, distribution, Top / Bot).
Les composants reçoivent des valeurs déjà calculées ; seules les cellules de war ont un ViewModel, pour résoudre les équipes.
Aucun écran autonome ici : `RankingListScreen` est le squelette commun de six classements entiers.

## Fonctionnalités

- **Bannière « En direct »** de l'Accueil : 12 ou 24 joueurs, adversaire, score net, écart, courses restantes ; appui → war en cours.
- **Cellule de war** : 12p = pastille V/N/D, écusson, adversaire, date, badge de tournoi, score net, écart, courses gagnées ; 24p = podium des scores nets, bordure selon l'issue. Se met à jour en place.
- **Carte « Score du match »** : hôte et adversaire(s), écart coloré, pénalités, total d'éclairs, badge de tournoi cliquable, courses restantes en option.
- **Tuile de course** : circuit, tag, éclairs (1 à 3 icônes, puis une icône et « ×n »), score, écart ; sert aussi à choisir un circuit.
- **Cellule joueur + éclairs** : − / + bornés (0 à 3 éclairs, position 1 à 12 ou 24), cibles de 48 dp.
- **Profil** : carte d'identité, informations sur 2 colonnes, ligne membre / allié avec pastille de rôle, ligne de réglage.
- **Stats** : bilan V/N/D, tuiles valeur + libellé, podiums Top 3 / Flop 3 (complets ou message), histogramme des positions avec Top 6 / Bot 6, Top / Bot 5→2, bouton ⓘ, jauge des assistants.
- **Classements entiers** : grille de 3 cellules par ligne, chargement, état vide.

## Éléments clés

`ui/cells/`

- `WarCell` + `WarCellViewModel` — cellule d'historique, VM en cache par `war.id`, `onWarChanged` repousse la war.
- `CurrentWarBanner`, `CurrentWarCell` + `CurrentWarCellViewModel` — bannière de l'Accueil, clé `current-<id>`.
- `WarCellHeader` — partie commune des deux états : `pending` (sans équipes), `of` (équipes résolues).
- `WarSummaryCells` — `WarScoreCard`, `WarTracksSection`, communs au détail de war et à la war en cours.
- `MKTrackCell` — tuile de course ou de circuit ; `TrackCellHeight`, hauteur uniforme qui suit l'échelle de police.
- `TrackHeaderCard` — en-tête d'une course (résumé de saisie, détail).
- `PlayerShockCell` — éclairs et position ; `StepperSlot` / `StepperButton` privés.
- `PlayerCell` — résultat de recherche MKCentral (drapeau, pseudo).
- `PlayerMedallion` — médaillon joueur unique, initiales sous la photo ; `TeamCrest` — écusson d'équipe.
- `OutcomeChip` — pastille V / N / D.
- `MKListRow`, `MKListRowChevron`, `MKListRowCheck`, `playerAvatarColor` — ligne de liste générique.
- `ProfileCells` — `RolePill`, `ProfilePersonCard`, `ProfileInfoCard`, `ProfileMemberRow`, `ProfileSettingRow`.

`ui/stats/`

- `MKStatCard` — `StatCard`, `Eyebrow`, `SectionLabel`, `StatHeaderCard`, `BalanceCard`, `StatTileCell`.
- `MKPodiumCell` — `PodiumEntry`, `PodiumRow`, `PodiumCell`, `initialsOf`.
- `MKPodiumSectionCard` — `PodiumSectionCard`, `PodiumOrMessage`, `SeeAllLink`.
- `PodiumGrid` — `podiumRows`, grille en `LazyListScope`.
- `MKDistributionCard` — `DistributionChart`, `DistributionFooter`.
- `MKTopBottomStatsCard` — `TopBottomColumns`, `hasDisplayableTopBottom` (même filtre pour le rendu et le masquage).
- `MapStatsSections` — `mapStatsDetailSections`, commun aux fiches Adversaire et Circuit.
- `RankingListScreen` — `RankingFrame` et squelette de six classements.
- `MKStatInfoButton`, `ProgressCard`.

## Dépendances et flux

- **Utilise** : `model/local` (`WarDetails`, `MapStats`, `Tournament`, `Maps`), `ScoringConstants`, `extension/` (couleurs, pourcentages, résolution d'équipe), primitives de `ui/` (`MKText`, `MKAsyncImage`, `MKDialog`, `BaseScreen`, `TournamentBadge`).
- **Utilisé par** : tous les pôles, fiches, assistants de saisie, Profil, Annuaire, Debug ; les `toPodiumEntry` de `extension/` produisent les `PodiumEntry` ; `ui/MKCheckbox` reprend `MKListRowCheck`.
- `ui/cells/` et `ui/stats/` dépendent l'un de l'autre (`StatCard` d'un côté, `PlayerMedallion` de l'autre).
- **Cellule de war** : écran → `WarDetails` → VM → `combine(war, mkcTeam, observedTeams)` → état. Le premier rendu a déjà score, écart et issue ; noms et logos suivent.
- **Stats** : VM d'écran → valeurs calculées → composant sans état. Seul calcul local : `percentShares` de Top 6 / Bot 6.

## Données et intégrations

- **Room** : table des équipes, par `DatabaseRepository.observedTeams`, en lecture seule.
- **DataStore** : équipe de l'utilisateur, par `DataStoreRepository.mkcTeam`, en lecture seule.
- **MKCentral** : photos et logos chargés par Coil via `MKAsyncImage`, aucun appel d'API.
- Aucune écriture, aucun appel Firebase, aucune configuration ni secret dans la zone.
