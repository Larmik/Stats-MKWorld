# A03 — Socle : activité, application, réseau, Room, data sources, extensions

Synthèse descriptive issue de la revue initiale (2026-12) ; constats dans `docs/review-initiale.md`.

## Rôle

Socle technique de l'app : point d'entrée Android (Application Hilt, activité unique, choix de l'écran de départ),
couche d'accès bas niveau (API Retrofit MKCentral / Discord / HLorenzi, base Room `mk_db` et ses data sources),
et bibliothèque d'extensions qui porte le barème de points et le cœur des calculs de stats.

## Fonctionnalités

- Démarrage : splash maintenu jusqu'à la décision ; écran « mise à jour requise » si `minimumVersion` Remote Config > `versionCode` (lien Play Store) ; sinon `Home` si un joueur MKCentral est en DataStore, `Signup` sinon (`MainViewModel.kt:41-55`).
- Ré-authentification Firebase anonyme au lancement (UID perdu après réinstallation), échec toléré (`MainViewModel.kt:45`).
- Retour OAuth Discord par deep link `statsmkworld.com/?code=…` → force `Signup` avec le code (`MainViewModel.kt:61`).
- Lancement de l'hydratation des saisons / tournois (`InitStatsWorker`) à chaque démarrage (`MainViewModel.kt:67`).
- Portrait forcé, edge-to-edge (`MainActivity.kt:48-50`) ; relais du résultat de la permission notifications (`MainActivity.kt:37`).
- Identité : recherche joueur MKCentral par Discord id, détail joueur / équipe, recherche paginée, liste des équipes mkworld actives ≥ 6 joueurs, tournois officiels mkworld (`MKCentralApi.kt`).
- OAuth2 Discord : échange de code, révocation, utilisateur courant (`DiscordApi.kt`).
- Génération d'image de tab via HLorenzi GameBoards (`LorenziApi.kt`).
- Cache local hors-ligne : wars, joueurs, équipes (+ rosters mkworld), saisons, tournois officiels (avec traductions ML Kit).
- Barème Mario Kart 12 j / 24 j, inverse points → positions, écarts de war / course, couleurs (équipes, positions, différentiel) (`IntegerExtension.kt`).
- Stats : agrégats joueur / équipe / adversaire / circuit, shocks et parts de shocks, pourcentages au centième (méthode du plus grand reste), filtres saison et Amicaux / Officiels, top / flop disjoints (`ListExtension.kt`).
- Résolution d'adversaires (roster → équipe, dégradé « Équipe inconnue ») et feuille de score par joueur d'une war (`WarExtension.kt`).
- Graphique d'évolution du différentiel d'une war (MPAndroidChart, `LineChartExtension.kt`).
- Affichage : premier pseudo MKCentral, drapeau emoji depuis le code pays, URL absolue MKCentral (`StringExtension.kt`).

## Éléments clés

- `MainApplication` — `@HiltAndroidApp`, fournit `HiltWorkerFactory` à WorkManager ; expose `instance` statique et `currentActivity`.
- `MainActivity` — activité unique Compose ; observe `MainViewModel.state`, affiche `MKDialog` de mise à jour ou `RootScreen`.
- `MainViewModel` — calcule `startDestination` / `needUpdate`, lit le `code` OAuth, enfile `InitStatsWorker`.
- `RetrofitUtils` — fabrique Retrofit mise en cache par (url, timeout, factory), client OkHttp partagé.
- `NetworkResponseCallAdapterFactory` — adapte `Call<T>` en `NetworkResponse<T>` (Success / Error), journalise sur Crashlytics.
- `MKCentralApi`, `DiscordApi`, `LorenziApi` — interfaces Retrofit `suspend`.
- `MKDatabase` — Room v10, 5 entités, singleton manuel, `fallbackToDestructiveMigration()`.
- Entités `WarEntity`, `PlayerEntity`, `TeamEntity` (+ `unknown()`), `SeasonEntity` (PK `teamId+number`), `TournamentEntity` (PK = nom du tournoi).
- DAO `WarDao` (tri `CAST(id AS INTEGER)`), `PlayerDao`, `TeamDao`, `SeasonDao`, `TournamentDao`.
- Convertisseurs Moshi (listes JSON) : `WarTrack` (adaptateur nombres → Int), `WarPosition`, `WarPenalty`, `WarScore`, `String`, `RosterInfo`.
- Data sources locales `*LocalDataSource` (interface + module `@Binds @Singleton`) : façades fines sur les DAO.
- Data sources réseau `MKCentralDataSource` (timeouts 5 s / 60 s), `DiscordDataSource` (Basic auth client id + secret, 60 s).
- `ListExtension.kt` — parsing RTDB brut (`parseTracks`…), `withFullStats`, `withFullTeamStats`, `withTrackStats`, `percentShares`, filtres saison / type.
- `IntegerExtension.kt` — barème `positionToPoints` / `pointsToPosition`, `warScoreToDiff`, `percentOf`, palettes.
- `WarExtension.kt` — `War.opponentTeams`, `War.withPlayersList` (lisent des repositories).
- Autres extensions : `Double` (format compact / %), `Flow` (`mergeWith`, `emit`), `Date`, `Context` (`getActivity`, notification), `String`, `MKCTeam.mkWorldRosters()`, `LineChart.setData`.

## Dépendances et flux

- Utilise : Hilt, AndroidX (SplashScreen, Activity Compose, WorkManager, Room/KSP), Retrofit + OkHttp + Moshi, Firebase Crashlytics, MPAndroidChart, `BuildConfig`.
- `MainViewModel` → `DataStoreRepository`, `RemoteConfigRepository`, `FirebaseRepository` (auth anonyme), `WorkerRepository` (`InitStatsWorker`).
- Utilisé par : `repository/*` (DatabaseRepository via les `*LocalDataSource`, MKCentral / Discord via data sources, `LorenziRepository` direct sur `LorenziApi`), `NotificationRepository` (via `MainApplication.currentActivity` → `MainActivity.notificationPermissionLauncher`), VM stats et écrans (extensions), `FirebaseRepository` (parsing `parseTracks/parsePenalties/parseScores`), workers (`sendDebugNotification`).
- Flux réseau : data source → `RetrofitUtils.createRetrofit` → API `suspend` → `NetworkResponse` (erreurs converties, jamais d'exception) → appelants via `.successResponse`.
- Flux local : RTDB → `War` → `WarEntity(war)` → Room (listes en JSON via convertisseurs) → `Flow` DAO → `WarDetails` → `withFullStats` / `withTrackStats` (calcul en mémoire, ordre chronologique garanti par le DAO).
- Démarrage : `MainActivity.onCreate` → `processIntent` → collecte `state` (merge non ordonné du calcul et de `_state`) → `setContent` + `initStats()`.

## Données et intégrations

- Room : base `mk_db`, version 10, schémas exportés `app/schemas/fr.harmoniamk.statsmkworld.database.MKDatabase/{4..10}.json` (`room.schemaLocation` dans `app/build.gradle.kts:36`) ; tables `WarEntity`, `PlayerEntity`, `TeamEntity`, `SeasonEntity`, `TournamentEntity` ; pas de migration (effacement à chaque montée).
- MKCentral : `https://mkcentral.com/api/` (registry players / teams, tournaments), sans authentification.
- Discord : `https://discord.com/` (`api/oauth2/token`, `token/revoke`, `users/@me`), `redirect_uri` `https://statsmkworld.com` (cohérent avec le deep link du manifest).
- HLorenzi : `https://gb2.hlorenzi.com/table.png` (PNG), sans authentification.
- Play Store (lien de mise à jour forcée).
- Firebase : Crashlytics (logs HTTP, exceptions réseau), Auth anonyme et Remote Config via repositories.
- Secrets : `BuildConfig.DISCORD_API_CLIENT` / `DISCORD_API_SECRET`, alimentés depuis `local.properties` (`app/build.gradle.kts:33-34`).
- Notification système : canal `CHANNEL_ID` « Stats MKWorld ».
