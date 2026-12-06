# A04 — `model/` (modèles de données)

Synthèse descriptive issue de la revue initiale (2026-12) ; constats dans `docs/review-initiale.md`.

## Rôle

Définit toutes les représentations de données de l'app : objets métier RTDB (`model/firebase`), miroirs Protobuf de la war en cours et modèles de présentation / calcul de stats (`model/local`), DTO réseau MKCentral, Discord, HLorenzi et records (`model/network`), sélecteurs d'UI (`model/selectors`) et barème (`ScoringConstants`).
Porte une partie significative de la logique de calcul : scores de war/manche (`WarDetails`), séries, forme récente, top/flop et distributions (`Stats.kt`).

## Fonctionnalités

- Modèle d'une war : équipes (hôte + 1 adversaire en 12p, 3 en 24p), courses (`WarTrack.index` = ordinal(s) de `Maps`, 2 si intermission), positions par joueur, éclairs (`Shock`), pénalités (-10/-15/-20), scores 24p, tournoi officiel ou amical (`tournamentId`), créateur (`playerHostId`, Firebase seul).
- Calcul de score : score hôte/adversaire avec pénalités, écart affiché, résultat de manche, fond du tab (circuit au meilleur score).
- Statistiques : bilan V/N/D, score moyen, position moyenne, % de manches gagnées, séries en cours / records, momentum (issues et scores chronologiques), forme sur fenêtres all-time / 5 / 10 wars avec deltas, régularité, marges, Top 6 / Bot 6, points perdus en pénalités, top/flop circuits (winrate, score, occurrences), tables Top/Bot N équipe et adversaire, distribution des positions.
- Catalogue des 48 circuits (`Maps`, libellé, image, fond) et graphe des intermissions (`intermissionsFrom` / `intermissionsTo`).
- Répertoire figé des tournois officiels (`Tournament` : Atlas League, Low Div Cup, MKC Frontier, EuroLeague) avec clé de résolution MKCentral.
- Filtres : saison (`SeasonFilter` Default / AllTime / Specific) et Amicaux / Officiels (`WarKindFilter`, sérialisé en segment de route).
- Diagnostics debug : adversaires inconnus (résolution, candidats de réattribution), joueurs manquants, wars candidates à la migration officielle.
- Génération de tab HLorenzi : requête et styles prédéfinis (Dark, Light, Atlas League).
- Regex du sous-ensemble Markdown des textes de tournoi (partagées rendu / traduction).

## Éléments clés

- `ScoringConstants` — barème 12p/24p (82, 144, 492, 864, 41, 72, 1728) et id joueur debug.
- `firebase/War` — war (source de vérité RTDB), conversions depuis `DatastoreWar` et `WarEntity`, `hasPlayer` / `hasTeam`.
- `firebase/WarTrack`, `WarPosition`, `WarPenalty`, `WarScore`, `Shock` — composants d'une war ; `WarTrack.diffScore`.
- `firebase/User` — membre / allié (id MKCentral, rôle, `currentWar`, discordId, nom).
- `firebase/Season` — saison d'équipe (`seasons/{teamId}`), cachée en Room.
- `firebase/Tag` — `{tag, teamId}` du nœud `tags/`, lu uniquement par l'overlay OBS.
- `local/Datastore*` — miroirs Protobuf (`constructor(proto)` + `val proto`) de la war en cours.
- `local/WarDetails` / `WarTrackDetails` — présentation et score d'une war / d'une manche.
- `local/Stats.kt` — `Stats`, `FormStats`, `WarStats`, `MapStats`, `TrackStats`, `MapDetails`, `WarScore` de présentation.
- `local/Maps` — enum des circuits ; l'ordinal est la valeur persistée.
- `local/Tournament` — enum des tournois officiels ; `name` = `War.tournamentId`.
- `local/SeasonFilter`, `WarKindFilter` — filtres d'écran.
- `local/RosterInfo` — nom/tag d'un roster stocké en JSON Moshi dans `TeamEntity.rosters`.
- `local/PlayerScore`, `PlayerScoreForTab`, `PlayerPosition` — lignes d'affichage joueur.
- `local/UnknownOpponentDiagnostic`, `MissingPlayerDiagnostic`, `OfficialWarCandidate` — résultats des outils debug.
- `local/MarkdownSyntax` — regex Markdown communes.
- `network/NetworkResponse` — enveloppe `Success` / `Error` des appels Retrofit.
- `network/mkcentral/*` — DTO MKCentral (joueur, équipe, roster, codes ami, réglages, Discord, tournois) avec miroirs Protobuf pour joueur et équipe.
- `network/discord/*` — `DiscordUser`, `TokenResponse` (OAuth2).
- `network/lorenzi/LorenziTable` — corps du POST `table.png` et `LorenziStylePreset`.
- `network/WorldRecord` — `RecordDto` / `SplitsDto` (kotlinx.serialization).
- `selectors/*` — `PenaltySelector` / `PenaltyType`, `PlayerSelector` pour les écrans de saisie.

## Dépendances et flux

- Dépend de : `database/entities` (`WarEntity`, `PlayerEntity`, `TeamEntity`, `SeasonEntity`), `extension/` (`positionToPoints`, `pointsToPosition`, `percentOf`, `displayedString`, `displayName`, `flopExcludingTop`…), classes Protobuf générées (package `fr.harmoniamk.statsmkworld.debug`, `app/src/main/proto/`), ressources `R` (Maps, Tournament, WarDetails).
- Utilisé par : `repository/` (Firebase, DataStore, Diagnostic, Lorenzi, Tournament, WorldRecords), `datasource/network` (DTO Retrofit), `usecase/FetchUseCase` (`Tag`, `User`), `extension/` (`ListExtension.withFullStats`, `WarExtension`), tous les ViewModels de stats / saisie, `ui/` (cellules).
- Flux war : RTDB `War` ⇄ `DatastoreWar` ⇄ `WarProto` (DataStore, war en cours) ; Room `WarEntity` → `War` → `WarDetails` → `Stats` / `MapStats` (calcul à la demande, sans cache).
- Flux identité : `MKCPlayer` (Moshi) → `MKCPlayerProto` (DataStore) / `PlayerEntity` (Room) → `User` (RTDB).
- Couplage bidirectionnel `firebase` ⇄ `local/Datastore*` par constructeurs croisés (conforme au patron « conversion par constructeurs dédiés »).

## Données et intégrations

- RTDB Firebase : `wars/{rosterId}`, `currentWars/{rosterId}` (contrat overlay OBS : `teamHost`, `teamOpponent`, `tracks[].positions[].position`, `penalties[]`), `users/{teamId}`, `newAllies/{teamId}`, `seasons/{teamId}`, `tags/`.
- DataStore Protobuf : war en cours (`war.proto`), joueur MKCentral (`mkc_player.proto`), équipe MKCentral (`mkc_team.proto`). Le champ `playerHostId` est volontairement absent du proto et de Room.
- Room : `TeamEntity.rosters` stocke des `RosterInfo` en JSON Moshi.
- API MKCentral (joueurs, équipes `registry/teams`, tournois `tournaments/list` et `tournaments/{id}`), API Discord (token OAuth2, utilisateur), HLorenzi `POST https://gb2.hlorenzi.com/table.png`, records du monde (scraping Jsoup → `RecordDto`).
- Sérialisation : Moshi codegen (`@JsonClass(generateAdapter = true)`), kotlinx.serialization (`WorldRecord.kt`), Parcelize/Serializable (passage entre écrans).
- R8 : `-keep … model.firebase.**`, `model.local.**`, `model.network.**` et adapters `**JsonAdapter` (`app/proguard-rules.pro:42-55`) ; `model.selectors` non couvert (non sérialisé, sans impact).
- Aucun secret dans la zone. `TokenResponse` transporte un access / refresh token Discord (stockage hors zone).
