# A01 — Socle : démarrage, réseau, Room, data sources, extensions

Dossiers : `activity/`, `api/`, `application/`, `database/`, `datasource/`, `extension/`.
Chemins relatifs à `app/src/main/java/fr/harmoniamk/statsmkworld/`, sauf mention contraire.
Constats de la zone : [review-initiale.md](../review-initiale.md).

## Rôle

Point d'entrée de l'app (activité unique, choix du premier écran, blocage de version, retour OAuth) et socle technique :
clients Retrofit, base Room, data sources injectées par interface.
`extension/` porte le moteur de calcul des stats (barème, agrégats, classements, filtres) et les formats d'affichage partagés.

## Fonctionnalités

- Démarrage : splash tenu jusqu'à la décision, dialogue « Mise à jour nécessaire », puis Accueil ou inscription.
- Retour OAuth Discord par App Link `https://statsmkworld.com`, `state` à usage unique, lien non attendu ignoré.
- Demande de permission de notification (décision unique : dialogue système ou réglages).
- Notification système « Données mises à jour », ouverture de l'app au clic.
- Synchro périodique quotidienne à 4 h, exécution immédiate depuis Debug.
- Cache local hors ligne : joueurs, équipes, wars, saisons, tournois.
- Calcul des stats : points par position (12p / 24p), écarts, winrates, parts à somme exacte, circuits, adversaires, pilotes, baggeurs, Top / Flop disjoints.
- Filtres : saison (bornes élargies à la minute), Amicaux / Officiels, roster.
- Affichage : premier pseudo, drapeau, URL MKCentral, nombres et pourcentages dans la locale, recherche sans casse ni accents.

## Éléments clés

- `activity/MainActivity` : splash, dialogue de version, `RootScreen`, permission de notification.
- `activity/MainViewModel` : `startDestination`, auth anonyme lancée à part, validation du code OAuth (`processIntent`, `onNewIntent`, `signupCode`), lancement des workers (`initStats`).
- `application/MainApplication` : `@HiltAndroidApp`, `HiltWorkerFactory`.
- `api/{MKCentralApi,DiscordApi,LorenziApi}` : contrats Retrofit ; `DiscordApi.authorizeUrl(state)`.
- `api/RetrofitUtils` : client OkHttp partagé, instances Retrofit en cache par url et timeout.
- `api/NetworkResponseCallAdapterFactory` : toute réponse → `NetworkResponse`, traces Crashlytics centralisées.
- `database/MKDatabase` (v11, AutoMigration 10→11) et `DatabaseModule` (base et 5 DAO).
- `database/entities/*` : `PlayerEntity`, `TeamEntity` (`unknown`), `WarEntity`, `SeasonEntity`, `TournamentEntity`.
- `database/converters/MoshiListConverter` : base des 5 convertisseurs JSON ; `WarTrackConverter` tolère nombres et chaînes.
- `datasource/local/*` (5) et `datasource/network/*` (3) : enveloppes fines, interface + impl + module `@Binds`.
- `extension/ListExtension` : `withFullStats`, `withTrackStats`, `withFullTeamStats`, `percentShares`, `rankPilots`, `rankBaggers`, `filterBySeason`, `filterByKind`, `forRoster`, `findTeam`, `opponentTeam`.
- `extension/IntegerExtension` : `positionToPoints`, `positionColor`, `toTeamColor`, `diffColor`, `percentOf`.
- `extension/DoubleExtension` : `toCompactString`, `toPercentString`, `warScoreToDiff`, `trackScoreToDiff`, `scoreDiffDelta`, `toSignedString`.
- `extension/WarExtension` : `is24p`, `withTracks` (score hôte brut), `isCreator`.
- `extension/PlayerEntityExtension` : `ALLY_ROSTER_ID`, `isAlly`, `isEngaged`, `releaseIfOrphan`.
- `extension/DataSnapshotExtension` : lecture RTDB typée, éléments malformés rejetés.
- `extension/ContextExtension` : `sendNotification`, `startActivitySafely`, enfilage WorkManager.
- `extension/NavControllerExtension` : `NavPayload`, `pushPayload`, `entryPayload`, `popBackStackFrom`.
- `extension/FlowExtension` : `mergedStateIn` ; `extension/*RankingExtension`, `TrackStatsExtension` : `toPodiumEntry`.

## Dépendances et flux

- Démarrage : `MainActivity.onCreate` → `processIntent` → `MainViewModel.state` (version minimale, code OAuth, session DataStore) → `RootScreen` ; `initStats` → `WorkerRepository` → `ContextExtension` → WorkManager.
- Données : API / RTDB → repositories et use cases → data sources locales → DAO → `Flow` → ViewModels.
- Stats : `WarEntity` → filtres (`forRoster`, `filterBySeason`, `filterByKind`) → `WarDetails` → `withFullStats` / `withFullTeamStats` → `Stats` → `toPodiumEntry` → écrans.
- Utilise : `repository/` (activité), `model/`, `ui/` (extensions d'UI), `worker/`, `screen/RootScreen`.
- Utilisé par : toutes les couches ; data sources lues seulement par `DatabaseRepository`, `MKCentralRepository`, `DiscordRepository`, `LorenziRepository`.

## Données et intégrations

- Room `mk_db` v11, 5 tables, schémas dans `app/schemas/` ; toute montée sans migration déclarée vide la base.
- MKCentral (`mkcentral.com/api/`) sans auth ; délais 5 s (joueur) et 60 s ; domaine `game=mkworld`.
- Discord (`discord.com`) : OAuth2, scope `identify` ; identifiant client dans `BuildConfig` (`local.properties`) ; échange et révocation du token par les Cloud Functions, seules détentrices du client secret.
- HLorenzi (`gb2.hlorenzi.com`) : PNG de tab, délai 30 s.
- Firebase : Crashlytics (réseau, convertisseurs), désérialisation RTDB ; WorkManager ; canal de notification `CHANNEL_ID`.
