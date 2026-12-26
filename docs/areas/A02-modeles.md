# A02 — Modèles

Dossiers : `model/`.
Chemins relatifs à `app/src/main/java/fr/harmoniamk/statsmkworld/`, sauf mention contraire.
Constats de la zone : [review-initiale.md](../review-initiale.md).

## Rôle

Définit les objets de l'app : source de vérité RTDB (`firebase/`), calcul et présentation (`local/`), DTO des API externes (`network/`), états de sélection d'écran (`selectors/`).
Porte le moteur de calcul des scores et statistiques (`WarDetails`, `Stats`, `MapStats`) et les constantes de barème.
Aucun accès réseau ni disque : objets purs, construits par les repositories, use cases et extensions.

## Fonctionnalités

- Score d'une course et d'une war 12p : adverse déduit de 82 pts/course, pénalités déduites une seule fois ; 24p : scores saisis, nets, classés.
- Issue V/N/D unique (`WarDetails.outcome()`) : signe de l'écart net en 12p, top 2 net en 24p (égalité défavorable à l'hôte).
- Bilan, score moyen, position moyenne, courses gagnées, série en cours, records, régularité, amplitude, marges, Top 6 / Bot 6, pénalités, éclairs par war.
- Forme sur tout l'échantillon, 5 et 10 dernières wars, avec deltas par rapport à l'échantillon complet.
- Podiums de circuits (winrate, score, occurrences), seuil de 3 manches pour la performance, Top et Flop disjoints.
- Détail par circuit : bilan, positions, tables Top/Bot N équipe et adversaire (complément des places), distribution.
- 48 circuits et leurs intermissions ; 4 tournois officiels ; filtres saison et Amicaux / Officiels.
- Tab : 3 styles HLorenzi (Dark, Light, Atlas League) ; nom suffixé « (n) » pour un joueur remplacé.
- Diagnostics Debug : adversaires inconnus, joueurs manquants, wars officielles candidates, war de test.

## Éléments clés

- `ScoringConstants` : 82 / 144 pts par course, milieu 41, 12 courses, 3 éclairs maximum.
- `firebase/War` : war (hôte, adversaires, courses, pénalités, scores bruts, créateur, tournoi) ; `playedWholeWar`, `hasTeam`.
- `firebase/WarTrack`, `WarPosition`, `WarPenalty`, `WarScore`, `Shock` : contenu d'une war ; `WarTrack.hasPlayer`, `diffScore`.
- `firebase/User`, `Role`, `Season`, `Tag` : membre, rôle persisté 0/1/2, saison, tag publié pour WarOverlay.
- `local/WarDetails`, `WarTrackDetails` : scores nets, écarts, issue, fond du tab.
- `local/Stats`, `FormStats`, `WarStats`, `TrackStats`, `MapStats`, `RankedWarScore` : moteur de statistiques.
- `local/PilotRanking`, `BaggerRanking`, `OpponentRanking` : lignes de classement des fiches.
- `local/PlayerScore`, `PlayerScoreForTab`, `PlayerPosition` : joueur associé à un score ou à une place.
- `local/Maps` : 48 circuits, ordinal persisté ; `intermissionsFrom`, `intermissionsTo`.
- `local/Tournament`, `SeasonFilter`, `WarKindFilter` : tournois embarqués et filtres d'écran.
- `local/MarkdownSyntax` : regex Markdown communes au rendu et à la traduction.
- `local/RosterInfo` : métadonnées de roster stockées dans `TeamEntity`.
- `local/UnknownOpponentDiagnostic`, `MissingPlayer`, `OfficialWarCandidate`, `TestWarParams` : outils Debug.
- `network/NetworkResponse` : `Success` / `Error`, accès par `successResponse`.
- `network/mkcentral/MKC*` : DTO MKCentral ; joueur et équipe portent leur conversion Protobuf.
- `network/discord/DiscordUser`, `TokenResponse` ; `network/lorenzi/LorenziTable*`, `LorenziStylePreset`.
- `selectors/PlayerSelector`, `PenaltySelector`, `PenaltyType` : sélection dans AddWar et CurrentWarActions.

## Dépendances et flux

- Utilise `extension/` (`positionToPoints`, `percentOf`, `flopExcludingTop`…), `database/entities/` et `app/src/main/proto/`.
- Utilisé par toutes les couches : repositories, `usecase/`, `extension/ListExtension.kt` (construit `Stats` et `TrackStats`), VM et écrans.
- War : RTDB → `War` → `WarEntity` (Room) → `War` → `WarDetails` → `Stats` / `MapStats` → écrans. War en cours : `War` ↔ `WarProto` par `serializers/WarProtoMapper`.
- Joueur et équipe : API → `MKCPlayer` / `MKCTeam` → Proto DataStore (`proto`) et Room (`PlayerEntity`, `TeamEntity`) ; `MKCPlayer` / `PlayerEntity` → `User` (RTDB).
- Navigation : `WarDetails` et `WarTrackDetails` passent en `Parcelable` par `NavPayload` (`extension/NavControllerExtension.kt:10-12`).

## Données et intégrations

- RTDB : `War`, `User`, `Season`, `Tag` (dé)sérialisés par réflexion (`var` + valeurs par défaut) ; `playerHostId` absent du proto et de Room.
- WarOverlay lit `teamHost`, `teamOpponent`, positions, pénalités et `tags/` : contrat public.
- Proto DataStore : `mkc_player.proto`, `mkc_team.proto`, `war.proto`. Room : `RosterInfo` en JSON Moshi.
- MKCentral, Discord (`users/@me`, token), HLorenzi (`POST table.png`) : DTO Moshi codegen.
- R8 : `model.firebase.**`, `model.local.**`, `model.network.**` conservés (`app/proguard-rules.pro:36-59`).
- Aucun secret dans la zone ; `TokenResponse` transporte le token Discord, stocké ailleurs (Preferences DataStore).
