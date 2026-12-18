# Audit technique — Stats MKWorld

> Revue du projet : sécurité, bugs/correctness, performance, duplication, best practices, tests/outillage, dette technique.
> Analyse statique de `app/src/main/java/fr/harmoniamk/statsmkworld/` et de la config du module ; décrit le code courant (version : [TECHNICAL.md § 1](TECHNICAL.md#1-vue-densemble)).
> Revue complète zone par zone (🔴/🟠/🔵, constats non repris ici) : [review-initiale.md](review-initiale.md). Ses 🔴 non encore suivis sont reportés ci-dessous (B43-B44), ses points produits tranchés aussi (B45-B48) ; ses 🟠/🔵 y restent jusqu'à leur passage en issue.

**Légende de sévérité** : 🔴 Bloquant/critique · 🟠 Important · 🟡 Moyen · 🟢 Cosmétique/confort.
**Statut** : `[ ]` ouvert · `[~]` partiellement traité (le reste est décrit).

Conventions de maintenance (`.claude/conventions/documentation.md`) :

- les numéros de ligne sont indicatifs (état au moment de l'audit) — à reconfirmer avant correction ;
- une entrée **traitée est supprimée** (pas de liste ✅ : l'historique vit dans git et les PR) ;
- une entrée porte son **ticket de suivi** GitHub (`Suivi : #N`) dès qu'il existe ; B11 et C1 n'en auront pas (limite assumée / comportement accepté) ;
- chaque entrée porte une ligne **Prévention** : la rule / l'étape de process qui empêche sa réapparition (matrice complète au § 9).

## Sommaire
1. [Bloquant & sécurité](#1-bloquant--sécurité)
2. [Bugs & correctness](#2-bugs--correctness)
3. [Performance](#3-performance)
4. [Duplication & refactoring](#4-duplication--refactoring)
5. [Best practices Android/Kotlin](#5-best-practices-androidkotlin)
6. [Tests & outillage](#6-tests--outillage)
7. [Dette technique & constantes magiques](#7-dette-technique--constantes-magiques)
8. [Feuille de route priorisée](#8-feuille-de-route-priorisée)
9. [Matrice audit ↔ prévention](#9-matrice-audit--prévention)

---

## 1. Bloquant & sécurité

- [~] 🟠 **A2 — Règles de sécurité Firebase RTDB.** Volet applicatif fait (Firebase Anonymous Auth : `FirebaseRepository.signInAnonymously()`, re-tentée par `MainViewModel`) et règles `auth != null` versionnées ([database.rules.json](../database.rules.json), [firebase.json](../firebase.json)). **Reste hors-repo (console Firebase)** : activer *Anonymous*, publier les règles, relever `minimumVersion` (Remote Config) pour couper les anciennes versions sans auth, puis scoper les règles par équipe. Tant que les règles ne sont pas publiées, la base reste ouverte. *Prévention : `build-release-securite.md` (secrets & données côté client).* **Suivi : #129.**
- [ ] 🟠 **A4 — Secret OAuth Discord embarqué dans l'APK.** `BuildConfig.DISCORD_API_SECRET` sert au `Credentials.basic(...)` de l'échange de code et de la révocation ([DiscordDataSource.kt:36,52](../app/src/main/java/fr/harmoniamk/statsmkworld/datasource/network/DiscordDataSource.kt)). Sorti du dépôt (`local.properties`), mais un `BuildConfig` se lit par décompilation : le secret est extractable de tout APK publié. → Déplacer l'échange `code → token` côté serveur (Cloud Function), puis faire tourner le secret. *Prévention : `build-release-securite.md`.* **Suivi : #126.**
- [ ] 🟡 **A5 — Sauvegarde Android non filtrée.** `android:allowBackup="true"` avec des règles d'exemple vides (`res/xml/backup_rules.xml`, `data_extraction_rules.xml`) : le token Discord (`access_token`, [DataStoreRepository.kt:78](../app/src/main/java/fr/harmoniamk/statsmkworld/repository/DataStoreRepository.kt)), les DataStore proto et la base Room partent en sauvegarde cloud et se restaurent sur un autre appareil. → Exclure les DataStore/token (ou `allowBackup=false`, les données étant re-synchronisables). *Prévention : `build-release-securite.md`.* **Suivi : #128.**

---

## 2. Bugs & correctness

- [ ] 🟠 **B29 — Écran « mise à jour requise » masqué par le splash (à confirmer sur device).** `setKeepOnScreenCondition { true }` n'est relâché que dans la branche `startDestination` ([MainActivity.kt:45,54-80](../app/src/main/java/fr/harmoniamk/statsmkworld/activity/MainActivity.kt)) ; la branche `needUpdate` pose le `MKDialog` sans libérer le splash → l'app reste figée sur le splash. → Relâcher le splash dans les deux branches. *Prévention : `kotlin-style.md` (`when` et états).* **Suivi : #116.**
- [ ] 🟡 **B35 — Stats circuits 24p : moyennes non corrigées par #102.** Dans `trackStatsOf` ([ListExtension.kt:233-260](../app/src/main/java/fr/harmoniamk/statsmkworld/extension/ListExtension.kt)), (a) le `teamScore` d'une course avec intermission (2 index, 24p) est une **somme** et non une moyenne par manche (onglet Circuits des Classements en 24p, tri par score faussé) ; (b) en vue joueur 24p, toutes les manches des wars du joueur sont agrégées, y compris celles qu'il n'a pas courues (`totalPlayed`, winrate, `playerScore` dilués). Le 12p est corrigé (#102) ; le 24p est volontairement laissé en l'état (« 12p first, 24p deferred »). → Appliquer le filtre `hasPlayer` et la moyenne au 24p. *Prévention : `stats-calculs.md` § classements et positions moyennes.* **Suivi : #31.**
- [ ] 🟠 **B45 — Création de war et ajout d'allié ouverts à tous les rôles.** Le « + » de [WarListScreen.kt:85](../app/src/main/java/fr/harmoniamk/statsmkworld/screen/warList/WarListScreen.kt) ne dépend que de l'absence de war en cours, et `AddWarViewModel` ne vérifie aucun rôle ; l'ajout d'allié depuis le profil d'un joueur est ouvert à tous (`PlayerProfileViewModel.onAddAlly`), et celui de l'onglet Équipe n'est gardé que côté UI (`TeamProfileViewModel.kt:170`). Les deux sont réservés aux Admin et Leader (rôle ≥ 1, décision utilisateur). → Masquer les boutons et garder côté VM. *Prévention : `data-firebase-users.md`.*
- [~] 🟢 **B11 — Adversaires multi-rosters historiques restés en `teamId`.** Création de war en `rosterId`, affichage/classements par roster et migration RTDB des équipes mono-roster faits. **Limite assumée** : les wars historiques contre une équipe multi-rosters restent en `teamId` (roster joué inconnu) → un item de classement « niveau équipe » subsiste à côté des rosters. Pas d'action prévue sans source de vérité. *Prévention : `ui-roster-player.md`.*

---

## 3. Performance

- [~] 🟠 **P8 — Agrégats par joueur de la période sur le thread UI.** Dans [PeriodViewModel.kt:118](../app/src/main/java/fr/harmoniamk/statsmkworld/screen/warList/period/PeriodViewModel.kt), la boucle `periodWars.forEach { war.withPlayersList(…) }` tourne sur le collecteur et `withPlayersList` relit `getPlayers()` Room **à chaque war**. → Lire les joueurs une fois avant la boucle, puis déporter l'agrégation dans `withContext(Dispatchers.Default)`. *Prévention : `viewmodel.md`.* **Suivi : #111.**
- [ ] 🟡 **P2 — Pagination MKCentral séquentielle.** [FetchUseCase.fetchTeams()](../app/src/main/java/fr/harmoniamk/statsmkworld/usecase/FetchUseCase.kt) (L131-142) enchaîne les pages une par une. Le parallélisme complet est exclu (throttle MKCentral, `data-network.md`) : au mieux des **lots bornés de 3-4 pages**, à valider sur l'API réelle. En arrière-plan (`UpdateDataWorker`), la latence actuelle reste acceptable. *Prévention : `data-network.md`.* **Suivi : #113.**
- [ ] 🟡 **P5 — Gating de version dépendant du réseau au démarrage.** `MainViewModel` attend `minimumVersion()` (`fetch(0)`, intervalle minimal 0 s, sans timeout — [RemoteConfigRepository.kt:32-47](../app/src/main/java/fr/harmoniamk/statsmkworld/repository/RemoteConfigRepository.kt)) avant de router → démarrage retardé hors-ligne ou sur réseau lent. → Intervalle de cache raisonnable + `activate()` des valeurs en cache + timeout. *Prévention : `kotlin-android.md` (threading).* **Suivi : #115.**
- [ ] 🟡 **P7 — Coût du calcul de stats et de la recomposition au changement de saison : reste à mesurer sur device (#90).** **Reste, manette en main** : (1) mesures avant/après (Perfetto/CPU profiler : durée de `computeState`/`computeRankings`, jank au changement de saison) à consigner ici ; (2) calcul paresseux « fenêtre/vue visible » de `StatsFullViewModel` (non fait : il supprimerait le switch instantané all-time/5/10 et Individuelles/Équipe, à n'engager que si la mesure montre que le pré-calcul reste dominant) ; (3) recomposition counts (Layout Inspector) sur `StatsFullScreen`/`StatsRankingScreen`/`WelcomeScreen` — à la lecture, aucun calcul en composition ni clé de liste fautive, mais `SectionSelectors` (lambdas recréées) et les `Stats` (`List` non stables) invalident toutes les cartes à chaque recomposition, à confirmer avant d'ajouter `remember`/`@Immutable`. *Prévention : `viewmodel.md`.* **Suivi : #146.**

---

## 4. Duplication & refactoring

### 4.1 Couche données

- [ ] 🟡 **D2 — Convertisseurs Room quasi identiques (×6).** [database/converters/](../app/src/main/java/fr/harmoniamk/statsmkworld/database/converters/) : `WarPosition`/`WarScore`/`WarPenalty`/`String`/`RosterInfo`Converter répètent `adapter.toJson` / `try { fromJson } catch { arrayListOf() }`. → `MoshiListConverter<T>` générique (garder `NumberToIntAdapterFactory` de `WarTrackConverter`). *Prévention : `ui-components.md` (généraliser par paramètre, pas par copie).* **Suivi : #139.**

### 4.2 Moteur de statistiques (`extension/` + `model/local/`)

- [ ] 🟡 **D9 — `trackStatsOf` (agrégat de `withTrackStats`/`withFullStats`) : branches index simple / double redondantes** ([ListExtension.kt:222-245](../app/src/main/java/fr/harmoniamk/statsmkworld/extension/ListExtension.kt)) : seuls `map`/`trackIndex`/`teamScore` diffèrent. → Un seul `TrackStats(...)` paramétré par la liste d'index. *Prévention : `ui-components.md`.* **Suivi : #140.**
- [ ] 🟡 **D10 — `warScoreToDiff` ≈ `trackScoreToDiff`** ([IntegerExtension.kt:162-202](../app/src/main/java/fr/harmoniamk/statsmkworld/extension/IntegerExtension.kt)) : identiques hormis le point milieu. → `private fun Int.scoreToDiff(midpoint: Int)`. *Prévention : `ui-components.md`.* **Suivi : #140.**
- [ ] 🟡 **D11 — `Datastore*` (×6) : boilerplate de conversion** (ctor firebase + ctor proto + getter `proto`). → Fonctions de mapping ; à terme génération. *Prévention : —.* **Suivi : #141.**
- [ ] 🟢 **D13 — Tables `when` de `positionToPoints`/`pointsToPosition`/`positionColor`** ([IntegerExtension.kt:64-239](../app/src/main/java/fr/harmoniamk/statsmkworld/extension/IntegerExtension.kt)). → Lookup `mapOf(...)`. *Prévention : —.* **Suivi : #142.**
- [ ] 🟢 **D14 — `List<Int?>?.sum()` maison** ([ListExtension.kt:72-75](../app/src/main/java/fr/harmoniamk/statsmkworld/extension/ListExtension.kt)), redondant avec `sumOf { it ?: 0 }`. → Supprimer. *Prévention : —.* **Suivi : #142.**
- [ ] 🟢 **D15 — Boucles manuelles dans `withPlayersList`** ([WarExtension.kt:41-90](../app/src/main/java/fr/harmoniamk/statsmkworld/extension/WarExtension.kt)) remplaçables par `flatMap`/`groupBy`. *Prévention : —.* **Suivi : #142.**
- [ ] 🟢 **D37 — `List<WarDetails>.shockShare` orphelin.** [ListExtension.kt:165](../app/src/main/java/fr/harmoniamk/statsmkworld/extension/ListExtension.kt) n'a aucun appelant : `StatsFullViewModel.computeContributors` ([StatsFullViewModel.kt:362](../app/src/main/java/fr/harmoniamk/statsmkworld/screen/stats/full/StatsFullViewModel.kt)), `OpponentDetailViewModel.computeBaggers` ([OpponentDetailViewModel.kt:318](../app/src/main/java/fr/harmoniamk/statsmkworld/screen/stats/opponent/OpponentDetailViewModel.kt)) et `MapDetailViewModel.computeBaggers` ([MapDetailViewModel.kt:244](../app/src/main/java/fr/harmoniamk/statsmkworld/screen/stats/map/MapDetailViewModel.kt)) calculent leurs parts en une passe via `percentShares` (somme exacte, #99), ce que l'extension (`percentOf` par joueur) ne garantit pas. → Supprimer l'extension. *Prévention : `scope.md` (pas de code mort), `code-style.md`.*

### 4.3 Couche UI (`ui/`, `ui/cells/`, `ui/stats/`)

- [ ] 🟠 **D16 — Logo/écusson d'équipe et préfixe d'URL MKCentral dupliqués.** `"https://mkcentral.com"` est encore écrit **28 fois** hors `MKCentralApi.baseUrl` (VM, écrans, cellules, `PlayerEntity`) ; l'extension partagée `String.mkcentralUrl` ([StringExtension.kt](../app/src/main/java/fr/harmoniamk/statsmkworld/extension/StringExtension.kt), #152) existe et est utilisée par `PlayerMedallion` et le lien MKCentral de la fiche tournoi (`TournamentViewModel`) — reste à y faire pointer les autres sites. L'écusson d'équipe existe en **4 composables** — `OpponentCrest`/`TeamLogo` ([CurrentWarCell.kt:130,148](../app/src/main/java/fr/harmoniamk/statsmkworld/ui/cells/CurrentWarCell.kt)), `WarTeamCrest` ([WarSummaryCells.kt:217](../app/src/main/java/fr/harmoniamk/statsmkworld/ui/cells/WarSummaryCells.kt)), `TeamCrestSmall` ([CurrentWarScreen.kt:323](../app/src/main/java/fr/harmoniamk/statsmkworld/screen/currentWar/CurrentWarScreen.kt)) — et en **blocs en ligne** `AsyncImage("https://mkcentral.com$logo")` dans [WarCell.kt:78,150](../app/src/main/java/fr/harmoniamk/statsmkworld/ui/cells/WarCell.kt) et [TeamCell.kt:69](../app/src/main/java/fr/harmoniamk/statsmkworld/ui/cells/TeamCell.kt). Cas distinct : `Crest` de l'Accueil ([WelcomeScreen.kt:253](../app/src/main/java/fr/harmoniamk/statsmkworld/screen/welcome/WelcomeScreen.kt)) est un **médaillon joueur** (avatar ou initiales) qui duplique `PlayerMedallion`, contraire à la `ui-roster-player.md` (composant de médaillon unique). → migrer vers `String.mkcentralUrl` + un composable `TeamCrest` partagé dans `ui/cells/` ; `Crest` remplacé par `PlayerMedallion`. *Prévention : `ui-components.md` (chercher l'existant avant de créer), `ui-roster-player.md` (médaillon unique).* **Suivi : #130.**
- [ ] 🟡 **D35 — Composants UI recopiés malgré la `ui-components.md`.** `OutcomeChip` identique dans [WarCell.kt:101](../app/src/main/java/fr/harmoniamk/statsmkworld/ui/cells/WarCell.kt) et [WelcomeScreen.kt:359](../app/src/main/java/fr/harmoniamk/statsmkworld/screen/welcome/WelcomeScreen.kt) (+ `OutcomeChipSmall`, [OpponentDetailScreen.kt:202](../app/src/main/java/fr/harmoniamk/statsmkworld/screen/stats/opponent/OpponentDetailScreen.kt)) ; `Eyebrow` privé de [WelcomeScreen.kt:194](../app/src/main/java/fr/harmoniamk/statsmkworld/screen/welcome/WelcomeScreen.kt) identique au public [MKStatCard.kt:72](../app/src/main/java/fr/harmoniamk/statsmkworld/ui/stats/MKStatCard.kt), plus une 3ᵉ copie `WarEyebrow` ([WarSummaryCells.kt:63](../app/src/main/java/fr/harmoniamk/statsmkworld/ui/cells/WarSummaryCells.kt), seul ajout `fillMaxWidth`) ; `initialsOf` privé ×2 ([WelcomeScreen.kt:483](../app/src/main/java/fr/harmoniamk/statsmkworld/screen/welcome/WelcomeScreen.kt), [AddWarScreen.kt:150](../app/src/main/java/fr/harmoniamk/statsmkworld/screen/addWar/AddWarScreen.kt)) alors que [MKPodiumCell.kt:147](../app/src/main/java/fr/harmoniamk/statsmkworld/ui/stats/MKPodiumCell.kt) l'expose ; `ProgressCard` ×2 ([AddWarScreen.kt:347](../app/src/main/java/fr/harmoniamk/statsmkworld/screen/addWar/AddWarScreen.kt), [AddTrackScreen.kt:435](../app/src/main/java/fr/harmoniamk/statsmkworld/screen/addTrack/AddTrackScreen.kt)) de même structure mais **non identiques** (police `Urbanist` vs `NunitoBD`, fond de jauge `0x3D000000` vs `Colors.white30`, fraction `selected/total` vs `(current-1)/total`, hint en plus côté AddWar) → à généraliser par paramètres, pas à copier. → Un exemplaire partagé chacun. *Prévention : `ui-components.md`.* **Suivi : #131.**
- [ ] 🟡 **D18 — Style de carte répété.** Trois conteneurs de carte **identiques** (fond `blackAlphaed`, bordure 1 dp `whiteBorder`, radius 6 dp, padding 13 dp) : `StatCard` public ([MKStatCard.kt:42](../app/src/main/java/fr/harmoniamk/statsmkworld/ui/stats/MKStatCard.kt)), `WarDashboardCard` public ([WarSummaryCells.kt:50](../app/src/main/java/fr/harmoniamk/statsmkworld/ui/cells/WarSummaryCells.kt)), `DashboardCard` privé ([WelcomeScreen.kt:206](../app/src/main/java/fr/harmoniamk/statsmkworld/screen/welcome/WelcomeScreen.kt)). **9 constantes** `RoundedCornerShape(6.dp)` redéclarées (`StatCardRadius`, `WarSummaryRadius`, `CardRadius` ×3, `CellRadius` ×2, `BannerRadius`, `TrackCellRadius`). 81 `RoundedCornerShape(N.dp)` littéraux au total (79 hors `WarScoreView`). → Un seul conteneur (`StatCard`) et une constante de radius partagée. *Prévention : `ui-components.md`.* **Suivi : #134.**
- [ ] 🟡 **D19 — Pas de design-system.** [ui/Resources.kt](../app/src/main/java/fr/harmoniamk/statsmkworld/ui/Resources.kt) centralise couleurs/fonts mais pas les espacements (686 littéraux `N.dp`), formes ni presets typographiques (`Colors.white` ×158, dont 98 en `textColor = Colors.white`). → Objets `Spacing`/`Shapes`/`TextStyles`. *Prévention : `stats-calculs.md`, `ui-components.md`.* **Suivi : #134.**
- [ ] 🟡 **D21 — `CurrentWarCellViewModel` ≈ `WarCellViewModel`** ([ui/cells/](../app/src/main/java/fr/harmoniamk/statsmkworld/ui/cells/)) : même résolution des adversaires + nom/id de roster. → Logique commune. *Prévention : `ui-components.md`.* **Suivi : #135.**
- [~] 🟠 **D34 — Code mort UI conservé.** `ui/WarScoreView.kt` (453 lignes, 0 appelant) volontairement gardé pour le rendu 24p (« 12p first, 24p deferred ») → à trancher au ticket de réactivation 24p. **Nouveau** : `ui/cells/MapCell.kt` (267 lignes) n'est plus appelé que par ses `@Preview` (remplacé par `PodiumCell`). → Supprimer `MapCell` (hors 24p). *Prévention : `scope.md` (pas de code mort).* **Suivi : #133.**
- [ ] 🟡 **D38 — `BalanceCard` en double.** Une version privée dans [StatsFullScreen.kt:700](../app/src/main/java/fr/harmoniamk/statsmkworld/screen/stats/full/StatsFullScreen.kt) (winrate vert fixe + lien « Résultats ») fait doublon avec la version publique de [MKStatCard.kt:151](../app/src/main/java/fr/harmoniamk/statsmkworld/ui/stats/MKStatCard.kt) (titre, `winrateColor`, sous-titre). → Généraliser la version partagée par paramètres optionnels (lien, couleur) et supprimer la copie privée. *Prévention : `ui-components.md`.*
- [ ] 🟢 **D39 — String `winrate_placeholder` inutilisée.** [values/strings.xml:156](../app/src/main/res/values/strings.xml) et [values-fr/strings.xml:156](../app/src/main/res/values-fr/strings.xml) : aucune référence `R.string.winrate_placeholder` ; les deux langues divergent en plus (`%s\%` contre `%s`). → Supprimer. *Prévention : `code-style.md` (code orphelin).*

### 4.4 Écrans & ViewModels (`screen/`)

- [ ] 🟠 **D24 — Boilerplate ViewModel répété (15 VM).** `data class State` + `MutableStateFlow` + `.mergeWith(_state).stateIn(scope, WhileSubscribed(5000), …)`. → Extension `Flow<T>.mergedStateIn(scope, mutableState)`. *Prévention : —.* **Suivi : #136.**
- [ ] 🟠 **D26 — Chaîne de synchro complète dupliquée 4×** (`FetchUseCase.fetchData`, `PlayerProfileViewModel.onRefresh`, `SignupViewModel`, `DebugViewModel.onMatrix`) — la chaîne est recopiée dans chacune. → Un seul point d'entrée (`fetchData` paramétré pour la progression). *Prévention : `architecture.md`.* **Suivi : #144.**
- [ ] 🟡 **D27 — Écriture allié/membre Firebase (`when (rosterId) { "-1" -> … }`) dupliquée 5×** ([AddWarViewModel.kt:357](../app/src/main/java/fr/harmoniamk/statsmkworld/screen/addWar/AddWarViewModel.kt), [CurrentWarActionsViewModel.kt:146,171,216](../app/src/main/java/fr/harmoniamk/statsmkworld/screen/currentWar/CurrentWarActionsViewModel.kt), [CurrentWarViewModel.kt:159](../app/src/main/java/fr/harmoniamk/statsmkworld/screen/currentWar/CurrentWarViewModel.kt)). Dans 2 de ces blocs ([CurrentWarViewModel.kt:160,170](../app/src/main/java/fr/harmoniamk/statsmkworld/screen/currentWar/CurrentWarViewModel.kt), [CurrentWarActionsViewModel.kt:217,227](../app/src/main/java/fr/harmoniamk/statsmkworld/screen/currentWar/CurrentWarActionsViewModel.kt)), `teamId = team?.id.toString()` peut écrire sous `users/null` / `newAllies/null` si l'équipe DataStore est absente. → Méthode `FirebaseRepository.updatePlayerCurrentWar(player, war)` qui ignore une équipe nulle. *Prévention : `architecture.md`, `code-style.md` (≥ 2 sites).* **Suivi : #137.**
- [ ] 🟡 **D28 — Filtre roster « mkworld » répété (37 occurrences de `game == "mkworld"`).** → `MKCPlayer.mkWorldRoster()` / `MKCTeam.mkWorldRosters()` (cette dernière existe depuis #156 dans `extension/MKCTeamExtension.kt`, seuls les sites de la migration des wars officielles y pointent). *Prévention : `constantes-metier.md`.* **Suivi : #138.**
- [ ] 🟡 **D30 — Test de mode war `teamOpponent.size > 1` / `== 1` répété (~15 sites).** Ex. [WarDetails.kt:22](../app/src/main/java/fr/harmoniamk/statsmkworld/model/local/WarDetails.kt), [WarExtension.kt:69](../app/src/main/java/fr/harmoniamk/statsmkworld/extension/WarExtension.kt), [StatsRankingViewModel.kt:218](../app/src/main/java/fr/harmoniamk/statsmkworld/screen/stats/ranking/StatsRankingViewModel.kt), [EditTrackViewModel.kt:180](../app/src/main/java/fr/harmoniamk/statsmkworld/screen/editTrack/EditTrackViewModel.kt). → `val War.is24p` / `WarEntity.is24p` dans `WarExtension.kt`. *Prévention : `constantes-metier.md`.* **Suivi : #138.**
- [ ] 🟡 **D36 — Extensions métier posées dans des fichiers d'écran + modèles dupliqués.** **15** extensions top-level non-UI dans `screen/**` : **12** `toPodiumEntry` (`PeriodScreen`, `OpponentDetailScreen` ×3, `MapDetailScreen` ×3, `StatsRankingScreen` ×3, `PlayerOpponentsRankingScreen`, `PlayerMapsRankingScreen`) + `WarDetails.matches` ([WarListScreen.kt:48](../app/src/main/java/fr/harmoniamk/statsmkworld/screen/warList/WarListScreen.kt)), `Stats.windowForm` ([StatsFullScreen.kt:92](../app/src/main/java/fr/harmoniamk/statsmkworld/screen/stats/full/StatsFullScreen.kt)), `String?.toSeasonNumber` ([RootScreen.kt:643](../app/src/main/java/fr/harmoniamk/statsmkworld/screen/RootScreen.kt)). Doublons : `TrackStats.toPodiumEntry` ([PlayerMapsRankingScreen.kt:104](../app/src/main/java/fr/harmoniamk/statsmkworld/screen/stats/full/PlayerMapsRankingScreen.kt), [OpponentDetailScreen.kt:330](../app/src/main/java/fr/harmoniamk/statsmkworld/screen/stats/opponent/OpponentDetailScreen.kt)) et `RankingItem.OpponentRanking.toPodiumEntry` ([StatsRankingScreen.kt:188](../app/src/main/java/fr/harmoniamk/statsmkworld/screen/stats/ranking/StatsRankingScreen.kt), [PlayerOpponentsRankingScreen.kt:104](../app/src/main/java/fr/harmoniamk/statsmkworld/screen/stats/full/PlayerOpponentsRankingScreen.kt)). Les data classes `PilotRanking`/`BaggerRanking` sont elles-mêmes dupliquées entre [MapDetailViewModel.kt:59,74](../app/src/main/java/fr/harmoniamk/statsmkworld/screen/stats/map/MapDetailViewModel.kt) et [OpponentDetailViewModel.kt:64,79](../app/src/main/java/fr/harmoniamk/statsmkworld/screen/stats/opponent/OpponentDetailViewModel.kt). → Fonctions privées à paramètre explicite si mono-usage, sinon un seul exemplaire dans `extension/` ; modèles de classement partagés dans `model/local/`. *Prévention : `code-style.md` (corollaire extensions), `ui-components.md`.* **Suivi : #132.**
- [ ] 🟢 **D33 — Plomberie de callbacks de navigation** (14 `savedStateHandle` get/set dans `RootScreen.kt`). → Événements de navigation typés. *Prévention : —.* **Suivi : #143.**

---

## 5. Best practices Android/Kotlin

- [ ] 🟡 **C1 — `fallbackToDestructiveMigration()`** : perte des données locales à chaque montée de schéma (acceptée car re-synchronisables, cf. [TECHNICAL.md § 10](TECHNICAL.md#10-persistance)). *Prévention : `data-room.md`.*
- [~] 🟡 **C2 — Désérialisation Firebase à la main** (cast `Map<*, *>` + parse champ par champ, [FirebaseRepository.kt:114-152,249-275](../app/src/main/java/fr/harmoniamk/statsmkworld/repository/FirebaseRepository.kt)). **Partiellement traité** : parsing maintenant **tolérant** (`runCatching` + conversions `...OrNull()` + `mapNotNull`), erreurs journalisées dans **Crashlytics**, enfants invalides ignorés sans faire échouer la liste. Reste : migration vers `getValue(Class)` / data classes typées. *Prévention : —.* **Suivi : #125.**
- [~] 🟡 **C9 — One-shots emballés dans un `Flow` (contraire à `data-repositories.md`).** `PDFRepository.write` ([PDFRepository.kt:45,72](../app/src/main/java/fr/harmoniamk/statsmkworld/repository/PDFRepository.kt)), `FetchUseCase.manageTransferts`/`migrateOpponentsToRoster` ([FetchUseCase.kt:41-42](../app/src/main/java/fr/harmoniamk/statsmkworld/usecase/FetchUseCase.kt)), `withFullStats`/`withFullTeamStats` qui renvoient un `Flow` à valeur unique consommé par `firstOrNull()` ([ListExtension.kt:80,166](../app/src/main/java/fr/harmoniamk/statsmkworld/extension/ListExtension.kt)). → Résultat direct (fonction pure pour les extensions de calcul). *Prévention : `data-repositories.md`.* **Suivi : #117.**
- [ ] 🟡 **C10 — `Context` statique et libellés en dur dans les ViewModels.** `MainApplication.instance?.applicationContext?.getString(...)` ([AddTrackViewModel.kt:137](../app/src/main/java/fr/harmoniamk/statsmkworld/screen/addTrack/AddTrackViewModel.kt), [EditTrackViewModel.kt:104](../app/src/main/java/fr/harmoniamk/statsmkworld/screen/editTrack/EditTrackViewModel.kt)) (l'écran debug, `DebugViewModel` / `DebugScreen`, est exempté : `.claude/rules/ui-strings.md`). → `@ApplicationContext` injecté ou ids `R.string` résolus en UI. *Prévention : `viewmodel.md`.* **Suivi : #119.**
- [ ] 🟢 **C12 — `CoroutineScope` implémenté sans usage** par `FetchUseCase` ([FetchUseCase.kt:63,239](../app/src/main/java/fr/harmoniamk/statsmkworld/usecase/FetchUseCase.kt)), `RegistryViewModel` ([RegistryViewModel.kt:24](../app/src/main/java/fr/harmoniamk/statsmkworld/screen/registry/RegistryViewModel.kt)) et `UpdateDataWorker` (aucun `launch` sur ce scope, `Job` absent). → Retirer. *Prévention : —.* **Suivi : #121.**
- [ ] 🟢 **C13 — Worker périodique : pas de retry et re-planification à chaque lancement.** `MKCoroutineWorker.doWork()` renvoie toujours `success` sans capturer d'exception ([MKCoroutineWorker.kt:52-55](../app/src/main/java/fr/harmoniamk/statsmkworld/worker/MKCoroutineWorker.kt)) ; `RootScreen` ré-enfile en `CANCEL_AND_REENQUEUE` à chaque démarrage ([RootScreen.kt:67-69](../app/src/main/java/fr/harmoniamk/statsmkworld/screen/RootScreen.kt)), ce qui annule une synchro en cours. → `Result.retry()` sur échec réseau, politique `UPDATE`. *Prévention : —.* **Suivi : #123.**
- [ ] 🟢 **C14 — Code commenté laissé en place.** `generateDetailedPdf` commenté avec `StrictMode.permitAll()` ([EditTabViewModel.kt:199-243](../app/src/main/java/fr/harmoniamk/statsmkworld/screen/editTab/EditTabViewModel.kt)), blocs commentés de [PDFRepository.kt:54,246](../app/src/main/java/fr/harmoniamk/statsmkworld/repository/PDFRepository.kt). (Le segmenté 12/24 commenté d'`AddWarScreen` est une désactivation assumée #91.) → Supprimer, git garde l'historique. *Prévention : `code-style.md`.* **Suivi : #121.**
- [ ] 🟢 **C4 — `viewBinding` + `dataBinding`** activés pour 3 layouts PDF ([build.gradle.kts:73-74](../app/build.gradle.kts)), avec un second bloc `dataBinding { enable = true }` redondant (L79-81). → Évaluer un rendu Compose→bitmap. *Prévention : —.* **Suivi : #127.**
- [ ] 🟢 **C5 — ProGuard `-dontoptimize`** ([proguard-rules.pro:10](../app/proguard-rules.pro)) désactive l'optimisation R8. → À réévaluer avec un build release testé. *Prévention : `build-release-securite.md`.* **Suivi : #127.**
- [ ] 🟢 **C6 — Opt-ins expérimentaux** (74 annotations, dont 69 coroutines `@FlowPreview`/`@ExperimentalCoroutinesApi`/`@OptIn(…Coroutines…)` et 5 Compose, souvent sans API expérimentale réellement utilisée). → Retirer les superflus, surveiller aux montées de version. *Prévention : —.* **Suivi : #127.**
- [~] 🟢 **C8 — Collecte d'état Compose.** **Reste** : 10 `collectAsState()` non liés au cycle de vie (`DebugScreen`, `PlayerProfileScreen`, `SignupScreen`, `StatsRankingScreen`, `WarCell`, `CurrentWarCell`, `BaseScreen`). → Aligner. *Prévention : `ui-compose.md`.* **Suivi : #127.**
- [ ] 🟢 **C15 — Garde `if (… == null) return` sur un nullable.** [DiagnosticRepository.kt:149](../app/src/main/java/fr/harmoniamk/statsmkworld/repository/DiagnosticRepository.kt) (`if (mkworldTeams == null) return OpponentResolution.Error`) au lieu de `?:` / `?.let`. → `val teams = mkworldTeams ?: return OpponentResolution.Error`. *Prévention : `.claude/rules/kotlin-style.md`.* **Suivi : #162.**

---

## 6. Tests & outillage

- [ ] 🟠 **T1 — Couverture de tests.** Seuls les squelettes `ExampleUnitTest` / `ExampleInstrumentedTest` existent, aucun test E2E. **Reste** : tests unitaires du moteur (`withFullStats`, `withTrackStats`, `WarStats`, scoring 12p/24p), selon les modalités que l'utilisateur fixera (`CLAUDE.md` : pas de tests). *Prévention : hors config (décision utilisateur).* **Suivi : #110.**
- [ ] 🟡 **T2 — Pas de CI.** → Pipeline build + `lint` (+ tests JVM quand ils existeront). *Prévention : —.* **Suivi : #110.**
- [ ] 🟡 **T3 — `versionCode` manuel** ([build.gradle.kts:28](../app/build.gradle.kts)), risque d'incohérence avec `minimumVersion` Remote Config. → Bump automatisé. *Prévention : `build-release-securite.md` (version).* **Suivi : #110.**

---

## 7. Dette technique & constantes magiques

- [ ] 🟡 **G1 — Id joueur debug `"18595"` codé en dur** (`ScoringConstants.DEBUG_PLAYER_ID`). → Remote Config ou `BuildConfig`. *Prévention : —.* **Suivi : #108.**
- [ ] 🟡 **G3 — Scraping `mkwrs.com` fragile** (`WorldRecordsRepository`, regex ; seul consommateur : écran Debug). Champs du modèle `WorldRecord` peuplés mais jamais lus. → Décision utilisateur : retirer les records du monde (code et données). Ancienne piste : tolérance + log, ou retrait si la feature est abandonnée. *Prévention : —.* **Suivi : #108.**
- [ ] 🟢 **G4 — `.kotlin/` versionné.** Absent du [.gitignore](../.gitignore) : 26 logs d'erreur du daemon Kotlin (chemins locaux, versions) sont suivis. → Ajouter `.kotlin/` au `.gitignore` et retirer les fichiers de l'index. *Prévention : —.* **Suivi : #108.**
- [ ] 🟢 **G5 — Homonyme `WarScore`.** `model/firebase/WarScore` et `model/local/Stats.kt:343 → WarScore(war, score)` partagent le nom (risque d'import erroné). → Renommer la variante présentation (`RankedWarScore`). *Prévention : `kotlin-style.md`.* **Suivi : #108.**

---

## 8. Feuille de route priorisée

### Lot 1 — Correctness & sécurité (≈ 1-2 j)
1. **D26** (#144) : chaîne de synchro unifiée.
3. **B29** (#116) : relâcher le splash sur la branche « mise à jour requise ».
4. **B45**-**B49** (décisions produit) : correctifs ponctuels.
5. **A4** (#126 — backend d'échange OAuth + rotation du secret), **A5** (#128 — règles de backup), **A2** (#129 — règles RTDB, console).

### Lot 2 — Fluidité (≈ 1 j)
6. **P8** (#111 — agrégats de `PeriodViewModel`) puis **P5** (#115) ; **P7** (#90, mesures device).

### Lot 3 — Hygiène à faible coût (≈ 1 j)
7. **D34** (#133 — suppression `MapCell`), **C12**, **C14** (#121), **D14** (#142), **G4** (#108), **C15** (#162).
8. Constantes : **D28**, **D30** (#138).

### Lot 4 — Refactoring structurel (itératif)
9. UI : **D16** (#130), **D35** (#131), **D18**, **D19** (#134), **D21** (#135), **D36** (#132).
10. Données / VM : **C9** (#117), **C10** (#119), **D24** (#136), **D27** (#137), **D2** (#139), **D9**, **D10** (#140).
11. Reste : **C2** (#125), **C13** (#123), **C4**, **C5**, **C6**, **C8** (#127), **D11** (#141), **D13** (#142), **D15** (#142), **D37**, **D33** (#143), **G1**, **G3**, **G5** (#108).

### Lot 5 — Filet de sécurité (selon décision utilisateur)
12. **T1** (#110 — tests JVM du moteur), **T2** (#110 — CI), **T3** (#110 — bump automatisé).

---

## 9. Matrice audit ↔ prévention

Chaque catégorie d'entrée est rattachée à la cause qui la produit et à ce qui l'empêche de revenir (rules : noms de fichiers de `.claude/rules/`). La review du pipeline (`reviewer`) charge les rules touchées par le diff (`pipeline.py rules`) : ce sont elles qui empêchent la réapparition.

| Catégorie (entrées) | Cause générative | Prévention |
|---|---|---|
| Secrets / données sensibles côté client (A2, A4, A5) | Secret placé dans `BuildConfig`, sauvegarde par défaut | `build-release-securite.md` § secrets ; `settings.json` (deny lecture des secrets) |
| Écriture destructive mal placée (D26) | `clear*()` dans une méthode appelée par élément | `data-repositories.md` § écriture destructive ; `data-room.md` |
| Dépendance UI dans la couche données (B28) | Repository qui manipule une `Activity` | `architecture.md` § couche données sans UI |
| Branches d'état incomplètes (B29) | Seule la branche nominale traitée | `kotlin-style.md` § `when` et états |
| Requêtes concurrentes à la saisie  | `launch` par frappe sans annulation | `viewmodel.md` § recherche à la saisie |
| État mutable partagé, saisie, nullables (C15) | `var` capturée, `toInt()`/`toLong()`, `?.toString()`, garde `if (… == null) return` | `kotlin-style.md` |
| Rôle membre écrasé | Écriture `users` par `setValue` complet (`User(player)`) sur un membre existant | `data-firebase-users.md` |
| Droits et nettoyage non appliqués (B45) | Garde de rôle absente, état local oublié à la déconnexion | `data-firebase-users.md` § rôles ; `data-proto-datastore.md` § déconnexion |
| Overlay OBS cassé en silence | Format RTDB lu par WarOverlay modifié côté app sans le signaler | `data-war-overlay.md` |
| Adversaire effacé (B11) | `mapNotNull` sur une résolution | `ui-roster-player.md` (`TeamEntity.unknown`) |
| Filtre d'écran non hérité par les enfants | Segment de route ajouté à une partie seulement des écrans enfants | `viewmodel-filtres.md` |
| Saisie de course faussée | Compteur sans plancher, line-up reconstruite hors des positions de la course | `stats-calculs.md` ; `stats-shocks-bagging.md` |
| Moyennes et classements faussés (B35) | Moyenne de points reconvertie en position, manches non courues comptées ou courues exclues, tri sans seuil | `stats-calculs.md` § classements et positions moyennes |
| Calcul sur le thread UI / calcul redondant (P7, P8) | Construction `WarDetails` / agrégats hors `withContext`, reconstruction par élément | `viewmodel.md` § agrégation de wars |
| Écoute Firebase trop large | Écouteur ou lecture posé sur la racine ou un id vide | `data-repositories.md` § `suspend` / `Flow` |
| Rafales réseau (P2) | Parallélisme non borné vers MKCentral | `data-network.md` |
| I/O au démarrage (P5) | Appel réseau bloquant le routage | `kotlin-android.md` § threading |
| Composants UI dupliqués (D16, D18, D19, D21, D35, D38) | Composable privé recréé sans chercher l'existant | `ui-components.md` § chercher l'existant |
| Marge bottombar absente / superflue | Écran de pôle ajouté sans `BottomBarInset` | `ui-bottom-nav.md` § marge basse |
| Collecte d'état Compose (C8) | `collectAsState()` hors cycle de vie | `ui-compose.md` § collecte |
| Logique dupliquée (D2, D9, D10, D24-D28, D37) | Copier-coller d'une branche ou d'un VM voisin | `code-style.md` (principe ≥ 2 sites) ; `ui-components.md` ; `architecture.md` |
| Extensions mal placées (D36) | Extension posée dans le fichier qui l'utilise | `code-style.md` § fichiers d'extensions |
| One-shots en `Flow`, paramètres morts (C9) | Signature calquée sur un ancien patron | `data-repositories.md` § `suspend` / `Flow` |
| Contexte statique / libellés en dur (C10) | Raccourci `MainApplication.instance` | `viewmodel.md` § ressources ; `ui-strings.md` |
| Fonctions locales | Helper déclaré dans la fonction appelante | `kotlin-style.md` § pas de fonction locale |
| Code mort / commenté (D34, D39, C14) | Remplacement sans suppression de l'ancien | `code-style.md` § pas de code mort ; `scope.md` |
| Constantes magiques (G1, D28, D30) | Littéral métier recopié à chaque site | `constantes-metier.md` |
| Documentation obsolète | Rule ou comportement modifié sans grep des références ; doc ou commentaire décrivant du code supprimé | `.claude/conventions/documentation.md` § références croisées ; `code-style.md` |
| Tests / CI / version (T1-T3) | Décision utilisateur en attente | hors config — `CLAUDE.md` (pas de tests spontanés) |
| Sans prévention dédiée (D11-D15, D33, C2, C4-C6, C12, C13, G3-G5) | Dette historique, pas reproduite par le flux actuel | `scope.md` (problèmes préexistants hors périmètre) |

*Audit statique : le volet runtime (profiling, ANR, fuites) reste à compléter avec Android Studio Profiler + LeakCanary, et l'inspection « Unused declaration » de Studio pour un balayage définitif du code mort. Voir aussi [TECHNICAL.md](TECHNICAL.md) et [FUNCTIONAL.md](FUNCTIONAL.md).*