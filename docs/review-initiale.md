# Revue initiale — Stats MKWorld

Revue de tout le projet (2026-12), zone par zone, contre les rules `.claude/rules/`. Hors périmètre
volontaire : `.idea/` (A01), `.kotlin/` (A02), `docs/` (A14, couverte par la synthèse de la doc).
Description du projet : `docs/overview.md` ; détail par zone : `docs/areas/`.
Cotation : 🔴 bloquant (sécurité, perte ou corruption de données, justesse) ; 🟠 à corriger ;
🔵 forme / hygiène. Aucun constat lié aux tests. Les chemins sans préfixe sont relatifs à
`app/src/main/java/fr/harmoniamk/statsmkworld/` (A06 et A07 : relatifs à `screen/` si commençant
par un dossier d'écran).

## Comptes par zone

| Zone | Contenu | 🔴 | 🟠 | 🔵 |
|---|---|---|---|---|
| A03 | Socle (activité, API, Room, data sources, extensions) | 2 | 10 | 12 |
| A04 | Modèles | 0 | 8 | 13 |
| A05 | Repositories + AddTrack | 2 | 12 | 16 |
| A06 | Écrans de war, Debug, Home | 1 | 17 | 22 |
| A07 | Profil, Annuaire, Onboarding | 1 | 16 | 13 |
| A08 | Stats, Classements, fiches | 0 | 10 | 22 |
| A09 | Navigation, Accueil, historique, fiches, serializers | 0 | 10 | 18 |
| A10 | Cellules UI et cartes de stats | 0 | 7 | 9 |
| A11 | UI transverse, FetchUseCase, workers, proto | 1 | 10 | 14 |
| A12 | Ressources (layout, strings, raw) | 0 | 3 | 10 |
| A13 | Config du module app | 1 | 1 | 15 |
| A15 | Catalogue Gradle | 0 | 1 | 8 |
| A16 | Fichiers racine | 0 | 1 | 7 |
| **Total** | | **8** | **106** | **179** |

Doublon : le secret Discord embarqué est relevé en A03 et A13 (7 🔴 distincts). Plusieurs 🟠
reviennent dans plusieurs zones (identifiants `"null"`, VM → data source, recherche sans debounce,
`onEach.launchIn` pour une action) : ils sont gardés par zone pour conserver la localisation.

## 🔴 Bloquants

| Zone | Constat | Rule | Fichier:ligne |
|---|---|---|---|
| A03 | Client secret OAuth Discord embarqué dans l'APK (`BuildConfig`, lisible par décompilation) pour l'échange de code et la révocation. Connu (audit A4). | build-release-securite | `datasource/network/DiscordDataSource.kt:36,52` |
| A03 | `MainApplication` implémente `ActivityLifecycleCallbacks` sans jamais s'enregistrer (`registerActivityLifecycleCallbacks` absent du projet) : `currentActivity` est toujours `null`, donc `NotificationRepository.permissionCheck` renvoie toujours `Denied` et la demande de permission notifications Android 13+ n'est jamais lancée par ce chemin. Connu (audit B28). | architecture | `application/MainApplication.kt:14,29-45,58` |
| A05 | `fetchSeasons` seed puis **réécrit** `seasons/{teamId}` en RTDB dès que `getSeasons` renvoie vide ; or un échec réseau/permission renvoie aussi `[]` (`awaitSnapshot` → null) : les saisons ≥ S4 ou la saison en cours sont écrasées par l'historique S1–S3 codé en dur. Même racine pour `startNewSeason` (lecture vide → tableau réduit à une saison n°1). Distinguer « nœud absent » de « lecture en échec » avant toute écriture. Audit B41. | data-repositories (écriture destructive) | `repository/SeasonRepository.kt:48`, `:75-81`, `FirebaseRepository.kt:135-139` |
| A05 | Shocks négatifs possibles : `onRemoveShock` décrémente sans plancher (bouton « − » toujours actif) ; `Shock(count = -1)` ou `0` est écrit en RTDB à la validation et fausse les stats d'éclairs. Audit B42. | stats-calculs (justesse) | `screen/addTrack/AddTrackViewModel.kt:305-309`, `:314` |
| A06 | ~~Éditer une course jouée avant un remplacement perd la position du joueur sorti : la line-up éditable ne retient que les joueurs dont `currentWar` vaut la war, puis `positions = selectedPositions` réécrit la course sans lui (score hôte recalculé faux, donnée perdue). La line-up doit venir des `positions` de la course. Audit B43 (corrigé #176).~~ | stats-calculs (justesse) | screen/editTrack/EditTrackViewModel.kt:78-87, 162 |
| A07 | Le login écrase `users/{teamId}/{id}` par `setValue` : rôle Admin remis à 0 (et `currentWar` vidé) à chaque reconnexion. | data-firebase-users | signup/SignupViewModel.kt:128 |
| A11 | `fetchWars` vide toute la table (`clearWars`) puis écrit une roster, appelé en boucle par roster : une équipe à ≥ 2 rosters ne garde en local que les wars de la dernière (audit B27, connu, non corrigé) | data-repositories (écriture destructive) | usecase/FetchUseCase.kt:72, 164-167 |
| A13 | Client secret Discord embarqué dans l'APK via `buildConfigField` (lisible par décompilation) ; doit vivre côté backend (audit A4 toujours ouvert) | build-release-securite (Secrets) | app/build.gradle.kts:33 |

## 🟠 À corriger

| Zone | Constat | Rule | Fichier:ligne |
|---|---|---|---|
| A03 | L'`Application` expose un singleton statique `instance` et `currentActivity` : portes d'entrée du `Context` statique dans les VM (C10) et de l'`Activity` dans un repository. | architecture, viewmodel | `application/MainApplication.kt:16-22,58` |
| A03 | `War.withPlayersList` construit un identifiant par `team?.id.toString()` : équipe absente → appel Firebase sur `users/"null"`. | kotlin-style | `extension/WarExtension.kt:49` |
| A03 | Extensions `War.withPlayersList` / `opponentTeams` reçoivent trois repositories et y lisent Room / DataStore / Firebase : logique d'orchestration de données hors repository / UseCase. | architecture | `extension/WarExtension.kt:22,34` |
| A03 | `withPlayersList` : les positions dont le joueur n'est pas résolu sont regroupées sous une même clé `null` (`groupBy { it.player }`), d'où une seule ligne fusionnant plusieurs inconnus. | — | `extension/WarExtension.kt:74,84` |
| A03 | `NumberToIntAdapterFactory` renvoie 0 sur un jeton non numérique sans le consommer (`skipValue` manquant) : le lecteur se désynchronise, l'exception est avalée et toute la liste des courses de la war devient vide en cache. | data-room | `database/converters/WarTrackConverter.kt:51-54,31-35` |
| A03 | `WarEntity.hasPlayer` vaut `true` quand `warTracks` est `null` ou vide (`null == null`, `0 == 0`) : une war sans course compte pour tout joueur dans les stats joueur. | stats-calculs | `database/entities/WarEntity.kt:37-39` |
| A03 | Parsing RTDB par `toString().toLong()` / `toInt()` et cast non vérifié `as? List<String>` : un champ absent ou mal typé (`"null"`, `Long` dans `index`) lève une exception lors de la lecture d'une war. | kotlin-style | `extension/ListExtension.kt:28-35,42,52,59,115` |
| A03 | Mode 12p/24p de la dernière war appliqué à toutes les manches agrégées (`trackStatsOf`), et divisions entières (`total / played`) des scores moyens de circuit. Connu (B31, B35), conservé volontairement. | stats-calculs | `extension/ListExtension.kt:130,222,253,255` |
| A03 | `MainViewModel.state` fusionne en ordre non garanti le calcul (dont `needUpdate`) et `_state` (deep link) : l'émission de `_state` peut arriver après et remplacer l'écran de mise à jour forcée par `RootScreen`. | viewmodel | `activity/MainViewModel.kt:41-55`, `activity/MainActivity.kt:51-82` |
| A03 | Data sources locales : `MKDatabase.getInstance(context)` (singleton manuel) au lieu d'une base / DAO fournis par un module Hilt `@Provides`. | kotlin-android | `datasource/local/PlayerLocalDataSource.kt:43` (+ 4 autres `*LocalDataSource`) |
| A04 | `setGlobalName(globalName)` / `setAvatar(avatar)` reçoivent des `String?` : un setter Protobuf lite lève une NPE sur `null`. `setMKCPlayer` (inscription, `FetchUseCase`) plante si le compte Discord n'a pas de `global_name` ou d'avatar. À confirmer sur un joueur concerné ; repli `.orEmpty()` comme `MKCFriendCode.description`. | kotlin-style (nullables) | `network/mkcentral/MKCDiscordInfo.kt:28-29` |
| A04 | Même risque NPE : `setAvatar(avatar)` avec `avatar: String?` (joueur MKCentral sans avatar). | kotlin-style (nullables) | `network/mkcentral/MKCUserSettings.kt:30` |
| A04 | `id = player?.id.toString()` fabrique l'id `"null"` si `player` est nul : un `User("null")` peut être écrit dans la RTDB. | kotlin-style (`?.toString()`, B33) | `firebase/User.kt:14` |
| A04 | Position moyenne calculée par `pointsToPosition` d'une moyenne de points (`averagePlayerPosition`, `MapStats.playerPosition`). Encore affichée (`WelcomeScreen.kt:453`, `MapDetailViewModel.kt:168`). | stats-calculs (positions moyennes) | `local/Stats.kt:29-31`, `local/Stats.kt:407-408` |
| A04 | Position moyenne de la forme récente en division entière `Int` (troncature) ; `teamAveragePosition` arrondie en `Int`. La rule demande une vraie moyenne en `Double`. | stats-calculs | `local/Stats.kt:180`, `local/Stats.kt:421-425` |
| A04 | Deux définitions de la victoire 24p : `WarStats.warsWon` (hôte dans le top 2, scores bruts sans pénalités) et `Stats.outcome()` (hôte devant le meilleur adversaire, pénalités nettées). Le winrate de la forme et les séries divergent du bilan V/D ; le KDoc affirme le contraire. | stats-calculs (justesse) | `local/Stats.kt:62`, `local/Stats.kt:356-362` |
| A04 | `scoreOpponent` utilise toujours le maximum 12p, alors que `teamScore` est calculé au barème 24p si `teamOpponent.size > 1` : `displayedScore` / `displayedDiff` sont faux en 24p. Ils alimentent pourtant `WarStats.warsTied` sans distinction de mode. | stats-calculs (justesse) | `local/WarDetails.kt:31`, `local/Stats.kt:360` |
| A04 | `War.hasPlayer` exige la présence du joueur sur **toutes** les courses : un joueur remplacé en cours de war est exclu de ses propres stats (`ListExtension.kt:93,200`, `OpponentDetailViewModel.kt:162`), et une war sans course matche n'importe quel joueur. Homonyme de `WarTrack.hasPlayer` (présence sur une course). Choix voulu ou non, à confirmer et à documenter. | stats-calculs | `firebase/War.kt:48-50` |
| A05 | `listenToCurrentWar` écoute la racine RTDB : chaque abonné (Accueil, War en cours, liste) reçoit toute la base à chaque écriture ; `teamId` vide non gardé ; `onCancelled` vide (flux jamais fermé en erreur). Audit P9 (#165). | data-repositories | `repository/FirebaseRepository.kt:149-161` |
| A05 | Parsing RTDB non tolérant : `toString().toLong()`, cast non vérifié `as List<String>`, `toInt()` dans `toSeason` : une seule war/saison malformée fait lever `getWars`/`getSeasons` entiers (pas de `runCatching` par élément). | data-network (élément tolérant à l'échec), kotlin-style | `repository/FirebaseRepository.kt:258-259`, `:265-267` |
| A05 | Écritures RTDB `suspend` mais fire-and-forget (Task non attendue) : `migrateOfficialWars`, `seedInitialSeasons`, `startNewSeason` réécrivent Room comme si l'écriture distante avait réussi ; aucune erreur remontée à l'UI. | data-repositories (pont Task) | `repository/FirebaseRepository.kt:141-143`, `:163-247`, `DiagnosticRepository.kt:322-330` |
| A05 | `toUser()` fabrique `"null"` pour `currentWar` / `discordId` absents (`this["x"].toString()`). | kotlin-style (pas de `"null"` comme identifiant, B33) | `repository/FirebaseRepository.kt:250-254` |
| A05 | Repository dépendant de l'Activity (`MainApplication.currentActivity`, launcher de permission) ; branche morte (B28, #114). | architecture (couche données sans UI) | `repository/NotificationRepository.kt:53`, `:60` |
| A05 | `PDFRepository` inflate et dessine une vue XML (`View.inflate`, `findViewById`) : rendu UI dans la couche données. | architecture (repository : jamais UI) | `repository/PDFRepository.kt:119-244` |
| A05 | `LorenziRepository` appelle Retrofit directement (`RetrofitUtils.createRetrofit`) au lieu d'une data source réseau. | architecture (data source wrap Retrofit) | `repository/LorenziRepository.kt:92-95` |
| A05 | `WorldRecordsRepository` : un échec de `fetchSplits` (page circuit) lève et fait échouer toute la liste des WR. | data-network (élément tolérant, scraping dégradé) | `repository/WorldRecordsRepository.kt:74`, `:94` |
| A05 | `Context` statique dans le VM pour filtrer sur un libellé (audit C10, #119) ; si `instance` est null, `null != false` → tous les circuits matchent. | viewmodel (ressources et libellés) | `screen/addTrack/AddTrackViewModel.kt:140-142` |
| A05 | `WarScore` incohérent selon l'écran : en 12p AddTrack écrit pour l'adversaire le score **de la manche** (pas cumulé) et pour l'hôte un score net de pénalités, alors qu'`EditTrackViewModel.updateWar` ne stocke que l'hôte, brut ; en 24p AddTrack écrase les scores adverses que EditTrack préserve. Convention « WarScore net ou brut » à fixer (WarDetails.penaltyAdjustedScore soustrait à nouveau). | stats-calculs (justesse) | `screen/addTrack/AddTrackViewModel.kt:326-333` |
| A05 | Seed des saisons S1–S3 (dates de l'équipe du développeur) appliqué à toute équipe dont le nœud est vide, via `SignupViewModel` et `InitStatsWorker`. | scope / justesse des données | `repository/SeasonRepository.kt:58-62` |
| A05 | `getTeam` relit toute la table équipes à chaque appel ; appelé par war × adversaire en boucle dans `diagnoseUnknownOpponents` (et via `opponentTeams`). | viewmodel (lecture de source hors boucle) — principe | `repository/DatabaseRepository.kt:93-96`, `DiagnosticRepository.kt:91` |
| A06 | 24p : la pénalité est déduite de `WarScore.score` (actions, puis `onValidateScore` sur les scores saisis et `scoreHostWithPenalties`) alors que `WarDetails.penaltyAdjustedScore` la redéduit → double déduction (24p masqué, chemin encore actif). | stats-calculs | screen/currentWar/CurrentWarActionsViewModel.kt:110-115 ; screen/currentWar/CurrentWarViewModel.kt:131-136 |
| A06 | Valider une pénalité lance l'écriture dans `viewModelScope` puis dépile l'écran aussitôt : l'écriture peut être annulée par `onCleared`. `onSub` attend son événement `onBack`, la pénalité non. | architecture | screen/currentWar/CurrentWarActionsScreen.kt:142-145 |
| A06 | `team?.id.toString()` / `roster?.id.toString()` produisent `"null"` comme teamId : écriture possible dans `users/null` (fallback `setValue`) ou WarScore hôte `"null"`. | kotlin-style (`?.toString()`) | screen/currentWar/CurrentWarViewModel.kt:135, 160, 170 ; screen/currentWar/CurrentWarActionsViewModel.kt:217, 227 |
| A06 | Sélection d'adversaire : appel réseau `getTeam` à chaque clic au lieu de `TeamEntity.rosters` ; en échec réseau, la war est créée avec le teamId (pas le rosterId) d'une équipe qui a un roster mkworld. | ui-roster-player (résoudre via `TeamEntity.rosters`, sans appel réseau) | screen/addWar/AddWarViewModel.kt:243-256 |
| A06 | `createWar` sort silencieusement si le joueur n'a pas de roster mkworld ou d'équipe : « Démarrer la war » ne fait rien, sans retour. | — | screen/addWar/AddWarViewModel.kt:345-346, 365 |
| A06 | `zip(getTeams(), getPlayers())` : une émission d'une seule table (ex. `updateUser` des joueurs) bloque la mise à jour de l'état jusqu'à une émission de l'autre ; `combine` attendu. | — | screen/addWar/AddWarViewModel.kt:115-116 |
| A06 | Recherche de circuit sans résultat → `mapList` vide → spinner à la place de la grille ET du champ de recherche : impossible de corriger la saisie. | — | screen/editTrack/EditTrackScreen.kt:129-132 |
| A06 | Choisir un circuit vide le champ de recherche côté UI sans rappeler `onSearch("")` : grille filtrée avec champ vide. | ui-compose | screen/editTrack/EditTrackScreen.kt:87-90 |
| A06 | `MainApplication.instance?.applicationContext` dans un VM pour filtrer sur le libellé. | viewmodel (C10) | screen/editTrack/EditTrackViewModel.kt:104 |
| A06 | Toast d'erreur en français en dur dans le VM (« points manquants / en trop », « Scores incorrects »). | ui-strings, viewmodel | screen/currentWar/CurrentWarViewModel.kt:124-128 |
| A06 | Libellés en dur dans l'écran Tab : titre, « − ligne », « N lignes », « + ligne », « Adversaire N », « Score », « Partager l'image ». | ui-strings | screen/editTab/EditTabScreen.kt:64, 69, 78-91, 104, 114 |
| A06 | Libellés de bottombar (`contentDescription`) en français en dur dans `BottomNavItem`. | ui-strings | screen/home/HomeScreen.kt:36-41 |
| A06 | Saisie des lignes adverses du tab en `remember { mutableStateListOf }` : perdue à la rotation / mort du process. | ui-compose (type de State) | screen/editTab/EditTabScreen.kt:46-47 |
| A06 | Noms et scores filtrés séparément (`filterNot { isEmpty }`) : une ligne à nom vide décale l'appariement nom ↔ score du tab. | — | screen/editTab/EditTabScreen.kt:153-154, 167-168 |
| A06 | Tab classique : adversaire résolu par `mapNotNull { getTeam }` → `null` si non résolu au lieu de `TeamEntity.unknown`. | ui-roster-player | screen/editTab/EditTabViewModel.kt:148-150 |
| A06 | Bloc « membre vs allié (`rosterId == "-1"`) → `updateAllyCurrentWar` / `updateUserCurrentWar` + `User(…)` » recopié 5 fois dans 3 VM : logique métier dupliquée qui doit vivre dans un repository. | architecture, code-style (≥ 2 sites) | screen/addWar/AddWarViewModel.kt:366-390 ; screen/currentWar/CurrentWarViewModel.kt:156-180 ; screen/currentWar/CurrentWarActionsViewModel.kt:143-192, 213-237 |
| A06 | VM dépendant directement d'une data source réseau (`MKCentralDataSourceInterface`). | architecture (couches) | screen/addWar/AddWarViewModel.kt:44 ; screen/debug/DebugViewModel.kt:44 |
| A07 | `teamId` nul (joueur sans roster mkworld) → `"null"` passé à `fetchTeam`/`fetchAllies`/`fetchSeasons`/`writeUser` : écriture sous `users/null` | kotlin-style (B33) | signup/SignupViewModel.kt:99,113-128 |
| A07 | Login = effets de bord (écritures, navigation) dans une chaîne `stateIn(WhileSubscribed)` ; clé VM `code + currentTimeMillis` recalculée à chaque recomposition → relance possible avec un code OAuth à usage unique | viewmodel | signup/SignupViewModel.kt:69-147 ; RootScreen.kt:98 |
| A07 | Échec silencieux si Discord non lié à MKCentral ou joueur introuvable (`mapNotNull`) : bloqué sur FIND_PLAYER, sans bouton ni page ERROR | — | signup/SignupViewModel.kt:94-97 |
| A07 | Parcours notif « CanAsk » : `requestAuthorization` lance la permission puis renvoie false → page 3 ; le résultat de la permission ajoute +1 → FIND_PLAYER sans authentification (à confirmer à l'exécution) | — | signup/SignupViewModel.kt:151-153 ; signup/SignupScreen.kt:66-70 |
| A07 | client_id, redirect_uri et scopes Discord en dur alors que `BuildConfig.DISCORD_API_CLIENT` existe ; scopes larges (`email`, `guilds.members.read`) | architecture (config jamais en dur) | signup/SignupScreen.kt:93 |
| A07 | Interaction système depuis un repository (`requestAuthorization` lance le launcher via `currentActivity`) toujours consommée par deux VM | architecture (B28) | playerProfile/PlayerProfileViewModel.kt:276 ; signup/SignupViewModel.kt:151 |
| A07 | VM dépendant directement de data sources (Discord, MKCentral) au lieu d'un repository/UseCase | architecture | playerProfile/PlayerProfileViewModel.kt:45-46 ; signup/SignupViewModel.kt:43-45 ; registry/RegistryViewModel.kt:24 |
| A07 | Rafraîchir : loader `dialogTitle` jamais retiré si `fetchPlayer` échoue ou sans roster mkworld ; `clearWars()` avant refetch sans garde (wipe si réseau KO) | — | playerProfile/PlayerProfileViewModel.kt:225-241 |
| A07 | `onAddAlly` collecte en continu `mkcTeam` (`launchIn` sans `first`) : l'ally est réécrit à chaque émission du DataStore | — | playerProfile/PlayerProfileViewModel.kt:159-175 |
| A07 | `onSwitchRole` reconstruit `PlayerEntity` champ par champ et perd `avatar` (photo locale effacée) ; `copy(role = …)` attendu | ui-roster-player | playerProfile/PlayerProfileViewModel.kt:187-195 |
| A07 | `team?.id.toString()` → `"null"` utilisé comme clé Firebase / état | kotlin-style (B33) | playerProfile/PlayerProfileViewModel.kt:89,91,148,197,232 |
| A07 | Leader MKCentral **ou manager** affiché Leader, mais pouvoir de bascule fondé sur le rôle Firebase écrit pour le seul leader : un manager affiché Leader sans pouvoir | — | playerProfile/PlayerProfileViewModel.kt:90-93,112 ; signup/SignupViewModel.kt:123 |
| A07 | Déconnexion incomplète : token Discord non effacé du DataStore, préférences (matrix, multi-roster, notif) et war en cours conservées pour le compte suivant | — | playerProfile/PlayerProfileViewModel.kt:259-270 |
| A07 | Recherche joueurs : un `launch` par frappe, sans debounce ni annulation, toutes les pages parcourues en séquence → résultats obsolètes possibles | viewmodel (B30) | registry/RegistryViewModel.kt:46-62 |
| A07 | `mergeWith(_state)` : une recherche joueurs émet `_state` avec `teamList` vide → onglet Équipes vidé jusqu'à une saisie | — | registry/RegistryViewModel.kt:34-38,59 |
| A07 | Dialogue notifications en dur (français, non traduit) | ui-strings | playerProfile/PlayerProfileScreen.kt:165-167 |
| A08 | Saison non propagée aux enfants du pôle Stats et à la fiche joueur ouverte depuis Classements : `PlayerStats` n'a pas de `seasonNumber`, routes `Statsfull/…` sans `{season}` → l'enfant affiche la saison par défaut, pas celle du parent (cf. audit B36). | viewmodel-filtres | StatsType.kt:31 ; full/StatsFullScreen.kt:122 ; RootScreen.kt:125,389 |
| A08 | Pilotes : position moyenne en division entière (`positions.sum() / positions.size`) au lieu d'une moyenne `Double` ; tri sur `averageScore` (entier tronqué) alors que la valeur affichée est la position. Code dupliqué à l'identique dans les deux VM. | stats-calculs | map/MapDetailViewModel.kt:208-220 ; opponent/OpponentDetailViewModel.kt:294-307 |
| A08 | Flop des podiums Pilotes / Baggeurs = `takeLast(3).reversed()` : avec ≤ 5 entrées, les mêmes joueurs apparaissent en Top et en Flop (jamais vide, donc jamais masqué). | stats-calculs | map/MapDetailScreen.kt:134,143 ; opponent/OpponentDetailScreen.kt:161,170 |
| A08 | Caches `var` (`allMembers`, `allAllies`, `allOpponents`, `allTracks`, `currentUser`) écrits dans `withContext(Default)` et lus sur Main par `recompute()` sans synchro ; un `mapLatest` annulé en cours de calcul laisse un mélange d'ancienne et de nouvelle période. | kotlin-style / viewmodel | ranking/StatsRankingViewModel.kt:160-165,203-252 |
| A08 | Deux définitions d'« allié » dans la zone : roster non trouvé dans les rosters de l'équipe (Classements, contributeurs) vs `rosterId == "-1"` (fiches) → un même joueur peut être membre dans un écran et allié dans l'autre (cf. audit B49). | constantes-metier | ranking/StatsRankingViewModel.kt:234 ; full/StatsFullViewModel.kt:343 ; map/MapDetailViewModel.kt:205 |
| A08 | Conversion circuit → `PodiumEntry` recopiée 4 fois et adversaire → `PodiumEntry` 3 fois (même logique de libellés et de score), sous forme d'extensions dans des écrans (audit D36). | code-style | full/StatsFullScreen.kt:567,624 ; full/PlayerMapsRankingScreen.kt:109 ; full/PlayerOpponentsRankingScreen.kt:104 ; opponent/OpponentDetailScreen.kt:338 ; ranking/StatsRankingScreen.kt:203,215 |
| A08 | `PilotRanking`, `BaggerRanking`, `computePilots`, `computeBaggers` et la résolution roster de l'adversaire dupliqués entre les VM circuit et adversaire (≥ 2 sites devant rester cohérents). | code-style / architecture | map/MapDetailViewModel.kt:66-86,194-297 ; opponent/OpponentDetailViewModel.kt:73-93,175-182,270-348 |
| A08 | 7 écrans de classement entier quasi identiques (diff = titre + VM) et cadre `LazyColumn` clip/background/border/padding recopié 8 fois : composable partagé absent. | ui-components | map/MapPilotsRankingScreen.kt:44-53 ; opponent/OpponentPilotsRankingScreen.kt:44 ; ranking/StatsRankingScreen.kt:139-147 (+5 autres) |
| A08 | Libellé utilisateur en dur `"$won V · $tied N · $loss D"` : non traduit en anglais. | ui-strings | full/StatsFullScreen.kt:724 |
| A08 | Hauteurs de tuile fixées en dp (`LabelSlotHeight = 26.dp` pour 2 lignes de 10 sp, soit 27,3 sp avec Nunito) : libellé tronqué dès l'échelle de police 1, pire au-delà. | ui-cell-layout | full/StatsFullScreen.kt:457-458 |
| A09 | Clé `hiltViewModel` = `code + System.currentTimeMillis()` : nouvelle clé à chaque recomposition → nouveau `SignupViewModel` (état perdu, flux OAuth relancé) | viewmodel.md (key = arguments de route) | `screen/RootScreen.kt:98` |
| A09 | Retour vers une destination déjà empilée sans `popUpTo` : `onBackToWelcome` empile un second `Home`, `onBackToCurrent` un second `Home/CurrentWar` ; la pile grossit et ← revient sur EditTrack/Actions | — | `screen/RootScreen.kt:592`, `:692` |
| A09 | Déconnexion → `navigate("Signup")` sans vider la pile : ← depuis Signup ramène sur les écrans authentifiés | — | `screen/RootScreen.kt:138`, `:513` |
| A09 | Recherche d'allié : `viewModelScope.launch` par frappe, ni debounce ni annulation ; une réponse ancienne peut écraser la récente, et chaque terme ≥ 3 lance toutes les pages MKCentral en série | viewmodel.md (recherche) | `screen/teamProfile/TeamProfileViewModel.kt:88-104` |
| A09 | `addAlly` collecte `mkcTeam.onEach{…}.launchIn` sans `first()` : collecteur infini, l'allié est réécrit (Firebase + Room) et le sheet refermé à chaque émission ultérieure de `mkcTeam`, un collecteur de plus par ajout | — | `screen/teamProfile/TeamProfileViewModel.kt:170-186` |
| A09 | Plage de période : la borne « Au » vaut minuit UTC du jour choisi, comparée à `war.id` (epoch ms) → les wars du dernier jour sont exclues (et décalage fuseau sur la borne « Du ») | — | `screen/warList/period/PeriodViewModel.kt:105`, `PeriodScreen.kt:224-227` |
| A09 | Agrégats période : `withPlayersList` appelé par war **sur le collecteur** (thread UI) et relit `getPlayers()` Room (voire Firebase `getUsers`) à chaque war (audit P8) | viewmodel.md (agrégation hors UI, pas de lecture par war) | `screen/warList/period/PeriodViewModel.kt:118-128` |
| A09 | Dashboard : `getWars().firstOrNull()` lu une fois **dans** `withContext(Default)` → Accueil non réactif aux wars synchronisées tant que ni le joueur ni un filtre ne change ; lecture de source hors collecteur | viewmodel.md ; architecture.md (Flow) | `screen/welcome/WelcomeViewModel.kt:98-99` |
| A09 | `Crest` : pastille avatar/initiales locale au lieu du `PlayerMedallion` unique | ui-roster-player.md | `screen/welcome/WelcomeScreen.kt:281-299` |
| A09 | Enfilage du worker périodique depuis un composable (`LaunchedEffect` de `RootScreen`) : logique d'initialisation dans la couche UI | architecture.md | `screen/RootScreen.kt:71-73` |
| A10 | `MapCell` (268 lignes, 2 previews) n'a aucun appelant ; il calcule en plus la position moyenne par `pointsToPosition` d'une moyenne de points et porte un libellé « depuis » en dur | scope (pas de code mort), stats-calculs, ui-strings | `ui/cells/MapCell.kt:36-268` (236-243, 117) |
| A10 | Paramètres morts : `PlayerCell` n'est appelé qu'avec `player` + `onClick` (position, steppers de shocks, `playerRanking`, `is24p` jamais passés) ; `TeamCell` sans `teamRanking` / `userId` / `teamStatsLabel` / `tagVisible` | scope (pas de code mort) | `ui/cells/PlayerCell.kt:47-54,84-170` ; `ui/cells/TeamCell.kt:41-44,102-137` |
| A10 | Préfixe `https://mkcentral.com` recopié 7 fois au lieu de `String.mkcentralUrl` | constantes-metier | `ui/cells/WarCell.kt:79,167` ; `ui/cells/CurrentWarCell.kt:139,156` ; `ui/cells/TeamCell.kt:69` ; `ui/cells/WarSummaryCells.kt:289` ; `ui/stats/MKPodiumCell.kt:107` |
| A10 | Libellés affichés en dur, non traduits : « Tops » / « Bottoms », « Top 6 » / « Bot 6 », « $won V · $tied N · $loss D » ; les libellés « Top N » viennent du modèle (`Stats.kt:430-452`) et le masquage de la ligne N=6 compare ce texte | ui-strings | `ui/stats/MKTopBottomStatsCard.kt:33-34,43` ; `ui/stats/MKDistributionCard.kt:70-71` ; `ui/stats/MKStatCard.kt:163` |
| A10 | Composables dupliqués : `WarDashboardCard` + `WarEyebrow` identiques à `StatCard` + `Eyebrow` ; `OpponentCrest` / `TeamLogo` privés de `CurrentWarCell` recopiés inline dans `WarCell` | ui-components (un seul exemplaire), code-style (extraire à 2 sites) | `ui/cells/WarSummaryCells.kt:56-78` ↔ `ui/stats/MKStatCard.kt:43-81` ; `ui/cells/CurrentWarCell.kt:130-160` ↔ `ui/cells/WarCell.kt:71-83,160-171` |
| A10 | Shocks d'une course dessinés à raison d'une icône de 16 dp par shock dans une cellule à hauteur fixe clippée : au-delà de ~5 shocks, les icônes sont coupées sans compteur, le total affiché est faux | ui-cell-layout (hauteur au cas max) | `ui/cells/MKTrackCell.kt:119-132` |
| A10 | VM de cellule figé à la création : `WarCellViewModel` reçoit un `WarDetails` fixe, clé `war.id` seule → une war modifiée (synchro, édition) reste affichée à l'ancienne tant que l'écran vit ; la clé de `CurrentWarBanner` ignore pénalités et positions modifiées | — | `ui/cells/WarCellViewModel.kt:22-23,47-68` ; `screen/warList/WarListScreen.kt:158` ; `ui/cells/CurrentWarBanner.kt:74` |
| A11 | `manageTransferts` et `migrateOpponentsToRoster` sont des one-shots emballés en `Flow` (`mkcTeam.map{réseau}.zip(Room)`) : réémis à chaque émission DataStore/Room, appels réseau et écritures RTDB dans un opérateur | data-repositories (suspend pour le one-shot) | usecase/FetchUseCase.kt:184-208, 218-241 |
| A11 | `manageTransferts` réécrit chaque membre déjà présent avec `User(mkcPlayer)` (`role = 0`) : relancer l'action remet à 0 leader et admins (audit B39) | data-firebase-users | usecase/FetchUseCase.kt:199-205 |
| A11 | La sortie d'équipe ne teste que le **premier** roster mkworld : un membre d'un 2ᵉ roster est d'abord passé en allié et supprimé de `users`, puis réécrit en membre `role = 0` dans le même tour | data-firebase-users | usecase/FetchUseCase.kt:188-195 |
| A11 | `writeUser(…teamID.toString(), …)` écrit sous `users/"null"` si le joueur parti n'a plus de roster mkworld | kotlin-style (pas de `?.toString()` en id) | usecase/FetchUseCase.kt:192 |
| A11 | Trois méthodes à consommateur unique (Debug) dans le UseCase : `manageTransferts`, `migrateOpponentsToRoster`, `fetchTags` ; leur place est `DiagnosticRepository` | architecture (UseCase ≥ 2 appelants) | usecase/FetchUseCase.kt:40-42 |
| A11 | Délai initial `24 + 4 − heure` non ramené modulo 24 : de 0 h à 3 h il vaut 25-28 h, la nuit courante est sautée ; avec `CANCEL_AND_REENQUEUE` à chaque lancement, un usage quotidien entre 0 h et 4 h repousse indéfiniment la synchro | — | worker/MKCoroutineWorker.kt:26, 43 |
| A11 | Planification WorkManager appelée depuis la couche UI (`RootScreen` → `MKWorkerBuilder` → `WorkManager.getInstance`) alors que le one-shot passe par `WorkerRepository` | architecture (UI → VM seulement) | worker/MKCoroutineWorker.kt:18-46 (appel RootScreen.kt:72) |
| A11 | `BaseViewModel` (`@HiltViewModel`, DataStore) déclaré dans `ui/BaseScreen.kt`, hors `screen/<feature>/` | architecture | ui/BaseScreen.kt:45-89 |
| A11 | `onDismiss()` appelé dans le corps de composition quand la progression vaut 1 : rappelé à chaque recomposition, effet de bord hors `LaunchedEffect` | ui-compose | ui/LottieAnimComposable.kt:29 |
| A11 | Taille auto-réduite mémorisée sans clé (`remember { … }`) : une fois réduite, elle ne remonte plus quand `text` ou `fontSize` change (score, libellé dynamique) | ui-compose (type de State, `remember(key)`) | ui/MKText.kt:20 |
| A12 | Gabarit `detailed_tab_pdf.xml` (1711 lignes) mort : seul consommateur commenté ; traîne `LineChartExtension.kt` et la dépendance MPAndroidChart (`build.gradle.kts:167`) | scope (pas de code mort) | app/src/main/res/layout/detailed_tab_pdf.xml:1 |
| A12 | Libellé « Pénalité » en dur, en français, dans le tab exporté, alors que le rang est suffixé `th` en anglais : tab bilingue incohérent, non localisé | ui-strings | app/src/main/res/layout/tab_pdf.xml:609 (et :1202) |
| A12 | Aides ⓘ qui lisent shocks / position / Bot 6 comme bon/mauvais : « Higher = better » (shocks), « lower = better » (position moyenne, 1re/2e moitié), « fully lost races » (Bot 6) ; idem en FR | stats-shocks-bagging | app/src/main/res/values/strings.xml:477, 480, 486, 492-493 |
| A13 | `allowBackup="true"` avec `backup_rules.xml` / `data_extraction_rules.xml` laissés en gabarits vides : le token Discord (Preferences DataStore) et l'identité `.pb` partent en sauvegarde cloud et transfert d'appareil (audit A5) | build-release-securite (Secrets et sauvegarde) | app/src/main/AndroidManifest.xml:12-14 ; app/src/main/res/xml/data_extraction_rules.xml:7-12 ; app/src/main/res/xml/backup_rules.xml:8-13 |
| A15 | Artefacts Compose versionnés en dur alors qu'un BOM est déclaré : `material3-android` 1.4.0, `ui-tooling` / `ui-tooling-preview-android` 1.11.3, `compose.material` 1.11.3 contournent `compose-bom` 2026.06.00 → risque de versions Compose mélangées à chaque montée de BOM | — | gradle/libs.versions.toml:4, 29-31, 40, 56, 112-114 |
| A16 | `.kotlin/` absent du `.gitignore` : 26 logs d'erreur du daemon Kotlin (chemins locaux, versions) versionnés (audit G4) | — (hygiène objective, CLAUDE.md « Toujours ») | `.gitignore:1-34` |

## 🔵 Forme et hygiène, par thème (179)

- **Numéros de ticket / audit en commentaire** (rule `code-style`, toutes zones) : ~150 occurrences
  (81 en A09, 26 en A10, ~20 en A11, ≥ 15 en A04, plus `strings.xml` et `app/build.gradle.kts:125`).
  Code hérité, antérieur à la rule. Ex. `screen/RootScreen.kt:119`, `model/local/Stats.kt:116`.
- **Littéraux métier sans ancre ou ancre ignorée** (`constantes-metier`) : filtre
  `game == "mkworld"` (~38 sites, dont `usecase/FetchUseCase.kt:66` ×8, `repository/DiagnosticRepository.kt:84` ×4) ;
  préfixe `https://mkcentral.com` (~28 sites, dont `ui/WarScoreView.kt` ×7, `ui/cells/*` ×7) ;
  sentinelle `"-1"`, rôles `0/1/2`, test `teamOpponent.size > 1`, `12` courses, `41`/`61`/`21`,
  `144`, id `"me"`, pages d'onboarding 3-6, routes `"Home"`/`"Signup"`.
- **Code mort** (`scope`, `code-style`) : `generateDetailedPdf` commenté (`repository/PDFRepository.kt:246-558`,
  `screen/editTab/EditTabViewModel.kt:198-241`), `WarScoreView` sans appelant, ~70 clés de chaînes
  orphelines (`res/values/strings.xml`), `FirebaseRepository.log`, `set24PEnabled`, états de VM
  jamais lus (AddWar, WarDetails, Period), `CoroutineScope` implémentés sans `launch` (FetchUseCase,
  RegistryViewModel, UpdateDataWorker), popup multi-roster jamais affichée, `values-night/themes.xml`
  vide, `viewBinding`/`dataBinding` inutilisés, `pdfRepository` injecté sans usage.
- **`collectAsState()` au lieu de `collectAsStateWithLifecycle()`** (`ui-compose`, audit C8) :
  `DebugScreen`, `PlayerProfileScreen`, `SignupScreen`, `StatsRankingScreen`, `WarCell`,
  `CurrentWarCell`, `BaseScreen`.
- **Duplication de composables / de code** (`ui-components`, `code-style`) : `ProgressCard`,
  `initialsOf`, `Eyebrow`, `DashboardCard`, `SectionHeader`/`SectionLabel`, conteneur de dialog,
  rayon 6 dp déclaré 7 fois, cinq convertisseurs Room, trois serializers Proto, 8 blocs de route
  Opponent/Map dans `RootScreen`, filtres « wars de l'équipe » / multi-roster recopiés, clés
  Preferences recopiées setter/getter.
- **Libellés en dur mineurs** (`ui-strings`) : « Recherche equipe », « TAG », « Stats MKWorld · v… »,
  notification « Données mises à jour », formats `"+$x"`/`"±$x"`/`%.1f`, chaînes FR non traduites
  (`allies`, `profile_ally_role`), français dans `values/strings.xml`, doublons de clés.
- **Identifiants `"null"` et Kotlin défensif** (`kotlin-style`) : `?.toString()` (StatsRankingVM,
  FetchUseCase, DebugVM), `!!` évitables, `toInt()` sans repli, cast dur `as MainActivity`, fonction
  locale, `var` jamais réassignées, `mutableMapOf()` dans des états immuables, effets de bord dans
  `zip`, opt-ins coroutines superflus, noms pleinement qualifiés.
- **Justesse mineure des stats** (`stats-calculs`) : rang ex æquo du tab par index
  (`repository/PDFRepository.kt:123`), issue V/N/D déduite du préfixe d'une chaîne
  (`ui/cells/WarCell.kt:55`, `OpponentDetailViewModel.kt:186`), classements entiers sans
  `MIN_RANKING_SAMPLE`, moyennes d'écart en division entière, `rWS2` avec le fond de `WS`.
- **ViewModels** (`viewmodel`) : lectures Room/DataStore dans `withContext(Default)`, interactions
  qui émettent un `_state` partiel, recalculs inutiles au changement de tri, `StatsFullViewModel`
  complet recréé pour un classement entier, clé `TrackDetails` incomplète.
- **Proto / DataStore** : package `…debug` pour les caches de prod, ids `int32` vs `int64`, aucun
  `corruptionHandler` (`serializers/WarSerializer.kt:30`).
- **Build et dépendances** : versions hors catalogue (protobuf 0.10.0, Crashlytics 3.0.7,
  MPAndroidChart, Jsoup, lifecycle, google-services), alias de version dupliqués, WorkManager et
  dépendances déclarés deux fois, `kotlinx-metadata-jvm` déprécié, wrapper sans
  `distributionSha256Sum`, JitPack non filtré, `allprojects {}`, 9 flags d'opt-out AGP 9 non
  commentés, `multiDexEnabled` inutile, règles R8 de templates (Gson, SQLCipher…), `-dontoptimize`
  contradictoire, `local.properties` ignoré deux fois.
- **Sécurité mineure / manifeste** : FileProvider trop large (`res/xml/provider_paths.xml:3-5`),
  `READ_EXTERNAL_STORAGE` superflue, App Link `http`, gardes de rôle côté UI seulement
  (`TeamProfileViewModel.kt:170,199`), icône sans couche monochrome, `tools:targetApi` figé.
- **Gabarit XML du tab** : `android:text` d'exemple au lieu de `tools:text`, `textSize` en `dp`,
  couleurs en dur.

## Écarts doc ↔ code

Corrigés dans `TECHNICAL.md`, `FUNCTIONAL.md`, `AUDIT.md`, `overview.md` et `areas/` (le code fait
foi).

Tranchés par l'utilisateur (la doc décrit la cible, l'écart code est suivi dans `AUDIT.md`) :

- Création de war réservée aux Admin et Leader → B45 (aucune garde aujourd'hui).
- « Leader » affiché pour un leader ou un manager MKCentral, droits de Leader au seul leader :
  comportement validé tel quel.
- Scores de war affichés nets de pénalités, une pénalité déduite une seule fois en 12p comme en
  24p, victoire 24p = hôte dans le top 2 pénalités nettées (`stats-calculs.md`) → B46 (double
  déduction, scores et victoire 24p encore bruts).
- War incomplète pour un joueur : exclue de ses stats war ; ses stats circuit comptent les courses
  qu'il y a jouées, et seulement elles → B47.
- Déconnexion totale (token, préférences, war en cours, données locales) → B48.
- Allié = joueur extérieur à l'équipe venu jouer en renfort, à la manière d'un invité
  (`rosterId == "-1"`) → B49 (Classements et contributeurs le déduisent d'un roster non résolu).
- Redémarrage multi-roster : signalé par la popup de `PlayerProfileScreen.kt:179-189`, à l'activation
  comme à la désactivation ; aujourd'hui jamais affichée (`showHelpPopup` jamais passé à `true`) → B50.
- Seed des saisons S1–S3 supprimé : plus aucune écriture automatique des saisons → B41.
- Ajout d'allié réservé aux Admin et Leader, depuis le profil d'un joueur comme depuis l'onglet
  Équipe → B45.
- Debug « records du monde » : retiré (code et données) → G3.
