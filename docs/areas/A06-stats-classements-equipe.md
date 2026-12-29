# A06 — Statistiques, classements, fiches adversaire / circuit, profil d'équipe, tournoi

Dossiers : `screen/stats/`, `screen/teamProfile/`, `screen/tournament/`.
Chemins relatifs à `app/src/main/java/fr/harmoniamk/statsmkworld/`, sauf mention contraire.
Constats de la zone : [review-initiale.md](../review-initiale.md).

## Rôle

Consultation des statistiques 12p : pôle Stats, pôle Classements, fiches joueur, adversaire et circuit, avec leurs classements entiers (`stats`).
Fiche d'équipe : la mienne (membres, alliés, nouvelle saison) ou une équipe publique MKCentral (`teamProfile`).
Fiche d'un tournoi officiel, lue en base et traduite sur l'appareil (`tournament`).

## Fonctionnalités

- **Pôle Stats** : vues Individuelles / Équipe ; période (saison ou historique, 5 ou 10 dernières), saison, Amicaux / Officiels. Bilan, indicateurs avec explication, contribution, forme et séries, records, répartition des positions, podiums circuits et adversaires, contributeurs, baggeurs, Top / Bot.
- **Fiche joueur** : même écran, sans sélecteur Individuelles / Équipe, avec lien « Résultats → ».
- **Classements** : onglets Joueurs (Membres / Alliés), Adversaires, Circuits ; trois tris, recherche sans casse ni accents, curseur « Minimum », seuil de 3 en winrate et score.
- **Fiche adversaire** : bilan, 5 dernières wars, séries et scores, circuits, pilotes, baggeurs, historique ; vue Joueur ou Équipe.
- **Fiche circuit** : performance, scores moyens, positions, pilotes, baggeurs, adversaires ; vue Joueur ou Équipe.
- **Classements entiers** : circuits et adversaires d'un joueur ou de l'équipe ; circuits, pilotes et baggeurs face à un adversaire ; pilotes, baggeurs et adversaires sur un circuit.
- **Mon équipe** : données locales d'abord, puis rôles, puis photos ; ajout d'un allié (Admin et Leader) ; nouvelle saison (Leader).
- **Équipe publique** : fiche MKCentral, message d'erreur et « Recommencer ».
- **Tournoi** : période, description, règlement s'il diffère, lien MKCentral, bascule original / traduction, état vide.

## Éléments clés

- `screen/stats/StatsType.kt` : destination d'un clic de classement (`PlayerStats`, `OpponentStats`, `MapStats`).
- `screen/stats/full/StatsFullViewModel.kt` : stats joueur et équipe calculées pour trois fenêtres ; podiums adversaires, contributeurs, baggeurs, participation.
- `screen/stats/full/StatsFullScreen.kt` : pôle Stats et fiche joueur.
- `screen/stats/full/PlayerMapsRankingScreen.kt`, `PlayerOpponentsRankingScreen.kt` : classements entiers, période et tri repris par la route.
- `screen/stats/ranking/StatsRankingViewModel.kt` : quatre classements dans un instantané `Rankings`, filtrés par `recompute()` ; enum `SortType`.
- `screen/stats/ranking/StatsRankingScreen.kt` : onglets, recherche, tri, curseur, états vides.
- `screen/stats/opponent/OpponentDetailViewModel.kt` : calcul lourd séparé du tri des circuits (`withTracksSort`).
- `screen/stats/opponent/OpponentDetailScreen.kt` et `Opponent{Tracks,Pilots,Baggers}RankingScreen.kt` : fiche et classements entiers ; `TracksSortSelector`.
- `screen/stats/map/MapDetailViewModel.kt` : `MapStats` selon la vue, pilotes, baggeurs, adversaires.
- `screen/stats/map/MapDetailScreen.kt` et `Map{Pilots,Baggers,Opponents}RankingScreen.kt` : fiche et classements entiers.
- `screen/teamProfile/TeamProfileViewModel.kt` : mon équipe ou fiche publique, recherche et ajout d'allié, nouvelle saison.
- `screen/teamProfile/TeamProfileScreen.kt` : `TeamProfileScreen`, `TeamProfileContent`, `AddAllySheet`.
- `screen/tournament/TournamentViewModel.kt`, `TournamentScreen.kt` : fiche tournoi.

## Dépendances et flux

- **Entrées** : `HomeScreen` (pôles Stats, Classements, Profil), `RootScreen` (fiches et classements entiers), Annuaire (équipe publique), détail de war (adversaire), carte de score (tournoi).
- **Flux des stats** : `getWars()` Room × saison globale × Amicaux / Officiels → roster (`forRoster`) et 12p → `WarDetails` → `withFullStats` / `MapStats` / `withTrackStats` → `State` → cartes de `ui/stats/`. Agrégation sous `Dispatchers.Default`, annulée par `mapLatest`.
- **Filtres transmis** : `{kind}` et `{season}` par la route ; période et tri aussi pour les classements entiers. `OpponentTracksRankingScreen` partage le VM de sa fiche.
- **Flux de mon équipe** : DataStore et Room → rôles RTDB → avatars MKCentral absents de Room.
- **Écritures** : `AllyRepository.addAlly` et `SeasonRepository.startNewSeason`, après relecture du rôle (`currentRoleOrNull`) ; refus de la nouvelle saison si une war est en cours.
- **Réutilisé ailleurs** : `TeamProfileContent` et `AddAllySheet` par `screen/profile/ProfileScreen.kt`.

## Données et intégrations

- **Room** : wars, saisons, joueurs, équipes, tournois.
- **DataStore** : `mkcPlayer`, `mkcTeam`, réglage multi-roster.
- **Firebase RTDB** : `users/{teamId}`, `newAllies/{teamId}`, `seasons/{teamId}`, `currentWars/{rosterId}`.
- **API MKCentral** : équipe, recherche de joueurs (2 pages au plus), avatars en séquence.
- **ML Kit** : traduction de la fiche tournoi, par `TranslationRepository`.
- **Secrets** : aucun dans la zone.
