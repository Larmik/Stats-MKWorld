# A01 — Socle : activité, API, base Room, data sources, extensions

Dossiers : `activity/`, `api/`, `application/`, `database/`, `datasource/`, `extension/`.
Chemins relatifs à `app/src/main/java/fr/harmoniamk/statsmkworld/`, sauf mention contraire.
Constats de la zone : [review-initiale.md](../review-initiale.md).

## Rôle

Socle technique de l'app : point d'entrée Android et choix de l'écran de départ, accès réseau (MKCentral, Discord, HLorenzi, Cloud Functions), cache Room.
Porte aussi le cœur du calcul de statistiques, sous forme d'extensions pures (`ListExtension.kt`, `IntegerExtension.kt`, `DoubleExtension.kt`).
Aucun écran métier ici, sauf le dialogue de mise à jour requise.

## Fonctionnalités

- Démarrage : splash, version bloquée (Remote Config), retour OAuth Discord, session ouverte ou inscription ; auth anonyme Firebase lancée à part.
- Dialogue « mise à jour requise » (Play Store / Fermer), prioritaire sur tout le reste.
- Demande de permission de notification (décision unique, inscription et Profil) ; notification locale cliquable.
- Portrait imposé, edge-to-edge.
- Cache local des wars, joueurs, équipes, saisons et tournois.
- Calculs : barème position → points, stats joueur / équipe / adversaire / circuit, parts et pourcentages, classements pilotes et baggeurs, filtres saison / genre / roster.
- Formats d'affichage : écarts signés, pourcentages, dates, couleurs (équipe, position, écart), drapeau, premier pseudo.
- Repli « Équipe inconnue » pour un adversaire ou un hôte non résolu.

## Éléments clés

- `MainActivity` : splash, collecte de `state`, `setContent`, permission de notification. `MainViewModel` : destination de départ, code OAuth à usage unique (`signupCode`), `initStats()`.
- `MainApplication` : Hilt et configuration WorkManager.
- `MKCentralApi`, `DiscordApi` (dont `authorizeUrl`, PKCE S256), `LorenziApi` : contrats Retrofit.
- `NetworkResponseCallAdapterFactory` : conversion unique vers `NetworkResponse` et trace Crashlytics. `RetrofitUtils` : client OkHttp partagé, `Retrofit` en cache par `url|timeout`.
- `MKDatabase` (v11, AutoMigration 10→11), `DatabaseModule`, 5 DAO, 5 entités.
- `MoshiListConverter` et ses 5 sous-classes ; `WarTrackConverter` tolère les nombres en chaîne.
- `*LocalDataSource` (5) : enveloppes des DAO. `MKCentralDataSource`, `DiscordDataSource`, `LorenziDataSource` : réseau.
- `ListExtension.kt` : `withFullStats`, `withFullTeamStats`, `withTrackStats`, `percentShares`, `rankPilots`, `rankBaggers`, `filterBySeason`, `filterByKind`, `forRoster`, `findTeam`, `opponentTeam`, `flopExcludingTop`.
- `IntegerExtension.kt` : barèmes 12p / 24p, `percentOf`, couleurs. `DoubleExtension.kt` : formats et écarts.
- `WarExtension.kt` : `is24p`, `withTracks` (score hôte recalculé), `isCreator`.
- `DataSnapshotExtension.kt` : lecture RTDB typée. `TaskExtension.awaitResult` : pont `Task` unique.
- `FlowExtension.mergedStateIn` : `_state` seule source de vérité. `NavControllerExtension.kt` : `NavPayload`, gardes anti double appui.
- `MKCTeamExtension.kt` / `MKCPlayerExtension.kt` : rosters mkworld, équipe hôte. `PlayerEntityExtension.kt` : allié, engagé, `currentWar` orphelin.
- `ContextExtension.kt` : notification, `startActivitySafely`, enfilage des workers.

## Dépendances et flux

- Démarrage : `MainActivity` → `MainViewModel` → `RemoteConfigRepository`, `DataStoreRepository`, `FirebaseRepository`, `WorkerRepository` → `RootScreen`.
- Réseau : repository → data source réseau → Retrofit → `NetworkResponse`. Échange et révocation du jeton Discord : Cloud Functions, hors Retrofit.
- Cache : `DatabaseRepository` (et `TournamentRepository`) → data source locale → DAO ; lectures en `Flow`, écritures en `suspend`.
- Stats : ViewModels de `screen/stats`, `screen/welcome`, `screen/warList` → `ListExtension` → `model/local/Stats` ; dépendance croisée assumée (`Stats` appelle les extensions).
- RTDB : `FirebaseRepository` → `toWar` / `toUser` / `toSeason`.
- `extension/` dépend de `ui/` pour les seules extensions d'affichage (`mkCard`, `toPodiumEntry`), exception prévue par `architecture.md`.

## Données et intégrations

- Room `mk_db` v11, schémas exportés 4 à 11 dans `app/schemas/` ; migration destructive hors 10→11. Listes stockées en JSON Moshi.
- MKCentral `https://mkcentral.com/api/`, sans authentification ; délai 5 s (joueur), 60 s (le reste).
- Discord `https://discord.com/` : autorisation et `users/@me` ; `client_id` lu dans `BuildConfig` (origine `local.properties`), secret côté serveur seulement.
- Cloud Functions `exchangeDiscordCode`, `revokeDiscordToken`, région `europe-west1`, délai 60 s.
- HLorenzi `https://gb2.hlorenzi.com/`, délai 30 s.
- Crashlytics : traces réseau, fonctions et parsing Room. WorkManager : passage quotidien à 4 h.
