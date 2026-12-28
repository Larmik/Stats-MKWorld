# A02 — Modèles

Dossiers : `model/`.
Chemins relatifs à `app/src/main/java/fr/harmoniamk/statsmkworld/`, sauf mention contraire.
Constats de la zone : [review-initiale.md](../review-initiale.md).

## Rôle

Porte tous les modèles de l'app : source de vérité RTDB (`firebase/`), DTO réseau (`network/`), modèles de calcul et de présentation (`local/`), sélections d'UI (`selectors/`).
C'est aussi là que sont définis le score net, l'issue V/N/D et les agrégats de statistiques (`WarDetails`, `Stats`, `MapStats`).
Les règles de jeu (circuits, intermissions, tournois, rôles, constantes de score) y sont figées en enums et constantes.

## Fonctionnalités

- Scores d'une course et d'une war, bruts et nets des pénalités ; écart, issue V/N/D en 12p et en 24p (top 2 net, égalité de frontière défavorable).
- Bilan, score moyen, position moyenne, séries, records, marges, régularité, % de manches gagnées, éclairs par war, forme sur 5 / 10 wars avec écarts à l'ensemble.
- Top 3 / Flop 3 des circuits (winrate, score ou position, fréquence), seuil de 3 manches ; Top / Bot 2 à 6 de l'équipe et, en 12p, de l'adversaire ; distribution des positions.
- War jouée en entier (stats de war), au moins une course (participation), course courue (stats de circuit).
- Répertoire des 48 circuits, des intermissions 24p et des 4 tournois officiels.
- Filtre Amicaux / Officiels (jamais tout décoché) et sélection de saison.
- Rôles Membre / Admin / Leader ; fond et styles du tab (Dark, Light, Atlas League) ; suffixe « (n) » d'un joueur remplacé.
- Modèles de l'écran Debug : adversaires inconnus, joueurs manquants, wars officielles candidates, war de test.

## Éléments clés

- `ScoringConstants` : totaux 82 / 144, milieux 41 / 492, 12 courses, 6 joueurs, 3 éclairs au plus.
- `firebase/War` : war (hôte et adversaires en rosterId) ; `playerHostId` seulement en RTDB et en mémoire ; `playedWholeWar`, `playedAnyTrack`, `hasTeam`.
- `firebase/WarTrack`, `WarPosition`, `Shock`, `WarPenalty`, `WarScore` : contenu d'une war ; `diffScore(is24p)`, `hasPlayer`.
- `firebase/User`, `Role`, `Season`, `Tag` : membre ou allié, rôle persisté par `firebaseValue`, saison, entrée du nœud `tags` (écrite seulement).
- `local/WarDetails`, `WarTrackDetails` : enveloppes de calcul ; `outcome()`, `scoreMargin()`, `penaltyOf()`, `scores`, `diffs`, `tabBackground`, `maps`.
- `local/Stats`, `FormStats`, `WarStats`, `MapStats`, `TrackStats`, `MapDetails`, `RankedWarScore` (`model/local/Stats.kt`) : agrégats.
- `local/PilotRanking`, `BaggerRanking`, `OpponentRanking` : lignes des classements des fiches.
- `local/PlayerScore`, `PlayerScoreForTab`, `PlayerPosition` : ligne de joueur d'une war, du tab, d'une course.
- `local/Maps` : circuits, ordinal persisté dans `WarTrack.index` ; `intermissionsFrom` / `intermissionsTo`.
- `local/Tournament` : liste blanche, `name` persisté dans `War.tournamentId`.
- `local/SeasonFilter`, `WarKindFilter`, `SearchStatus` : états de filtre et de recherche.
- `local/RosterInfo` : id, nom, tag d'un roster, stockés dans `TeamEntity.rosters` (JSON).
- `local/MarkdownSyntax` : regex communes au rendu et à la traduction.
- `local/UnknownOpponentDiagnostic`, `MissingPlayer`, `OfficialWarCandidate`, `TestWarParams` : outils Debug.
- `network/NetworkResponse` : `Success` / `Error`, `successResponse`.
- `network/mkcentral/MKC*` : DTO MKCentral ; joueur et équipe portent aussi leur miroir Protobuf.
- `network/discord/*`, `model/network/lorenzi/LorenziTable.kt` : jeton et utilisateur Discord ; requête, style et préréglages HLorenzi.
- `selectors/PlayerSelector`, `PenaltySelector` : éléments sélectionnables.

## Dépendances et flux

- Utilise : `extension/` (barème, pourcentages, tris, format), `database/entities/` (`PlayerEntity`, `TeamEntity`, `SeasonEntity`, `WarEntity`), classes Protobuf générées, ressources `R`.
- Utilisé par : toutes les couches (repositories, data sources, use cases, converters Room, serializers, écrans).
- War : RTDB → `getValue(War)` → `WarEntity` (Room) ou `WarProto` (`serializers/WarProtoMapper`) → `WarDetails` → `withFullStats` (`extension/ListExtension.kt`) → `Stats` → écran.
- Joueur / équipe : JSON MKCentral → `MKC*` → Room (`PlayerEntity`, `TeamEntity`) et DataStore (miroirs) ; `MKCPlayer` ou `PlayerEntity` → `User` (RTDB).
- `WarDetails` et `WarTrackDetails` passent d'un écran à l'autre par `savedStateHandle` (`extension/NavControllerExtension.kt:13-15`) ; seul le modèle source est mis en Parcel, le calcul est refait.
- `Stats` est calculé en entier à la construction (trois formes comprises) : les VM le construisent sous `Dispatchers.Default`.

## Données et intégrations

- RTDB : `wars`, `currentWars`, `users`, `newAllies`, `seasons`, `tags`. `currentWars`, `tags` et le barème 12p sont un contrat public lu par WarOverlay.
- Room : courses, pénalités, scores et rosters en JSON Moshi (réflexion pour les modèles RTDB, codegen pour `RosterInfo`).
- DataStore : `mkc_player.pb`, `mkc_team.pb` (miroirs de la zone), `war.pb`.
- API : MKCentral (joueurs, équipes, tournois), Discord (jeton, utilisateur), HLorenzi (`POST table.png`).
- Release : `model.firebase`, `model.local` et `model.network` gardés par `-keep … .**` (`app/proguard-rules.pro`).
- Aucun secret ni configuration dans la zone.
