# A02 — Modèles (`model/`, 49 fichiers)

Dossiers : `model/`.
Chemins relatifs à `app/src/main/java/fr/harmoniamk/statsmkworld/`, sauf mention contraire.
Constats de la zone : [review-initiale.md](../review-initiale.md).

## Rôle

Modèles de l'app en couches : `firebase/` (RTDB, source de vérité), `network/` (DTO MKCentral, Discord, HLorenzi),
`local/` (calcul et présentation : scores, stats, classements, filtres, diagnostics), `selectors/` (élément coché).
Porte aussi les constantes de scoring et le répertoire des circuits et des tournois.

## Fonctionnalités

- Score d'une course et d'une war : brut, net des pénalités, écart, issue V/N/D (24p : top 2 net, égalité défavorable).
- Stats joueur / équipe : winrate, score moyen, position moyenne, courses gagnées, séries, régularité (écart-type), amplitude, marges, Top 6 / Bot 6, pénalités, éclairs / war ; fenêtres tout / 5 / 10 et écarts à l'ensemble.
- Fiches circuit / adversaire : bilan de courses, tables Top / Bot N de l'équipe et de l'adversaire (complément, 12p), répartition des positions.
- Classements : joueurs, adversaires, circuits, pilotes, baggeurs, adversaires par circuit.
- Filtres saison (`SeasonFilter`) et Amicaux / Officiels (`WarKindFilter`, jamais tout décoché, encodé en segment de route).
- 48 circuits et leurs intermissions (24p) ; 4 tournois officiels ; 3 styles de tab HLorenzi.
- Debug : adversaires inconnus, joueurs manquants, wars officielles candidates, ids orphelins, war de test.

## Éléments clés

- `ScoringConstants` : barème de référence, line-up, courses par war, éclairs max, montants de pénalité.
- `firebase/War`, `WarTrack`, `WarPosition`, `WarScore`, `WarPenalty`, `Shock` : war et ses courses ; `playedWholeWar`, `playedAnyTrack`, `hasPlayer`, `opponentScore`, `diffScore`.
- `firebase/User`, `Role`, `Season`, `Tag` : membre / allié, rôle 0/1/2, saison d'équipe, tag lu par l'overlay (écrit seulement).
- `local/WarDetails`, `WarTrackDetails` : scores nets, `outcome()`, `scoreMargin()`, `penaltyOf()`, fond de tab.
- `local/Stats`, `FormStats`, `TrackStats`, `WarStats`, `MapStats`, `MapDetails`, `RankedWarScore` : moteur d'agrégats, sans cache.
- `local/RankingItem`, `PilotRanking`, `BaggerRanking`, `MapOpponentRanking` : lignes de classement.
- `local/PlayerScore`, `PlayerScoreForTab`, `PlayerPosition` : lignes joueur (« (n) » pour un remplacé).
- `local/Maps` : circuits, ordinal persisté dans `WarTrack.index` ; `intermissionsFrom` / `intermissionsTo`.
- `local/Tournament` : liste blanche, `name` persisté ; `fromId` renvoie `null` pour un id inconnu.
- `local/SeasonFilter`, `WarKindFilter`, `SearchStatus`, `RosterInfo`, `MarkdownSyntax`, `TestWarParams`.
- `local/UnknownOpponentDiagnostic`, `MissingPlayer`, `OfficialWarCandidate`, `OrphanIdsReport` : diagnostics Debug.
- `network/NetworkResponse` : `Success` / `Error`, `successResponse`.
- `network/mkcentral/MKC*` : DTO Moshi ; joueur et équipe portent leur miroir Protobuf (`constructor(proto)`, `val proto`).
- `network/lorenzi/LorenziTable*`, `LorenziStylePreset` ; `network/discord/DiscordUser`, `TokenResponse`.
- `selectors/PlayerSelector`, `PenaltySelector`, `PenaltyType`.

## Dépendances et flux

- Utilise : `extension/` (barème, pourcentages, tris, histogramme), `database/entities` (constructeurs depuis Room), messages Protobuf générés, ressources (`Maps`, `Tournament`, `Role`).
- Utilisé par : tous les repositories, use cases, ViewModels et cellules.
- War : RTDB → `War` → `WarEntity` (Room) → `War` → `WarDetails` → `withFullStats` → `Stats` → écrans ; war en cours ↔ `WarProto` par `serializers/WarProtoMapper`.
- Joueur / équipe : `MKCPlayer`, `MKCTeam` → `PlayerEntity`, `TeamEntity` (Room) et `mkc_*.pb` ; → `User` (RTDB).
- Moteur de stats alimenté en 12p : `is24p = false` en dur (Accueil, Stats, fiches) ; Classements lit une préférence `is24PEnabled` qu'aucun code n'écrit (`screen/stats/ranking/StatsRankingViewModel.kt:130`).

## Données et intégrations

- RTDB : `wars`, `currentWars`, `users`, `newAllies`, `seasons`, `tags`. `playerHostId` absent de Room et du proto. Contrat WarOverlay : `teamHost`, `teamOpponent`, positions, pénalités, `Tag`.
- MKCentral (dates en epoch s, couleurs = index de palette), Discord (`id` seul lu), HLorenzi (`POST table.png`, échelle 1 ou 2, corps limité à ~1 Mo).
- Proto : `mkc_player`, `mkc_team` ; chaîne vide = absent, sous-message testé par `hasXxx()`.
- R8 : `model.firebase`, `model.local`, `model.network` conservés avec `.**` (`app/proguard-rules.pro:14-22`).
- Aucun secret ni configuration dans la zone.
