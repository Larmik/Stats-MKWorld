# A01 — Socle : démarrage, réseau, Room, extensions

Dossiers : `activity/`, `api/`, `application/`, `database/`, `datasource/`, `extension/`.
Chemins relatifs à `app/src/main/java/fr/harmoniamk/statsmkworld/`, sauf mention contraire.
Constats de la zone : [review-initiale.md](../review-initiale.md).

## Rôle

Socle technique de l'app : point d'entrée Android (splash, version bloquée, retour OAuth, destination de départ), accès réseau et cache Room.
Porte aussi les extensions pures qui font le calcul des stats (barème, agrégats, classements, pourcentages, filtres de saison et de type).
Aucun écran métier : tout est consommé par les repositories, les use cases, les ViewModels et `ui/`.

## Fonctionnalités

- Blocage par version minimale (Remote Config) : dialogue « Mettre à jour » / « Fermer », rien d'autre ne s'affiche.
- Choix de l'écran de départ : code OAuth valide → inscription ; session ouverte → Accueil ; sinon inscription.
- Retour Discord par lien `https://statsmkworld.com`, `state` à usage unique, app fermée ou déjà ouverte.
- Demande de permission de notification (dialogue système ou réglages) ; notification locale qui ouvre l'app.
- Connexion anonyme Firebase lancée au démarrage sans retenir le splash.
- Synchro quotidienne posée au prochain 4 h ; exécution immédiate pour Debug.
- Historique, joueurs, équipes, saisons et tournois disponibles hors ligne (Room).
- Barèmes 12p / 24p, écarts, pourcentages au centième, bilans, circuits, adversaires, pilotes, baggeurs, Top / Flop disjoints.
- Filtres saison, Amicaux / Officiels, roster ; adversaire irrésoluble conservé en « Équipe inconnue ».
- Premier pseudo seul affiché, drapeau du pays, recherche sans casse ni accents.

## Éléments clés

- `activity/MainActivity` — activité unique (`singleTask`), splash, dialogue de version, `RootScreen`, permission de notification.
- `activity/MainViewModel` — `State(startDestination, needUpdate)`, `signupCode`, validation du `state` OAuth, `initStats()`.
- `application/MainApplication` — `@HiltAndroidApp`, `HiltWorkerFactory` pour WorkManager.
- `api/MKCentralApi`, `DiscordApi`, `LorenziApi` — contrats Retrofit ; `DiscordApi.authorizeUrl(state, codeChallenge)`.
- `api/NetworkResponseCallAdapterFactory` — `Call<T>` → `NetworkResponse<T>`, trace Crashlytics centralisée.
- `api/RetrofitUtils` — client OkHttp partagé, `Retrofit` en cache par `url|timeout`.
- `database/MKDatabase`, `DatabaseModule` — base `mk_db` v11, AutoMigration 10→11, sinon destructif ; fournit 5 DAO.
- `database/dao/*` — lectures `Flow`, écritures `suspend` ; wars triées par `CAST(id AS INTEGER)`.
- `database/entities/*` — `PlayerEntity`, `TeamEntity` (`rosters`, `unknown`), `WarEntity`, `SeasonEntity`, `TournamentEntity`.
- `database/converters/MoshiListConverter` — base des 5 convertisseurs JSON ; `WarTrackConverter` tolère les entiers en chaîne.
- `datasource/local/*` — enveloppes fines des DAO.
- `datasource/network/*` — MKCentral (5 s pour un joueur, 60 s sinon), Discord (Retrofit + Cloud Functions), HLorenzi (30 s).
- `extension/ListExtension` — cœur des stats : `withFullStats`, `withFullTeamStats`, `trackStatsOf`, `percentShares`, `rankPilots`, `rankBaggers`, `filterBySeason`, `opponentTeam`.
- `extension/IntegerExtension`, `DoubleExtension` — barème, couleurs, `percentOf` ; formats et écarts signés.
- `extension/WarExtension`, `WarEntityExtension`, `PlayerEntityExtension` — `is24p`, `withTracks`, `isCreator`, `isAlly`, `isEngaged`, `releaseIfOrphan`.
- `extension/MKCTeamExtension`, `MKCPlayerExtension` — rosters mkworld, équipe hôte affichée.
- `extension/ContextExtension` — notification, `startActivitySafely`, enfilage WorkManager.
- `extension/FlowExtension`, `TaskExtension`, `NavControllerExtension`, `DataSnapshotExtension` — `mergedStateIn`, `awaitResult`, `NavPayload` et gardes anti double appui, lecture RTDB typée.
- `extension/*RankingExtension`, `TrackStatsExtension` — `toPodiumEntry` vers `ui/stats`.

## Dépendances et flux

- **Démarrage** : `MainActivity.onCreate` → `processIntent` → `state` (Remote Config, code OAuth, DataStore) → `RootScreen` → `initStats()` (`InitStatsWorker` + synchro périodique).
- **Lien OAuth app ouverte** : `onNewIntent` → `consumeOAuthState` → `signupCode`, lu par l'inscription seule.
- **Réseau** : repository → `*DataSource` → `RetrofitUtils` → API → `NetworkResponse` (`successResponse` nul en échec).
- **Jeton Discord** : `DiscordDataSource` → Cloud Functions `exchangeDiscordCode` / `revokeDiscordToken` (60 s).
- **Room** : `DatabaseRepository` → `*LocalDataSource` → DAO → `Flow` vers les ViewModels ; écrit surtout par `FetchUseCase`.
- **Stats** : `WarEntity` → `filterBySeason` / `filterByKind` / `forRoster` → `War` → `WarDetails` → `withFullStats` → `Stats`, sous `Dispatchers.Default`.
- **Utilise** : `repository/`, `model/`, `screen/RootScreen` et `Routes`, `ui/` (dialogue, podiums, styles), `worker/`.
- **Utilisé par** : repositories, use cases, workers et la quasi-totalité des écrans.

## Données et intégrations

- **Room** `mk_db`, schémas exportés dans `app/schemas/` ; listes stockées en JSON Moshi.
- **MKCentral** `https://mkcentral.com/api/`, sans authentification, `game=mkworld` figé.
- **Discord** `https://discord.com/` (`users/@me`), URL d'autorisation au scope `identify`.
- **Cloud Functions** Firebase, région `europe-west1`, à garder alignée avec `functions/index.js`.
- **HLorenzi** `https://gb2.hlorenzi.com/`, `POST table.png`.
- **Firebase** : Crashlytics (traces réseau et convertisseurs), Auth anonyme et Remote Config par les repositories.
- **WorkManager** : nom unique = nom de classe du worker, réseau requis, batterie non faible.
- **Configuration** : `BuildConfig.DISCORD_API_CLIENT`, alimenté par `local.properties` (non lu). Aucun secret dans la zone.
