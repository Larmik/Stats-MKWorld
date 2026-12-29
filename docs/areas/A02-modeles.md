# A02 — Modèles (`model/`)

Dossiers : `model/`.
Chemins relatifs à `app/src/main/java/fr/harmoniamk/statsmkworld/`, sauf mention contraire.
Constats de la zone : [review-initiale.md](../review-initiale.md).

## Rôle

Modèles de l'app : objets RTDB (source de vérité), DTO réseau, modèles de présentation.
Porte aussi le cœur du calcul d'une war (`WarDetails`) et des agrégats (`Stats`, `MapStats`), sans cache.
Fixe les répertoires figés dans l'app : circuits, tournois, styles de tab, constantes de scoring.

## Fonctionnalités

- Score d'une course et d'une war, brut puis net des pénalités ; écart ; issue V/N/D (12p : signe de l'écart net ; 24p : top 2 net, égalité de frontière défavorable).
- Stats joueur / équipe sur trois fenêtres (tout, 5, 10) : winrate, score et position moyens, courses gagnées, éclairs par war, régularité, amplitude, marges, séries, Top 6 / Bot 6, pénalités, écarts avec la période complète.
- Podiums de circuits (winrate, score, occurrences) ; stats d'un circuit ou d'un adversaire : bilan, Top / Bot N, complément adverse, distribution.
- Règle de participation : `playedWholeWar` (stats de war) et `playedAnyTrack` (participation, bagging).
- Filtres partagés : saison (`SeasonFilter`) et Amicaux / Officiels (`WarKindFilter`).
- 48 circuits avec leurs intermissions, 4 tournois officiels, 3 styles de tab HLorenzi.
- Outils Debug : adversaires inconnus, joueurs manquants, ids orphelins, wars officielles à migrer, war de test.

## Éléments clés

- `ScoringConstants` : totaux par course, milieux 41 / 492, 12 courses, line-up de 6, plafond de 3 éclairs, pénalités 10 / 15 / 20.
- `firebase/War` : war complète ; `playerHostId` absent du proto et de Room ; `tournamentId` null = amicale.
- `firebase/WarTrack` : `hasPlayer`, `opponentScore`, `diffScore` ; seule définition du score adverse d'une course.
- `firebase/{WarPosition, WarScore, WarPenalty, Shock}` : feuilles de la war ; `WarScore` est brut.
- `firebase/{User, Role, Season, Tag}` : membre ou allié, rôle 0 / 1 / 2 (inconnu → Membre), saison, tag écrit pour l'overlay.
- `local/WarDetails` et `WarTrackDetails` : scores nets, `outcome()`, `scoreMargin()`, `penaltyOf()`, fond de tab, issue de course.
- `local/Stats`, `FormStats`, `WarStats`, `MapStats`, `TrackStats`, `RankedWarScore` : moteur d'agrégats ; `MIN_RANKING_SAMPLE` = 3.
- `local/RankingItem` : lignes des classements (joueur, adversaire, circuit).
- `local/{PilotRanking, BaggerRanking, MapOpponentRanking}` : classements des fiches Circuit et Adversaire.
- `local/{PlayerScore, PlayerScoreForTab, PlayerPosition}` : ligne d'un joueur dans une war, « (n) » pour un remplacé.
- `local/Maps` : 48 circuits, ordinal persisté ; `intermissionsFrom` et son inverse `intermissionsTo`.
- `local/Tournament` : 4 tournois, `name` persisté, clé de résolution MKCentral, logo embarqué.
- `local/{SeasonFilter, WarKindFilter, SearchStatus}` : états de filtre et de recherche.
- `local/RosterInfo` : id, nom et tag d'un roster, stockés en JSON dans `TeamEntity`.
- `local/MarkdownSyntax` : regex communes au rendu et à la traduction.
- `local/{UnknownOpponentDiagnostic, MissingPlayer, OrphanIdsReport, OfficialWarCandidate, TestWarParams}` : outils Debug.
- `network/NetworkResponse` : `Success` / `Error`, lu par `successResponse`.
- `network/mkcentral/MKC*` : DTO Moshi ; joueur, équipe et leurs sous-objets portent leur miroir Protobuf (`constructor(proto)` + `val proto`).
- `network/lorenzi/*` : corps de requête du tab et `LorenziStylePreset` (Dark, Light, Atlas League).
- `network/discord/{DiscordUser, TokenResponse}` : id Discord ; jeton lu à la main.
- `selectors/{PenaltySelector, PlayerSelector}` : élément et son état sélectionné.

## Dépendances et flux

- Utilise : `extension/` (barème, `percentOf`, `displayedMap`, `flopExcludingTop`, `windowStartId`), `database/entities` (constructeurs depuis Room), classes Protobuf générées, `R`.
- Utilisé par : repositories, use cases, convertisseurs Room, serializers et tous les ViewModels de war et de stats.
- War : RTDB → `War` → `WarEntity` (Room) → `War(entity)` → `WarDetails` → `withFullStats` → `Stats` → écran. La war en cours passe par `WarProtoMapper`.
- Identité : `MKCPlayer` / `MKCTeam` → DataStore (proto) et `PlayerEntity` / `TeamEntity` (Room) ; `MKCPlayer` / `PlayerEntity` → `User` (RTDB).
- Dépendance croisée assumée `model/local` ↔ `extension/` : `Stats` appelle des extensions qui construisent `Stats`.

## Données et intégrations

- RTDB : `War`, `User`, `Season` lus par `getValue` (`var` avec défauts) ; `Tag` seulement écrit. `currentWars`, `tags` et le barème 12p sont un contrat avec WarOverlay.
- Room : `WarTrack`, `WarPenalty`, `WarScore`, `RosterInfo` en JSON Moshi ; `Season` en colonnes.
- Proto DataStore : `mkc_player.proto`, `mkc_team.proto`, `war.proto`.
- Réseau : MKCentral, Cloud Functions / Discord, HLorenzi (`table.png`).
- R8 : `model.firebase`, `model.local` et `model.network` gardés par `-keep … .**` (`app/proguard-rules.pro`) ; `model.selectors` n'est pas sérialisé.
- Aucun secret ni valeur de configuration dans la zone.
