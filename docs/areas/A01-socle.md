# A01 — Socle : activité, API, base locale, data sources, extensions

Dossiers : `activity/`, `api/`, `application/`, `database/`, `datasource/`, `extension/`.
Chemins relatifs à `app/src/main/java/fr/harmoniamk/statsmkworld/`, sauf mention contraire.
Constats de la zone : [review-initiale.md](../review-initiale.md).

## Rôle

Socle technique : point d'entrée Android (activité, application Hilt), accès réseau (Retrofit), cache local (Room) et data sources.
`extension/` porte en plus le cœur du calcul : barèmes, stats joueur / équipe / circuit / adversaire, filtres et classements.
Aucun écran propre, hormis le dialogue « mise à jour requise ».

## Fonctionnalités

- Démarrage : re-connexion anonyme Firebase, blocage « mise à jour requise » (Remote Config `minimumVersion`), aiguillage Accueil / Inscription (`activity/MainViewModel.kt:41-59`).
- Retour OAuth Discord par App Link `https://statsmkworld.com/?code=…&state=…`, ignoré si le `state` n'est pas celui attendu (`MainViewModel.kt:65-73`).
- Demande de permission de notification : dialogue système ou réglages (`MainActivity.kt:49-57`).
- Lancement des tâches de fond au démarrage (`MainViewModel.kt:75-78`). App verrouillée en portrait.
- Barèmes 12 et 24 joueurs, écarts signés, couleurs de position et d'équipe (`extension/IntegerExtension.kt`).
- Stats : bilan, score par war, agrégats par circuit, un item par id d'adversaire, pilotes, baggeurs, Top / Flop disjoints (`extension/ListExtension.kt`).
- Pourcentages au centième (`percentOf`, `percentShares`) et format localisé (`toPercentString`).
- Filtres saison, Amicaux / Officiels, roster / multi-roster (`ListExtension.kt:220-221,292-301`).
- Affichage : premier pseudo, drapeau, recherche sans accents ni casse, notification locale.

## Éléments clés

- `MainActivity` / `MainViewModel` : splash, blocage de version, destination initiale, deep link.
- `MainApplication` : `@HiltAndroidApp`, configuration WorkManager avec `HiltWorkerFactory`.
- `RetrofitUtils` : clients partagés, cache Retrofit par url / timeout / factory.
- `NetworkResponseCallAdapterFactory` : conversion unique en `Success` / `Error`, journal Crashlytics.
- `DiscordApi`, `MKCentralApi`, `LorenziApi` : contrats Retrofit `suspend`.
- `DiscordDataSource`, `MKCentralDataSource`, `LorenziDataSource` : timeouts 60 s, 5 s ou 60 s, 30 s.
- `MKDatabase` (v11) et `DatabaseModule` : base `mk_db`, 5 DAO, AutoMigration 10→11, destructif sinon.
- `*LocalDataSource` (joueur, équipe, war, saison, tournoi) : enveloppes fines des DAO.
- `MoshiListConverter<T>` : base des convertisseurs JSON ; `WarTrackConverter` tolère les types numériques.
- `PlayerEntity`, `TeamEntity`, `WarEntity`, `SeasonEntity`, `TournamentEntity` ; `TeamEntity.unknown(id, name)` pour l'adversaire non résolu.
- `ListExtension` : `withFullStats`, `withFullTeamStats`, `withTrackStats`, `rankPilots`, `rankBaggers`, `percentShares`.
- `DataSnapshotExtension` : `toWar` / `toUser` / `toSeason`, nœud invalide → `null`.
- `WarExtension` : `is24p`, `withTracks` (score hôte brut), `isCreator`.
- `MKCTeamExtension` / `MKCPlayerExtension` : filtre `mkworld`, roster hôte.
- `NavControllerExtension` : `NavPayload<T>` typé via `savedStateHandle`.
- `FlowExtension` : `mergedStateIn`.

## Dépendances et flux

- Démarrage : `MainActivity` → `MainViewModel` → DataStore, Remote Config, Firebase, `WorkerRepository` → `RootScreen`.
- Réseau : repositories et `FetchUseCase` → data source réseau → API Retrofit → `NetworkResponse<T>`.
- Cache : `DatabaseRepository` → `*LocalDataSource` → DAO → Room ; lectures en `Flow`, écritures `suspend`.
- Stats : `WarEntity` → filtres roster / saison / type → `War` → `WarDetails` → `withFullStats` → `Stats`, dans les ViewModels.
- RTDB : `DataSnapshot` → extensions typées → modèles `model/firebase`, utilisées par `FirebaseRepository`.
- `extension/` dépend de `model/`, `database/entities/`, mais aussi de `ui/` (`PodiumEntry`, `Colors`, `MKShapes`), de `MainActivity` et de Navigation.

## Données et intégrations

- Room `mk_db` v11, schémas `app/schemas/…/4.json` à `11.json`, AutoMigration 10→11, `fallbackToDestructiveMigration(true)` sinon.
- Tables : joueurs, équipes (avec rosters JSON), wars (courses, pénalités, scores JSON), saisons (clé `teamId + number`), tournois.
- MKCentral `https://mkcentral.com/api/` : joueurs, équipes, tournois, sans authentification.
- Discord `https://discord.com/` : `oauth2/authorize`, `token`, `token/revoke`, `users/@me`, scope `identify`.
- HLorenzi `https://gb2.hlorenzi.com/table.png` : PNG du tab.
- Firebase : RTDB (désérialisation), Auth anonyme et Remote Config (via repositories), Crashlytics.
- Secrets : `BuildConfig.DISCORD_API_CLIENT` / `DISCORD_API_SECRET`, alimentés par `local.properties` (non lu).
- App Link : `AndroidManifest.xml`, hôte `statsmkworld.com`, `autoVerify`.
