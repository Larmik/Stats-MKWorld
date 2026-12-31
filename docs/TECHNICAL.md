# Documentation technique — Stats MKWorld

> Application Android de suivi statistique des *wars* (matchs d'équipe) Mario Kart World.
> Package `fr.harmoniamk.statsmkworld` ; version et SDK au § 1 (source : `app/build.gradle.kts`).
> Document de référence pour l'architecture, les modèles, les algorithmes et les intégrations. Volet utilisateur : [FUNCTIONAL.md](FUNCTIONAL.md).

## Sommaire

- [1. Vue d'ensemble](#1-vue-densemble)
  - [Architecture en un schéma](#architecture-en-un-schéma)
  - [Flux de données](#flux-de-données)
  - [Par où commencer](#par-où-commencer)
  - [Services et paramètres](#services-et-paramètres)
- [2. Stack & dépendances](#2-stack--dépendances)
- [3. Architecture générale](#3-architecture-générale)
  - [Performance Compose — passe « fluidité »](#performance-compose--passe--fluidité-)
  - [Gestion des States Compose](#gestion-des-states-compose)
- [4. Injection de dépendances (Hilt)](#4-injection-de-dépendances-hilt)
- [5. Démarrage & navigation](#5-démarrage--navigation)
  - [`MainViewModel` — choix du `startDestination`](#mainviewmodel--choix-du-startdestination)
  - [Flux de connexion Discord (`SignupScreen` / `SignupViewModel`)](#flux-de-connexion-discord-signupscreen--signupviewmodel)
  - [Ouverture de session (`LoginUseCase`) et session Debug](#ouverture-de-session-loginusecase-et-session-debug)
  - [Graphe `RootScreen.kt`](#graphe-rootscreenkt)
- [6. Modèle de données : les couches](#6-modèle-de-données--les-couches)
  - [Carte simplifiée des modèles](#carte-simplifiée-des-modèles)
  - [Chaînes de conversion](#chaînes-de-conversion)
  - [Identité MKCentral : équipe, roster, joueur](#identité-mkcentral--équipe-roster-joueur)
  - [Nom de joueur : affichage du premier pseudo (surcharge non destructive)](#nom-de-joueur--affichage-du-premier-pseudo-surcharge-non-destructive)
  - [`WarScore` et `RankedWarScore`](#warscore-et-rankedwarscore)
- [7. Le domaine « War » en détail](#7-le-domaine--war--en-détail)
  - [Structure](#structure)
  - [Tournois officiels et filtre Amicaux / Officiels](#tournois-officiels-et-filtre-amicaux--officiels)
  - [Équipe synthétique « 6v6 Squad »](#équipe-synthétique--6v6-squad-)
- [8. Algorithmes de scoring](#8-algorithmes-de-scoring)
  - [Constantes (`ScoringConstants`)](#constantes-scoringconstants)
  - [Position → points](#position--points)
  - [Totaux et points d'équilibre](#totaux-et-points-déquilibre)
  - [Calculs dans `WarDetails` (12p)](#calculs-dans-wardetails-12p)
  - [Calculs en 24p](#calculs-en-24p)
  - [Conversion écart ↔ affichage](#conversion-écart--affichage)
  - [Couleurs](#couleurs)
- [9. Moteur de statistiques](#9-moteur-de-statistiques)
  - [9.0 Données sources et chaîne de transformation](#90-données-sources-et-chaîne-de-transformation)
  - [9.1 `WarTrackDetails` — statistiques d'une course](#91-wartrackdetails--statistiques-dune-course)
  - [9.2 `WarDetails` — statistiques d'une war entière](#92-wardetails--statistiques-dune-war-entière)
  - [War en cours : créateur, validation, restauration](#war-en-cours--créateur-validation-restauration)
  - [9.3 `WarStats` — agrégats sur une liste de wars](#93-warstats--agrégats-sur-une-liste-de-wars)
  - [9.4 `List<WarDetails>.withFullStats(userId?, teamId?, is24p)` → `Stats`](#94-listwardetailswithfullstatsuserid-teamid-is24p--stats)
  - [9.5 `List<WarEntity>.withTrackStats()` → `List<TrackStats>`](#95-listwarentitywithtrackstats--listtrackstats)
  - [9.6 Classement des adversaires (top3/flop3 par winrate & score)](#96-classement-des-adversaires-top3flop3-par-winrate--score)
  - [9.7 `Stats` — objet de présentation agrégé](#97-stats--objet-de-présentation-agrégé)
  - [9.8 `MapStats` — détail statistique d'un circuit](#98-mapstats--détail-statistique-dun-circuit)
  - [9.9 `WarPlayersUseCase.withPlayersList(war, preloadedPlayers?, engaged?)` → `List<PlayerScore>`](#99-warplayersusecasewithplayerslistwar-preloadedplayers-engaged--listplayerscore)
  - [9.10 Rôle de `InitStatsWorker` (hydratation des saisons et des tournois)](#910-rôle-de-initstatsworker-hydratation-des-saisons-et-des-tournois)
  - [9.11 Écran Statistiques (`screen/stats/full/`)](#911-écran-statistiques-screenstatsfull)
  - [9.12 Fiches détail Adversaire & Circuit (`screen/stats/opponent/`, `screen/stats/map/`)](#912-fiches-détail-adversaire--circuit-screenstatsopponent-screenstatsmap)
- [10. Persistance](#10-persistance)
  - [Room — `MKDatabase` (nom `mk_db`, version 11)](#room--mkdatabase-nom-mk_db-version-11)
  - [Proto DataStore (war en cours + profil/équipe)](#proto-datastore-war-en-cours--profiléquipe)
  - [Preferences DataStore (`name = "datastore"`)](#preferences-datastore-name--datastore)
- [11. Repositories](#11-repositories)
  - [DataStoreRepository](#datastorerepository)
  - [FirebaseRepository](#firebaserepository)
  - [SeasonRepository](#seasonrepository)
  - [AllyRepository](#allyrepository)
  - [RemoteConfigRepository](#remoteconfigrepository)
  - [NotificationRepository](#notificationrepository)
  - [WorkerRepository](#workerrepository)
  - [DatabaseRepository et autres repositories](#databaserepository-et-autres-repositories)
  - [PDFRepository, LorenziRepository, MKCentralRepository, DiscordRepository](#pdfrepository-lorenzirepository-mkcentralrepository-discordrepository)
- [12. Data sources & APIs](#12-data-sources--apis)
  - [MKCentral — `MKCentralApi` (base `https://mkcentral.com/api/`)](#mkcentral--mkcentralapi-base-httpsmkcentralcomapi)
  - [Discord — `DiscordApi` (base `https://discord.com/`)](#discord--discordapi-base-httpsdiscordcom)
  - [Cloud Functions — `functions/index.js`](#cloud-functions--functionsindexjs)
  - [HLorenzi — `LorenziApi` (base `https://gb2.hlorenzi.com/`, service tiers)](#hlorenzi--lorenziapi-base-httpsgb2hlorenzicom-service-tiers)
  - [`NetworkResponse<T>`](#networkresponset)
  - [Data sources locales](#data-sources-locales)
- [13. Le UseCase de synchronisation](#13-le-usecase-de-synchronisation)
- [14. Tâches de fond (WorkManager)](#14-tâches-de-fond-workmanager)
- [15. Génération PDF](#15-génération-pdf)
  - [Tab HLorenzi](#tab-hlorenzi)
- [16. Notifications](#16-notifications)
- [17. Écran Debug](#17-écran-debug)
  - [Autres outils de l'écran Debug](#autres-outils-de-lécran-debug)
- [18. Build, signature & configuration](#18-build-signature--configuration)
  - [Prérequis de build](#prérequis-de-build)
  - [Commandes](#commandes)
- [19. Sécurité & secrets](#19-sécurité--secrets)
  - [Configuration Claude Code](#configuration-claude-code)
- [20. Annexe : circuits (enum Maps)](#20-annexe--circuits-enum-maps)

---

## 1. Vue d'ensemble

Stats MKWorld permet à des équipes compétitives de Mario Kart World d'enregistrer leurs *wars* course par course et d'en dériver des statistiques riches. L'app est *offline-first* (cache Room + DataStore) mais synchronise les wars en temps réel via Firebase.

### Architecture en un schéma

MVVM en couches, flux unidirectionnel (règles : [§ 3](#3-architecture-générale)).

```mermaid
flowchart TD
    UI["Compose Screens"] <--> VM["ViewModels (StateFlow)"]
    VM --> UC["Use cases (FetchUseCase, WarPlayersUseCase…)"]
    VM --> REPO["Repositories"]
    UC --> REPO
    REPO --> DSL["DataSources local"]
    REPO --> DSN["DataSources network"]
    REPO --> FB[("Firebase RTDB / RemoteConfig")]
    DSL --> ROOM[("Room (mk_db)")]
    REPO --> DS[("DataStore (proto + prefs)")]
    DSN --> RETRO["Retrofit : Discord / MKCentral / HLorenzi"]
    DSN --> CF["Cloud Functions (hors Retrofit)"]
    WK["Workers (Init / Update)"] --> REPO
    WK --> UC
```

### Flux de données

| Flux | Chemin | Détail |
|---|---|---|
| Connexion | Discord OAuth2 → Cloud Function → joueur MKCentral → `LoginUseCase` → synchro | [§ 5](#5-démarrage--navigation) |
| Synchro | MKCentral (joueur, équipes) et RTDB (membres, alliés, wars, saisons) → `FetchUseCase` → Room + DataStore | [§ 13](#13-le-usecase-de-synchronisation) |
| War en cours | saisie → DataStore → RTDB `currentWars/{rosterId}` → écouteur temps réel des autres téléphones | [§ 9](#war-en-cours--créateur-validation-restauration) |
| Validation | war en cours → Room + RTDB `wars/{rosterId}/{warId}` | [§ 9](#war-en-cours--créateur-validation-restauration) |
| Statistiques | wars de Room → filtres (saison, amicaux / officiels) → calcul à la volée dans les ViewModels, sans cache | [§ 9](#9-moteur-de-statistiques) |

### Par où commencer

1. `screen/RootScreen.kt` et `screen/Routes.kt` : la carte des écrans ([§ 5](#graphe-rootscreenkt)).
2. `model/firebase/War.kt` : l'objet métier central ([§ 7](#7-le-domaine--war--en-détail)).
3. `extension/IntegerExtension.kt` (barème) puis `extension/ListExtension.kt` (stats) ([§ 8](#8-algorithmes-de-scoring), [§ 9](#9-moteur-de-statistiques)).
4. `usecase/FetchUseCase.kt` et `repository/FirebaseRepository.kt` : lecture et écriture des données ([§ 13](#13-le-usecase-de-synchronisation), [§ 11](#11-repositories)).
5. Pour compiler : [§ 18](#18-build-signature--configuration). Les consignes de code sont dans `.claude/rules/`.

### Services et paramètres

Cinq services externes alimentent l'app :

- **MKCentral** (`mkcentral.com`) — registre communautaire : identité du joueur, équipes, rosters. Aucune authentification.
- **Discord OAuth2** — authentification de l'utilisateur (le `discord_id` sert à retrouver le joueur sur MKCentral).
- **Firebase Realtime Database** — source de vérité des wars (live + historique), des utilisateurs d'équipe et des alliés.
- **Cloud Functions for Firebase** (`functions/`) — échange et révocation du token Discord, seules à détenir le client secret (§ 12).
- **HLorenzi** (`gb2.hlorenzi.com`) — génération de l'image du tab (§ 15).

| Paramètre | Valeur |
|---|---|
| `applicationId` | `fr.harmoniamk.statsmkworld` (suffixe `.debug` en debug) |
| `versionName` / `versionCode` | 4.1.1 / 27 (bump manuel à la release) |
| `minSdk` / `targetSdk` / `compileSdk` | 28 / 37 / 37 |
| Langage / JVM | Kotlin 2.3.21 / Java 17 |
| Outillage | Gradle 9.4.1, AGP 9.2.1 (flags d'opt-out AGP 9 dans `gradle.properties`), KSP 2.3.9 |
| Projet Firebase | `stats-mkworld` — RTDB région `europe-west1` |
| Base de données Room | `mk_db`, version 11, AutoMigration 10→11, `fallbackToDestructiveMigration()` sinon (cf. § 10) |

---

## 2. Stack & dépendances

Versions : `gradle/libs.versions.toml` fait foi (plugins déclarés dans `[plugins]` et appliqués par `alias(libs.plugins.…)`, sans `buildscript` ; dépôts dans `dependencyResolutionManagement` de `settings.gradle.kts` ; versions Compose via le BOM, sans version explicite sur `material3` / `ui-tooling`).

| Domaine | Bibliothèques |
|---|---|
| UI Compose | BOM Compose, Material3 (+ Material2 pour `MKBottomSheet`), Navigation Compose, Coil 3, Lottie, `lifecycle-runtime-compose` (`collectAsStateWithLifecycle`) |
| Vues XML | `tab_pdf.xml` (lignes joueur `tab_player_row.xml`) rendu par `findViewById` (§ 15) ; `viewBinding` / `dataBinding` désactivés (seuls `compose` et `buildConfig` sont actifs) |
| DI | Hilt/Dagger, `hilt-navigation-compose`, `hilt-work` |
| Async | Coroutines + Flow |
| Réseau | Retrofit, OkHttp, Moshi (codegen KSP ; réflexion `moshi-kotlin` / `KotlinJsonAdapterFactory` dans les convertisseurs Room) |
| Persistance | Room (KSP), Proto DataStore + Preferences DataStore, Protobuf Lite |
| Firebase | BOM Firebase : Realtime Database, Auth (anonyme), Remote Config, Crashlytics, Analytics, Cloud Functions |
| Background | WorkManager |
| Divers | core-splashscreen, ML Kit Translate (traduction sur l'appareil des textes de tournoi) |

Plugins Gradle : `com.android.application`, `kotlin.android`, `ksp`, `dagger.hilt`, `kotlin.compose.compiler`, `google-services`, `protobuf`, `firebase.crashlytics`, `kotlin.parcelize`.

---

## 3. Architecture générale

Pattern **MVVM en couches**, flux unidirectionnel, entièrement réactif (Flow), câblé par Hilt.

Schéma des couches : [§ 1](#architecture-en-un-schéma).

Règles transverses :

- **Distinction réactif vs one-shot** :
  - Restent en `Flow` les flux réellement **réactifs** : lectures Room streaming (`getPlayers/getPlayer/getTeams/getWars` ; `getTeam` est un `suspend`), le listener temps réel `FirebaseRepository.listenToCurrentWar`, et les `Flow` DataStore.
  - Sont des **`suspend fun`** les opérations **one-shot** : data sources réseau (MKCentral/Discord → `NetworkResponse<T>`, cf. §12), écritures/mutations de `DatabaseRepository` (sous `withContext(Dispatchers.IO)`) et lectures `.get()` + écritures de `FirebaseRepository`.
- **Couches** : un ViewModel n'injecte jamais de data source (ni `MKCentralDataSource` / `DiscordDataSource`, d'où `MKCentralRepository` / `DiscordRepository`), ni Retrofit, ni `WorkManager` : il passe par un repository ou un use case. Un repository ne construit pas Retrofit lui-même (`LorenziRepository` → `LorenziDataSource`) ni ne manipule de `View` (rendu du tab PDF dans `repository/render/TabRenderer`). Les extensions (`extension/`) restent des fonctions pures, sans accès repository. Le VM d'un composant partagé (`BaseViewModel`, `WarCellViewModel`) vit dans son propre fichier `ui/BaseViewModel.kt` / `ui/cells/` à côté du composable.
- Un écran = un dossier `screen/<feature>/` avec `<Feature>Screen.kt` (Composable) + `<Feature>ViewModel.kt`.
- Composants UI partagés dans `ui/` (une partie seulement préfixée `MK`) : `ui/MKButton.kt`, `MKText`, `MKDialog`, `MKTextField`, `MKSegmentedSelector`, `MKLoaderDialog`, `MKBottomSheet`, `MKLoadError(onRetry)` (échec d'un chargement réseau : message et bouton « Recommencer »), `MKSearchStatus(status, isEmpty)` (retour d'une recherche distante de joueurs, enum `model/local/SearchStatus` `IDLE`/`LOADING`/`DONE`/`ERROR` : loader, message d'erreur réseau ou « Aucun résultat » ; Annuaire et « Ajouter un allié »)… (`MKDialog` et `MKLoaderDialog` partagent le conteneur `internal MKDialogContainer(onDismiss, minHeight, content)` : surface claire, colonne centrée, hauteur plafonnée à 700 dp, contenu défilant)… Cellules de liste dans `ui/cells/`, widgets de stats dans `ui/stats/`. **Composants partagés** : `ui/cells/OutcomeChip.kt` (`OutcomeChip(outcome)`, pastille V/N/D), `ui/cells/TeamCrest.kt` (`TeamCrest(team, size, fontSize, color, text)`, écusson circulaire d'équipe via `MKAsyncImage`, placeholder tag/couleur), `ui/stats/ProgressCard.kt` (`ProgressCard(label, fraction, hint, font, trackColor)`, jauge partagée AddWar/AddTrack), `SectionLabel` (`ui/stats/MKStatCard.kt`). **Design-system UI** (`ui/Resources.kt`) : `MKShapes` (`card` 6 dp, `cell` 5, `button` 10, `pill` 20, `chip` 8, `tag` 4, `bar` 3, `tile` 9, `panel` 15) ; `Spacing` (échelle `s0`…`s13`, `s15`, `s16`, `s20`, `s24`, `s50`, nommés d'après leur valeur en dp) ; `MKTextStyle(fontSize, textColor, font)` et `TextStyles` (`mutedLabel` 13 / `mutedCaption` 12 / `mutedBody` 14, tous `Colors.white66`, + ~30 presets nommés `<police><taille><couleur>` : `reg13White`, `bold14Black`, `urbanist15White`, `bungee17White`…), consommés par la surcharge `MKText(text, style: MKTextStyle, …)` (`ui/MKText.kt`, délègue à la surcharge à paramètres explicites). **Style de carte** : `Modifier.mkCard(shape = MKShapes.card)` (`extension/ModifierExtension.kt`, fond `blackAlphaed` + bordure 1 dp `whiteBorder` + radius ; le padding reste à l'appelant). **Style de pastille** : `Modifier.mkPill(shape, fill = white30, stroke = whiteBorderSoft)` (même fichier, fond + bordure 1 dp ; clip et clic restent à l'appelant), appliqué par `MKChip`, `MKHeaderChip` et `MKCheckbox`. `StatCard` (`ui/stats/MKStatCard.kt`) est le conteneur de carte des écrans, `WarCell`, `CurrentWarCell`, `MKListRow` et les lignes des écrans de classement complet appliquent `mkCard()` directement. **`StatTileCell`** (`ui/stats/MKStatCard.kt`, tuile valeur + libellé `white30`, partagée par `StatTiles` et les « Chiffres clés » de l'Accueil) : `valueStyle`, `contentPadding`, `valueColor`, `labelMaxLines`, `centered`, `borderColor`. Restent hors design-system : 2 fonds sans bordure dans `AddTrackScreen` (`background(blackAlphaed, MKShapes.card)`), les dimensions hors espacement (`size`, `border`, élévation) et ~35 `MKText` à style unique. Tout nouveau rayon, espacement récurrent ou libellé atténué passe par ces objets, pas par un littéral. **`MKButton`** est le bouton **unique** de l'app : fond **blanc translucide** (`Colors.white30`), **SANS bordure**, libellé **et icône blancs** en majuscules (Urbanist), coins 10 dp. **Un seul style, aucune variante** et aucun second composant bouton (`ui-components.md`). Params variables (non des variantes de style) : `textColor` (blanc par défaut sur le dégradé/cartes sombres ; **`Colors.black` sur surface claire** — les 2 boutons de `MKDialog`, fond blanc, où le blanc serait illisible) et **`icon: Int?`** (drawable de tête optionnel 16 dp ; avec icône : hauteur 46 dp, padding horizontal 12 dp, libellé fontSize 12 + espace 8 dp ; sans icône, libellé centré fontSize 14). État désactivé : fond `whiteAlphaed` + texte atténué (`textColor.copy(alpha = 0.4f)`). Sur demande utilisateur, l'app retient **un unique bouton translucide sans bordure** (ni dégradé, ni bordé) — pas de hiérarchie primaire/secondaire. **`MKSegmentedSelector`** est le **segmented unique** de l'app (style « pill ») : composant **stateless** (`page` = index sélectionné, `onClick` remonte l'index) avec un paramètre **`onDark`** adaptant les couleurs au fond hôte (`true` = carte sombre `blackAlphaed` → texte inactif blanc ; `false` défaut = fond clair du dégradé `BaseScreen` → texte inactif sombre, lisible). Consommé par Accueil (segmentés Moi/Équipe et 5/10 dans les cartes sombres, `onDark = true`), AddWar (12/24), Annuaire (joueurs/équipes), Stats (individuel/équipe, tri des podiums) et Classements (sous-onglets Joueurs/Adversaires/Circuits **et** chips de tri Winrate/Score/compteur). Ne pas recréer de segmented local (`ui-components.md`).
- `ui/MKBottomSheet.kt` : wrapper à slots autour du `ModalBottomSheetLayout` de **Material2** (pas de migration Material3). Paramètres : `sheetState`, `sheetContent` (contenu personnalisé du sheet), `content` (corps de l'écran englobé) et `onBack` optionnel (gère le `BackHandler` : ferme le sheet si visible, sinon délègue). Le pilotage de la fermeture par un flux `onDismiss` côté ViewModel reste à la charge de l'appelant. Utilisé par `AddAllySheet` et `DebugScreen`. **`AddAllySheet(viewModel, onBack, content)`** (`screen/teamProfile/TeamProfileScreen.kt`) est le sheet « Ajouter un allié » (recherche de joueurs, réinitialisée à chaque ouverture) partagé par `TeamProfileScreen` et le pôle Profil (`ProfileScreen`) ; `content` reçoit l'action d'ouverture.
- `ui/MKStepper.kt` : **stepper de wizard** unique de l'app (rangée d'étapes de poids égal, étape active = pastille blanche/texte sombre, autres = texte atténué sur fond translucide). **Stateless** (`step` = index courant, `onStepClick` remonte l'index, `enabled` conditionne la cliquabilité par étape). Consommé par `AddWarScreen` (`1 · Adversaire` → `2 · Joueurs` → `3 · Récap`) et par `AddTrackScreen` (saisie d'une course). Ne pas recréer de stepper local (`ui-components.md`).
- `ui/cells/MKListRow.kt` : **ligne de liste `.lrow`** partagée (pastille avatar MKCentral ou initiales sur fond couleur, titre + slot `titleTrailing`, sous-texte, slot de fin `trailing`). Généralisée par paramètres (`ui-components.md`) et consommée par `ProfileMemberRow` (→ chevron `MKListRowChevron`) `AddWarScreen` (équipes → chevron ; joueurs → pastille de sélection `MKListRowCheck` ✓ verte), `CurrentWarActionsScreen` et `DebugScreen`.
- `ui/MKChip.kt` : **pilule `.chip`** partagée (coins 20 dp ; actif = fond blanc/texte sombre, inactif = fond blanc translucide/texte blanc ; `enabled = false` grise le libellé et coupe le clic ; `onClick` optionnel = chip purement indicative). Partagée (`ui-components.md`) par les **filtres de résultat** de l'historique des wars et le **compteur de lignes** `− ligne`/`N lignes`/`+ ligne` de l'écran Tab (`EditTabScreen`).
- **Sémantique TalkBack des commandes maison** : `MKStepper` (chaque étape : rôle onglet, état sélectionné, désactivée si non cliquable) et `MKSegmentedSelector` (rôle onglet, état sélectionné) forment chacun un groupe sélectionnable ; `ui/MKCheckbox.kt` est une bascule au rôle case à cocher ; un `MKChip` cliquable porte le rôle bouton et n'annonce « sélectionné » que s'il est actif (il sert aussi de simple bouton). Une `MKListRow` cliquable porte le rôle bouton, et l'état sélectionné quand son paramètre `selected` est renseigné (lignes à cocher) ; `PlayerCell`, `PositionCell`, `MKHeaderChip`, `WarCell`, `CurrentWarBanner`, `TeamCell`, `PodiumCell` cliquable, `ProfileSettingRow`, le bouton d'icône d'appbar, les liens de section, les champs « Du » / « Au » et les lignes d'action de Debug portent le rôle bouton. La puce « Aucune » (intermission) et la tuile de pénalité sont sélectionnables (rôle bouton, état sélectionné). `MKTrackCell` a le rôle bouton quand `onClick` est fourni (sans lui, simple aperçu non cliquable) et expose l'état sélectionné quand `selected` est renseigné. Les segments de `MKSegmentedSelector` font au moins 48 dp de haut, marge verticale du conteneur comprise.
- **Cibles tactiles** : `Modifier.minimumInteractiveComponentSize()` (48 dp) est appliqué au bouton d'icône d'appbar, à `MKChip` cliquable, `MKHeaderChip`, `MKCheckbox`, aux étapes de `MKStepper`, au badge de tournoi cliquable et aux liens « Voir tout » / « Classement entier → », « Résultats → » et le lien de l'Accueil vers la liste des wars. Le curseur des Classements garde sa hauteur Material3 par défaut.

### Performance Compose — passe « fluidité »

Conventions de recomposition à respecter pour tout nouvel écran ou composant :

- **Clés de liste** : sur tout `items(...)`/`itemsIndexed(...)` de `LazyColumn`/`LazyRow`/`LazyGrid`, utiliser un identifiant **primitif stable** (`key = { it.war.id }`, `{ it.id }`, `it.name` pour un enum). Les listes non réordonnables et les grilles de positions saisie (`items(count)`) **conservent l'index par défaut** (pas de `key`). Une clé ne doit jamais être un objet métier / `data class` (crash `Bundle`) ni recalculée à chaque frame (`UUID.randomUUID()`). Cf. rule `.claude/rules/ui-compose.md`.
- **Sortir les calculs lourds de la composition** : tris/filtres/sommes mémoïsés via `remember(clés)`. Dans `AddTrackScreen` le `Set` des positions prises est un simple `val` en composition — le `when(step)` lit déjà largement le `state`, donc `derivedStateOf` n'y filtrerait aucune recomposition (`ui-compose.md`, anti-pattern). Dans `EditTrackScreen`, l'édition de position/shock est portée par l'état du VM (`selectedPositions`, `shocks`) ; le prédicat « toutes positions distinctes » qui active « Confirmer » (`State.positionsAllDistinct`) est calculé dans le VM, pas en composition.
- **Choix du type de `State`** : `mutableStateOf` (état local possédé, `rememberSaveable` s'il doit survivre à la rotation) vs `derivedStateOf` (dérivation d'un `State` **qui change vite**, sortie rare) vs `val` calculé (dérivation simple, entrée ≈ sortie en fréquence). `derivedStateOf` n'apporte rien s'il enveloppe une valeur dérivée de `state.value` dans un bloc qui lit déjà `state.value` largement → préférer un `val` ou extraire un sous-composable. Cf. rule `.claude/rules/ui-compose.md`.
- **Découpage en sous-composables privés à paramètres stables** : les gros composables monolithiques sont scindés en sections privées recevant des **valeurs déjà calculées** (pas de `filter`/`sortedBy`/`sumOf` à l'intérieur), pour scoper les recompositions à la section dont l'état change. Exemples : `TeamProfileScreen`, `AddWarScreen` → header/listes/sections d'action extraits. `CurrentWarScreen` est un écran unique scrollable (`LazyColumn`) composé des cartes partagées `WarScoreCard` et `WarTracksSection`, de la carte privée `PlayersCard` et des blocs de validation 12/24. `CurrentWarActionsScreen` : `MKSegmentedSelector` (`ui-components.md`) bascule les 3 onglets **Pénalités / Remplacement / Annuler** en état local (`rememberSaveable`, `ui-compose.md`), contenu scrollable découpé en panels privés `PenaltiesPanel` (**une colonne par équipe** via `groupBy { it.penalty.teamId }` — en-tête nom de roster + tuiles `.penb` empilées ; sélection unique toutes équipes confondues, tuile active en `blackAlphaed` texte blanc), `SubPanel` (lignes joueur `MKListRow` + `MKListRowCheck`) et `CancelPanel` (carte de confirmation `StatCard` + deux `MKButton` de largeurs égales « Supprimer la war » / « Annuler », style unique `MKButton`).
- **Collecte de flux liée au cycle de vie** : `collectAsStateWithLifecycle()` (dépendance `androidx.lifecycle:lifecycle-runtime-compose`) plutôt que `collectAsState()`. Regrouper les `LaunchedEffect(Unit)` multiples en un seul effet clé sur le `viewModel`, avec un `launch` par flux.
- **État de VM fusionné** : `Flow<T>.mergedStateIn(scope, mutableState)` (`extension/FlowExtension.kt`) écrit chaque émission de la chaîne dérivée des sources dans le `_state` interactif, seule source de vérité, et expose `_state` en `StateFlow` (`WhileSubscribed(5000)`) initialisé à `mutableState.value` ; `_state` est déclaré avant l'appel et les actions repartent de `_state.value`.
  - **Reprise de collecte** (retour après plus de 5 s sans collecteur) : rien de périmé n'est rejoué, mais la source se relance et réémet. Une source repart donc de `_state.value` pour ne pas écraser ce qui est affiché ou saisi : sélections de `CurrentWarActionsViewModel` (pénalité, remplacement), saisie commencée de `EditTrackViewModel`, dialogues, identifiant Debug, rôle et boutons déjà connus (pendant leur relecture) de `PlayerProfileViewModel`, membres et photos de `TeamProfileViewModel` (un échec à la reprise laisse la fiche chargée affichée). `RegistryViewModel` partage en `SharingStarted.Lazily` : la recherche de joueurs n'est pas relancée au retour d'un profil.
- **Helpers du roster hôte d'une war** (`extension/MKCTeamExtension.kt`, sur `MKCTeam?`, arg = `war.teamHost` ; équipe absente du cache = roster inconnu) : `hostRoster(id)` (roster, `null` s'il n'est pas de l'équipe en cache), `hostDisplayTeam(id, unknownName)` (`TeamEntity` : avatar de l'équipe, `id` = rosterId, nom/tag du roster ; repli sur `TeamEntity.unknown(id, unknownName)` si le roster est absent, libellé fourni par l'appelant) ; l'id du roster hôte est `war.teamHost`. Utilisés par `WarCellHeader.of` (cellules de war), `AddTrackViewModel`, `WarDetailsViewModel`, `CurrentWarViewModel`, `CurrentWarActionsViewModel`, `EditTabViewModel`.
- **Calcul de stats hors du thread UI, annulable** : par défaut, la chaîne d'un `StateFlow` de VM s'exécute sur le thread UI (`viewModelScope` = `Main.immediate`). Les ViewModels qui agrègent des wars (`StatsFullViewModel`, `StatsRankingViewModel`, `MapDetailViewModel`, `OpponentDetailViewModel`, `WelcomeViewModel`, `WarListViewModel`, `PeriodViewModel`) suivent le même schéma : (1) les sources sont combinées en valeur légère (`combine(…, ::Sources)` — data class privée — ou `Pair`/`Triple`) ; (2) la branche de calcul est un **`mapLatest`** (ou `flatMapLatest`) : une nouvelle émission (saison, filtre Amicaux/Officiels, mode Indiv/Équipe, tri) **annule** le calcul devenu obsolète, et à la sortie du `withContext` un résultat obsolète n'est pas émis ; (3) dans ce `mapLatest`, lectures Room / DataStore / Firebase et champs légers du `State` (`seasons`, `selectedSeasonNumber`) restent sur le collecteur (dans `StatsFullViewModel.computeState`, avant le `withContext`), tandis que **toute** la portion CPU — construction des `WarDetails`/`War` (`map { WarDetails(War(it)) }`), `withFullStats`, `computeState`/`computeRankings`, podiums, groupages et tris — est dans `withContext(Dispatchers.Default)`. `MapDetailViewModel` et `OpponentDetailViewModel` combinent wars, saisons et mode Indiv/Équipe (`combine(…, ::Triple)`) devant un seul `mapLatest`, qui lit l'utilisateur courant sur le collecteur puis, dans `withContext(Default)`, filtre les wars (saison, genre, 12p, équipe) et construit les `WarDetails` avant le calcul de la vue (`MapDetailViewModel` lit aussi `getPlayers()`/`getTeams()` avant le `withContext`). `PeriodViewModel` lit `getPlayers()` **une seule fois** sur le collecteur, puis filtre, construit les `WarDetails` et agrège par joueur (`withPlayersList` par war, avec `preloadedPlayers` = liste lue) dans un seul `withContext(Default)`. **`withContext` ciblé préféré à `.flowOn(Dispatchers.Default)`** (qui relocaliserait les lectures) — cf. `.claude/rules/viewmodel.md`. Aucune valeur affichée ne change (`stats-calculs.md`). `PlayerMapsRankingScreen`/`PlayerOpponentsRankingScreen` mémoïsent le tri **et** la conversion vers `PodiumEntry` via `remember(sortIndex, source, …)` (`ui-compose.md`).
  - **État de chargement au changement de saison** : le compute étant off-main mais non instantané, un `State.loading` est posé **immédiatement à `true`** par `onSeasonSelected` (dans `_state`) sur `StatsFullViewModel`, `WelcomeViewModel` et `StatsRankingViewModel` ; le compute émet ensuite `loading = false`. Re-choisir la saison ou le filtre déjà actif ne fait rien (la source n'émettrait pas et `loading` resterait à `true`). Le chargement est **circonscrit à la zone de données** (spinner à la place de la `LazyColumn` ; sur l'Accueil, c'est un élément de la `LazyColumn`, sous la salutation), les **sélecteurs de header restent visibles** : dropdown de saison (slot `headerTrailing` de `BaseScreen`, toujours hors du bloc en chargement → ne disparaît jamais), + segmenteds scope/période (`StatsFullScreen`), onglets/recherche/tri/curseur (`StatsRankingScreen`), carte de salutation + segmenté Moi/Équipe (`WelcomeScreen`). Sur Classements, `onSeasonSelected` pose `loading` via `recompute()` (conserve seasons/listes) et les interactions légères (onglet/tri/recherche/curseur) ne touchent pas à `loading` ; le curseur « Minimum : N » revient à 1 au changement d'onglet, de saison ou de filtre, pas à la reprise de collecte. **Sur `StatsFullViewModel`**, `onSeasonSelected` pose `loading` sur le state courant : le spinner s'affiche **sans vider le header ni les données**. `WarListViewModel` non concerné (calcul léger).
  - **Dédup des lectures Room invariantes (accélération réelle, iso-résultat `stats-calculs.md`)** : toute lecture Room/DataStore **invariante** (indépendante de la fenêtre/scope) doit être lue **une fois** en amont et passée en paramètre, jamais répétée dans une boucle par fenêtre/vue. Dans `StatsFullViewModel.computeState`, la liste des équipes adverses (`opponentTeams`) est lue une fois et passée à `computeOpponentRankings` ; le tri chronologique des contributeurs réutilise `chronologicalWars` ; les membres (`getPlayers()` sans les alliés) sont lus une fois et passés à `computeContributors`. **Coût unitaire** : `withFullStats`/`withFullTeamStats` sont des calculs purs **sans lecture Room** ; `withFullStats` agrège ses circuits directement sur ses `WarDetails` ; `withFullTeamStats` reçoit les `WarDetails` déjà construits et indexe les wars par id d'équipe en une passe. Le nombre d'appels reste **N membres × 3 fenêtres** (contributeurs), **2 × 3** (player/team) et **6×** `withFullTeamStats` : le calcul paresseux « fenêtre/vue visible » n'est pas engagé ([mesures sur device](#coût-du-changement-de-saison-mesures-sur-device)).

#### Coût du changement de saison (mesures sur device)

**Méthode** : Pixel 7, 12p, même compte, mêmes nombres de wars affichés sur Stats dans les deux builds. Traces Perfetto et framestats par adb ; builds variante debug, non debuggables, profileables, sans R8, compilés `speed`. Médiane [min à max], N=7 après une répétition de chauffe. L'écart est le **cumul `24e3ada` (avant) → `master` `0bf144d` (après)**, 409 commits, et non le gain de #145 (l'isoler demanderait de mesurer `986d6a1`). Le build « avant » a reçu des patchs temporaires non commités (connexion OAuth par la fonction serveur, 8 circuits ajoutés depuis, écritures Firebase neutralisées comme dans « après »), sans toucher aux calculs. Séries passées en bloc, « avant » puis « après », sans alternance.

**Durée du calcul** (ms, avant → après) :

| Calcul | Historique | S3 | S4 |
|---|---|---|---|
| `computeState` | 425 [375-457] → 223 [199-248] | 202 [172-217] → 121 [84-157] | 181 [135-199] → 148 [105-164] |
| `computeRankings` | 258 [210-343] → 193 [185-204] | 95 [68-176] → 117 [92-167] | 108 [92-148] → 92 [81-138] |
| Accueil | 112 [43-127] → 62 [39-74] | 35 [10-66] → 13 [10-18] | 53 [24-58] → 13 [8-22] |

Test de permutation : gains solides pour `computeState` Historique et S3, `computeRankings` Historique, Accueil S4 (p = 0,0006) ; probables pour `computeState` S4, Accueil Historique et S3 ; non démontrés pour `computeRankings` S3 et S4.

**Tap → fin du calcul** (médiane ms, latence adb comprise, Historique / S3 / S4) :

| Écran | Avant | Après |
|---|---|---|
| Accueil | 315 / 278 / 238 | 151 / 116 / 114 |
| Stats | 503 / 293 / 271 | 331 / 218 / 237 |
| Classements | 354 / 203 / 223 | 303 / 223 / 208 |

**Jank au changement de saison** (Historique / S3 / S4) :

| Écran | Frames janky (plateforme, total sur 7 actions), avant → après | Pire frame (médiane ms), avant → après |
|---|---|---|
| Accueil | 2/6/2 → 8/9/10 | 9,5 (N=6) / 16 (N=4) / 14 (N=6) → 28/23/17 |
| Stats | 12/9/9 → 8/11/6 | 37/28/28 → 31/36/33 |
| Classements | 8/8/9 → 11/11/8 | 40/37/48 → 60/56/66 |

- Accueil : comparaison non valide. Dans les traces de composition, le loader au changement de saison est composé dans 0 action sur 9 « avant » (cause non prouvée) et 8 sur 9 « après », où les cartes sont recréées.
- Stats : aucun écart démontré. Classements : hausse possible de la pire frame, non établie ; médiane de 2 frames > 16,7 ms des deux côtés.
- Bascules fenêtre / vue : aucun jank médian observé, couverture partielle (aucune frame exploitable pour une partie des actions).

**Compositions par action** (traces de composition, N=2, à la place du Layout Inspector ; les « skips » ne sont pas comptés). Totaux peu comparables entre builds, des composables ayant été ajoutés :

| Action | Avant | Après |
|---|---|---|
| Stats, saison | environ 742-744 | 703-759 |
| Stats, fenêtre | 259-343 | 261-305 |
| Stats, vue | 442-500 | 419-466 |
| Classements, saison | 1099-1122 | 1320-1369 (composables en plus, pas des cellules recomposées plus souvent) |

L'Accueil au changement de saison n'est pas comparable (loader).

**Non retenu** :
- Calcul paresseux fenêtre / vue : `computeState` reste la plus grosse part de l'attente sur Stats (223 ms sur environ 331 en Historique), mais hors du thread UI, sous 250 ms, avec loader, et les bascules ne recalculent rien. Gain inconnu, la répartition par fenêtre et par vue n'étant pas mesurée. À rouvrir si l'attente gêne.
- `remember` sur `SectionSelectors` : au changement de saison et de vue, la racine n'est pas recomposée (vaut pour l'onglet Stats ; fiche joueur non mesurée) ; au changement de fenêtre, les cartes concernées doivent l'être.
- `@Immutable` / `@Stable` sur `Stats` : aucun gain visible dans les données ; annotation non testée.

**Non mesuré (limites de ces mesures)** : Layout Inspector, tri des podiums (seul cas où `SectionSelectors` pourrait recomposer des cartes non concernées), cartes hors écran, 24p, premier chargement, release avec R8, répartition interne de `computeState`, égalité de toutes les valeurs affichées entre `24e3ada` et `master`.

### Gestion des States Compose

Rule `ui-compose.md` : `remember` pour l'état UI éphémère, `rememberSaveable` pour ce qui doit survivre à la rotation / mort du process, `derivedStateOf` si entrée bruyante et sortie rare, `StateFlow` du ViewModel pour l'état d'écran. Inventaire des cas arbitrés :

| Fichier | Type actuel | Type recommandé | Justification |
|---|---|---|---|
| `TeamProfileScreen.kt` `playerSearch` (`AddAllySheet`) | `rememberSaveable` | `rememberSaveable` | Saisie `String` à conserver. |
| `DebugScreen.kt` `playerId` | `rememberSaveable` | `rememberSaveable` | Saisie `String`. |
| `RegistryScreen.kt` `teamQuery`, `playerQuery` | `StateFlow` du VM | inchangé | État d'écran porté par le VM. |
| `PlayerProfileScreen.kt` `showPopup`, `showHelpPopup` | `remember` | `remember` | Popups ouvertes par un callback de permission / l'événement `restartRequired` : les sauvegarder pourrait rouvrir une popup obsolète après mort du process. |
| `DebugScreen.kt` `warToDelete` | `remember` | `remember` | `Pair<String, Long>?` non compatible Bundle sans saver ; écran debug, état éphémère. |
| `PlayerShockCell.kt` `shockCount` | sans `remember` | inchangé | Le `remember` sans clé n'existe plus : valeur lue directement, pas de valeur périmée. |
| `MKText.kt`, `MKSeasonDropdown.kt`, `collectAsStateWithLifecycle` | `remember` / `StateFlow` | inchangé | Conformes (mesure/rendu interne, jamais en `rememberSaveable`). |

---

## 4. Injection de dépendances (Hilt)

**Convention récurrente** (à reproduire pour toute nouvelle dépendance) : interface + impl `@Inject constructor` + module imbriqué `@Binds` en `@Singleton`.

```kotlin
interface FooRepositoryInterface { fun bar(): Flow<…> }

class FooRepository @Inject constructor(/* deps */) : FooRepositoryInterface { /* … */ }

@Module
@InstallIn(SingletonComponent::class)
interface FooModule {
    @Singleton @Binds
    fun bind(impl: FooRepository): FooRepositoryInterface
}
```

- Sont `@Singleton` les repositories, data sources, `FetchUseCase`, `WarPlayersUseCase`, `LoginUseCase`, `CurrentRoleUseCase` et `TabRenderer`. Les interfaces Retrofit ne le sont pas : elles sont créées à chaque appel, seul le `Retrofit` est mis en cache (§ 12).
- **`database/DatabaseModule`** (`object` `@Module`) fournit `MKDatabase` (`@Singleton`, base `mk_db`, `fallbackToDestructiveMigration`) et les 5 DAO (`PlayerDao`, `TeamDao`, `WarDao`, `SeasonDao`, `TournamentDao`), injectés dans les `*LocalDataSource`.
- **Workers** : `@HiltWorker` + `@AssistedInject constructor(... @Assisted context, @Assisted params)`.
- **ViewModels** : `@HiltViewModel`. Ceux qui ont besoin de paramètres runtime exposent une `@AssistedInject Factory`, consommée via `hiltViewModel(creationCallback = { f -> f.create(...) })` dans `RootScreen.kt`.
- **Context dans les ViewModels** : injecté par `@ApplicationContext` (`AddTrackViewModel`, `EditTrackViewModel` pour la recherche de circuits par libellé, `EditTabViewModel`), jamais via un accès statique à `MainApplication`.
- **Libellés émis par un ViewModel** : jamais de texte en dur ; le VM émet un id de ressource + args (`TabMessage` pour l'écran Tab, id `R.plurals` quand un compte est fourni, `R.string` sinon ; `DebugMessage(res, vararg args, count)` pour Debug : toasts et loader), résolu par `context.getString(res, *args)` côté écran, ou `getQuantityString(res, count, *args)` quand le toast Debug porte un `count` (id `R.plurals`). Chaînes `debug_*` dans `values/` et `values-fr/`.
- `MainApplication` est `@HiltAndroidApp` et implémente seulement `Configuration.Provider` (aucun callback de cycle de vie, pas de référence à l'`Activity`) pour fournir la `HiltWorkerFactory` à WorkManager (l'initializer par défaut est désactivé dans le `AndroidManifest`).

---

## 5. Démarrage & navigation

### `MainViewModel` — choix du `startDestination`

```kotlin
if (remoteConfigRepository.minimumVersion() > BuildConfig.VERSION_CODE) -> State(needUpdate = true)
val code = oauthCode?.await()
val connected = mkcPlayer != null && lastUpdate != 0L
when {
    code != null -> State(startDestination = "Signup")   // code publié dans signupCode
    connected    -> State(startDestination = "Home")
    else         -> State(startDestination = "Signup")
}
```

- **Version bloquée prioritaire** : l'état ne porte que `needUpdate` ; `MainActivity` affiche le dialogue et sort de la collecte (`return@onEach`), rien ne le remplace.
- **Session ouverte** : le joueur est écrit avant la synchro, `lastUpdate` seulement à la fin d'une synchro complète (ou à la connexion d'un joueur sans roster mkworld). Une première connexion en échec partiel pose `NEVER_FULLY_SYNCED` (`1`, `usecase/LoginUseCase.kt`) : la session est ouverte, sans date affichée. Un joueur en cache avec `lastUpdate == 0` repasse par l'inscription. Si le membre ne peut pas être écrit sous `users/`, `login` rétablit la date précédente et la session n'est pas ouverte. Limite : une app tuée entre la synchro (qui date la session) et `upsertUser` laisse une session ouverte sans membre écrit.
- **Retour OAuth** : `processIntent` (appelé par `MainActivity.onCreate` avant la collecte de `state`) lit `code` et `state` du deep link (`statsmkworld.com/?code=…&state=…`, Discord y ajoute d'autres paramètres comme `iss`) ; une URI non hiérarchique (`mailto:x`) est ignorée. Le code n'est retenu que s'il n'est pas vide et que `DataStoreRepository.consumeOAuthState(state)` reconnaît le `state` (usage unique, consommé même si la version est bloquée). Sinon le lien est ignoré et le démarrage est normal. Au lancement, la validation est un `Deferred` créé une seule fois par ViewModel. Le code retenu est publié dans `MainViewModel.signupCode` (`StateFlow`, hors `State`), qui survit à la recréation de l'activité et est vidé à la déconnexion (`onDisconnected`).

`MainActivity` est en `launchMode="singleTask"` : un lien de retour reçu app ouverte ne crée pas de seconde instance, il arrive par `onNewIntent` → `MainViewModel.onNewIntent`, qui valide le `state` de la même façon et publie `signupCode` (sans naviguer : seul l'écran `Signup` le consomme).

À sa création, si `!firebaseRepository.isUserConnected()`, `MainViewModel` lance à part une connexion anonyme Firebase (échec toléré) : le choix de la destination et le splash ne l'attendent pas, les lectures RTDB et l'écouteur de war l'attendent eux-mêmes (§ 11). L'icône du splash est `@mipmap/appicon` (`windowSplashScreenAnimatedIcon`, `res/values/themes.xml`). `initStats()` est appelée par `MainActivity` à chaque état portant une destination : elle lance `InitStatsWorker` (one-time, tag `"InitStats"`) et enfile la synchro périodique (`WorkerRepository.enqueuePeriodicSync()`).

### Flux de connexion Discord (`SignupScreen` / `SignupViewModel`)

- **URL d'autorisation** : `DiscordApi.authorizeUrl(state, codeChallenge)` (exposée aux VM par `DiscordRepository.authorizeUrl(state, codeVerifier)`, qui calcule le défi PKCE `S256` : SHA-256 du `code_verifier` en Base64 URL sans remplissage), construite avec `BuildConfig.DISCORD_API_CLIENT`, `DiscordApi.REDIRECT_URI` (aussi utilisé par `getToken`), `response_type=code`, le seul scope `identify` (id Discord), `state` (anti-CSRF), `code_challenge` et `code_challenge_method=S256` (un code intercepté est inutilisable sans le `code_verifier`). `SignupViewModel.requestAuth()` génère le `state` (`UUID`) et le `code_verifier` (deux `UUID`, 72 caractères), les persiste (`setOAuthState`, le process peut mourir pendant que le navigateur est ouvert) puis émet l'URL sur `onAuth`, que `SignupScreen` ouvre.
- **Clé du VM** : `RootScreen` crée `SignupViewModel` avec `key = code` (le `signupCode` reçu ; sans horodatage) sous un bloc `key(code)` : un nouveau code recrée écran et VM, une recomposition non.
- **Login** : `init { viewModelScope.launch { login() } }`, séquentiel : échange du code, avec le `code_verifier` relu du DataStore (`oauthVerifier`) (ou token local si pas de code) → `getUser` → `findPlayer` → `getPlayer` → `LoginUseCase.login`. Avec un code, le VM démarre directement page 4 (`FIND_PLAYER`) ; sans code, il y passe seulement si un token local existe. Page 5 en succès (puis `_onNext`, `Channel` conflaté, après 2 s : la navigation n'est pas perdue si l'activité est recréée). Le pager de `SignupScreen` démarre sur `state.currentPage` et le suit : l'avancement du tutoriel est porté par le VM (`onPagePassed(item)`, sans effet si `item` n'est plus la page courante, donc un double appui n'en saute pas une). Sans code, le token local est lu une fois (`first()`) : vide, le login s'arrête là.
- **Code consommé** : `consumedCodes` (`ConcurrentHashMap` en `companion`) mémorise les codes déjà échangés ; un VM recréé avec le même code ne refait pas d'échange (code à usage unique) et passe directement en page 6 (erreur).
- **Page des liens** : affichée aussi avant Android 12, où son bouton passe à la suite sans ouvrir de réglage.
- **Échecs** : token, utilisateur Discord, joueur MKCentral introuvables, ou `LoginUseCase.login` qui renvoie `null` (synchro en échec hors échec partiel, ou membre non écrit) → page 6 (erreur) ; `onRetry` vide le token, revient à la page 3 (authentification) puis révoque le token s'il y en avait un.
- **Ouvertures externes** : navigateur (autorisation Discord, Play Store du dialogue de version) et réglages des liens passent par `Context.startActivitySafely(intent)` (`extension/ContextExtension.kt`) : sans application capable de répondre, toast `no_app_available`.
- **Notifications** : `requestNotifications()` émet `_showNotif(alreadyRequested)` (lu via `NotificationRepository.notifAlreadyRequested`) ; `SignupScreen` appelle `MainActivity.requestNotificationPermission(...)` (`onNotificationRequested` pose le flag ; refus définitif → `onNotificationResult`, onboarding non bloqué ; avant Android 13, `onNotificationResult()` directement), et le résultat (accordée, refusée, ou déjà tranchée) appelle `onNotificationResult()` → page 3 (AUTH). `SignupViewModel` n'utilise `NotificationRepositoryInterface` que pour lire / poser ce flag.

### Ouverture de session (`LoginUseCase`) et session Debug

- **`LoginUseCaseInterface.login(player, discordId, callback?)`** (`usecase/LoginUseCase.kt`, `@Singleton`) : connexion anonyme Firebase (échec toléré, log Crashlytics), `setMKCPlayer`, `FetchUseCase.fetchData(allowPartial = true)`, puis `upsertUser` si le joueur figure dans un roster mkworld de l'équipe synchronisée ; il est leader s'il y est leader ou manager. La ligne Room du joueur vient de `fetchData` seul, la date de dernière synchro aussi, sauf échec partiel à une première connexion (`lastUpdate == 0`) où `login` pose `NEVER_FULLY_SYNCED`. Renvoie l'id d'équipe synchronisé (échec partiel toléré), `null` si la synchro échoue ou si `upsertUser` renvoie `false` (`lastUpdate` est alors rétabli à sa valeur d'avant la synchro). Un joueur sans roster mkworld n'a rien à synchroniser : après `setMKCPlayer`, `login` pose `lastUpdate`, renvoie une chaîne vide (session ouverte) et n'écrit rien sous `users/`. Partagé par `SignupViewModel` (login Discord, `discordId` du profil MKCentral), `DebugViewModel` (matrice) et `DebugSessionViewModel` (session Debug) : une seule règle de rôle / écriture `users/`.
- **Rétablissement (Debug)** : `loginOrRestore(player, discordId, callback?)` = `login` sous `restoreOnFailure`, qui mémorise joueur et équipe du DataStore avant une synchro et, si elle renvoie `null`, les réécrit (équipe vidée s'il n'y en avait pas) puis appelle `WorkerRepository.launchUpdateDataNow()`. Utilisé par l'entrée en matrice et la session Debug (`loginOrRestore`) et par la sortie de matrice (`restoreOnFailure` autour de `fetchData`). Un échec partiel à l'entrée ou à la sortie de matrice est toléré (`allowPartial`) : ni rétablissement ni worker. Room peut garder des données de l'autre identité (entrée comme sortie) jusqu'à la prochaine synchro réussie ; le rattrapage par worker n'est pas garanti (§ 14).
- **Session Debug sans OAuth** : `DebugSessionViewModel.onSession(playerId, unlinkedDiscord)` (VM dédié à `DebugSessionScreen`) charge le joueur (`MKCentralRepository.getPlayer`, sans écriture locale), exige un roster mkworld (toast sinon ; le loader est posé dès l'appui et ignore un second appui), appelle `loginOrRestore` avec `discordId` vide si `unlinkedDiscord` (cas compte Discord non lié), puis émet `sessionStarted`. `DebugSessionScreen` (champ id joueur MKCentral, case « Discord non lié », bouton « Se connecter ») navigue alors vers `Home` en vidant la pile.
- **Accès** : `SignupScreen` affiche un bouton « Debug » (coin haut droit) seulement si `BuildConfig.DEBUG` ; la route `Signup/Debug` n'est enregistrée dans `RootScreen` que sous `BuildConfig.DEBUG`. Accessible déconnecté.

Sans roster mkworld, `WelcomeViewModel` et `WarListViewModel` émettent leur état avec un `rosterId` `null`, sans écouter `currentWars/` : l'Accueil affiche la salutation sans war en cours et, si aucune war n'est affichable (`State.teamHasWars` faux), le message `welcome_no_roster_text` (`State.hasRoster` faux) à la place de `welcome_text`, réservé à un joueur avec roster ; Wars affiche ses saisons sans « + ». `CurrentWarViewModel`, lui, renvoie à l'accueil (`_backToHome`) un joueur sans roster mkworld. Au rafraîchissement du Profil (`PlayerProfileViewModel.onRefresh`), `onError(FETCH_TEAM)` n'émet pas `sync_error` si le joueur stocké n'a pas de roster mkworld : le dialogue se ferme sans message et `lastUpdate` ne change pas.

### Graphe `RootScreen.kt`

`NavHost` avec transitions slide (700 ms). Les objets complexes (`WarDetails`, `WarTrackDetails`) transitent par `savedStateHandle` plutôt que par la route (ils sont `Parcelable`), via des clés typées `NavPayload<T>` (`WarDetailsPayload`, `TabDetailsPayload`, `TrackPayload`, `CourseNumberPayload`) et les extensions `NavController.pushPayload(payload, value)` (écrit sur l'entrée courante) / `entryPayload(entry, payload)` (lit l'entrée précédente et mémorise la valeur sur `entry`, sous la clé `received-<clé>` : pendant une transition, l'entrée précédente de la pile n'est pas forcément celle de l'écran) de `extension/NavControllerExtension.kt`. Le même fichier porte `popBackStackFrom(entry)`, utilisé par les retours des écrans du graphe racine : il ne dépile que si `entry` est encore l'écran courant (un second appui sur ← est ignoré). De même, les navigations vers l'avant sur appui passent par `ifCurrent(entry) { … }` : un second appui pendant la transition n'empile pas l'écran deux fois. L'entrée en `Home` depuis `Signup` vide la pile. Depuis la war en cours, le retour à l'Accueil fait `popBackStack(Routes.HOME, inclusive = false)` : l'entrée Home est conservée (pôle, filtres et position). `StatsType` (`screen/stats/StatsType.kt`), émis par `StatsRankingScreen`, est **dispatché en segments de route** par `RootScreen.onStats` vers les fiches dédiées Joueur/Adversaire/Circuit.

| Route | Écran | Argument(s) |
|---|---|---|
| `Signup` (`Routes.SIGNUP`) | Onboarding + Discord OAuth | `code` (clé VM = le code seul) |
| `Signup/Debug` | Session Debug sans OAuth (build debug seulement) | — |
| `Home` (`Routes.HOME`) | Conteneur 5 pôles (Welcome / WarList / Stats / Rankings / Profil) | — |
| `Home/Registry` | Annuaire joueurs/équipes (via icône recherche) | — |
| `Home/AddWar/{is24p}` | Segmenté 12/24 + choix adversaire(s) + composition | `Bool` |
| `Home/CurrentWar` | War en cours (live) | — |
| `Home/CurrentWar/AddTrack` | Saisie d'une course (mode lu dans la war, `War.is24p`) | — |
| `Home/CurrentWar/Actions` | Pénalités (saisie, retrait) / remplacements / annulation | — |
| `Home/WarDetails` | Détail d'une war | `war` (savedState) |
| `Home/WarDetails/Tab` | Génération du tableau (PDF) | `details` (savedState) |
| `Home/TrackDetails/{editing}` | Relecture d'une course (lecture seule) | `track` + `courseNumber` (Int), savedState ; `editing` (Bool) en route |
| `Home/EditTrack/{is24p}` | Édition d'une course | `track` + `Bool` |
| `Statsfull/{userId}/{kind}` | Stats détaillées d'un joueur donné (vue Individuelles paramétrée) ; « voir tout » : `Statsfull/{userId}/{kind}/Maps|Opponents/{isTeam}/{window}/{sort}` | `String` + filtre ; `window`, `sort` (Int) |
| `Home/WarList/{userId}/{kind}` | Historique des wars **filtré sur un joueur** (`userId` = id du joueur ou `me`) | `String` + filtre |
| `Home/Period/{kind}` | « Voir par période » (historique + classement joueurs sur une plage de dates) | filtre |
| `Opponent/{teamId}/{season}/{kind}`, `Map/{trackIndex}/{season}/{kind}` (+ sous-routes « voir tout ») | Fiches détail Adversaire / Circuit | saison + filtre |
| `Player/Profile/{id}` | Profil joueur (id MKCentral) | `String` |
| `Player/Profile/Debug` | Écran debug | — |
| `Team/Profile/{id}` | Profil équipe | `String` |
| `Tournament/{id}` | Fiche tournoi officiel, ouverte au clic sur le badge de la carte score (détail de war, war en cours) | `Tournament.name` |

**Routes de stats** : `statsComposable(base, idArg, suffix, normalizeId)` (privée à `RootScreen.kt`) enregistre les routes `Opponent`/`Map` (`{base}/{id}/{season}/{kind}{suffix}`) et décode les arguments en `StatsRouteArgs` ; `opponentViewModel(tag, owner)` / `mapViewModel(tag)` créent le VM de fiche (clé = id-season-kind + tag). Seul le classement Circuits d'un adversaire réutilise le VM de la fiche (`owner` = entrée de la fiche) ; les classements pilotes et baggeurs d'un adversaire et ceux d'un circuit créent le leur.

**Constantes de routes** : `screen/Routes.kt` (`object Routes`) porte toutes les bases de routes et leurs suffixes, `ME_ID` (`"me"`, id du joueur courant dans les routes `{userId}`) et `ALL_SEASONS` (`"all"`) ; `RootScreen` compose ses routes avec ces constantes. L'ouverture d'un détail de war passe par le helper `openWarDetails` (`pushPayload` + `navigate`).

**VM Stats partagé** : la fiche `Statsfull/{userId}/{kind}` et ses classements entiers (`…/Maps|Opponents/{isTeam}/{window}/{sort}`) partagent **un seul** `StatsFullViewModel` (clé `statsFullKey(userId)` = `{userId|me}-stats`), créé avec `showTabs = true` pour `me` (y compris quand un classement entier le crée le premier), `false` sinon, et porté par l'entrée de nav parente (`rememberStatsFullOwner` : `Home` pour `me`, sinon la route `Statsfull/…` d'origine ; repli sur l'entrée courante si elle n'est plus dans la pile) : le classement entier ne recrée pas le VM ni ne recalcule. La route lui transmet la période (`window`, index de fenêtre) et le tri (`sort`, index du sélecteur de la section d'origine) : il lit les `…ByWindow[window]` sans sélecteur de période, et `sort` est la valeur initiale de son sélecteur de tri.

**Segment `{kind}`** : filtre Amicaux/Officiels hérité de l'écran parent, encodé par `WarKindFilter.routeSegment` (`all` / `friendly` / `official`) et relu par `WarKindFilter.fromRouteSegment` (inconnu → les deux cochés). Entre pôles, le filtre est commun (`HomeScreen`, cf. « Tournois officiels et filtre ») ; les callbacks vers un enfant (`onResults`, `onMapsRanking`/`onOpponentsRanking`, `onPeriodView`, `StatsType.kindFilter`) portent le filtre courant.

**Segment `{season}`** : numéro de saison ou `all` (tout l'historique), porté par les seules fiches Adversaire / Circuit (sans sélecteur de saison), héritée du classement d'origine et relue par `toSeasonNumber()`. `Statsfull/…` et `Home/WarList/…` n'ont pas ce segment : leur saison est **globale** (`SeasonRepository`, § Filtrage par saison). `Home/Period/{kind}` ne reçoit pas de saison : la plage est semée sur la dernière saison commencée.

**Détail de course.** `TrackDetailsViewModel` garde une tuile par position de la course ; un joueur absent de Room est rendu « Joueur inconnu » (`unknown_player`), ses éclairs comptés par `playerId`.

**Pôle Wars & sélecteur de mode.** Le bouton « Créer une war » et le segmenté 12/24 vivent dans le pôle Wars. `WarListScreen` reçoit `onAddWar` (câblé au callback `Home/AddWar/{is24p}` du graphe racine, via `HomeScreen`). **Le bouton « Créer une war » est l'action DROITE de l'appbar** (`BaseScreen(onSearch=…, actionIcon=ic_add, actionContentDescription=…)`) : il n'est **affiché que si aucune war n'est en cours** (`state.currentWar == null`, via `.takeIf`). Il apparaît aussi dans l'historique filtré sur un joueur (`Home/WarList/{userId}/{kind}`), hors pôle Wars. Création réservée aux rôles Admin et Leader (≥ 1) : `State.canCreateWar` conditionne le bouton. Il reste faux tant que `listenToCurrentWar` n'a rien émis (war en cours inconnue ; l'historique Room, amorcé par `onStart`, s'affiche sans l'attendre). À la reprise de collecte, les amorces reprennent la dernière war en cours connue (même roster) et le dernier droit lu : le « + » reste affiché. L'état vide de la liste attend le premier calcul (`State.isLoaded`). Le rôle est lu à part (`currentRoleOrNull()`, `combine` avec la liste, qu'il ne retarde pas), relu à chaque émission du listener et retenté toutes les 5 s tant que la lecture échoue. `AddWarViewModel.createWar` relit le rôle (`currentRoleOrNull()`) et sort sans écrire sinon : rôle illisible (lecture RTDB en échec) → toast `addwar_error_offline`, rôle insuffisant → toast `team_role_insufficient`. `currentRole()` replie un rôle illisible sur Membre. Le slot d'action droit de `BaseScreen` est paramétrable (icône/description, défaut = loupe→registre, `ui-components.md`). L'écran Wars étant une racine de pôle (pas de bouton retour), le slot gauche est libre et le droit porte l'action. Le segmenté 12/24 est **sur `AddWarScreen`** mais **masqué pour la MEP** : son `MKSegmentedSelector` est **commenté** (pas supprimé) — la création se fait donc uniquement en **12p** (`is24p = false`, semé par la route). L'argument de route `{is24p}` sert toujours à **semer la valeur initiale** passée à la factory `@AssistedInject` (`initialIs24p`) ; le mode reste un **état interne réactif** du VM (`private var is24p`, exposé dans `State.is24p`) et `viewModel.onModeChange(is24p)` est **conservé mais non appelable depuis l'UI** (revient à l'étape 1 et réinitialise la sélection d'adversaires, 1 vs 3, quand il sera réactivé). Tout ce qui dépend du mode (`State.opponentCount`, `nextButtonEnabled` dans `commitTeam`/`onRemoveTeam`, `createWar`) lit `is24p`/`State.is24p`. Cf. rule `.claude/rules/ui-compose.md` (« un switch met à jour l'affichage dynamiquement, jamais par re-navigation »).

**`AddWarScreen` — wizard 3 étapes.** Écran unique (`ui-components.md`). En tête, le `MKSegmentedSelector` (12/24) est **commenté/masqué pour la MEP** ; seul le `MKStepper` (`1 · Adversaire` → `2 · Joueurs` → `3 · Récap`) pilote l'état réactif du VM. L'étape courante est `State.step` (0/1/2), la bascule est **dynamique** (sans pager ni re-navigation). Étape 1 : `LazyColumn` de `MKListRow` (équipes) avec **sélecteur de roster inline** (`RosterPicker`) déplié sous la ligne d'une équipe multi-rosters (`State.expandedRosterTeamId`/`expandedRosters`) ; les rosters viennent **localement** de `TeamEntity.rosters` (`RosterInfo`, aucun appel MKCentral) et les avatars joueurs de `PlayerEntity.avatar`. Un échec de lancement émet un toast (`addwar_error_no_roster` / `addwar_error_no_team` / `addwar_error_war_exists` / `addwar_error_offline` / `addwar_error_read` / `addwar_error_season`). **`createWar()`** : garde anti double-clic `State.isCreating` (retour immédiat si vrai, sinon posé à `true` ; le bouton `Démarrer la war` est `enabled = buttonEnabled && !isCreating`) ; le corps (`createWarInternal`, retourne `true` si la war est créée) est dans un `try/finally` qui remet `isCreating = false` sur tout refus, exception ou annulation (en succès, il reste `true` jusqu'à la navigation). La saisie (`State`) est figée au clic et passée à `createWarInternal` : une réémission pendant l'écriture ne la modifie pas, et le retour (système comme appbar) est ignoré tant que `isCreating` est vrai. Les écritures de création (des `currentWar` des joueurs à l'événement de navigation) s'exécutent sous `NonCancellable` ; `goToCurrent` est un `Channel` conflaté, consommé même si l'activité est recréée pendant la création. Ordre des contrôles : équipe en cache (`addwar_error_no_team`) → rôle Admin/Leader (illisible → `addwar_error_offline`, insuffisant → `team_role_insufficient`) → roster mkworld → `dataStoreRepository.war` non nul (war locale existante → `addwar_error_war_exists`) → lecture one-shot RTDB `currentWars/{rosterId}` (`firebaseRepository.listenToCurrentWar(roster).first()`, `withTimeoutOrNull(5 s)` ; lecture refusée (`DatabaseException`) → `addwar_error_read`, timeout → `addwar_error_offline`, nœud présent → `addwar_error_war_exists`) → équipe relue (`addwar_error_no_team`) → saison (`addwar_error_season`) → écritures. Étape 2 (`PlayersStep`) : carte de progression (`selectedPlayerCount / 6`) + joueurs groupés par (`rosterId`, nom du roster) en `MKListRow` + `MKListRowCheck` : section « Alliés » pour `ALLY_ROSTER_ID`, libellé « Roster » seul si le roster est absent de `team.rosters`, sinon « Ton roster · nom ». Un joueur engagé dans une war (`PlayerEntity.isEngaged` : `currentWar` non vide) reste listé, grisé (alpha 0,45, sémantique `disabled`) et non cliquable. **Wars en cours** (`activeWarIds`) : le VM collecte `WarPlayersUseCase.activeWarIds()`, qui écoute `currentWars/{rosterId}` de tous les rosters mkworld de l'équipe en cache (`listenToCurrentWar`) ; `PlayerEntity.releaseIfOrphan` neutralise à l'affichage un `currentWar` qui ne désigne aucune de ces wars (ni Room ni RTDB modifiés). Tant que tous les rosters n'ont pas répondu (hors ligne, réponse partielle), `activeWarIds` vaut `null` et Room fait foi. `State.opponentPreviews` (nom/tag roster + avatar équipe) sert au **Récap** (adversaires). **Aucun CTA** — `onPlayerSelected` pose `step = 2` dès que la composition atteint **exactement 6** joueurs (et `step = 1` sinon), la bascule vers le Récap est donc **automatique**. Étape 3 (`RecapStep`) : rappel des adversaire(s) (`MKListRow`, nom/tag roster + avatar équipe, `ui-roster-player.md`), **sélecteur de tournoi** (« Aucun (amical) » + une `MKListRow` par `Tournament`, slot `leading` = `TournamentBadge`, choix unique `MKListRowCheck`, `State.tournament`, passé en `War.tournamentId` par `createWar`) et de la line-up (`State.selectedPlayers`, `MKListRow` + `MKListRowCheck`), pied `Précédent` (→ étape 2) + **unique bouton de lancement** `Démarrer la war` (`MKButton`, style unique de l'app) → `createWar()`. **Gating du stepper** : l'index Joueurs exige `nextButtonEnabled` (adversaire complet), l'index Récap exige `nextButtonEnabled && buttonEnabled` (adversaire complet **et** 6 joueurs). Le `BackHandler` recule d'une étape (3→2→1) avant de retirer l'équipe / quitter. **Retour arrière = reset de l'étape rejointe** (`ui-compose.md`, section wizard/stepper) : `onStepChange(step)` distingue le sens (`step >= current` → simple changement d'étape ; `step < current` → reset). Le retour à l'Adversaire (1ʳᵉ étape) appelle `resetOpponentSelection()` = **remise à zéro complète** (step=0, `teamSelected=null`, rosters/previews vidés, `teamList = visibleTeams(listOf())` (liste filtrée par la recherche en cours), sélecteur inline replié, **ET line-up remise à zéro** — `playerList` tous `isSelected=false`, `buttonEnabled=false`) — **mutualisé avec `onModeChange`** (≥ 2 appelants, `code-style.md`) ; le retour aux Joueurs appelle `resetPlayerSelection()` (step=1, la line-up : tous les `PlayerSelector.isSelected=false`, `buttonEnabled=false`, **et le tournoi du Récap**). Les deux resets remettent `State.tournament = null`. « Précédent », `BackHandler` et clic stepper passent tous par `onStepChange` → reset automatique. **Saisie conservée** : la chaîne `state` (Room équipes + joueurs) met à jour `_state` sans le reconstruire (`updateAndGet`) : étape, adversaire, tournoi et line-up (`State.selectedPlayerIds`, conservée même si la liste est momentanément vide) survivent à une synchro ou à une reprise de collecte ; un joueur devenu engagé est retiré de la sélection (hors création en cours) avec le toast `addwar_error_player_engaged` (`State.brokenLineUps`) ; au Récap, l'assistant revient à l'étape Joueurs (`step = 1`), les autres joueurs restant sélectionnés. **Relecture des `currentWar`** (`currentWarRefresh`, à la création du VM, par `WarPlayersUseCase.refreshCurrentWars()`) : `users` puis `newAllies` de l'équipe (le nœud allié prime) recopiés en Room ; lecture des membres ou des alliés en échec → Room inchangé ; action locale écrite pendant la lecture → relecture, 3 essais au plus (§ 13, version de line-up). La relecture est annulée (`cancelAndJoin`) avant les écritures de création, pour ne pas écraser les `currentWar` écrits. **Écriture des joueurs** : `updatePlayerCurrentWar` joueur par joueur ; au premier `false`, `releaseCurrentWar` des joueurs déjà écrits (l'échoué est annulé par `updatePlayerCurrentWar` lui-même), toast `addwar_error_offline`, war non créée (ni Room, ni DataStore, ni `currentWars`). Room n'est mis à jour qu'une fois tous les joueurs écrits. **Stabilité sélection adversaire → joueurs** : `commitTeam` repart de `_state.value` (source de vérité unique) avec une **garde d'unicité** (`teamSelected.any { it.id == team.id }` → `return`) → **pas de double ajout du même adversaire** au double-clic rapide ; les opponent ids sont **dérivés** de `rostersSelected`/`teamSelected` (rosterId mkworld, sinon fallback teamId) dans `createWar`. La 3ᵉ étape Récap porte le CTA de lancement (demande utilisateur). `AddWarScreen` étant sur le **graphe racine** (poussé par-dessus le pôle Wars, sans bottombar), aucune marge basse bottombar n'est requise (`ui-bottom-nav.md`).

**AddWar — liste des adversaires.** `AddWarViewModel.visibleTeams(selected)` calcule `teamList` : équipes hors déjà choisies, filtrées par `searchQuery` sur nom et tag d'équipe et de roster, comparés par `String.normalized()` (casse et accents ignorés ; conservé dans le VM, y compris au retour sur l'étape Adversaire : la liste reste filtrée). Liste vide : loader tant que `State.isLoaded` est faux, puis `search_no_result` si la recherche n'est pas vide, `addwar_no_team_available` sinon. Équipe hôte mono-roster (`mkWorldRosters().size <= 1`) retirée de `teams` ; multi-roster : `expandedRosters` exclut tous les rosters mkworld du compte (`ownRosterIds`). Joueurs : `multiRosterEnabled` (relu à chaque émission Room) off → seuls les joueurs du roster hôte (`hostRosterId`) et les alliés (`isAlly`) alimentent `players`/`playerList`/`playerAvatars` ; on → tous. `TeamProfileViewModel` filtre les résultats de `searchAllPlayers` (« Ajouter un allié ») sur les ids de tous les `PlayerEntity` Room (membres et alliés), par id uniquement ; `State.searchStatus` (`SearchStatus`, `searchAllPlayers` `null` = `ERROR`) est rendu par `MKSearchStatus` dans `TeamProfileScreen` (`AddAllySheet`) et `RegistryScreen`. Toast `addwar_error_not_enough_players` émis quand tous les adversaires sont choisis et que moins de 6 joueurs listés sont non engagés (`warnIfNotEnoughPlayers` attend la relecture des `currentWar` et les wars en cours, au plus 5 s au total, puis lit Room ; un `currentWar` orphelin ne compte pas comme engagé). `State.isCreating` masque le contenu au profit d'un `CircularProgressIndicator` pendant la création. Un champ de recherche restauré après la mort du process est réémis au VM (`onSearchTeam` / `onSearch`) par `AddWarScreen`, `AddTrackScreen` et `EditTrackScreen`. `AddTrackScreen` affiche `search_no_result` si `mapList` est vide ; `AddAllySheet` vide le champ et la recherche (`onSearchPlayers("")`) à chaque ouverture, et `TeamProfileViewModel` émet aussi `_onDismiss` sur échec d'ajout d'allié. Rôle illisible (`currentRoleOrNull()` `null`) : l'ajout d'allié (fiche joueur et onglet Équipe, sheet fermé) émet `team_add_ally_error`, la nouvelle saison `team_new_season_error`. Rôle lu mais insuffisant (sous Admin pour l'allié, sheet fermé ; autre que Leader pour la saison) : `team_role_insufficient`. Le champ de recherche d'allié restauré après la mort du process est réémis au VM par `AddAllySheet`. Sur mon équipe (`Routes.ME_ID`) sans équipe en cache, `TeamProfileViewModel.State.noTeam` affiche `team_profile_no_team` à la place du loader.

**Écran « Voir par période » — `screen/warList/period/`.** Bouton **« Voir par période »** (`MKHeaderChip` dans l'appbar de `WarListScreen`, callback `onPeriodView`, **présent sur le pôle Wars seul** — non passé dans la variante `Home/WarList/{userId}`) → route racine `Home/Period/{kind}` (poussée par-dessus le pôle Wars, sans bottombar → pas de marge basse, `ui-bottom-nav.md`). `PeriodViewModel` (`@AssistedInject`, filtre Amicaux/Officiels hérité du pôle Wars via `{kind}` ; **logique mono-consommateur → dans le VM, pas dans `FetchUseCase`**, `architecture.md`) combine `databaseRepository.getWars()` (Flow Room streaming) avec un `MutableStateFlow<Pair<Long,Long>?>` de plage et `_kindFilter` ; une plage `null` est écartée (`filterNotNull`) ; la plage est **semée une seule fois dans `init`** (sans écraser une sélection antérieure) **sur la dernière saison commencée** (plus grand `number` parmi les saisons `start <= now` → `start` .. `min(end?, now)` ; une saison ouverte le jour même, qui débute le lendemain, laisse donc la précédente ; **sans saison** : `start` = plus petit `war.id` (jour de la 1ʳᵉ war), à défaut `now`), ensuite pilotée par `onRangeSelected(dateA, dateB)` (bornes ré-ordonnées `min`/`max`). Filtre : **12p** (`!is24p`), roster hôte, et `war.id` (epoch ms **brut**, pas la string formatée) dans la plage en **jours locaux entiers** : de minuit local du jour « Du » inclus à minuit local du lendemain du jour « Au » exclu (`ZoneId.systemDefault()`) ; le `DatePicker` travaille en minuit UTC, converti à l'aller et au retour. Onglet **Wars** = `WarDetails` → `WarCell` (`ui-components.md`) ; onglet **Joueurs** = agrégats par joueur calculés en **une passe par war via `WarPlayersUseCase.withPlayersList`** (source de vérité score/shocks/présence) : comme dans les stats, **points et wars jouées ne comptent que les wars jouées en entier** (`War.playedWholeWar`) et seuls les joueurs avec au moins une war entière sont listés. `% participation = warsJoined.percentOf(nb wars équipe période)` (`warsJoined` = wars avec au moins une course courue) (dénominateur nul → 0 %), `score moyen = somme points / warsJouées` (`Double`, moyenne PAR WAR, `toCompactString()`), `shocks = Σ shockCount` (wars partielles comprises), tri par `warsPlayed` décroissant. Rendu par `PodiumRow`/`MKPodiumCell` (3 par ligne, médaillon + 4 stats, `ui-components.md`). **`viewmodel.md`** : `state` déclaré avant toute logique (pas de `_state` dans ce VM) ; **`data-repositories.md`** : lectures one-shot en `firstOrNull`, seule la liste des wars est un `Flow`. Avant le premier calcul (`State.isLoaded` faux), l'écran affiche un loader et non l'état vide. Un joueur absent de Room est listé « Joueur inconnu » (`PlayerPeriodStats.player` `null`, id porté par `playerId`). Sélecteurs de dates via `DatePickerDialog` Material3 (pas de composant date maison, `ui-components.md`). Le sélecteur de date reçoit une `Configuration` à la langue des textes affichés (string `app_language`, `en` ou `fr`), fournie par `LocalConfiguration` au dialogue et à son contenu : sur un téléphone dans une autre langue, mois et jours sont en anglais.

**Photos de profil des joueurs (AddWar).** `State.playerAvatars` (`Map<playerId, chemin relatif MKCentral>`) est construite à chaque émission Room depuis `PlayerEntity.avatar`, sans appel réseau (le préfixe `mkcentralUrl` est posé par `MKAsyncImage`) ; les cellules `MKListRow` (étape 2 **et** line-up du Récap) affichent la photo, avec repli sur les initiales (`ui-roster-player.md`).

**Images MKCentral (avatars, logos) — `ui/MKAsyncImage.kt` (`ui-components.md`).** `MKAsyncImage(path, modifier, contentScale, placeholder)` est le point d'entrée unique pour afficher une image MKCentral : `SubcomposeAsyncImage` Coil 3 sur `path.mkcentralUrl`, avec le composable `placeholder` affiché si `path` est null/vide, **pendant le chargement** et **en erreur** (hors ligne) ; le placeholder par défaut est `R.drawable.default_logo`. `MKTeamCrestPlaceholder(size, color, text, fontSize, bordered)` dessine un cercle coloré portant un texte. `MKTeamLogo(team: TeamEntity?, size, modifier)` (le `modifier` s'applique à l'image, pas au placeholder) rend le logo d'équipe via `MKAsyncImage` avec, en placeholder, `MKTeamCrestPlaceholder` (couleur `team.color.toTeamColor()`, tag tronqué à 2 lettres en majuscules, police 8/11/14 selon `size`, sans bordure). Consommateurs : `PlayerMedallion` (placeholder vide, initiales dessous), `MKPodiumCell`, `MKStatCard`, `CurrentWarCell`, `TeamCell`, `WarCell`, `TeamCrest`, `RegistryScreen`.

**Header commun (`BaseScreen`) — appbar + retour + edge-to-edge.** L'en-tête de `BaseScreen` est une **bande pleine largeur** (fond `Colors.appbar` = rgba(48,51,54,.5)), **titre Bungee blanc aligné à gauche** + sous-titre `white66`, **bouton retour** optionnel (`onBack`) à gauche et **action loupe→registre** (`onSearch`) à droite, tous deux rendus par le bouton d'icône `.ic-btn` (carré 32 dp, coins 10 dp, fond `white30`, bordure `whiteBorderSoft`, icône blanche 17 dp ; drawable `ic_arrow_back` créé ; zone tactile de 48 dp autour du carré, les marges de la bande étant réduites en conséquence). **Edge-to-edge** : `MainActivity.enableEdgeToEdge()` étend le contenu derrière les barres système ; le fond de la bande d'appbar (et le dégradé) **couvre la zone status bar jusqu'au bord haut physique**, tandis que le CONTENU de la bande (titre/boutons) est repoussé sous la status bar via un top padding = `WindowInsets.statusBars` (les écrans sans titre compensent eux-mêmes l'inset). La bottombar du pôle (`NavigationBar` Material3) gère seule l'inset `navigationBars`. `BaseScreen` prend donc un nouveau paramètre `onBack: (() -> Unit)?`. **Tous les écrans poussés** du graphe racine le câblent (MapDetail, OpponentDetail, StatsFull en fiche, Player/TeamProfile, WarDetails, TrackDetails, CurrentWar/Actions, EditTrack, EditTab, Debug, Registry, Stats, AddWar/AddTrack). Pour les wizards (`AddWar`/`AddTrack`), le bouton retour de l'appbar partage **le même** `handleBack` étape-conscient que le `BackHandler` système. Dans `AddTrack`, à l'étape Positions avec au moins une position saisie, `handleBack` appelle `AddTrackViewModel.onUndoLastPosition()` (annulation unitaire dans l'ordre inverse de saisie, appuyée sur la liste privée `positions`) au lieu de reculer d'étape ; le bouton « Précédent » de l'étape passe toujours par `onStepChange` (reset de la line-up). Cas onglet (`ui-bottom-nav.md`) : `StatsFullScreen` n'affiche le retour d'appbar **qu'en fiche poussée** (`showTabs=false`) ; en onglet du pôle Stats, pas de retour d'appbar. Les racines de pôle (`WelcomeScreen`, `WarListScreen`, `ProfileScreen`, `StatsRankingScreen`, `StatsFullScreen` en onglet) n'ont **pas** de retour d'appbar.

**Fiche joueur — émission en deux temps.** La source de `PlayerProfileViewModel` combine le joueur affiché, `mkcTeam`, `getPlayers()` et `multiRosterEnabled` (une synchro écran ouvert met à jour rôle et multi-roster ; `conflate()` évite d'empiler les lectures de rôle), puis un `transform` émet deux fois : (1) le joueur et les données locales (statut d'allié, équipe, réglages, date de synchro) ; (2) après les lectures RTDB (`getRole`, puis `currentRole()`), les seuls champs `role`, `isManager`, `buttonVisible` et `adminButtonLabel`, pour conserver un réglage changé entre-temps. Sur sa propre fiche, `currentRole()` n'est pas appelé (aucun bouton réservé à un rôle). Un rôle basculé pendant ces lectures (compteur `roleSwitches`) n'est pas écrasé par la valeur lue. La fiche ne dépend donc pas du rôle pour s'afficher ; celle d'un autre joueur attend MKCentral (`getPlayer`). La source se relance aussi après « Rafraîchir les données » (`_retry`) : rôle, équipe et multi-roster sont relus même si le joueur n'a pas changé. `onSwitchRole` ignore un second appui tant que la bascule précédente n'est pas finie, calcule le nouveau rôle depuis le rôle affiché au clic et affiche un loader (`dialogTitle = role_loading`). La bascule de rôle prend l'identité en Room, à défaut sur la fiche (membre arrivé depuis la dernière synchro ; Room n'est alors pas écrit).

**Photos de profil des joueurs — médaillon partagé + `PlayerEntity.avatar`.** Un composant **unique** `ui/cells/PlayerMedallion.kt` (`ui-components.md`) rend le médaillon joueur : pastille circulaire colorée portant les initiales, **surmontée de la photo** (`MKAsyncImage`, placeholder vide) si un chemin d'avatar est fourni. La photo étant dessinée **au-dessus** de la couche d'initiales, celles-ci servent de fallback **naturel** pendant le chargement asynchrone **et** en cas d'échec/absence (Coil ne dessine rien tant qu'il n'a pas chargé, ni en erreur → les initiales transparaissent). `MKAsyncImage` préfixe les chemins **relatifs** via `String.mkcentralUrl` (`extension/StringExtension.kt`, laisse passer les URL absolues). Il remplace toutes les pastilles d'initiales dupliquées : `MKPodiumCell` (podiums Stats + Classements), `MKListRow` (et ses appelants : membres/alliés du Profil, AddWar, CurrentWar/Actions), contributeurs de `StatsFullScreen` et son en-tête pour un joueur (`StatHeaderCard`), pilotes (`MapDetail`/`MapPilotsRanking`), joueurs des Classements, `ProfilePersonCard`. Côté données, **`PlayerEntity` porte un champ `avatar: String?`** (chemin relatif MKCentral) (perte locale acceptée à chaque montée de schéma, re-synchro, § 10). **Peuplement (endpoints, vérifié sur l'API live)** : ni l'endpoint **liste** (`registry/teams?…`) ni l'endpoint **détail** d'équipe (`registry/teams/{id}` → `MKCTeamPlayer`) ne portent l'avatar des membres de roster (les `players` du détail n'ont ni `user_settings` ni `avatar` ; le champ `discord` y est `null`). **Seul** `registry/players/{id}` (`MKCPlayer.userSettings.avatar`) le fournit → `fetchTeam` lit les membres en une seule fois (`getMembers`), puis résout l'avatar **par membre, de façon SÉQUENTIELLE** (`getPlayer`), et **pas en rafale parallèle** : une rafale de `getPlayer` simultanés se fait **throttler** par MKCentral (réponses `successResponse == null` **sans exception**). Les membres sans avatar en cache passent d'abord et l'ensemble est borné à 8 s ; un appel en échec ou non tenté **garde l'avatar en cache** (initiales à défaut). Les **alliés** (fetchés en `MKCPlayer` dans `fetchAllies`) récupèrent aussi le leur. `TeamProfileViewModel` résout en plus, à l'affichage, les avatars absents de Room (§ pôle Profil).

`HomeScreen` contient son **propre** `NavHost` à 5 pôles (`BottomNavItem` : WELCOME, WARS, STATS, RANKINGS, PROFILE → routes `Home/Welcome`, `Home/WarList`, `Home/Stats`, `Home/Rankings`, `Home/Profile`) avec `saveState`/`restoreState`. En vue Équipe, le « Voir tout » de l'Accueil ouvre le pôle Wars comme la barre du bas (`openPole` : `popUpTo` avec `saveState`, `launchSingleTop`, `restoreState`), qui reprend comme les autres pôles le filtre Amicaux / Officiels commun. Le `Scaffold` ne propage pas son `innerPadding` : les contenus scrollables de pôle (`WelcomeScreen`, `StatsFullScreen` en `showTabs`, `StatsRankingScreen`, `PlayerProfileContent` / `TeamProfileContent`) (dont `WarListScreen`, via `contentPadding`) réservent la constante partagée **`BottomBarInset`** (`ui/Resources.kt`, 90 dp) ; les écrans du graphe racine (fiches circuit/adversaire et leurs classements) n'ont pas de marge basse. Le pôle **Stats** héberge `StatsFullScreen` (écran riche à onglets Individuelles/Équipe pour le joueur courant, `showTabs = true`, cf. §Stats ci-dessous) ; le pôle **Classements** héberge directement `StatsRankingScreen` (écran unique à sous-onglets Joueurs/Adversaires/Circuits). Le pôle Profil héberge `ProfileScreen` : **profil unique à onglets fusionnés Joueur / Équipe**, réutilisant `PlayerProfileContent` (de `PlayerProfileScreen`) et `TeamProfileContent` (de `TeamProfileScreen`) — mêmes composables `ColumnScope` que les fiches autonomes du graphe racine, un seul exemplaire (`ui-components.md`). Un `MKSegmentedSelector` bascule l'onglet en état interne (`rememberSaveable`, sans re-navigation, `ui-compose.md`) ; le sheet « Ajouter un allié » y est hébergé ; il n'est atteignable que depuis ce pôle (la route `Team/Profile/{id}` reçoit un id d'équipe, jamais `me`, et reste en lecture seule). Le style est porté par des composants profil mutualisés dans **`ui/cells/ProfileCells.kt`** (`ProfilePersonCard` = carte identité centrée ; `ProfileInfoCard` = grille 2 colonnes clé/valeur ; `ProfileMemberRow` = ligne `lrow` avec **photo MKCentral** ou initiales + pastille de rôle + chevron ; `ProfileSettingRow` = ligne `setrow` **icône `.si` + titre/sous-titre/toggle** ; `RolePill`/`MkcBadge`), sur les cartes translucides existantes (`StatCard`/`Eyebrow` de `ui/stats/`). Sous-onglets Membres / Alliés = `MKSegmentedSelector` (style pill). Couleur `Colors.gold` (pastille de rôle Leader) ; drawables vectoriels `ic_chevron_right`, `ic_refresh`, `ic_bell`, `ic_cog`, `ic_logout` (icônes des lignes Réglages). **Rôles & avatars réels des membres** calculés par `TeamProfileViewModel` (`State.members: List<MemberInfo>`, chaque membre portant son `rosterId`/`rosterName`) : rôle = valeur du nœud Firebase `users` (`getMembers`, Leader=2/Admin=1/Membre=0 ; repli MKCentral leader/manager pour une équipe publique), avatar = `PlayerEntity.avatar` (Room) pour mon équipe, `MKCentralRepository.getAvatars(playerIds)` (appels en séquence) pour les avatars absents de Room et pour une équipe publique. **Mon équipe suivie en continu** : la source combine `dataStoreRepository.mkcTeam` et l'ensemble sans ordre des triplets (id, rôle, rosterId) de `getPlayers()` (`distinctUntilChanged`) : une synchro, une bascule de rôle ou un allié ajouté relancent l'émission. Une équipe publique est lue une fois (`getTeam`). **Affichage progressif** (`transformLatest`) : mon équipe est émise d'abord depuis DataStore et Room (membres, rôles, avatars, alliés), puis avec les rôles RTDB (ceux de Room restent si la lecture est vide) et les boutons, puis avec les avatars manquants ; une équipe publique est émise avec les initiales, puis avec tous les avatars en une fois. **Échec MKCentral** (`getTeam` d'une équipe publique, `getPlayer` de la fiche d'un autre joueur) : `State.loadError` affiche `MKLoadError`, `onRetry()` relance le chargement. **Membres regroupés par roster** si l'équipe a **≥ 2 rosters** mkworld (un en-tête `Eyebrow` par roster via le helper `LazyListScope.memberRows`), sinon liste plate. Les boutons « Ajouter un allié » (onglet Équipe du pôle) et « Ajouter en tant qu'allié »/« Changer le rôle » (fiche joueur) sont en **largeur intrinsèque, centrés** (via un `Row` centré — solution d'attente avant le ticket UI boutons). Dates de création/inscription affichées **complètes** (`dd/MM/yyyy` / `dd MMMM yyyy`). Le contenu scrollable réserve `BottomBarInset` pour la bottombar (`.claude/rules/ui-bottom-nav.md`). **Aucun CTA vers le pôle Stats** ni « Voir nos confrontations » dans le Profil (décisions utilisateur). Ses actions déconnexion/debug et le clic sur un membre remontent au graphe racine via callbacks (`onDisconnect`, `onDebug`, `onPlayerProfile` → `Player/Profile/{id}`). L'**Annuaire** (`RegistryScreen`) n'est pas un pôle : il est ouvert via une **icône recherche** de `BaseScreen` (paramètre optionnel `onSearch`), présente sur Accueil et Classements, et navigue vers la route racine `Home/Registry`. Le bouton système ← revient à l'écran d'origine (fiche ouverte depuis Classements → retour Classements) car les fiches profils/détails sont poussées sur le graphe racine par-dessus le pôle courant. Au niveau des pôles eux-mêmes, le `BackHandler` de `HomeScreen` applique le pattern bottom-nav standard : ← depuis un pôle autre qu'Accueil ramène au **pôle Accueil** ; ← depuis Accueil **quitte** l'app. Le pôle Profil (`ProfileScreen`, dont le sheet `MKBottomSheet` gère le `BackHandler`) reçoit la même navigation « retour Accueil » en `onBack`. (Cf. rule `.claude/rules/ui-bottom-nav.md`.)

---

## 6. Modèle de données : les couches

Un même domaine est représenté **dans plusieurs couches** ; les conversions se font par constructeurs dédiés. Ne pas les confondre.

| Couche | Localisation | Rôle | Sérialisation |
|---|---|---|---|
| **Firebase** | `model/firebase/` | Source de vérité (RTDB) & objet métier en mémoire | lecture typée `DataSnapshot.getValue` |
| **DataStore** | `serializers/WarProtoMapper.kt` | `War` ↔ `WarProto` (war « en cours » sur disque) | Protobuf (`*.pb`) |
| **Présentation** | `model/local/` (`WarDetails`, `Stats`, `TrackStats`…) | Calculs & affichage | — (dérivé) |
| **Sélection** | `model/selectors/` (`PlayerSelector`, `PenaltySelector`) | Élément de liste et son état coché | — |
| **Room** | `database/entities/` | Cache local des historiques | colonnes + TypeConverters Moshi |
| **Réseau** | `model/network/` | DTO MKCentral, Discord & HLorenzi (`model/network/lorenzi/`) | Moshi (`@Json`), sauf `TokenResponse` (lu à la main) |

### Carte simplifiée des modèles

```
NETWORK (DTO Moshi)            LOCAL / app                  FIREBASE (RTDB · vérité)
model/network/                 model/local/                 model/firebase/

[MKCentral]
  MKCTeam ───────────┐
   └ MKCTeamRoster   ├── conv ──► TeamEntity (Room)
      └ MKCTeamPlayer┘
  MKCPlayer ───────────── conv ──► PlayerEntity (Room) ── conv ──► User
   ├ MKCPlayerRoster                                                ▲
   ├ MKCDiscordInfo              MKCPlayer ───────── conv ──────────┘
   ├ MKCFriendCode
   └ MKCUserSettings
  (MKCTeam et MKCPlayer portent leur .proto, pas MKCTournament(List),
   MKCPlayerResponse ni MKCTeamResponse ; pas de classe intermédiaire)

[Discord / OAuth]  DiscordUser · TokenResponse        (aucun miroir local)

[War — cœur]
  War ◄── WarProtoMapper ──► WarProto (.pb)   ← war « en cours »
   ├ WarTrack
   │  ├ WarPosition
   │  └ Shock          War ── wrap ──► WarDetails ──► WarStats ──► Stats
   ├ WarScore          Stats ──► RankedWarScore   (classements — jamais persisté)
   └ WarPenalty        War ── conv ──► WarEntity (Room · historique)

[Saison — #30]
  Season ───── conv ────► SeasonEntity (Room · cache)   ← source RTDB seasons/{teamId}
   (number, start, end?)   (PK composite teamId+number)
```

### Chaînes de conversion

- **War** : `Firebase JSON ──parse──► War` ↔ `WarProto` via `WarProtoMapper` (war en cours uniquement) ; `War ──► WarEntity` (Room, via TypeConverters) ; `War ──wrap──► WarDetails` (scores calculés).
- **Joueur** : `MKCPlayer`/`MKCTeamPlayer ──► PlayerEntity` (Room) ; `MKCPlayer`/`PlayerEntity ──► User` (Firebase).
- **Équipe** : `MKCTeam ──► TeamEntity` (Room). Le filtre des rosters Mario Kart World est centralisé : `MKWORLD_GAME` (`"mkworld"`), `MKCTeam.mkWorldRosters()` (`extension/MKCTeamExtension.kt`), `MKCPlayer.mkWorldRosters()` / `mkWorldRoster()` (`extension/MKCPlayerExtension.kt`).
- **Saison** : `DataSnapshot ──toSeason()──► Season ──► SeasonEntity` (Room, PK composite `teamId+number`), via le constructeur dédié `SeasonEntity(teamId, season)` ; les lecteurs du cache consomment directement `SeasonEntity`. `Season` est `@Parcelize`. Pas de couche DataStore (la saison n'a pas d'état « en cours » local type war).

Les modèles firebase sont lus par désérialisation typée (`getValue`) : champs `var` avec valeurs par défaut (§ 11). Les modèles transportés par la navigation, `Shock` et `WarScore` compris, sont `Parcelable` (aucun `Serializable`). La conversion vers/depuis Protobuf est centralisée dans `serializers/WarProtoMapper` (`toProto(War)` / `fromProto(WarProto)`, sous-modèles inclus) ; `playerHostId` n'existe pas dans le proto (toujours `0L` au retour) et un `tournamentId` vide vaut `null`. Les DTO `MKCPlayer`/`MKCTeam` portent quant à eux leur sérialisation Protobuf **en interne** (getter `proto` + `constructor(proto…)`, via les `serializers/`).

### Identité MKCentral : équipe, roster, joueur

Distinction structurante (source de confusion fréquente) :

| Modèle | Identifiant | Représente |
|---|---|---|
| `MKCTeam` | `id` = **teamId** | L'**équipe entière**, qui peut regrouper plusieurs rosters |
| `MKCTeamRoster` | `id` = **rosterId** | Un **roster** d'une équipe (vue « équipe »), filtrable par `game` |
| `MKCPlayerRoster` | `rosterID`, `teamID` | Le même roster vu **côté joueur** (proto `MKCRosterProto`) |
| `MKCTeamPlayer` | `playerId` | Un joueur listé dans un roster |

- Un roster MK World se filtre via `mkWorldRosters()` / `mkWorldRoster()` (`MKWORLD_GAME`), jamais par littéral `"mkworld"`.
- Dans l'app, **les joueurs sont rattachés à leur `teamId`** (consultation de tous les rosters), tandis que **les wars sont rattachées au `rosterId`** (hôte comme adversaire) pour différencier les rosters d'une équipe en multi-roster.
- **Création de war** : hôte et adversaires sont enregistrés par leur `rosterId` (hôte : `PlayerEntity.rosterId` mkworld). Le choix du roster adverse (`AddWarViewModel.onTeamSelected` / `onRosterSelected`, `commitTeam`) est décrit avec l'assistant de création, [§ 5](#graphe-rootscreenkt).
- **Résolution `rosterId → équipe/roster`** (affichage & stats adverses) : `War.teamOpponent` contient des `rosterId`, alors que `TeamEntity` reste **clé par teamId**. Pour éviter toute restructuration de la table équipes / de la chaîne de fetch, `TeamEntity` porte une colonne **`rosters: List<RosterInfo>`** (`RosterInfoConverter` Moshi) = métadonnées `{id, nom, tag}` des rosters mkworld de l'équipe, renseignée par `TeamEntity(MKCTeam)` (les rosters sont déjà dans la réponse liste `getTeams`, **aucun appel réseau supplémentaire**). `FetchUseCase.fetchTeams()` **ne persiste pas** une équipe sans roster mkworld (`rosters` vide) — sauf l'équipe spéciale « 6v6 Squad », conservée volontairement hors filtre. Deux mécanismes distincts en découlent :
  - **Affichage (nom/tag du roster, avatar de l'équipe)** : `databaseRepository.getTeam(id)` (`List<TeamEntity>.findTeam`) matche d'abord par teamId (clé primaire), à défaut par l'équipe dont l'un des `rosters` porte l'`id` → on remonte l'équipe parente. `List<TeamEntity>.opponentTeam` cherche l'inverse : le **roster d'abord**, `findTeam` en repli (un rosterId peut être aussi l'id d'une autre équipe). Les deux sont dans `extension/ListExtension.kt` ; `findTeam` est partagée avec `DiagnosticRepository`, qui lit les équipes une seule fois par diagnostic. `DatabaseRepository.opponentTeam(rosterId)` (un roster) et `opponentTeams(war)` (= `teamOpponent.map(opponentTeam)`) **remplacent alors nom/tag par ceux du roster** (avatar/couleur de l'équipe conservés) **en gardant le rosterId comme `TeamEntity.id`** (indispensable pour apparier adversaire ↔ score/pénalité à l'affichage). Côté **hôte**, l'affichage passe par `MKCTeam?.hostDisplayTeam` (§ 3 : avatar équipe, nom/tag roster, repli « Équipe inconnue »). **Résolution non destructive** : si `getTeam(id)` renvoie `null` (équipe/roster disparu du cache), `opponentTeams` ne **supprime pas** l'adversaire (pas de `mapNotNull`) : il retombe sur la fabrique unique `TeamEntity.unknown(id, name)` (`database/entities/TeamEntity.kt` : `name` = chaîne localisée `unknown_team` (« Équipe inconnue »), lue par `DatabaseRepository.unknownTeamName` et passée aussi à `withFullTeamStats` / `hostDisplayTeam`, `tag = "???"`, `logo = null`, partagée avec `OpponentDetailViewModel` et `MapDetailViewModel`) conservant l'id, pour ne jamais faire disparaître l'adversaire (nom + logo absents). Principe général : cf. rule `.claude/rules/ui-roster-player.md`.
  - **Classement adverse — un item par id d'opposant** (`StatsRankingViewModel` / `StatsFullViewModel` → `withFullTeamStats`) : chaque id présent dans `teamOpponent` des wars donne un `OpponentRanking`, résolu par `opponentTeam` (rosterId → nom/tag du roster et avatar de l'équipe ; ancien id d'équipe → équipe ; « 6v6 Squad » ; id inconnu → « Équipe inconnue »). Un autre roster de sa propre équipe affronté y figure aussi. Ni les rosters d'une même équipe ni un ancien id d'équipe et le roster de cette équipe ne sont fusionnés (deux lignes). Bilan et classements concordent. Aucune normalisation préalable n'est appliquée.
  - **Détail d'un adversaire** (`OpponentDetailViewModel`, `StatsType.OpponentStats`) : le classement fournit l'id d'opposant ; les wars sont filtrées **directement** par cet id (`teamId in teamOpponent`, sans `War.hasTeam` : les wars dont l'id est l'hôte n'en font pas partie), **sans** normalisation rosterId→teamId (sinon les rosters seraient re-fusionnés). L'en-tête du détail affiche le nom/tag résolu (avatar de l'équipe).
- ⚠️ **Limite** : les wars historiques contre une équipe **multi-rosters** portent un `teamId` (roster joué à l'époque inconnu) et forment une ligne distincte des rosters. Un id dont l'équipe n'est pas en cache local est affiché « Équipe inconnue ».
  - **Diagnostic des adversaires « Équipe inconnue »** : action **manuelle non destructive** de l'écran Debug (« Diagnostiquer les adversaires inconnus » → `DebugViewModel.onDiagnoseUnknownOpponents()` → `DiagnosticRepository.diagnoseUnknownOpponents()`). Toute la logique de diagnostic debug (adversaires + joueurs manquants) vit dans `repository/DiagnosticRepository.kt` — interface + module `@Binds @Singleton` injectant Firebase/MKCentral/Room/DataStore — et **non** dans `FetchUseCase`, car consommée par le **seul** `DebugViewModel` (cf. rule `.claude/rules/architecture.md`). Il liste les wars dont un id de `War.teamOpponent` ne se résout à **aucune** `TeamEntity` locale (`findTeam`, même échec que `DatabaseRepository.opponentTeams`), puis tenter pour chaque id une résolution MKCentral dédiée. Le diagnostic réutilise l'**unique endpoint liste** `MKCentralApi.getTeams(page)` = `registry/teams?game=mkworld&mode=150cc&is_historical=false&is_active=true&min_player_count=6` — le **même** que la synchro registre, **miroir du filtre par défaut du site MKCentral « Équipes actives avec plus de 6 joueurs »**. Une lecture des wars en échec, ou l'absence d'équipe (ou de roster mkworld) en cache, renvoie `null` : le toast signale l'échec et la liste affichée est conservée (même règle pour les joueurs manquants et l'aperçu des wars officielles). Sans adversaire à résoudre, aucune équipe n'est chargée ; sinon il charge **une seule fois** la liste des équipes mkworld actives, non historiques et à effectif ≥ 6 (toutes pages, via `fetchAllMkworldTeams`), réutilisée en mémoire pour résoudre chaque id distinct (pas de balayage réseau par id). **Domaine exclusivement mkworld** (cf. rule `.claude/rules/data-mkworld-only.md`) : aucun accès mk8dx. **Conséquence assumée** : les équipes dissoutes/historiques/à faible effectif ne sont **pas** candidates — seules les équipes actives mkworld ≥ 6 joueurs (celles visibles sur le site) le sont ; les cas hors périmètre passent par l'**override manuel** ou la suppression. **Résolution en deux temps** : (1) l'id brut est résolu en une **équipe source** mkworld (`rawId == roster.id` ou `== teamId`) ; (2) à partir du **nom/tag** de cette source, on cherche des **candidats mkworld** : les équipes mkworld (ayant au moins un `roster.game == "mkworld"`) dont le `tag` **ou** le `name` matche en sous-chaîne insensible à la casse **dans les deux sens** (même style que `AddWarViewModel.onSearchTeam` ; le tag est le signal le plus fiable, le nom en complément). L'adversaire ayant souvent **recréé une équipe mkworld** avec un nom/tag proche, ce rebond retrouve la cible réattribuable. Résultat par id : `Found(teamId, teamName, teamTag, mkworldCandidates)` où chaque `MkworldCandidate` porte ses `rosters` mkworld (`CandidateRoster{rosterId, name, tag}`) — 0, 1 ou plusieurs, **jamais choisi automatiquement** ; `NotFound` (id source introuvable dans la liste mkworld actives 6+ — équipe dissoute/historique/à faible effectif, ou d'origine mk8dx pure, non couverte par l'override → à traiter par override ou suppression) ; `Error` (réseau). **Override manuel expert prioritaire** : une table `DiagnosticRepository.opponentOverrides: Map<rawId, teamId cible>` (correspondances relevées à la main dans les données historiques de l'équipe) **prend le pas** sur l'heuristique nom/tag ; si `rawId` y figure, l'équipe cible est cherchée par son `teamId` dans `mkworldTeams` et **tous ses rosters mkworld** sont listés comme candidats (toujours sans choix automatique). Si le teamId cible est absent de la liste (équipe hors périmètre actives 6+), on retombe proprement sur l'heuristique. Modèle : `model/local/UnknownOpponentDiagnostic.kt`. **Aucune écriture** : produit uniquement le rapport d'arbitrage affiché dans `DebugScreen` (`UnknownOpponentCell` : liste des candidats + un bouton « Réattribuer » **par roster mkworld candidat**).
    - **Réattribution** — `DiagnosticRepository.reattributeOpponent(hostRosterId, warId, rawId, newId)` remplace `rawId` par `newId` (= le **rosterId** d'un roster mkworld candidat choisi par l'humain) dans `War.teamOpponent`, `penalties[].teamId` et `scores[].teamId` (`FirebaseRepository.replaceWarTeamIds` : écriture des seuls champs concernés, à partir du nœud brut, les éléments illisibles restant tels quels), **uniquement si `getTeam(newId) != null`** (`ui-roster-player.md` — ne jamais écrire un id non résolvable). Renvoie `false` si l'id est irrésoluble, la war illisible ou l'écriture échouée (toast d'échec). Un candidat mkworld **actif** est normalement déjà dans le cache local → la réattribution aboutit. ⚠️ **Limite** : un candidat mkworld absent du cache local (roster mkworld non synchronisé) est **listé quand même** (informatif), mais la réattribution vers son id **s'abstient** proprement (`getTeam == null`). Rendre durablement résolvable un adversaire dont aucun candidat n'est en cache demanderait de persister ces équipes hors du filtre de synchro — décision produit non prise.
    - **Suppression** — `DiagnosticRepository.deleteWar(hostRosterId, warId)` → `FirebaseRepository.deleteWar(teamId, warId)` retire la war du nœud `wars/{hostRosterId}/{warId}` et renvoie le résultat de l'écriture (toast d'échec sur `false`). La marque `pendingWars` de la war est d'abord retirée (`markWarsSent`), sans condition : la suppression peut partir après le délai d'attente, et la war ne doit pas être renvoyée ; `pendingWarEnds` reste (fin à rejouer). Déclenchée après **confirmation** (`MKDialog`) dans l'écran. Stats réhydratées au prochain fetch / `InitStatsWorker`. `currentWars` non concerné.
  - **Réparation des wars réattribuées (ids orphelins)** : action **manuelle** de l'écran Debug (« Réparer les wars réattribuées » → `DebugViewModel.onRepairOrphanIds()` → `DiagnosticRepository.repairOrphanTeamIds()`), écrite dès l'appui, sans aperçu ni confirmation. Un `teamId` de `penalties` ou de `scores` est **orphelin** quand il n'est ni `teamHost` ni dans `teamOpponent`. La cible est l'adversaire unique (12p) ou, en 24p, l'unique adversaire sans entrée quand il n'y a qu'un orphelin. La war n'est **pas modifiée** (« à vérifier ») sans cible sûre, si un orphelin est un id de notre équipe (`MKCTeam.id` ou un de ses rosters mkworld) ou si la cible ne se résout pas dans les équipes locales (`findTeam`). **Tous** les rosters hôtes sont lus avant la première écriture ; une lecture en échec (ou équipe sans roster mkworld) renvoie `null`, sans rien écrire. Les écritures (`replaceWarTeamIds` war par war, puis upsert Room `writeWars` des seules wars écrites) sont sous `NonCancellable`. Bilan `OrphanIdsReport{repaired, failed, ambiguous}` (`model/local/OrphanIdsReport.kt`) : les wars à vérifier sont listées sous le bouton (date et id).
  - **Diagnostic des joueurs manquants** (miroir du diagnostic adversaires) : action **manuelle non destructive** de l'écran Debug (« Diagnostiquer les joueurs manquants » → `DebugViewModel.onDiagnoseMissingPlayers()` → `DiagnosticRepository.diagnoseMissingPlayers()`). Collecte les `playerId` de toutes les wars des rosters hôtes (`war.tracks.flatMap { it.positions }.map { it.playerId }`), retient ceux absents du cache local (`databaseRepository.getPlayer(id).firstOrNull() == null` — membres + alliés), dédoublonne, compte les wars par joueur, puis résout nom/pays via `mkCentralDataSource.getPlayer(id)` (un appel par id distinct ; id non résolu → `MissingPlayer(name = "Joueur inconnu", country = "")`, entrée conservée). Une lecture des wars en échec renvoie `null` (toast d'échec, liste affichée conservée). Modèle : `model/local/MissingPlayer.kt` (`MissingPlayer{playerId, name, country, warCount}`). Rendu `DebugScreen` (`MissingPlayerCell`, clé `playerId`) : nom, pays, nb de wars + bouton **« Ajouter en tant qu'allié »**. `DiagnosticRepository.addMissingPlayerAsAlly(playerId)` charge la fiche MKCentral puis délègue à `AllyRepository.addAlly` (§ 11 : `newAllies/{teamId}/{userId}`, puis Room en allié seulement si l'écriture a réussi) et renvoie `false` si la fiche ou l'écriture échoue (toast d'échec). Le VM re-diagnostique après ajout pour retirer le joueur de la liste. **Aucune** suppression/écriture de war.
  - **Migration rétroactive des wars officielles** : action **manuelle en deux temps** de l'écran Debug (« Migrer les wars officielles »), pour rattacher à un tournoi les wars créées sans `tournamentId` (il n'est fixé qu'à la création). **Aperçu (dry-run)** : `DebugViewModel.onPreviewOfficialWars()` → `DiagnosticRepository.findOfficialWarCandidates()` lit `getWars(rosterId)` de chaque roster mkworld de l'équipe courante (`MKCTeam.mkWorldRosters()`, `extension/MKCTeamExtension.kt`) et retient les wars **sans** `tournamentId` dont la création (`War.id` = epoch ms → `Instant.ofEpochMilli(id).atZone(Europe/Paris)`, DST incluse) tombe à une **date du calendrier** inliné (`Map<LocalDate, Tournament>` : Atlas League S1/S2/S3, EuroLeague S1, MKCentral Frontier, Low Div Cup S18) **à partir de 19h30** (aucun match officiel avant 20h). Modèle `model/local/OfficialWarCandidate.kt` (`hostRosterId`, `war` Firebase brute, `tournament`, `createdAt` Paris, `opponents` via `opponentTeam` sur les équipes lues une fois — nom/tag du roster, dégradé « Équipe inconnue », `ui-roster-player.md`). Une lecture des wars en échec renvoie `null` : aucun aperçu, toast d'échec. Rendu : récapitulatif par tournoi des wars cochées, liste groupée par date (`MKListRow` + `TournamentBadge` + `MKListRowCheck`, clés `"official-<warId>"` pour ne pas heurter les clés `warId` du diagnostic adversaires) ; chaque ligne se **décoche** (`OfficialWarsState.excludedWarIds`) pour écarter une war d'entraînement. **Confirmation** : `onConfirmOfficialWars()` → `migrateOfficialWars(candidates cochées)` **relit** les wars Firebase (le `copy(tournamentId = Tournament.name)` porte sur la war Firebase fraîche, aucun autre champ modifié), n'écrit que celles encore sans tournoi (**idempotent**), séquentiellement et sous `NonCancellable`, le seul champ `tournamentId` (`writeWarTournament`), puis **met à jour Room par upsert seul** (`writeWars` des wars lues, sans purge : le cache d'un roster illisible reste intact — `data-repositories.md`, sans passer par `FetchUseCase.fetchWars`). Toast récapitulatif (nb par tournoi) ; « Annuler » vide l'aperçu. Le `tournamentId` ne porte que le tournoi, pas la saison. Si des écritures échouent, un second toast `debug_toast_wars_not_migrated` en donne le nombre.

### Nom de joueur : affichage du premier pseudo (surcharge non destructive)

MKCentral peut concaténer **plusieurs pseudonymes** d'un joueur dans l'unique champ `name` (`MKCPlayer.name`/`MKCTeamPlayer.name`, persistés dans `PlayerEntity.name` et `User.name`), séparés par des **slashs** (`"A / B / C"`). À l'affichage, on ne montre que le **premier** pseudo via l'extension `String.displayName` (`extension/StringExtension.kt`) : premier segment non vide, sans espaces autour, si un `/` est présent (un pseudo commençant par « / » affiche le segment suivant ; sans aucun segment non vide, la chaîne brute), sinon la chaîne inchangée.

- **Surcharge d'affichage uniquement** (non destructive) : la donnée brute reste stockée telle quelle en Room/DataStore/Firebase — aucune normalisation au fetch/écriture. L'extension est appliquée **à tous les sites d'affichage du nom de joueur** (`PlayerCell` (drapeau et pseudo), line-up `CurrentWarScreen`, podiums/classements `MKPodiumCell` via les `toPodiumEntry` de `StatsRankingScreen`/`OpponentDetailScreen`/`MapDetailScreen`/`PeriodScreen`, fiche joueur `PlayerProfileScreen`, membres/alliés `TeamProfileScreen`, sélection de line-up `AddWarScreen`/`CurrentWarActionsScreen`, cartes course `AddTrackScreen`/`EditTrackScreen`/`TrackDetailsScreen`, `StatsFullScreen`, salutation `WelcomeScreen`, et le tab PDF via `PlayerScoreForTab`).
- **Cohérence intra-listing** (`ui-roster-player.md`) : appliquée à **tous** les joueurs d'un même listing, sans cas particulier (y compris le joueur courant).
- N'est **pas** appliquée aux noms d'**équipe/roster** (qui peuvent légitimement contenir un `/`) ni au nom saisi à l'onboarding (`Signup`, écriture de `User.name` brute — pas de format MKCentral concaténé). L'écran Debug affiche volontairement le nom brut (diagnostic).

### `WarScore` et `RankedWarScore`

Deux classes aux noms distincts :
- `model/firebase/WarScore(teamId, score)` — score d'une équipe en mode 24p (source de vérité) ;
- `model/local/Stats.kt → RankedWarScore(war: WarDetails, score: Int)` — score associé à une war pour les **classements** (présentation).

Elles ne sont **pas** interchangeables : vérifier l'`import` lors de toute manipulation de scores.

---

## 7. Le domaine « War » en détail

### Structure

```kotlin
data class War(
    var id: Long,                  // = timestamp de création (Date(id) donne la date)
    var teamHost: String,          // rosterId de l'équipe hôte
    var teamOpponent: List<String>,// 1 adversaire (12p) ou 3 (24p)
    var tracks: List<WarTrack>,
    var penalties: List<WarPenalty>,
    var scores: List<WarScore>,    // 24p : saisie manuelle ; l'hôte est écrit aussi en 12p
    var playerHostId: Long = 0L,   // créateur (currentWars uniquement)
    var tournamentId: String? = null // Tournament.name ; null = amical
)
data class WarTrack(var id: Long, var index: List<String>, var positions: List<WarPosition>, var shocks: List<Shock>? = null)
data class WarPosition(var id: Long, var playerId: String, var position: Int)
data class WarPenalty(var teamId: String, var amount: Int)   // amount ∈ {10,15,20}
data class WarScore(var teamId: String, var score: Int)
data class Shock(var playerId: String, var count: Int)
```

> Les modèles « source de vérité » ont des champs `var` avec valeurs par défaut (exigés par la désérialisation Firebase, § 11) ; les modifications passent par `copy`.

**`Shock`** : représente l'objet **éclair** récupéré en jeu (item stratégiquement décisif en Mario Kart). Le compteur (`count` par joueur sur une course) sert uniquement à produire des statistiques dédiées — il **n'entre pas** dans le calcul du score d'une course ou d'une war.

**Détermination du mode** : `War.is24p` (`extension/WarExtension.kt`) et `WarEntity.is24p` (`extension/WarEntityExtension.kt`) = `teamOpponent.size > 1`. Aucune autre source de vérité — le nombre d'adversaires définit le format partout.

**`WarTrack.index`** : liste d'indices de circuit (`String` → ordinal de l'enum `Maps`). Un seul élément = course « classique » 3 tours ; deux éléments = combo avec **intermission** (mode 24p). `Maps.entries[index.toInt()]` reconstitue le circuit.

**Helpers** :
- `War.playedWholeWar(playerId)` : vrai si la war a au moins une course et que le joueur a une position sur **toutes** (`tracks.isNotEmpty() && tracks.all { it.hasPlayer(playerId) }`). `List<WarDetails>.windowStartId(lastN)` (`ListExtension.kt`, liste triée chrono) donne l'id de la première des `lastN` dernières wars (`null` = tout l'historique) : borne des fenêtres 5 / 10 des courses (`Stats`, `StatsFullViewModel`). Sert aux stats **war** d'un joueur (une war partielle n'y compte pas) ; ses stats **de course** (position moyenne, répartition des positions, courses gagnées, Top 6 / Bot 6, circuits) comptent les courses qu'il a jouées, et seulement elles, via `WarTrack.hasPlayer`, war partielle comprise (`stats-calculs.md`). `War.playedAnyTrack(playerId)` (au moins une course courue) sert au **taux de participation** (Stats, Classements joueurs, Par période) et au **bagging** (un éclair est lié à un circuit : éclairs / war et parts d'éclairs sur les wars courues) ; hors bagging, liste des joueurs, moyennes et wars jouées restent sur les wars entières. `MapStats` ne retient que les courses courues par le joueur (`ranList`) ; `withFullStats` (stats de course 12p) et `OpponentDetailViewModel` laissent passer toutes les wars de l'équipe et filtrent course par course.
- `BaggerRanking` (`model/local/BaggerRanking.kt`) et `MapOpponentRanking` (`model/local/MapOpponentRanking.kt` : `team`, `averageTeamScore: Double`, `played`, `winrate`) : modèles de classement partagés par les fiches Circuit et Adversaire. Les conversions en `PodiumEntry` vivent dans `extension/` : `PilotRankingExtension.kt`, `BaggerRankingExtension.kt`, `OpponentRankingExtension.kt`, `TrackStatsExtension.kt` (`toPodiumEntry`).
- `PilotRanking` (`model/local/PilotRanking.kt`) : classement d'un pilote (`averagePosition: Double`, `played`, `winrate`), **partagé** par les fiches Circuit et Adversaire, construit par `rankPilots(positionsByPlayer, playedByPlayer, players)` (`ListExtension.kt` : moyenne réelle des positions, winrate = manches en top 6), qui produit le classement des fiches Circuit et Adversaire : membres uniquement (alliés exclus), seuil `Stats.MIN_RANKING_SAMPLE` manches, tri par position moyenne croissante ; `playedByPlayer` fournit la colonne « joué » propre à la fiche. `rankBaggers(shocksByPlayer, totalTeamShocks, playedByPlayer, players)` produit les `BaggerRanking` (membres uniquement, ≥ 1 shock, part = shocks / total équipe via `percentShares`, tri par part décroissante). `List<WarEntity>.forRoster(rosterId, multiRoster)` : wars du roster, ou toutes en multi-roster (utilisé par `WelcomeViewModel`, `WarListViewModel`, `PeriodViewModel`, `StatsFullViewModel`, `StatsRankingViewModel`, `MapDetailViewModel`, `OpponentDetailViewModel`).
- **Cellules de war observant leur war** : `WarCellViewModel` (`MutableStateFlow<WarDetails>`, `onWarChanged`) et `CurrentWarCellViewModel` (`MutableStateFlow<War>`, `onWarChanged`) sont mis en cache sous les clés `war-{id}` (cellule de war) et `current-{war.id}` (bannière en cours, pour ne pas partager la clé dans le même `ViewModelStore`) ; `WarCell` / `CurrentWarCell` rappellent `onWarChanged` quand la war reçue change, la cellule se met à jour en place. `WarCell` crée son `WarCellViewModel` par défaut ; les écrans ne le passent pas. Leur état initial est calculé depuis `WarDetails`, avant la résolution des équipes (`WarCellHeader.pending` : score, écart, roster hôte ; `WarCell` y ajoute date, courses gagnées, issue et tournoi ; `CurrentWarCell` les courses restantes) ; les équipes arrivent à la première émission, résolues sur `DatabaseRepository.observedTeams` : la cellule se met à jour quand la table des équipes change. La variante 12p / 24p se choisit sur `war.is24p`, pas sur les équipes résolues.
- `WelcomeViewModel` : `getWars()` et `mkcTeam` font partie des sources du `combine` des statistiques (`Sources.wars`, `Sources.team`) ; `listenToCurrentWar` n'en fait pas partie : la war en cours est combinée au résultat du calcul, une course saisie ne relance donc pas les stats ; l'Accueil se recalcule à chaque émission de Room, sans lecture ponctuelle. `Sources.team` est nullable : sans équipe en cache, nom, logo et couleur d'équipe sont absents. `firebaseRepository.listenToCurrentWar(rosterId)` est amorcé par `.onStart` avec la war déjà affichée si elle est de ce roster, `null` sinon : hors ligne le listener peut ne jamais émettre et l'Accueil resterait en loader, et la bannière ne clignote pas à la reprise. Lecture refusée : la dernière valeur reste (`.catch`) ; un échec de `syncLocalWar` est tracé dans Crashlytics sans interrompre l'écoute. `State.teamHasWars` (au moins une war du périmètre roster, toutes saisons et tous filtres confondus) réserve le message de bienvenue à une équipe sans war ; aucun résultat affichable → `R.string.period_empty` avec « Tout l'historique », `R.string.empty_wars` pour une saison. Chiffres clés : « Score moyen » joueur = `allTimeForm.averageScore` (« - » sans war entière). Momentum : écart de winrate > 0 vert ↗, < 0 rouge ↘, nul « → 0 % » en blanc (courbe blanche aussi si l'écart est indisponible). Limite : hors ligne, une war terminée pendant l'absence reste affichée jusqu'à la réponse du listener RTDB.
- `War.hasTeam(teamId)` : `teamHost == teamId || teamOpponent.contains(teamId)`.

### Tournois officiels et filtre Amicaux / Officiels

- **Répertoire** : enum `model/local/Tournament` (`label`, `logo` = WebP embarqué dans `res/drawable-nodpi/tournament_*.webp`, `seriesId`/`namePrefix` = clé de résolution MKCentral, lue par `TournamentRepository`). La **liste** reste figée dans l'enum (ajouter un tournoi = release, aucun nœud RTDB) ; seules les données officielles de la dernière saison sont synchronisées (cf. sous-section suivante). Résolution `Tournament.fromId(war.tournamentId)` (id inconnu → `null`, traité comme sans badge).
- **Persistance du champ** `War.tournamentId` (= `Tournament.name`, stable si l'ordre de l'enum change) : Firebase par `setValue` + lecture typée `DataSnapshot.toWar()` ; Room `WarEntity.tournamentId` ; war en cours `war.proto` `string tournament_id = 7`, converti par `serializers/WarProtoMapper` (chaîne vide proto3 = absent → `null`). Sans le champ proto, les `copy()` + `writeCurrentWar` en cours de war l'effaceraient. Les wars existantes (champ absent) sont amicales, sans migration. Choisi **uniquement à la création** (`AddWarViewModel.createWar`), jamais modifié ensuite.
- **Bordure de la cellule 24p** (`WarCell24p`) : verte / rouge selon `outcome()`, neutre (`white30`) sans score saisi.
- **Badge** : composant unique `ui/TournamentBadge.kt` (hauteur fixe, largeur ≤ 3× — logos larges), utilisé par `WarCell` (12p et 24p, via `WarCellViewModel.State.tournament`), la carte de score partagée `WarScoreCard` (`ui/cells/WarSummaryCells.kt`, en 12p, colonnes alignées en haut et colonne centrale calquée sur la grille des côtés : rangée logo de `WarTeamCrestSize` (badge seul, 30 dp, centré sur les pastilles d'équipe ; cliquable, il demande une zone tactile de 48 dp), rangée nom vide, rangée score vide sur laquelle la diff est centrée (`WarTeamNameText`/`WarTeamScoreText` partagés avec les côtés, noms non redimensionnables) → pénalité d'un seul côté sans décalage, carte pas plus haute ; en 24p, badge 24 dp au-dessus de la diff, centrage vertical inchangé ; résolu depuis `details.war.tournamentId` — donc identique dans le détail de war et la war en cours, alimentée par `listenToCurrentWar`) et le Récap d'`AddWar`.
- **Données officielles MKCentral** : `repository/TournamentRepository.fetchTournaments()` (interface + module `@Binds @Singleton`, `architecture.md`) parcourt `Tournament.entries` **séquentiellement** (`data-network.md`, API derrière Cloudflare, 8 appels au plus) : `tournaments/list?game=mkworld` filtré par `series_id` ou `name` (LIKE, préfixe revérifié côté client), 1ʳᵉ entrée = dernière saison (tri `date_start DESC`), puis `tournaments/{id}`. Textes retenus selon `use_series_description`/`use_series_ruleset` (logique du front MKCentral). Chaque tournoi est enveloppé dans `runCatching` : un échec conserve le cache précédent. Upsert Room `TournamentEntity` (PK = `Tournament.name`). **Seule la saison `game=mkworld` est lue**, y compris pour Frontier/EuroLeague dont la série est mk8dx (jamais `series/{id}`, `data-mkworld-only.md`). Appelants : `UpdateDataWorker` (synchro périodique, nouvelle saison prise en compte sans release) et `InitStatsWorker` **si le cache est incomplet** (moins d'entrées que l'enum : première installation, montée Room, échec précédent) — le périodique ne passant qu'à ~4 h.
- **Logo** : `TournamentBadge` reste sur le **logo embarqué** (`Tournament.logo`, `Image` + `painterResource`) ; le logo renvoyé par l'API n'est ni mappé ni stocké (décision utilisateur : les 4 logos sont déjà dans l'app, inutile de les charger). Fonctionne hors ligne, sans dépendance au cache.
- **Fiche tournoi** : `screen/tournament/TournamentScreen` + `TournamentViewModel` (`@AssistedInject`, id = `Tournament.name`, lecture Room seule, aucun appel réseau). `WarScoreCard` reçoit `onTournamentClick` (badge cliquable) câblé par `WarDetailsScreen` et `CurrentWarScreen`. Affiche le logo embarqué (`TournamentBadge`), nom officiel de la saison, dates (epoch s → `dd/MM/yyyy` ; sans date de fin, « À partir du … », `tournament_start`), organisateur · mode, bouton « Voir sur MKCentral » (`/en-us/tournaments/details?id=…`), (ouvert par `startActivitySafely`), description et règles ; la section Règles est omise si vide ou identique à la description (Low Div Cup). Cache absent → carte d'état vide. Markdown rendu par `ui/MKMarkdownText.kt`, **sans dépendance** : titres, séparateurs, listes à puces/numérotées, images seules sur leur ligne (planning Frontier), gras (police `Fonts.NunitoBD`, la police de base `W900` ne permettant pas de graisse synthétique), italique, liens `[t](url)` et URL nues (`LinkAnnotation.Url`, cliquables). Markwon a été écarté (rendu View via `AndroidView`, dépendance supplémentaire) : les 4 textes réels n'utilisent que ce sous-ensemble.
- **Traduction** : `repository/TranslationRepository` (interface + module, ML Kit Translate **sur l'appareil**, ni clé ni backend). Langue cible = `Locale.getDefault()` via `TranslateLanguage.fromLanguageTag` ; anglais ou langue non supportée → `targetLanguage == null`, aucune traduction. `TournamentRepository.translateTournaments()` traduit, avec **un seul** `Translator` (un téléchargement de modèle, ~30 Mo, `requireWifi()`, attente bornée à 60 s ; le téléchargement se poursuit en arrière-plan), les tournois en cache dont `translationLanguage` diffère de la langue courante, puis écrit `descriptionTranslated`/`rulesetTranslated`/`translationLanguage`. Modèle indisponible ou échec → originaux conservés, sans erreur ; `close()` systématique. Appelée à la fin de `fetchTournaments()` (qui **reporte** la traduction existante si les textes originaux n'ont pas changé) et par `InitStatsWorker` quand le cache est complet (rattrape un changement de langue ou un modèle absent la veille). **Markdown préservé** : traduction ligne par ligne ; lignes vides, séparateurs et images inchangés ; préfixes `#`/`-`/`1.` conservés ; liens (seul le libellé est traduit), URL nues et marqueurs `**`/`*` jamais envoyés au traducteur ; un segment sans lettre ou en échec reste en anglais. Regex communes au rendu et à la traduction dans `model/local/MarkdownSyntax`. Pont `Task` → coroutine par `suspendCancellableCoroutine` (`kotlinx-coroutines-play-services` non déclaré, `data-repositories.md`). Fiche : texte traduit par défaut si `translationLanguage` = langue courante, mention « Traduit automatiquement » et bascule « Voir l'original » / « Voir la traduction » (`rememberSaveable`) ; sinon originaux, sans bascule.
- **Filtre** : `model/local/WarKindFilter(friendly, official)` — `toggleFriendly()`/`toggleOfficial()` refusent de décocher la dernière case ; `MKWarKindFilterRow` ne propage `onFilterChange` que si le filtre change réellement (sinon les VM relancent un calcul pour rien et laissent un loader bloqué). `List<WarEntity>.filterByKind(kind)` (`extension/ListExtension.kt`) est appliqué **juste après `filterBySeason`** (avant tout calcul) dans `WelcomeViewModel`, `StatsFullViewModel`, `StatsRankingViewModel`, `WarListViewModel`, `PeriodViewModel` (état `MutableStateFlow<WarKindFilter>` combiné, `onKindFilterChange`) et, hérité en paramètre assisté, `MapDetailViewModel` / `OpponentDetailViewModel`. UI : `ui/MKWarKindFilterRow.kt` (deux `ui/MKCheckbox.kt`, pastille `MKListRowCheck` réutilisée) en tête du contenu, sous les sélecteurs. Filtre **non persisté**, **commun aux pôles** Accueil, Wars, Stats et Classements : `HomeScreen` le garde en `rememberSaveable` (segment de route) et son composable privé `SharedKindFilter` l'applique au VM du pôle qui s'ouvre (`onKindFilterChange`), puis y reporte les changements (`kindFilter`, `StateFlow` exposé par `WelcomeViewModel`, `WarListViewModel`, `StatsFullViewModel`, `StatsRankingViewModel`). Les écrans enfants reçoivent le filtre par leur route et ne le reportent pas : un changement fait dans un classement entier ouvert depuis une fiche ne modifie pas celui des pôles.
- **`SeasonFilter`** (`model/local/SeasonFilter.kt`, saison globale : § 9.11) est distinct de `WarFilter`, le filtre de résultat V/N/D de `WarListScreen`, fondé sur `WarDetails.outcome()` (24p : top 2 net).

### Équipe synthétique « 6v6 Squad »

`FetchUseCase.fetchTeams()` injecte systématiquement une équipe locale `TeamEntity(id="123456789", name="6v6 Squad", tag="SQ", color=null, logo=null)` pour permettre des wars amicales sans adversaire MKCentral réel. Elle n'a **aucun roster mkworld** (`rosters` vide) : elle est donc écrite **hors du filtre** qui exclut de la persistance les équipes sans roster mkworld — c'est le seul cas sans roster volontairement conservé.

---

## 8. Algorithmes de scoring

Le barème est dans `extension/IntegerExtension.kt` (`positionToPoints`) et les conversions en écart dans `extension/DoubleExtension.kt` (`warScoreToDiff`, `trackScoreToDiff`), le tout et appliqué dans `WarDetails`/`WarTrackDetails` (`model/local/WarDetails.kt`). **Les constantes magiques sont centralisées dans `model/ScoringConstants.kt`**, avec une déclinaison par mode (suffixe `_24P`) pour celles dont la valeur diffère entre 12p et 24p — voir le tableau ci-dessous.

### Constantes (`ScoringConstants`)

| Constante | 12p | 24p | Sens |
|---|---|---|---|
| `MAX_POINTS_PER_TRACK_*` | `_12P` = 82 | `_24P` = 144 | total de points d'une course |
| `MID_TRACK_SCORE` | 41 | 72 (littéral dans `DoubleExtension.kt`) | milieu d'une course |
| `MID_WAR_SCORE` | 492 | 864 (littéral dans `DoubleExtension.kt`) | milieu d'une war |
| `PLAYERS_*` | `_12P` = 12 | `_24P` = 24 | joueurs d'une course, donc dernière position (`AddTrackViewModel`, `EditTrackViewModel`, `PlayerShockCell`, `CurrentWarBanner`) |
| `MAX_SHOCKS` | 3 | 3 | maximum d'éclairs |
| `PENALTY_AMOUNTS` | 10, 15, 20 | 10, 15, 20 | montants de pénalité proposés |
| `LINEUP_SIZE` | 6 | — | joueurs alignés par équipe (6v6) : sélection AddWar, war de test Debug, saisie d'une course (bloquée si la line-up est incomplète : `AddTrackViewModel`, `AddTrackScreen`) |
| `TRACKS_PER_WAR` | 12 | 12 | nombre de courses d'une war (remplacement bloqué à partir de là : `CurrentWarActionsViewModel.onSub`, bouton `SubPanel` ; fin de war dans `CurrentWarViewModel` ; courses restantes dans `CurrentWarCellViewModel`) |

La sélection se fait via `if/when (is24p)` partout où la valeur dépend du mode (`WarTrack.diffScore`, `WarTrackDetails.opponentScore`, `Double.warScoreToDiff/trackScoreToDiff`, `AddTrackViewModel`).

### Position → points

| Position | 12 joueurs | 24 joueurs |
|---|---|---|
| 1 | 15 | 15 |
| 2 | 12 | 12 |
| 3 | 10 | 10 |
| 4 | 9 | 9 |
| 5 | 8 | 9 |
| 6 | 7 | 8 |
| 7 | 6 | 8 |
| 8 | 5 | 7 |
| 9 | 4 | 7 |
| 10 | 3 | 6 |
| 11 | 2 | 6 |
| 12 | 1 | 6 |
| 13–15 | — | 5 |
| 16–18 | — | 4 |
| 19–21 | — | 3 |
| 22–23 | — | 2 |
| 24 | — | 1 |

Les barèmes sont des listes lookup privées de `IntegerExtension.kt` (`POINTS_12P` / `POINTS_24P`, index = position − 1 ; `POSITION_COLORS_12P/24P` pour les couleurs) ; `positionToPoints` et `positionColor` y lisent, hors plage → 0 / noir.

### Totaux et points d'équilibre

- **12 joueurs** : la somme des 12 places = **82 points** par course (réparti entre les 2 équipes de 6). Donc `scoreOpponent = 82 − scoreHost` par course. Une war de 12 courses totalise **984** points, point d'équilibre **492** ; milieu d'une course **41** (`MID_TRACK_SCORE`).
- **24 joueurs** : la somme des 24 places = **144 points** par course (4 équipes de 6). Une war de 12 courses totalise **1728** points ; équilibre **864**, milieu d'une course **72** (littéral dans `DoubleExtension.kt`, comme 864).

### Calculs dans `WarDetails` (12p)

```kotlin
val scoreHost = warTracks.sumOf { it.teamScore }                       // Σ points de l'hôte
val scoreOpponent = (82 * warTracks.size) - scoreHost
val scoreHostWithPenalties     = scoreHost     - penaltyOf(teamHost)   // WarDetails.penaltyOf(teamId) : seule source des pénalités
val scoreOpponentWithPenalties = scoreOpponent - Σ penalties(opponent)
val displayedDiff = (scoreHostWithPenalties - scoreOpponentWithPenalties).let { if (it>0) "+$it" else "$it" }
```

`WarTrackDetails` calcule par course : `teamScore = Σ positionToPoints(is24p)`, `opponentScore = maxPointsPerTrack − teamScore` (si ≠ 0, où `maxPointsPerTrack` vaut 82 en 12p / 144 en 24p), `diffScore = teamScore − opponentScore`, `displayedResult = "$teamScore - $opponentScore"`.

Côté modèle firebase, `WarTrack.diffScore(is24p)` est une **fonction** appliquant la même logique mode-aware ; les appelants (`withTrackStats`…) propagent `is24p`. Le score adverse d'une manche vient de `WarTrack.opponentScore(is24p)` (complément au maximum, 0 sans position), seule définition, reprise par `diffScore` et `WarTrackDetails`.

### Calculs en 24p

Les scores adverses sont **saisis manuellement** (`War.scores`) ; le score hôte est la somme brute des positions (`War.withTracks`, `extension/WarExtension.kt`, partagée par `AddTrackViewModel` et `EditTrackViewModel` : les scores adverses saisis sont préservés). `WarScore.score` est stocké **brut** ; la pénalité n'est retranchée qu'une fois, dans `WarDetails` (`penaltyAdjustedScore`). `WarDetails.scores` renvoie les scores **nets** triés par score décroissant ; `diffs` calcule les écarts successifs (`"+${current − next}"`). En l'absence de scores, défaut : une entrée à 0 par équipe, hôte compris (4 en 24p). `displayedScore` en 24p = scores nets classés joints par `" - "` ; `displayedDiff` = `scoreMargin()`.

### Conversion écart ↔ affichage

```kotlin
fun Double.warScoreToDiff(is24p: Boolean = false): String   // milieu 492 (12p) / 864 (24p) : "+X" / "-X" / "0", X = |score-milieu|*2, une décimale au plus
fun Double.trackScoreToDiff(is24p: Boolean = false): String // milieu 41  (12p) / 72  (24p) : idem
fun Double.toSignedString(): String                         // écart déjà calculé : "+X" / "-X", une décimale au plus ; "0" si |X| < 0,05
fun Double.scoreDiffDelta(base: Double, midpoint: Int): Double // écart affiché de this − écart affiché de base, chacun arrondi à une décimale (HALF_UP) avant soustraction
```

> Ces affichages « écart » ne sont en pratique utilisés qu'en **12p** (en 24p l'UI montre les scores absolus) ; le paramètre `is24p` est propagé par cohérence/robustesse.

### Couleurs

`Int?.toTeamColor()` mappe un index d'équipe (1–39) vers une couleur hex. `Int?.positionColor(is24p)` colore les positions (or/argent/bronze puis dégradé orange).

**Contraste victoire/défaite.** `Colors.red` (`#E05D51`) / `Colors.green` (`#4FA96C`) sont des teintes **assombries/saturées** : elles servent de **texte** sur le fond clair du dégradé de `BaseScreen` et restent lisibles sur carte sombre comme en texte blanc sur pastille V/D. `Colors.appbar` (rgba(48,51,54,.5)) colore la bande d'appbar.

---

## 9. Moteur de statistiques

Cœur dans `extension/ListExtension.kt` (`withFullStats`, `withTrackStats`, `withFullTeamStats`, `sizeOrOne`), `usecase/WarPlayersUseCase.kt` (`withPlayersList(war)`), `extension/IntegerExtension.kt` (barème `positionToPoints`), `extension/DoubleExtension.kt` (`*ScoreToDiff`) et les classes de `model/local/` (`Stats.kt`, `WarDetails.kt`). Les classements globaux sont **recalculés à la demande** par les ViewModels stats (`StatsRankingViewModel`, `StatsFullViewModel`) sur les wars filtrées par saison (aucun cache).

> **Pourcentages : calcul et format uniques.** Tout pourcentage passe par trois fonctions :
> - `Int.percentOf(total): Double` (`extension/IntegerExtension.kt`) : pourcentage **isolé**,
>   `part × 100 ÷ total` **arrondi au centième**, `0.0` si
>   `total == 0` ;
> - `List<Int>.percentShares(total = sum()): List<Double>` (`extension/ListExtension.kt`) :
>   **répartition** par plus grand reste (méthode de Hamilton sur 10 000 centièmes de %). Des
>   parts qui couvrent tout le total somment **exactement à 100 %**. Si `total` dépasse la somme,
>   l'écart est une part implicite non renvoyée (prioritaire à reste égal, pour que des parts
>   visibles égales le restent) ;
> - `Double.toPercentString(signed = false)` (`extension/DoubleExtension.kt`) : `NumberFormat` de
>   la locale (0 à 2 décimales, `HALF_UP`, sans séparateur de milliers), donc un format **compact** :
>   `50 %`, `33,5 %`, `33,33 %`. Espace **insécable** avant `%` ; `signed` préfixe `+` les valeurs
>   ≥ 0 (deltas).
>
> **Classement des sites.** Passent par `percentShares` (parts affichées ensemble d'un même
> total) : Top 6 / Bot 6 de `DistributionFooter` (positions 1-6 / 7-12 sur toutes les positions,
> soit 100 % en 12p), parts
> de shocks des baggeurs des fiches Circuit/Adversaire (total = shocks de
> l'équipe, alliés compris : ceux-ci forment la part implicite). Restent en `percentOf`
> (pourcentages isolés) : winrates (bilan, classements, podiums, pilotes, adversaires, circuits),
> parts de points et de shocks des contributeurs (dénominateur propre à chaque joueur, cf. « Cohérence indiv ↔ équipe »), taux de participation (chaque joueur sur les wars de l'équipe de la période, pas une répartition),
> `% maps gagnées` et leurs deltas. V/N/D et histogramme des positions : comptes, sans %.
>
> Les champs de pourcentage sont des **`Double`** dès le modèle (`FormStats.winrate`/
> `mapsWonPercent`/`winrateDelta`/`mapsWonDelta`, `TrackStats.winRate`, `RankingItem.winratePercent`,
> `PlayerRanking.participationRate`, `Contributor.*Share`/`winrate`, `Pilot/BaggerRanking`,
> `PeriodViewModel.PlayerPeriodStats.participationRate`). La valeur étant arrondie **au calcul**,
> la valeur stockée = la valeur affichée : tris, seuil de `winrateColor` (50) et deltas portent sur
> le chiffre lu. Les strings à pourcentage reçoivent la chaîne formatée (`%1$s`, plus de
> `%1$d %%`). Les cellules compactes (`StatTileCell` de l'Accueil, `MetricTile`, `PodiumCell`)
> affichent la valeur sur une ligne : `MKText(maxLines = 1)` réduit la police au lieu de tronquer.

### 9.0 Données sources et chaîne de transformation

Toutes les stats dérivent en dernier ressort des modèles firebase (source de vérité), décrits au [§ 7](#structure). Pour le calcul :

- `teamOpponent.size == 1` → **war 12p** ; `> 1` (typiquement 3) → **war 24p**.
- En 12p, `WarTrack.positions` ne contient que les **6 joueurs de l'équipe hôte** ; `WarTrack.index` porte une valeur pour une course simple, deux pour un combo intermission.
- `WarScore` est saisi manuellement en 24p ; l'hôte est aussi écrit en 12p par `War.withTracks`.
- `War.playerHostId` = id MKCentral du joueur **créateur** ; il vit **uniquement** sur Firebase (nœud `currentWars`) et en mémoire — **volontairement absent** de `war.proto` et de `WarEntity`, donc `WarProtoMapper.fromProto` et `War(WarEntity)` le laissent à `0L`. Il sert à réhydrater le DataStore du créateur si celui-ci est vide (`syncLocalWar`, cf. « War en cours » ci-dessous).

Les modèles de **présentation/calcul** (`WarDetails`, `WarTrackDetails`, `Stats`, `WarStats`, `MapStats`, `TrackStats`, `RankedWarScore`, `PlayerScore`) se construisent depuis ces objets via les constructeurs et les extensions ci-dessous. La conversion **position → points** est le socle de presque tout calcul (barème §8).

### 9.1 `WarTrackDetails` — statistiques d'une course

`WarTrackDetails(track: WarTrack, is24p: Boolean)`. Les champs de score (`teamScore`, `opponentScore`, `diffScore`, `displayedResult`, `displayedDiff`) sont des **`val` figés** à la construction (dérivés d'attributs immuables) au lieu de getters recalculés à chaque lecture ; `index` (délégation à `track.index`) et `maps` restent des getters.

| Stat | Comment elle est calculée | Donnée(s) source | Où on la trouve dans l'appli |
|---|---|---|---|
| `index` | `track.index` | `WarTrack.index` | Sert au libellé de circuit (`MKTrackCell`, écrans Détail de war et Statistiques de circuit) |
| `teamScore` | `track.positions.sumOf { it.position.positionToPoints(is24p) }` | `WarPosition.position` + barème | Écran Statistiques de circuit / `MKTrackCell` (score par course) ; brique de `WarDetails.scoreHost` |
| `opponentScore` | `maxPointsPerTrack − teamScore` si `teamScore ≠ 0`, sinon `0`. `maxPointsPerTrack` = **82** (12p) / **144** (24p) | `teamScore`, `ScoringConstants.MAX_POINTS_PER_TRACK_*` | `MKTrackCell` ; alimente `displayedResult` |
| `diffScore` | `teamScore − opponentScore` si `opponentScore ≠ 0`, sinon `0` | `teamScore`, `opponentScore` | Détail de course (couleur de l'écart) ; alimente `displayedDiff` |
| `displayedResult` | `"$teamScore - $opponentScore"` | ci-dessus | `TrackDetailsScreen` (en-tête de course ; `MKTrackCell` compose son propre texte) |
| `displayedDiff` | `if (diffScore > 0) "+$diffScore" else "$diffScore"` | `diffScore` | `MKTrackCell` (les courses gagnées et le V/N/D par course se comptent par `trackOutcome() > 0`, pas par `displayedDiff`) |

> `WarTrack.diffScore(is24p)` (modèle firebase) applique la même logique et sert de critère de victoire par course dans `withTrackStats` (voir 9.5).

### 9.2 `WarDetails` — statistiques d'une war entière

`WarDetails(war: War)`. `warTracks = war.tracks.map { WarTrackDetails(it, war.is24p) }`.

**Champs 12 joueurs** (dérivés des positions) :

| Stat | Comment elle est calculée | Donnée(s) source | Où on la trouve dans l'appli |
|---|---|---|---|
| `date` | `Date(war.id).displayedString("dd/MM/yyyy")` | `War.id` (timestamp) | En-tête écran Détail de war et `WarCell` (`WarCellViewModel` reprend `WarDetails.date`) |
| `scoreHost` | `warTracks.sumOf { it.teamScore }` | `WarTrackDetails.teamScore` | Alimente `displayedScore`/`displayedDiff` |
| `scoreOpponent` | `82 × warTracks.size − scoreHost` | `scoreHost`, `MAX_POINTS_PER_TRACK_12P` | Alimente `displayedScore` (via version « with penalties ») |
| `scoreHostWithPenalties` | `scoreHost − Σ war.penalties.filter { teamId == teamHost }.amount` | `scoreHost`, `WarPenalty` | `displayedScore` / `displayedDiff` |
| `scoreOpponentWithPenalties` | `scoreOpponent − Σ war.penalties.filter { teamId ∈ teamOpponent }.amount` | `scoreOpponent`, `WarPenalty` | `displayedScore` / `displayedDiff` |
| `displayedScore` | getter : 12p `"$scoreHostWithPenalties - $scoreOpponentWithPenalties"`, 24p scores nets classés | ci-dessus | `WarCell`, `CurrentWarCell` |
| `displayedDiff` | 12p : `(scoreHostWithPenalties − scoreOpponentWithPenalties)` ; 24p : `scoreMargin()` → `"+X"` si > 0, sinon `"X"` — val figé | ci-dessus | `WarCell`, `CurrentWarCell` ; **issue V/N/D par course = `WarTrackDetails.trackOutcome()`** (`diffScore.sign`, jamais le préfixe de `displayedDiff`) ; le V/N/D de war est `WarDetails.outcome()` |

**Champs 24 joueurs** (dérivés des scores saisis) :

| Stat | Comment elle est calculée | Donnée(s) source | Où on la trouve dans l'appli |
|---|---|---|---|
| `scores` | Si `war.scores` vide → `[teamHost] + teamOpponent` avec score `0` ; sinon scores **nets** des pénalités triés par ordre décroissant | `War.scores`, `teamHost`, `teamOpponent` | `WarCell`, `CurrentWarCell` (24p) |
| `diffs` | Si vide → `["0","0","0"]` ; sinon pour chaque rang `i`, `"+${scores[i].score − scores[i+1].score}"` (dernier rang exclu) | `scores` | `WarCell` (24p) |

`WarScoreCard` (Détail de war, War en cours) lit `scoreHostWithPenalties`, `scoreOpponentWithPenalties` et `scoreMargin()`, et n'affiche aucun score en 24p.

> `scores` / `diffs` sont **nets** des pénalités (`penaltyAdjustedScore`), comme `displayedScore` et `scoreMargin` : chaque pénalité est déduite une seule fois, en 12p comme en 24p. `WarDetails.penaltyOf(teamId)` est l'unique somme des pénalités d'une équipe (utilisée par `scoreHostWithPenalties`, `penaltyAdjustedScore`, `Stats`, `LorenziRepository`, `TabRenderer`, `WarSummaryCells`). `CurrentWarActionsViewModel` ajoute ou retire la pénalité dans `war.penalties` sans toucher `WarScore` ; la clé `WarPenalty.teamId` est le `rosterId` (`war.teamHost` pour l'hôte). Limite connue : une war déjà stockée avec des scores nets reste déduite deux fois.

### War en cours : créateur, validation, restauration

- **Écriture réservée au créateur** : `War.isCreator(playerId)` (`extension/WarExtension.kt`) = `playerHostId == 0L || playerHostId == playerId` (0L = war du DataStore, absent du proto : propre au créateur). `CurrentWarViewModel` (`State.isCreator`, `buttonsVisible = isCreator && war DataStore != null`) et `CurrentWarActionsViewModel` (`State.isCreator`) refusent en tête de fonction la validation, les pénalités (saisie et retrait), le remplacement et l'annulation ; `AddTrackViewModel` et `EditTrackViewModel` n'ont pas cette garde : ils partent de la war du DataStore, propre au créateur (`AddTrackViewModel` de la dernière copie reçue, sans relecture à la confirmation ; `EditTrackViewModel` la relit). Un non-créateur reste lecteur (flux `listenToCurrentWar`). Une war sans créateur enregistré n'est pas pour autant modifiable par tous : les boutons exigent une war dans le DataStore, que `syncLocalWar` ne remplit, quand elle est vide, que si `playerHostId` est l'id du joueur.
- **Alignement de la war locale** (`FirebaseRepository.syncLocalWar(teamId, war)`, appelée par `WelcomeViewModel` et `CurrentWarViewModel` à chaque émission de `listenToCurrentWar`, `null` compris) : sans copie locale, la war est restaurée pour son seul créateur ; une copie d'un autre roster (`teamHost != teamId`) reste intacte ; sinon la war de RTDB remplace la copie, et un nœud absent l'efface. Une écriture locale non confirmée (préférence `unsentCurrentWar`, § 10) est gardée, sauf si RTDB porte une war d'un autre `id`, qui la remplace. `setCurrentWar(war, fromRemote = false)` pose la marque (empreinte de la war hors `playerHostId`), `writeCurrentWar` la retire à l'accusé RTDB si la copie n'a pas changé depuis (`confirmCurrentWar`), `deleteCurrentWar` la retire. Limite : après une écriture hors ligne suivie de la fermeture de l'app, l'accusé n'arrive jamais : la copie locale est gardée jusqu'à la prochaine écriture confirmée. `CurrentWarActionsViewModel.state` observe `dataStoreRepository.war`.
- **Gardes de la saisie de course** (`AddTrackViewModel`) : la source combine la war, l'équipe et `getPlayers()` (une line-up complétée en Room écran ouvert apparaît) ; le joueur courant est le premier joueur sans position ; `onPositionClick` ignore une place prise ou une line-up complète, et tout appui si la line-up ne compte pas `ScoringConstants.LINEUP_SIZE` joueurs (message `addtrack_lineup_incomplete` à l'étape Positions, résumé inaccessible) ; « Confirmer » n'envoie la course qu'une fois par écran (`isValidating`, aussi dans `EditTrackViewModel`, qui fige la saisie au clic).
- **Intermission à l'édition** (`EditTrackViewModel.onMapSelected`) : au changement de circuit, l'intermission de la course est conservée si `Maps.intermissionsTo(nouveau circuit)` la contient, sinon retirée ; l'écran d'édition ne permet pas d'en saisir une.
- **Saisie des scores adverses** (`CurrentWarViewModel`) : à une réémission de la war, les appels suspendus précèdent la copie de l'état, qui ne réécrit donc pas un score tapé pendant l'attente. Un total incohérent émet un toast `plurals` (`currentwar_scores_missing` / `currentwar_scores_too_many`) ; total juste mais score adverse laissé vide : `currentwar_scores_empty`, war non validée.
- **Ordre des écritures** (saisie, édition, pénalité saisie ou retirée) : DataStore puis RTDB, sous `NonCancellable`. Après la validation d'une course, `AddTrackViewModel.backToWar` (`Channel` conflaté) n'est pas perdu si l'activité est recréée.
- **Pénalités saisies (`CurrentWarActionsScreen`, onglet Pénalités, war en cours)** : une ligne `MKListRow` par entrée de `war.penalties` (`TeamCrest`, nom de l'équipe, montant) ; le bouton « Retirer » n'est affiché qu'au créateur, sans confirmation. `onPenaltyRemoved` revérifie `State.isCreator`, partage le verrou `penaltyInProgress` avec la saisie, retire **une seule** occurrence (des pénalités identiques restent distinctes) et laisse l'écran ouvert.
- **Validation de war (`CurrentWarViewModel`)** : ordre **local d'abord** — `dataStoreRepository.addPendingWar(war.id)` (avant l'écriture Room), `databaseRepository.writeWar`, `dataStoreRepository.deleteCurrentWar()`, `releaseCurrentWar` par joueur (sans lecture, équipe donnée par `hostTeamId(war.teamHost)`), libération Room des joueurs (`writeLineUp`, après la mise en file RTDB), `deleteCurrentWar`, puis en dernier `firebaseRepository.writeWar(war)` (clé = `war.id`, sans doublon) et enfin `_backToHome`. Hors ligne, le SDK met les écritures en file, **en mémoire seulement** (aucun `setPersistenceEnabled`) : une app tuée les perd, mais les marques `pendingWars` (war à envoyer) et `pendingWarEnds` (fin à confirmer), posées par `addPendingWar`, persistent et la synchro suivante conserve la war, la renvoie et rejoue sa fin (§ 13, `fetchWars`). L'accusé de `writeWar(war)` retire les deux marques ; la file étant ordonnée, la fin de war est alors déjà reçue. Les joueurs sont libérés avant la suppression de la war en cours, qui déclenche le retour ; le tout s'exécute sous `NonCancellable`. `backToHome` est un `Channel` conflaté : une fin de war reçue pendant l'affichage d'un écran enfant est consommée au retour sur `CurrentWarScreen`. La validation fonctionne hors ligne et sans équipe en cache ; un second appui est ignoré (`isValidating`).
- **Annulation et remplacement (`CurrentWarActionsViewModel`)** : un verrou commun `actionInProgress` n'admet qu'une action à la fois (conservé après succès) et les deux s'exécutent sous `NonCancellable`. L'équipe vient de `hostTeamId(war.teamHost)` : les deux fonctionnent sans équipe en cache.
  - `cancelWar` retire d'abord les marques `pendingWars` et `pendingWarEnds` de la war (`removePendingWars` : jamais renvoyée), libère les joueurs par `releaseCurrentWar` (sans lecture, mis en file hors ligne) puis en Room (`writeLineUp`), puis supprime la war du DataStore avant celle de RTDB (une app tuée entre les deux ne laisse pas de war fantôme locale).
  - `onSub` affiche un loader (`State.isSubstituting`, `sub_loading`) et engage **d'abord** l'entrant par `updatePlayerCurrentWar`. Sur `true` : `releaseCurrentWar` du sortant, Room des deux joueurs (`writeLineUp`), retour. Sur `false` (ou `hostTeamId` `null`) : toast `sub_error`, écran conservé, verrou relâché ; Room est inchangé et le sortant reste engagé. Si le réseau tombe entre la lecture et l'écriture, `updatePlayerCurrentWar` met en file la libération de l'entrant à la suite de l'engagement non confirmé. Réussi ou non, le remplacement relance ensuite `refreshCurrentWars()` (la relecture d'ouverture, annulée, est ainsi refaite).
  - Sans sortant ou sans entrant, la section affiche `sub_no_outgoing` / `sub_no_incoming`. `onBack` et `backToWelcome` sont des `Channel` conflatés (comme `backToCurrent` d'`EditTrackViewModel`) : le retour n'est pas perdu si l'activité est recréée pendant l'écriture.
  - Entrants proposés (hors joueurs déjà dans la war) : tous les rosters si l'option Multi-roster est activée, sinon le roster hôte et les alliés, comme à la création de war. Un entrant engagé dans une autre war reste listé, grisé (alpha 0,45, sémantique `disabled`), non cliquable, et perd sa sélection. Comme à la création, le VM relit les `currentWar` à son ouverture (`WarPlayersUseCase.refreshCurrentWars()`, annulé avant les écritures de remplacement et d'annulation) et neutralise les `currentWar` orphelins (`activeWarIds()`, `releaseIfOrphan`) ; wars en cours inconnues : Room fait foi.
- **Affichage en deux temps** (`CurrentWarViewModel`) : à chaque émission de `listenToCurrentWar`, `syncLocalWar` d'abord, puis un `mapLatest` (annulé par l'émission suivante) qui affiche la war avec les joueurs de Room seul (`withPlayersList(war, players)`), sans attendre le réseau, avant de la compléter.
- **Restauration** : le complément appelle `fetchUseCase.restoreCurrentWarPlayers(war)` à chaque émission (sous `runCatching`, repli MKCentral possiblement hors ligne), puis recalcule la liste avec les ids engagés lus sur RTDB.
- **Lecture refusée** : `MKLoadError` (à la place du contenu, ou au-dessus de la carte score si une war est affichée) ; « Recommencer » (`onRetry`) repose l'écoute.
- **Édition** (`EditTrackViewModel`) : un circuit choisi avant le chargement des positions est ignoré ; « Confirmer » sur une war ou une course absente du DataStore émet `edit_track_missing`.
- **Saison 1 à la première war** : `AddWarViewModel` appelle `seasonRepository.startFirstSeasonIfNone(teamId, war.id)` avant de marquer les joueurs ; `false` → toast `addwar_error_season`, war non créée.

### 9.3 `WarStats` — agrégats sur une liste de wars

`WarStats(list: List<WarDetails>, is24p: Boolean)`.

| Stat | Calcul 12p | Calcul 24p | Donnée(s) source | Où on la trouve dans l'appli |
|---|---|---|---|---|
| `warsPlayed` | `list.count()` | idem | `list` | `StatsFullScreen`, `OpponentDetailScreen`, `PlayerOpponentsRankingScreen` (wars jouées, dénominateur du winrate) |
| `warsWon` | `count { outcome() > 0 }` (hôte dans le top 2 des scores nets ; égalité de frontière défavorable à l'hôte) | idem | `WarDetails.outcome()` | `StatsFullScreen`, `OpponentDetailScreen` (bilan V/N/D, winrate) — 12p |
| `warsTied` | `count { outcome() == 0 }` | idem | `WarDetails.outcome()` | `StatsFullScreen`, `OpponentDetailScreen` (bilan V/N/D) |
| `warsLoss` | `count { outcome() < 0 }` | idem | `WarDetails.outcome()` | `StatsFullScreen`, `OpponentDetailScreen` (bilan V/N/D) |

### 9.4 `List<WarDetails>.withFullStats(userId?, teamId?, is24p)` → `Stats`

Point d'entrée du calcul d'un bloc `Stats` (stats joueur, équipe, adversaire ou circuit selon les filtres). Déroulé :

1. **Filtrage** : `warList` = wars filtrées par `userId` (`war.playedWholeWar`) et/ou `teamId` (`war.hasTeam`) quand fournis.
2. **Passe par course** sur chaque war (`warIs24p = war.teamOpponent.size > 1`) :
   - `playerScoreForTrack` = points du joueur `userId` sur la course (position unique du joueur → `positionToPoints`), ou `0` si absent ;
   - `teamScoreForTrack` = `positions.sumOf { positionToPoints(warIs24p) }` (variable locale) ;
   - `currentPoints` cumule, par war, `playerScoreForTrack` si `userId != null`, sinon `teamScoreForTrack`.
   - En fin de war : `warScores += RankedWarScore(war, currentPoints)` (`RankedWarScore` = *(war, points cumulés)*).
3. **`maps`** = agrégation par circuit (`trackStatsOf`, même cœur que `withTrackStats`, voir 9.5), sans repasser par `WarEntity`, sur `circuitWars` : en 12p sur les manches de toutes les wars reçues (en vue joueur, seules les manches courues sont retenues, wars partielles comprises), en 24p sur celles de `warList`.
4. **Retour** : `Stats(WarStats(warList, is24p), warScores, maps, trackWars = circuitWars, userId)`. **`WarStats` porte la liste FILTRÉE (`warList`)**, pas `this` : en vue joueur, `warsPlayed`/`warsWon`/`warsTied`/`warsLoss` (et donc le V/N/D + le nombre de wars affichés) ne comptent **que** les wars où le joueur a joué (idem vue adversaire). `warList == this` quand `userId`/`teamId` sont nuls (vue équipe) → comportement équipe inchangé..

> **Part de shocks / classement des baggeurs :** des extensions de
> `ListExtension.kt` factorisent la règle **total/total** partagée par les 4 emplacements
> « baggeurs » (contribution indiv, section Équipe, fiches adversaire/circuit) :
> - `List<WarDetails>.totalShocks(playerId? = null)` = `Σ` des `count` de tous les
>   `Shock` des manches, **filtrés sur `playerId`** si non-null (shocks du joueur), sinon
>   tous les shocks de l'équipe hôte ;
> - `List<Int>.percentShares(total)` : parts en % au centième, somme exacte (plus grand reste).
>
> La **part de shocks** est donc un **ratio de TOTAUX** (shocks du joueur / shocks de
> l'équipe), **jamais une moyenne par war** (≠ `FormStats.shocksPerWar`, moyenne). Les
> ViewModels consommateurs (`StatsFullViewModel.computeContributors` — points ET shocks ;
> `OpponentDetailViewModel.computeBaggers` ; `MapDetailViewModel.computeBaggers` (ces deux derniers via `rankBaggers`), ce dernier
> agrégeant les `Shock` au niveau des manches du circuit) appliquent cette règle (`totalShocks` + `percentShares`, plus grand reste #99 ;
> `computeContributors`, parts à dénominateurs distincts, utilise `percentOf`). Les classements baggeurs excluent les **alliés** (rosterId « -1 ») ;
> seules les fiches excluent aussi les joueurs à 0 shock.
> Les shocks d'un joueur sont ceux de toutes ses courses, wars partielles comprises. Sur la
> contribution, le dénominateur est le total de l'équipe sur ses wars courues (`playedAnyTrack`) ;
> sur les fiches, le total de l'équipe contre l'adversaire ou sur le circuit.
>
> **Cohérence indiv ↔ équipe — calcul UNIQUE.** La section indiv
> « Ta contribution » de `StatsFullScreen` **lit la ligne du joueur (`isMe`) dans
> `playerContributorsByWindow`/`playerBaggersByWindow`** (produits par `computeContributors` sur
> les wars de la fenêtre du joueur) ; les classements équipe « Contributeurs »/« Meilleurs
> baggeurs » lisent `contributorsByWindow`/`baggersByWindow` (fenêtres de l'équipe). Sur tout
> l'historique filtré, les deux sont identiques ; en 5 / 10, leurs % peuvent différer.
> `computeContributors` est la source unique de la contribution. Une ligne par membre ayant couru
> au moins une course dans la fenêtre : `shockShare` = `totalShocks(membre)` ÷ `totalShocks()` de
> l'équipe sur ces wars (`playedAnyTrack`) ; `pointsShare` = ses points ÷ `scoreHost` de l'équipe
> sur **ses wars entières** (`playedWholeWar`), et `winrate` sur ces mêmes wars, tous deux `null`
> sans war entière (affichés « - »). Les « Contributeurs » ne gardent que les lignes avec
> `pointsShare` (`wholeWarRows`), les « Meilleurs baggeurs » les gardent toutes. Le dénominateur
> dépend du joueur : les parts ne somment pas à 100 %. La contribution indiv ne s'affiche que pour un
> **membre du roster** (ligne `isMe` présente).

### 9.5 `List<WarEntity>.withTrackStats()` → `List<TrackStats>`

Agrège **par index de circuit** (`groupBy { it.index }`, tri décroissant par nombre de courses) via le helper privé `trackStatsOf(tracks: List<Pair<WarTrack, Boolean>>, userId)`, partagé avec `withFullStats`. Chaque manche est fournie avec le mode (`teamOpponent.size > 1`) de **sa propre war** : listes de wars mixtes 12p/24p correctes. **Vue joueur 12p (`userId` non-null, via `withFullStats`)** : seules les manches **courues par le joueur** (`WarTrack.hasPlayer`) sont agrégées — `totalPlayed`, winrate et moyennes portent sur ses manches (une manche non courue n'est pas comptée). **24p inchangé** (toutes les manches des wars du joueur, cf. audit B35). Pour chaque groupe :

Chaque `TrackStats` est encapsulé dans un `RankingItem.TrackRanking` et affiché via `PodiumCell`. Ces `TrackStats` alimentent l'onglet **Classement des circuits** (`screen/stats/ranking/`) et la section top3/flop3 par winrate+score de l'écran Statistiques. `withTrackStats` n'a qu'un appelant, sans `userId` (`StatsRankingViewModel`) ; la vue joueur passe par `withFullStats`.

| Stat (`TrackStats`) | Comment elle est calculée | Donnée(s) source | Où on la trouve dans l'appli |
|---|---|---|---|
| `map` | index simple → `[Maps.entries[idx]]` ; combo (`size == 2`) → chaque index mappé sur `Maps.entries` | `WarTrack.index`, `Maps` | `PodiumCell` (image + nom du circuit) — classements de circuits (`StatsFullScreen`, `StatsRankingScreen`, `PlayerMapsRankingScreen`) |
| `totalPlayed` | `groupe.size` (manches du joueur en vue joueur 12p) | `groupBy` | `PodiumCell` (nombre de fois joué) ; seuil `>= MIN_RANKING_SAMPLE` (3) des top3/flop3 de performance circuits **et** des tris winrate / score de `PlayerMapsRankingScreen` (tri par occurrences sans seuil) |
| `winRate` | `count { diffScore(is24p) > 0 }.percentOf(totalPlayed)` (`Double`, 2 décimales) | `WarTrack.diffScore` | Classements de circuits (`StatsFullScreen`, `StatsRankingScreen`, `PlayerMapsRankingScreen`) : winrate affiché et critère de tri |
| `teamScore` | `Double` ; course simple : **moyenne** `Σ / totalPlayed` ; combo à intermission (24p) : **somme** brute, inchangée (audit B35) | `WarPosition` + barème | `PodiumCell` (score moyen) ; critère du classement circuits par score (vue équipe) |
| `averagePosition` | vraie moyenne des positions du joueur (`Double`), `null` en vue équipe | `WarPosition` du `userId` | Podiums/classements circuits vue joueur (`toCompactString()`, 1 décimale partout, Stats compris) ; critère du tri « Score » en vue joueur (`sortedByTrackScore`) |

### 9.6 Classement des adversaires (top3/flop3 par winrate & score)

Les classements « meilleurs/pires adversaires » (top3/flop3 par winrate ET score
moyen) sont calculés **dans `StatsFullViewModel.computeOpponentRankings(...)`** au périmètre de la vue courante
(les wars déjà filtrées) : pour chaque id d'opposant rencontré,
`List<TeamEntity>.withFullTeamStats(wars: List<WarDetails>, unknownName, userId, is24p)` (fonction pure synchrone → `List<Pair<TeamEntity, Stats>>`, comme `withFullStats` ; wars indexées une fois par id d'opposant, liste triée par nom) produit un `OpponentRanking` (nom/tag
du roster, avatar équipe, stats), puis on filtre `warsPlayed >= Stats.MIN_RANKING_SAMPLE`
(3 matchs) et on trie par winrate puis par `averagePoints` (top3/flop3) ; `PlayerOpponentsRankingScreen` applique le même seuil à ses tris winrate / score (tri par occurrences sans seuil). `userId != null` ⇒
point de vue du joueur affiché : `withFullStats(userId)` renseigne alors `RankedWarScore.score`
avec le **score du joueur** (et non le score d'équipe), si bien que `averagePoints` est la
moyenne par war des points du joueur. Les podiums adversaires de `StatsFullScreen`
(`MKPodiumCell`) consomment ces classements par fenêtre. Calcul dans le VM
(mono-consommateur, périmètre dépendant de la vue) (`architecture.md`).

### 9.7 `Stats` — objet de présentation agrégé

`Stats(warStats, warScores, maps, trackWars, userId?)`. Helper `List<*>.sizeOrOne()` (taille, ou `1` si vide), utilisé par `MapStats.teamScore` seul. Les indicateurs par war portent sur `warScores` (en vue joueur, wars entières) ; les indicateurs de course passent par `tracksSince(fromWarId)` : courses de `trackWars` depuis la war donnée (`null` = toutes), et en vue joueur seulement celles qu'il a courues (12p : wars partielles comprises).

| Stat | Comment elle est calculée | Donnée(s) source | Où on la trouve dans l'appli |
|---|---|---|---|
| `averagePoints` | `Double` : `allTimeForm?.averageScore ?: 0.0` (`averageScoreOf` : `average()` des scores, `null` si vide), sans troncature — `RankedWarScore.score` = points **du joueur** si `userId != null` (score joueur), sinon total équipe | `warScores` | `StatsFullScreen`, `PlayerOpponentsRankingScreen`, `StatsRankingScreen`, `OpponentDetailScreen` (score moyen) |
| `averagePointsLabel` | `averagePoints.warScoreToDiff(warStats.is24p)` (milieu 492/864 selon mode) | `averagePoints`, `is24p` | `StatsFullScreen`, `WelcomeScreen`, `PlayerOpponentsRankingScreen` (score moyen en écart) |
| `averagePlayerPosition` | `Double?` : vraie moyenne des positions du joueur sur les manches qu'il a courues ; `null` hors vue joueur ou sans manche | `tracksSince(null)` | `WelcomeScreen` (« Position moyenne », `toCompactString()`, 1 décimale) ; `StatsFullScreen` lit `FormStats.averagePosition` |
| `mapsWon` | `tracksSince(null)` : `allTimeForm.mapsWonPercent` (`count { teamScore > 41 }.percentOf(size)`) formaté par `toPercentString()` (ou `null` sans course) | `trackWars` | `WelcomeScreen` (« Courses gagnées ») |
| `currentStreak` | parcours chronologique inversé des wars (`warScores` triés par `war.war.id` croissant) ; signé (>0 victoires, <0 défaites, 0 aucune) ; un nul en tête est ignoré (la série précédente reste affichée) | `warScores`, `WarDetails.outcome()` (12p : signe de l'écart net ; **24p : hôte dans le top 2 des scores nets**) | `StatsFullScreen`, `OpponentDetailScreen`, `WelcomeScreen` (série en cours) |
| `bestWinStreak` / `worstLossStreak` | plus longue série consécutive de victoires / de défaites (parcours chronologique) | idem | `StatsFullScreen`, `OpponentDetailScreen`, `WelcomeScreen` (records de séries) |
| `topMapsByWinrate` / `flopMapsByWinrate` / `topMapsByScore` / `flopMapsByScore` / `topMapsByCount` / `flopMapsByCount` | top 3 / flop 3 des maps triées par winrate, score ou occurrences. Seuil ≥ `MIN_RANKING_SAMPLE` pour winrate/score, aucun pour les occurrences. Le tri « par score » (`sortedByTrackScore`) suit la valeur affichée : position moyenne croissante en vue joueur, score d'équipe moyen sinon. Flop = queue du même tri **privée du top** (`flopExcludingTop`) | `mapsRankable`, `maps` | Podium circuits de `StatsFullScreen` |
| `allTimeForm` | `FormStats` sur **toutes** les wars (`formStats(null)`) : base des deltas des fenêtres récentes | `chronologicalScores`, `tracksSince` | `StatsFullScreen`, `WelcomeScreen` (forme, fenêtre all-time) |
| `recentForm5` / `recentForm10` | `FormStats` sur les 5 / 10 **dernières** wars (`formStats(n)` : indicateurs par war sur `chronologicalScores.takeLast(n)`, indicateurs de course sur `tracksSince(chronologicalWars.windowStartId(n))`, wars partielles postérieures comprises ; `null` sans war ni course), produites par le même `formStats(...)`. Champs : `winrate`, `averageScore` (points/war), `averagePosition` (vue joueur, position brute moyenne), `averageMapScore` (vue équipe, points/manche), `mapsWonPercent` (teamScore manche > 41), `shocksPerWar` (Σ shocks filtrés joueur / nb wars ; vue joueur : toutes les wars de la fenêtre où il a couru, `playedAnyTrack` sur `trackWars`), `sampleSize`, + deltas vs `allTimeForm`. Deltas null pour l'all-time et si un terme manque. `averageScore`/`averageMapScore` sont des `Double` en **points bruts** ; la conversion de la valeur en écart (`warScoreToDiff`/`trackScoreToDiff`) se fait **à l'affichage** en vue équipe, et le delta des tuiles « Écart moyen » / « Score moy./course » y est calculé à l'affichage sur ces mêmes écarts (`scoreDiffDelta` contre `allTimeForm`, milieux `MID_WAR_SCORE` / `MID_TRACK_SCORE`). `scoreDelta`, en points bruts, sert à la tuile « Points / war » de la vue joueur. Un delta s'affiche à une décimale, masqué s'il arrondit à 0. Sens des deltas géré à l'affichage : winrate/%maps/score → hausse=vert ; position → baisse=vert (inversé) ; shocks → aucun delta calculé ni affiché | `chronologicalScores`, `tracksSince` | `StatsFullScreen`, `WelcomeScreen` (forme, fenêtres 5 / 10) |
| `positionDistributionFor(lastN)` | **vue joueur** : `List<Pair<pos, count>>` sur **1..12 en 12p, 1..24 en 24p** (étendue mode-aware via `Stats.is24p`), fenêtrée (`lastN` = null all-time / 5 / 10) depuis les `WarPosition` du joueur, à partir de `windowStartId(lastN)` | `tracksSince` | `MKDistributionCard` via `StatsFullScreen` (`stats.positionDistributionFor(...)`) |

> **Périmètre 24p (prérequis de calcul) :** le **moteur** de ces nouvelles
> stats prend en charge le mode 24p là où le calcul l'exige — `outcome`
> (`WarDetails.outcome()` public, définition unique de la victoire, utilisée aussi par `WarStats`), `scoreMargin` 24p (hôte − meilleur score adverse depuis `War.scores`),
> distribution des positions **1..24**. **Restent différés** : le **rendu**
> 24p (histogramme/couleurs P1→P24 dans `MKDistributionCard`), le comparatif
> de mode 12p vs 24p, et les indicateurs encore 12p (Top6/Bot6 `teamScore == 61/21`,
> `mapsWon`/manches
> gagnées par `teamScore` de manche). Le support 24p **préexistant** de l'app (hors
> ces nouvelles stats) est intact.

### 9.8 `MapStats` — détail statistique d'un circuit

`MapStats(list: List<MapDetails>, userId?, is24p)` où `MapDetails(war, warTrack)`. `isIndiv = userId != null`. Toutes les tables sont calculées **en une seule passe** avec `count { }` (optimisation A5).

`MapStats` alimente les stats de circuit (`StatsType.MapStats`), affichées par
`MapDetailScreen` / `OpponentDetailScreen` et la section `ui/stats/MapStatsSections.kt`.

| Stat | Comment elle est calculée | Donnée(s) source | Où on la trouve dans l'appli |
|---|---|---|---|
| `trackPlayed` | `ranList.size` (`ranList` = manches courues par le joueur en vue joueur, sinon `list`) | `list`, `WarTrackDetails.track` | `MapDetailScreen` (en-tête : manches jouées) |
| `trackWon` | `count { warTrack.trackOutcome() > 0 }` (`trackOutcome() = diffScore.sign`, mode-aware) sur `ranList` | `WarTrackDetails.trackOutcome()` | `MapDetailScreen` (bilan V/N/D, winrate) |
| `trackTie` | `count { trackOutcome() == 0 }` sur `ranList` | idem | `MapDetailScreen` (bilan V/N/D) |
| `trackLoss` | `count { trackOutcome() < 0 }` sur `ranList` | idem | `MapDetailScreen` (bilan V/N/D) |
| `teamScore` | `Double` : `Σ warTrack.teamScore / list.sizeOrOne()` | `WarTrackDetails.teamScore` | `MapDetailScreen` (score moyen de manche ; Stats et Classements lisent `TrackStats.teamScore`) |
| `playerPosition` | `Double?` : vraie moyenne des positions du joueur sur les manches courues (`ranList`, vue joueur : manches qu'il a courues seulement, aussi pour `trackPlayed/Won/Tie/Loss`) ; `null` sans manche | `ranList` | Fiche circuit (« Position moy. ») |
| `topsTable` | `List<Pair<Int, Int>>` (rang N, compte ; libellé « Top N » résolu par la vue via `stats_top_n`). Équipe : `count { positions.count { pos ≤ N } == N }` pour N=6..2 ; indiv : `0` | `WarPosition.position` | `ui/stats/MKTopBottomStatsCard.kt` colonne « Tops » (fiches Circuit/Adversaire + section Équipe de `StatsFullScreen` ; lignes vides masquées) |
| `bottomsTable` | `List<Pair<Int, Int>>` (rang N, compte ; libellé via `stats_bot_n`). Équipe : `count { positions.count { pos ≥ 13−N } == N }` pour N=6..2 (Bot 6 → ≥ 7 … Bot 2 → ≥ 11) ; indiv : `0` | `WarPosition.position` | `ui/stats/MKTopBottomStatsCard.kt` colonne « Bottoms » |
| `opponentTopsTable` | `List<Pair<Int, Int>>` ; équipe 12p : positions adverses = **complément** `(1..12) − teamPositions` par manche, puis `count { oppPositions.count { pos ≤ N } == N }` pour N=6..2 ; indiv **ou 24p** : `0` | `WarPosition.position` (complément) | Section **« Top/Bot adversaire »** (`ui/stats/MapStatsSections.kt`) — fiches Adversaire/Circuit ET page Stats équipe (`StatsFullScreen.teamSections`) |
| `opponentBottomsTable` | `List<Pair<Int, Int>>`, idem, `count { oppPositions.count { pos ≥ 13−N } == N }` pour N=6..2 ; indiv **ou 24p** : `0` | `WarPosition.position` (complément) | idem — colonne « Bottoms » de « Top/Bot adversaire » |
| `shockCount` | `Σ warTrack.track.shocks.filter { !isIndiv \|\| playerId == userId }.count` | `Shock` | `MapDetailScreen`, `OpponentDetailScreen` (shocks) |
| `positionDistribution` | positions comptées par rang : celles du joueur en vue joueur, sinon celles de l'équipe | `list` | `ui/stats/MKDistributionCard.kt` (fiches Adversaire/Circuit) |

> **Tops/bots adversaire** : `opponentTopsTable`/`opponentBottomsTable` appliquent la même logique de comptage aux **positions adverses**, dérivées comme le **complément** `(1..12) − teamPositions` des 6 positions de l'équipe hôte sur chaque manche (12p ⇒ 6v6 se partagent 1..12). Neutralisées à `0` en vue individuelle **et** en 24p (le complément n'a de sens qu'en 12p). Rendues via le même composable `TopBottomColumns` dans une 2ᵉ carte « Top/Bot adversaire » (sous « Top/Bot équipe »). Point de contrôle : pour **N=6** l'opponent Top6 == team Bot6 et opponent Bot6 == team Top6 (strict complément) ; pour N=2..5 les tables diffèrent réellement.
>
> **Filtrage d'affichage (retour #64)** : les tables `MapStats` restent calculées sur N=6..2, mais le rendu **équipe/adversaire** masque la ligne **N=6** (redondante avec le Top6/Bot6 de « Records & séries »/`RecordsTilesCard`) et les lignes à **0**. Source unique dans `ui/stats/MKTopBottomStatsCard.kt` : la fonction privée `displayableRows(rows)` (filtre `n != 6` puis `count > 0`), utilisée à la fois par `TopBottomColumns` (rendu) et par `hasDisplayableTopBottom(tops, bottoms)` (masquage de section), pour que le guard et le rendu ne divergent jamais (aucune carte au titre vide possible).

### 9.9 `WarPlayersUseCase.withPlayersList(war, preloadedPlayers?, engaged?)` → `List<PlayerScore>`

Classement des joueurs **d'une seule war** (utilisé pour l'affichage course par course, pas mis en cache) :

1. Reconstitue la liste des joueurs concernés : joueurs locaux (`getPlayers()` Room, ou `preloadedPlayers` fourni par l'appelant) dont l'`id` a une `WarPosition` sur la war **ou** est engagé. Pour une war en cours (moins de `TRACKS_PER_WAR` courses), les engagés viennent de RTDB : `engaged` s'il est fourni, sinon, sans `preloadedPlayers`, lecture de `getMembers` + `getAllies` (`currentWar == war.id`). À défaut (war terminée, liste préchargée sans `engaged`, lecture en échec), c'est le `currentWar` de Room. L'ensemble des ids présents est hissé en `HashSet` (`playerIdsInWar`).
2. Regroupe toutes les `WarPosition` de la war **par `playerId`** et somme `position.positionToPoints(is24p)` ; chaque joueur non résolu garde sa propre ligne (`player` `null`, libellé `R.string.unknown_player` « Joueur inconnu » à l'affichage).
3. Trie **décroissant** sur les points.
4. Chaque `PlayerScore(player, score, trackPlayed, shockCount, playerId)` (`playerId` renseigné même pour un joueur absent de Room) : `trackPlayed` = nb de courses où l'`id` a une position ; `shockCount` = somme de ses `Shock`.
5. Les joueurs résolus sans aucune position (entrants) sont ajoutés en fin.

Le résultat est affiché par `WarPlayerRankingCard` (privée à `WarDetailsScreen.kt` ; grille 2 colonnes de tuiles nom + points, triées par points décroissants) sur l'écran **Détail de war** (`WarDetailsScreen`). Sur **War en cours** (`CurrentWarScreen`), la liste des `PlayerScore` est rendue par le composable local `PlayersCard` (tuiles nom + points en deux colonnes, style carte dashboard) — disposition volontairement distincte de `WarPlayerRankingCard`. `CurrentWarScreen` étant poussé sur le **graphe racine** (par-dessus le pôle, **sans** bottombar) : pas de marge basse (`ui-bottom-nav.md`).

| Stat (`PlayerScore`) | Comment elle est calculée | Donnée(s) source | Où on la trouve dans l'appli |
|---|---|---|---|
| `player` | `PlayerEntity` associé à l'`id` (DB locale) | `PlayerEntity` | `WarPlayerRankingCard` : nom du joueur |
| `score` | Σ `position.positionToPoints(is24p)` du joueur sur toutes les courses | `WarPosition.position` + barème | `WarPlayerRankingCard` : points du joueur |
| `trackPlayed` | Nb de courses où le joueur a une `WarPosition` | `WarTrack.positions` | `WarPlayerRankingCard` : suffixe `"(n)"` du nom si `trackPlayed in 1 until trackCount` (`trackCount` = nombre de courses de la war) |
| `shockCount` | `Σ shocks.filter { playerId == id }.count` | `Shock` | `WarPlayerRankingCard` : icône éclair + compteur si > 0 |

**Composants de résumé de war mutualisés `ui/cells/WarSummaryCells.kt`** (`ui-components.md`) : `WarDetailsScreen` (war terminée) est l'**écran-frère** de `CurrentWarScreen` (war en cours) dans le pôle Wars. Les composants de résumé partagés entre les deux ont été extraits dans ce fichier et rendus publics : `WarScoreCard` (carte « Score du match » — hôte VS adversaire(s), pastille avatar/initiales, nom de roster, score, **différence signée colorisée au centre** via `Int.diffColor`, pénalités par équipe et total de shocks ; `subtitle` optionnel = « N courses restantes » côté war en cours, absent côté war terminée), `WarTracksSection` (carte englobante « Courses jouées · N » + grille 2 colonnes de `MKTrackCell`, chaque cellule → détail de course via un numéro 1-based), plus les briques `StatCard`/`Eyebrow`/`WarTeamSide`/`TeamCrest` (style carte dashboard `blackAlphaed` + bordure blanche, radius 6, `ui-components.md`). `CurrentWarScreen` consomme les mêmes `WarScoreCard`/`WarTracksSection`, éliminant la duplication.

**Nav — `onOpponent`.** `WarDetailsScreen` expose le callback `onOpponent: (String) -> Unit`, câblé dans `RootScreen` (route `Home/WarDetails`) vers `Opponent/{opponentId}/all/all` (dernier segment : filtre `{kind}`) : `opponentId` = premier `war.teamOpponent` (rosterId), **segment saison `all`** (depuis « Voir l'adversaire » d'une war il n'y a pas de contexte de saison → tout l'historique). Le bouton « Voir l'adversaire » est affiché dès que la war a un id d'opposant, même non résolu (« Équipe inconnue »). Le bouton « Générer le Tab (PDF) » (`onTab`) reste **12 j / 1v1 uniquement** (`!is24p`) → route `Home/WarDetails/Tab`.

**Cellule de course/circuit partagée `ui/cells/MKTrackCell.kt`** (partagée par `WarTracksSection`, `AddTrackScreen` et `EditTrackScreen` — `ui-components.md`) : bande colorée d'accent + image circuit + nom (`Maps.label`) + zone shocks réservée (au-delà de 3 shocks : une icône + compteur `shock_count_format`) + score/diff. Deux modes selon les données : **course jouée** (`track: WarTrackDetails` → score `hôte-adverse` + diff colorisée, ou en 24p le seul score de manche, sans écart) ou **sélection de circuit** (`maps` sans `track` → image + nom, accent vert si `selected`). **Tag du circuit** : `Maps.name` (le nom de l'entrée de l'enum = le tag, ex. `rDKP`) est rendu sous le nom (`Fonts.NunitoIT` 10 sp, une ligne). **Course avec intermission** (24p) : `WarTrack.index` = `[intermission, circuit choisi]` (`AddTrackViewModel.State.trackMaps`, `Maps.intermissionsTo(circuit)` = circuits de départ) ; toute représentation d'une course affiche le **dernier** circuit (l'arrivée) **sans tag** — règle centralisée dans `List<Maps>.displayedMap()`/`displayedTag()` (`extension/ListExtension.kt`), circuits d'une course jouée via `WarTrackDetails.maps`. `MKTrackCell` prend une liste `maps` (une seule entrée dans les grilles de sélection, qui affichent donc le tag de chaque candidat) ; la hauteur uniforme **`TrackCellHeight`** (getter `@Composable`, ≈ 103 dp à l'échelle de police 1) est calculée depuis les line-heights réels de Nunito (1,364 × taille, métriques hhea) : 56 dp de paddings/image + cas max nom 2 lignes 12 sp + tag 10 sp convertis en sp → suit l'échelle de police système ; le bloc image + nom + tag prend sa hauteur naturelle et est **centré verticalement** dans la cellule (nom sur 1 ou 2 lignes, avec ou sans tag) ; elle est publique et partagée avec `IntermissionNoneChip` d'AddTrack (`code-style.md`). Le même tag est affiché par `PodiumCell` (champ optionnel `PodiumEntry.tag`, renseigné par les seuls constructeurs d'entrées circuit), `StatHeaderCard` (param optionnel `tag`, fiche circuit) et **`ui/cells/TrackHeaderCard.kt`** — en-tête de course (image + nom Bungee + tag + sous-titre libre en slot `RowScope`) **mutualisé** entre le résumé d'AddTrack et `TrackDetailsScreen` (`ui-components.md`). Les entités joueur/adversaire n'affichent aucun tag supplémentaire. La grille des courses d'une war passe par `WarTracksSection` ; dans `AddTrackScreen` la MÊME cellule sert à la **sélection Circuit**, aux cellules d'**Intermission** et à l'**aperçu du circuit en tête de l'étape Positions**. La colorisation de diff passe par l'extension **`Int.diffColor()`** (`extension/IntegerExtension.kt` : vert > 0, rouge < 0, blanc = 0 ; couleurs `--win`/`--loss`/`--tie`), mutualisée entre la carte score de `CurrentWar`, le résumé d'`AddTrack` et `MKTrackCell`.

**Cellule joueur avec compteur de shocks** (`PlayerShockCell`, `ui/cells/PlayerShockCell.kt`) : carte translucide `white30`/radius 6/padding 4 horizontal et 11 vertical, en **colonne verticale centrée** (`horizontalAlignment = CenterHorizontally`) — **nom** (Nunito bold) en haut, puis une **petite grille alignée en 3 colonnes centrée** : colonne des `−` | colonne centrale (**position** en haut — numéro `MKPosition` + couleur `position.positionColor(is24p)`, **sans encadré blanc** ; **[icône `R.drawable.shock` au-dessus du compteur]** en bas) | colonne des `+`. Les rangées ont une **hauteur fixe** (`StepperSlot` : 48 dp pour la position comme pour le shock, sans espacement entre colonnes ni rangées) → tous les `−` alignés sur une colonne, tous les `+` sur une autre, position et shock partageant la colonne centrale. Boutons carrés `.shk` via le helper `StepperButton` : 22 dp visibles, cible tactile de 48 dp ; les boutons d'éclairs sont désactivés aux butées (− à 0, + à `ScoringConstants.MAX_SHOCKS` = 3). La colonne centrale, mesurée après les colonnes ±, cède la place : ses textes rétrécissent et l'icône cède la hauteur en grande police. Édite les shocks **hors calcul du score**. Composant partagé (`ui-components.md`) entre le résumé d'`AddTrackScreen` et la section Positions/Shocks d'`EditTrackScreen`. Sur cette section (retour utilisateur), le composant porte en plus une **édition de position** optionnelle : quand `onDecreasePosition`/`onIncreasePosition` sont fournis, la ligne de position porte des boutons − / + (bornés à 1..`maxPosition`, désactivés aux extrémités) — le même helper `StepperButton` sert aux deux contrôles ±, sans duplication (`ui-components.md`) ; sinon (Résumé d'AddTrack) la place est réservée mais vide (position en lecture seule). La grille de ces cellules est **englobée dans un conteneur `blackAlphaed`** (même style que la grille de circuits) pour le contraste ; l'aperçu circuit en tête de l'étape Positions d'AddTrack est en **pleine largeur** (`MKTrackCell`). `PositionCell`, privée à `AddTrackScreen.kt`, reçoit sa taille de police (`fontSize`, 48 en 12p, 34 en 24p). L'écran AddTrack n'affiche aucun hint/eyebrow décoratif (demande utilisateur).

### 9.10 Rôle de `InitStatsWorker` (hydratation des saisons et des tournois)

Hydratation des saisons et des tournois officiels à chaque démarrage : [§ 14](#14-tâches-de-fond-workmanager).

> **Classements recalculés à la demande** : `StatsRankingViewModel` (Classements) et `StatsFullViewModel` (Stats) calculent les classements sur les wars filtrées par saison (un item **par id d'opposant** via `withFullTeamStats`, **taux de participation** = wars avec au moins une course du joueur (`playedAnyTrack`) `.percentOf(wars équipe)`, porté par `RankingItem.PlayerRanking.participationRate`, `stats-calculs.md`). La recherche par nom des Classements compare par `String.normalized()` (casse et accents ignorés), comme la recherche de circuits d'`AddTrackViewModel` / `EditTrackViewModel` (nom d'enum et libellé). `RankingItem` (interface scellée : `PlayerRanking`/`OpponentRanking`/`TrackRanking`) est partagé par ces VM ; aucun cache.

### 9.11 Écran Statistiques (`screen/stats/full/`)

`StatsFullScreen` + `StatsFullViewModel` portent le **pôle Stats** (onglets Individuelles/Équipe) **et** la vue `statsfull` d'un joueur donné, mutualisées. **12p uniquement** : le support 24p (toggle + comparatif) est **désactivé** — `is24p` est figé à `false` dans le VM ; l'écran ne filtre que les wars à un seul adversaire.

> **Saison globale** : `SeasonRepositoryInterface` (module `@Binds @Singleton`) porte la saison sélectionnée (`seasonFilter: StateFlow<SeasonFilter>`, `select(filter)`, défaut `SeasonFilter.Default`). Tous les VM à sélecteur (`WelcomeViewModel`, `WarListViewModel`, `StatsFullViewModel`, `StatsRankingViewModel`) combinent ce flux et `onSeasonSelected` appelle `select(…)` : changer la saison dans un écran la change partout. `TeamProfileViewModel` fait `select(SeasonFilter.Default)` après création d'une saison.
>
> **Filtrage par saison** : `StatsFullViewModel` **combine** `getWars()` avec le `seasonFilter` global (`SeasonFilter`, `sealed interface` : `Default` = saison en cours résolue après chargement / `AllTime` / `Specific(number)`). À chaque changement, les wars sont **filtrées par saison** (`List<WarEntity>.filterBySeason(season)`) **avant** tout autre filtre/calcul (recalcul à la volée), puis tout le fenêtrage par période est recalculé sur ce sous-ensemble. Le rattachement war → saison est **calculé** (pas de `seasonId` dénormalisé) : `war.id` (timestamp epoch ms) ∈ `[season.start − 60 000, season.end + 59 999]` (`now` si `end == null`) : les bornes écrites à la minute (00:01 / 23:59) sont élargies pour qu'aucune war ne tombe entre deux saisons. La `State` expose `seasons` (cache Room) + `selectedSeasonNumber` (null = tout l'historique).
>
> **Usage du filtre par ViewModel** : `WelcomeViewModel` (agrégats du dashboard : momentum/séries/records/chiffres clés/derniers résultats — `filterBySeason` avant `withFullStats`), `WarListViewModel` (filtre la liste affichée), `StatsFullViewModel` et `StatsRankingViewModel`. **Momentum & saison** : le momentum de l'Accueil se déduit des wars **déjà filtrées par saison** passées à `withFullStats` → en vue saison, `chronologicalOutcomes`/`scoreTimeline` (et leurs `takeLast(5/10)`) portent sur cette saison ; en « Tout l'historique », sur toute l'histoire — aucune logique dédiée.
>
> **Sélecteur UI — dropdown partagé (retour utilisateur)** : le sélecteur de saison est un **menu déroulant `ui/MKSeasonDropdown.kt`** — composant **stateless partagé unique** (`ui-components.md`) réutilisé par les headers **Accueil, Wars, Stats, Classements**. Il est rendu via le slot **`headerTrailing`** de `BaseScreen` (aligné à droite dans l'app bar, avant l'icône d'action) → il reste **affiché en permanence**, indépendamment du corps scrollable et de la vacuité de la liste filtrée. Paramètres : `seasons`, `selectedSeasonNumber` (null = tout l'historique), `onSeasonSelected(Int?)` ; seul l'état d'ouverture du menu est local (`mutableStateOf`). Trigger + `DropdownMenu` sont dans un `Box(wrapContentSize(Alignment.TopEnd))` → le popup **s'ancre à droite** (bord droit aligné sur le sélecteur), ne débordant plus à gauche. L'item **sélectionné** est mis en évidence en **`Colors.green`** (accent existant, lisible sur le fond clair du menu). Style aligné sur les boutons d'app bar (fond `white30`, bordure douce, chevron texte « ▾ » faute d'asset de flèche bas).
>
> **Observation réactive des saisons** : les 4 VM headers (`WelcomeViewModel`, `WarListViewModel`, `StatsFullViewModel`, `StatsRankingViewModel`) lisent la liste des saisons via une **source `combine` réactive** `databaseRepository.getSeasons()` (Flow Room streaming — `data-repositories.md`). Ainsi, quand l'hydratation eager (`InitStatsWorker` / `fetchData`) écrit les saisons, le Flow ré-émet → le `combine` re-run → le dropdown apparaît **sans redémarrage**. La liste `seasons` reste résolue **sur le collecteur, hors `withContext(Default)`** (`viewmodel.md` : c'est un champ léger de `State` qui doit rester peuplé même si le calcul de stats est nul/vide). Les VM détail (Map/Opponent) n'ont pas de dropdown → pas concernés.
>
> **Persistance du dropdown sur Classements** : les interactions du pôle Classements (onglet/tri/recherche/curseur) refiltrent les listes sans repasser par la branche `combine` qui charge les saisons. Le VM **mémorise** donc les saisons et la sélection dans `Rankings`, instantané **immuable** (`members`, `allies`, `opponents`, `tracks`, `seasons`, `selectedSeasonNumber`) publié en **une seule affectation** de `_rankings` par `computeRankings` (une annulation par `mapLatest` ne publie rien), et les **ré-injecte à chaque `recompute()`**. Le filtre saison (`filterBySeason`) s'applique à `warList`, base des **quatre** classements (membres, alliés, adversaires, circuits).
>
> **Pas de libellé de saison sur les records** : les tuiles de « Records & séries » n'affichent aucun libellé de saison ; seul le **filtrage** par saison des agrégats s'applique.

- **`StatsFullViewModel`** (`@AssistedInject`, `Factory.create(userId: String?, showTabs: Boolean, initialKindFilter: WarKindFilter)`) : `userId` null ⇒ joueur courant (résolu via `dataStoreRepository.mkcPlayer`). Il **réutilise `withFullStats`** (aucun recalcul UI) et calcule, par émission (flux `getWars()` **combiné au filtre de saison**) :
  - **Tout décliné PAR FENÊTRE de période** : `playerStatsByWindow` / `teamStatsByWindow` / `teamMapStatsByWindow` / `teamOpponentsByWindow` / `playerOpponentsByWindow` / `contributorsByWindow` / `playerContributorsByWindow`, chacun un `Map<Int, …>` keyé par l'index de fenêtre (0 = all-time, 1 = 5 dernières, 2 = 10 dernières). La liste des fenêtres est la constante partagée `windowSizes = [(0,null),(1,5),(2,10)]`. Les wars de l'équipe filtrées sont **triées chrono** (`war.id` = timestamp) et chaque vue a sa fenêtre : **Équipe**, les `takeLast(N)` wars de l'équipe ; **joueur**, toutes les wars depuis sa N-ième dernière war jouée en entier (`playedWholeWar`), les wars partielles de l'intervalle comptant dans ses stats de course. Moins de N wars entières : toute la période filtrée. On recalcule `withFullStats` (player + team), le `MapStats` (tables Top/Bot 5→2 équipe & adversaire, fenêtre équipe) et les classements adversaires (`computeOpponentRankings`, résultat `OpponentPodiums`). Le sélecteur de période **global** de l'écran choisit l'index. `participationRateByWindow` rapporte les wars avec au moins une course du joueur aux wars d'équipe de la fenêtre du joueur.
  - `playerStatsByWindow[i]` / `teamStatsByWindow[i]` (12p) ;
  - `playerLogo` (avatar MKCentral du joueur COURANT via `mkcPlayer.userSettings.avatar` ; null → fallback initiales pour un autre joueur) et `teamLogo` (`mkcTeam.logo`), transmis tels quels (le composant préfixe l'URL) ;
  - `contributors` : une ligne par **membre**, triées par part décroissante (calcul unique : § 9.4, « Cohérence indiv ↔ équipe ») ;
  - `teamOpponentsByWindow[i]` / `playerOpponentsByWindow[i]` (`OpponentPodiums`) : top3/flop3 adversaires (équipe et joueur) via `withFullTeamStats` (seuil `MIN_RANKING_SAMPLE`, `stats-calculs.md`) — alimentent les podiums adversaires.
- **Correction V/N/D & compteur de wars** : le décompte vient de `Stats.warStats` calculé sur la liste **filtrée** (cf. §9.4) → en Individuelles il ne compte que les wars du joueur, en Équipe toutes celles de l'équipe. Distinction stricte indiv/équipe pour chaque indicateur.
- **Sélecteur de période GLOBAL** — un **unique** état `windowIndex` (`rememberSaveable`, `ui-compose.md`) hissé dans `StatsFullScreen`, rendu par **un seul** `MKSegmentedSelector` (all-time / 5 / 10 ; libellé du 1er onglet selon `selectedSeasonNumber` : `period_season` « Saison » si une saison est sélectionnée, `all_time` « Historique » si `null` — idem légende Momentum de l'Accueil `home_form_delta_cap_season`/`_all` via le param `isAllSeasons` de `MomentumCard` ; libellés seuls, calcul inchangé) placé **sous le sélecteur Indiv/Équipe** et au-dessus des sections, **visible même quand `showTabs == false`**. Il change l'état ⇒ recomposition de **toutes** les sections (pas de re-nav). `SectionSelectors` porte ce `windowIndex` global + les deux **tris podium** (axe indépendant).
  - **Sections FormStats (Indicateurs / Records / Forme & séries)** : reçoivent les stats **all-time** (`…ByWindow[0]`) et sélectionnent la `FormStats` de la fenêtre via `windowForm(stats, index)`, fonction privée de `StatsFullScreen` (`allTimeForm`/`recentForm5`/`recentForm10`) → valeur de la fenêtre + **delta % vs all-time** (flèche ↗/↘ colorée ; valeurs en blanc). On garde ainsi les deltas corrects (les `FormStats` d'un objet Stats déjà fenêtré perdraient toute comparaison). `FormStats` porte par fenêtre `scoreStdDev`, `scoreMin`/`scoreMax`, `winMargin`/`lossMargin` (`Double?`, `average()` des écarts ; arrondies par `roundToInt()` à l'affichage), `bestWinStreak`/`worstLossStreak`/`top6Count`/`bot6Count`, **`penaltyPointsLost`**, en plus de winrate/score/mapsWon/shocks. En vue **Équipe**, les scores min / max sont affichés en écart et « Score moyen » = **écart** (`averageScore.warScoreToDiff(false)`) ; **Individuelles** = points/war bruts.
  - **Sections recalculées sur la fenêtre** : Bilan, Contribution (valeur + rang via `playerContributorsByWindow[windowIndex]` / `playerBaggersByWindow[windowIndex]`), Distribution (`positionDistributionFor(null)` sur la Stats déjà fenêtrée — pas de double `takeLast`), Tops/Bots (`teamMapStatsByWindow[windowIndex]`), Podiums circuits/adversaires (`…OpponentsByWindow[windowIndex]` + `Stats` fenêtrée), Contributeurs (`contributorsByWindow[windowIndex]`) — toutes lisent l'index global et se mettent à jour ensemble.
  - **Tri podiums** : `Occurrences` (défaut) / `Winrate` / `Score` — **axe indépendant de la période**, conservé en plus du filtre (cf. ci-dessous) ; repris, avec la période, par le classement entier.
- **Grilles régulières + hauteur totalement figée** : `MetricTiles` (Indicateurs & Records) dispose `columns` colonnes à poids égal ; chaque tuile réserve **la ligne de progression** (`Box(height(…))` (hauteurs dérivées de la taille de police en sp via `LocalDensity`, calculées en ligne)) **ET le libellé sur 2 lignes** (`Box(height(…))`), occupés même vides → toutes les tuiles ont exactement la même hauteur, qu'un libellé passe sur 1 ou 2 lignes et qu'un delta soit présent ou non ; **aucun redimensionnement** au changement de fenêtre.
- **Podiums (tri 3 dimensions, Occurrences par défaut)** : « Meilleurs / pires circuits » et « adversaires » en **Top 3 / Flop 3, chacun sur UNE ligne** (`PodiumRow`). Sélecteur `Occurrences | Winrate | Score` (défaut Occurrences) :
  - **Occurrences** : circuits → `Stats.topMapsByCount`/`flopMapsByCount` (tri `TrackStats.totalPlayed`, sans seuil MIN_RANKING_SAMPLE) ; adversaires → tri `warStats.warsPlayed` sur **tous** les adversaires. Libellés **« Plus / Moins joués »** (circuits) et **« Plus / Moins affrontés »** (adversaires) au lieu de Top/Flop : ce tri n'est pas un classement de performance.
  - **Winrate / Score** : classements existants (seuil `MIN_RANKING_SAMPLE` appliqué). Score : `userId` ⇒ position moyenne du joueur (circuits) / score du joueur (adversaires), sinon score/écart d'équipe.
  - **Top et flop disjoints** : le flop est la queue du même tri privée des 3 premiers (`List<T>.flopExcludingTop()`, `ListExtension.kt`) ; avec moins de 6 éléments classables, le flop compte moins de 3 entrées et affiche le message de dégradation.
  - **Dégradation propre par période** : sur une **fenêtre réduite** (5/10 dernières), le seuil `MIN_RANKING_SAMPLE` peut vider le tri Winrate/Score alors que les Occurrences restent peuplées. Traitement **purement affichage** (le seuil VM est **inchangé**, `stats-calculs.md`) dans `StatsFullScreen` : les cartes ne se masquent que si **aucune** entrée n'est classable **tous tris confondus** ; le helper `PodiumOrMessage(label, entries)` (`ui/stats/MKPodiumSectionCard.kt`) ne rend un `PodiumRow` **que si le podium est complet (3 entrées)**, sinon un **message** (`stats_podium_not_enough`) — jamais de podium partiel incohérent.
  - **`PodiumCell` (partagée circuit/adversaire/joueur)** — extraite dans **`ui/stats/MKPodiumCell.kt`** (`PodiumEntry`/`PodiumRow`/`PodiumCell`/`initialsOf`), **mutualisée** entre les podiums du pôle Stats et les **grilles du pôle Classements**. Image en haut : illustration `Maps.picture` arrondie (circuit) > logo `MKAsyncImage` cercle (adversaire) > **pastille d'initiales** (joueur) > `default_logo` ; nom (2 lignes), tag de circuit éventuel (`PodiumEntry.tag`), puis **lignes de stats empilées** (libellé → valeur). `PodiumRow(entries, onClick)` (3 cellules au plus) : `onClick` optionnel (Classements → fiche stats) ; nom et valeurs en blanc (les initiales restent blanches sur leur pastille colorée). L'entrée de podium d'un adversaire est construite par `toPodiumEntry` (`extension/OpponentRankingExtension.kt`), partagé entre Stats et Classements ; `RankingItem` vit dans `model/local/RankingItem.kt`.
- **Records & séries** : `RecordsTilesCard` — **grille 3 lignes × 2 colonnes** sur la période globale (ligne 1 amplitude `min`|`max`, ligne 2 record V | record D, ligne 3 Top6 | Bot6). La « série en cours » n'y est **plus** (déjà dans « Forme & séries »).
- **Pénalités** : les Indicateurs affichent « Points perdus en pénalités » (par fenêtre via `FormStats.penaltyPointsLost`) ; l'amplitude est dans Records.
- **Distribution des positions** : sur la période globale ; barres dans une **zone de hauteur minimale commune** ancrées `BottomCenter` (ligne de base commune) → labels de position **alignés horizontalement**.
- **Répartition des indicateurs** : contribution → carte dédiée ; régularité, marges V/D, **pénalités** → Indicateurs ; amplitude → Records. Pas de rythme de war ni de comparatif 12/24 (choix produit). La distribution est le graphe `DistributionChart`.
- **Nom en en-tête** : en vue Équipe (comme sur l'Accueil), `MKCTeam?.statsName(rosterId, multiRosterEnabled)` (`extension/MKCTeamExtension.kt`) donne le nom du roster quand les stats n'en couvrent qu'un (Multi-roster désactivé ou un seul roster mkworld), sinon celui de l'équipe ; le pseudo passe par `displayName`.
- **États vides** : « Tout l'historique » (`selectedSeasonNumber == null`) affiche `period_empty`, une saison `empty_wars` (Stats, Classements, Wars, Accueil). Classements : recherche ou minimum > 1 → `search_no_result` ; onglet avec des entrées toutes sous le seuil (`State.hasEntries`) → `rankings_below_sample`.
- **Rendu** (`ui-components.md`) : cartes translucides, eyebrows, tuiles (grilles régulières), barre V/N/D proportionnelle, flamme de séries, histogramme P1→P12 + pied Top6/Bot6, contributeurs, podiums 3-par-ligne. En-tête : vignette photo joueur / logo équipe via `MKAsyncImage` (fallback initiales/`default_logo`). **Pas de pastille « Nouveau »**. Pas de nombre de courses dans l'en-tête.
- **Navigation** : pôle Stats → `StatsFullScreen(showTabs = true)` (route `Home/Stats`) ; route racine `Statsfull/{userId}/{kind}` → `StatsFullScreen(showTabs = false)`, ouverte depuis l'onglet Joueurs des Classements.

**Bouton info sur chaque indicateur — TOUJOURS actif.** Composant partagé unique
`ui/stats/MKStatInfoButton.kt` (`ui-components.md`, **conservé**) : pastille ronde de 23 dp, calée en haut à
droite d'une cible tactile de 48 dp (rôle bouton), portant l'icône `ic_info.xml`
(ⓘ), calée en haut à droite de la tuile d'une stat ; au clic, **réutilise `MKDialog`** (aucun nouveau
dialog) avec `title` = libellé, `message` = explication, bouton **Fermer** + `onDismiss`.
État d'ouverture en `rememberSaveable` **local au bouton** (`ui-compose.md`, pur état UI éphémère,
pas de re-navigation). **Chemin de rendu réel = `screen/stats/full/StatsFullScreen.kt`** :
la data class `MetricTile` porte un champ optionnel `info: String? = null` et `MetricTileCell`
émet le bouton en haut à droite de la tuile quand il est renseigné → couvre `IndicatorsCard` (Détails
équipe / Indicateurs) **et** `RecordsTilesCard` (Records & séries) d'un seul câblage. Les 18
explications sont des string resources `info_*` (`res/values/` + `values-fr/`).

**Périmètre 12p** : les stats de l'app restent **12p uniquement** (support 24p différé ;
l'Accueil limite aussi ses 3 derniers résultats au 12p).

**Tri chronologique (garanti en amont + factorisé)** : `war.id` est un timestamp
(`WarDetails.date = Date(war.id)`). L'ordre chronologique est **garanti à la source**
par `WarDao.getAll()` — `SELECT * FROM WarEntity ORDER BY CAST(id AS INTEGER) ASC`
(`id` stocké en TEXT ; `CAST` en INTEGER pour un tri **numérique** et non
lexicographique) — donc tous les consommateurs (VM stats)
reçoivent les wars déjà triées. `Stats.chronologicalWars` (et le miroir
`chronologicalScores`) re-trie `warScores` par `war.war.id` croissant par sécurité
(idempotent) : c'est la **source unique de tri** partagée par les séries et la forme
récente (`takeLast(n)`) — aucun tri parallèle. Résultat de war via
`WarDetails.outcome()` (12p : signe de l'écart net ; 24p : hôte dans le top 2 nets, égalité de frontière défavorable) ;
marges via `scoreMargin()` (mode-aware, cf. 9.7).

### 9.12 Fiches détail Adversaire & Circuit (`screen/stats/opponent/`, `screen/stats/map/`)

Fiches profil atteintes depuis le pôle Classements. **12p uniquement**. **Sélecteur Indiv/Équipe** réactif (`ui-compose.md`) sur chaque fiche.

- **Mode Indiv/Équipe** : chaque VM porte un `MutableStateFlow<Boolean> isIndiv`, à `false` (Équipe) à l'ouverture ; le sélecteur (`MKSegmentedSelector` partagé ; libellés courts **« Joueur »/« Équipe »**) appelle `onModeChange(indiv)`, qui bascule le flow. Le flow des wars est **`combine`** avec `isIndiv` → recalcul du `Stats`/`MapStats` scopé au joueur courant (userId = `dataStoreRepository.mkcPlayer.id` en Indiv, `null` en Équipe) sans re-navigation. Les routes des fiches ne portent aucun `userId`.
- **Cartes partagées** : primitives de carte translucide **extraites** dans **`ui/stats/MKStatCard.kt`** (`ui-components.md`) — `StatCard` (+ `titleTrailing`), `Eyebrow`, `StatHeaderCard`, `BalanceCard`, `winrateColor(Double)` (privée, comme `WinTieLossBar` ; `StatTiles`/`StatTile` sont privés à `MapDetailScreen.kt` ; rouge < 50 / blanc = 50 / vert > 50, teinte par défaut du winrate de `BalanceCard`). `StatsFullScreen` importe ces versions publiques. **`BalanceCard`** sert les fiches Adversaire et Circuit et la carte « Bilan » de `StatsFullScreen` (`StatsBalanceCard`) ; paramètres optionnels `subtitle` (sans lui, le résumé V/N/D prend sa place), `delta` de winrate, `winrateTint` (vert fixe sur Stats), `titleTrailing` (lien « Résultats → »). Sans résultat (V+N+D = 0), le pourcentage est remplacé par « - ». `StatHeaderCard` attend un chemin de logo **relatif** et le préfixe lui-même. Paramètre optionnel `tag` (circuit) rendu en italique sous le nom ; `avatarInitials` (joueur) remplace la pastille par `PlayerMedallion`, `logo` servant de photo.
- **`OpponentDetailScreen` + `OpponentDetailViewModel`** (route `Opponent/{teamId}/{season}/{kind}`, `Factory(teamId, seasonNumber, kindFilter)`) : `getWars()` **combiné à `getSeasons()`** puis **`filterBySeason(season)` AVANT tout** (`seasonNumber` propagé depuis le classement d'origine, `null`/`all` = tout l'historique) × `isIndiv` × `tracksSort`, périmètre roster (cf. ci-dessous), filtre 12p face à l'opposant (`teamId in teamOpponent`) (+ wars du joueur en Indiv), `withFullStats(teamId, userId)`. **Séries & scores** = grille **3×2** (`StreaksScoresCard` local) : L1 *Score* (Équipe = `averageScoreDiff: Double`, moyenne de `scoreHostWithPenalties − scoreOpponentWithPenalties` affichée par `toSignedString()`, verte / rouge, blanche si « 0 » ; Indiv = `stats.averagePoints` = score du joueur car `withFullStats(userId)` met `warScores` = points joueur ; `playerAverageScore: Double?`, `null` sans war jouée en entier (`warScores` vide) → « - ») · *Série en cours* ; L2 `bestWinStreak` · `worstLossStreak` ; L3 *Shocks obtenus* · *Shocks/War* (`shocksPerWar` = `totalShocks` ÷ nombre de wars ; en Indiv, les wars où le joueur a couru, partielles comprises), `shocksPerWar: Float?`, `null` sans war → « - » ; de même `BalanceCard` affiche « - » en blanc quand V+N+D = 0), les deux cellules L3 avec l'illustration `R.drawable.shock` à gauche. **Circuits contre eux** : `MutableStateFlow<SortType> tracksSort` (réutilise l'enum `SortType` de `StatsRankingViewModel`), `onTracksSortSelected` bascule ; le calcul lourd (stats, pilotes, baggeurs, lectures Room hors `Default`) est **découplé du tri** : `tracksSort` est combiné **après** le calcul et `State.withTracksSort(sort)` ne recalcule que `topTracks`/`flopTracks`/`allTracks` ; `stats.maps` trié selon le sélecteur (Occurrences=`totalPlayed`, Winrate=`winRate`, Score=`sortedByTrackScore` : position moyenne en Indiv, `teamScore` sinon) → `allTracks` = liste triée, limitée aux circuits ≥ `MIN_RANKING_SAMPLE` manches pour Winrate/Score, complète pour Occurrences ; `topTracks`/`flopTracks` = podium disjoint (`take(3)` / `flopExcludingTop()`) sur cette même liste (Occurrences : libellés « Plus / Moins joués »). La carte reste affichée dès qu'un circuit existe (`stats.maps` non vide ; un tri sous le seuil dégrade en message). **Pilotes / baggeurs contre eux** (vue Équipe) : `played` = wars où le joueur a couru au moins une course (`warsByPlayer`) ; position moyenne, winrate par course et seuil des pilotes portent sur toutes leurs courses (`computePilots`) ; `computeBaggers` compte les éclairs de toutes les courses du joueur, rapportés à tous les shocks de l'équipe contre l'adversaire. « Shocks obtenus » et « Voir par période » incluent les wars partielles. Nom/tag = roster, avatar = équipe (`ui-roster-player.md`).
- **`MapDetailScreen` + `MapDetailViewModel`** (route `Map/{trackIndex}/{season}/{kind}`, `Factory(trackIndex, seasonNumber, kindFilter)`) : `getWars()` **combiné à `getSeasons()`** puis **`filterBySeason(season)` AVANT tout** (cf. fiche adversaire) × `isIndiv`. Périmètre roster (cf. ci-dessous). **Scores moyens** = *score d'ÉQUIPE* + *position du JOUEUR courant* **FIXES** (via un `MapStats(userId = currentUserId)` indépendant du mode ; « - » si le joueur n'a jamais couru le circuit) + *shocks obtenus* **DYNAMIQUE** (`mapStats.shockCount` scopé mode). Pas de carte/label **coupe**. **Classement des pilotes** (`computePilots`, **membres uniquement** — alliés `rosterId == "-1"` exclus —, **seuil `Stats.MIN_RANKING_SAMPLE`** de manches, tri par **position moyenne croissante** ; `played` et winrate en infos secondaires) → podium Top3/Flop3 + liste complète, **mode Équipe uniquement** (masqué en Indiv). Sections détaillées mode-scopées.
- **Périmètre roster** : les fiches Adversaire et Circuit appliquent `forRoster` (roster mkworld du joueur et réglage multi-roster), comme les classements d'origine.
- **Sections détaillées mutualisées** (`ui/stats/MapStatsSections.kt`, `LazyListScope.mapStatsDetailSections(MapStats)`, aux deux fiches) : **Répartition des positions** (`ui/stats/MKDistributionCard.kt` : `DistributionChart`/`DistributionFooter` **extraits** de `StatsFullScreen`) et **Top/Bot 5→2** (`ui/stats/MKTopBottomStatsCard.kt` : `TopBottomColumns`). Les **shocks** ne sont plus une section autonome (intégrés à « Séries & scores » / « Scores moyens »). Alimentées par `MapStats.positionDistribution` (positions du joueur en Indiv, de l'ÉQUIPE hôte sinon) et `topsTable`/`bottomsTable`.
- **Classements complets** (`OpponentTracksRankingScreen` et `MapPilotsRankingScreen`, texte des cellules en blanc) : utilisent la grille **`ui/stats/PodiumGrid.kt` `podiumRows`** (extraite de `StatsRankingScreen`, `ui-components.md` ; `keyPrefix` distingue les clés quand elle est appelée plusieurs fois dans la même liste, comme les sections Membres / Alliés des Classements). `OpponentTracksRankingScreen` partage l'instance du VM de la fiche (`getBackStackEntry` de la route `Opponent/…` comme `ViewModelStoreOwner`) : mode et tri sont conservés. `MapPilotsRankingScreen` crée sa propre instance (clé suffixée, portée par son entrée de navigation). `OpponentTracksRankingScreen` affiche le **même sélecteur de tri** (`TracksSortSelector` interne au package, `onDark=false`), et le message `stats_podium_not_enough` sous le sélecteur si aucun circuit n'atteint le seuil. Cartes podium Top3/Flop3 des fiches via **`ui/stats/MKPodiumSectionCard.kt` `PodiumSectionCard`** (mutualisée, param `selector` optionnel pour héberger le sélecteur de tri sur la fiche adversaire, `topLabel`/`flopLabel` optionnels). Param **`completeRowsOnly`**, réservé aux classements de **circuits** et d'**adversaires** (circuits de la fiche adversaire, adversaires de la fiche circuit) : carte toujours rendue, flop disjoint du top (`flopExcludingTop`), chaque ligne via **`PodiumOrMessage`** (même fichier, partagé avec `StatsFullScreen`) — podium complet ou message `stats_podium_not_enough`. Pilotes et baggeurs prennent aussi leur flop par `flopExcludingTop()`, avec un podium partiel et un flop masqué s'il est vide. Sélecteur de tri circuits (`TracksSortSelector(isIndiv)`, `PlayerMapsRankingScreen`, `StatsFullScreen.SortSelector(scoreLabel)`) : 3ᵉ segment libellé **« Position »** en vue joueur (le tri y classe sur `averagePosition`), « Score » sinon ; sélecteur adversaires inchangé. `PodiumCell` : identité (image, nom, tag) **en haut**, lignes de stats **en bas** (`Spacer(weight(1f))`, cellules de même hauteur via `PodiumRow` `IntrinsicSize.Min`) → stats alignées entre cellules voisines.
- **Squelette des classements entiers** (`ui/stats/RankingListScreen.kt`) : `RankingListScreen(title, onBack, loading, isEmpty, header, content)` (`BaseScreen`, chargement, état vide `MKEmptyState(stats_no_data)`, `header` optionnel puis `RankingFrame`) et `ColumnScope.RankingFrame(content)` (`LazyColumn` sur cadre `mkCard`, cellules blanches) ; `RankingListScreen` sert aux 6 écrans `Opponent*RankingScreen` / `Map*RankingScreen` ; `PlayerMapsRankingScreen` et `PlayerOpponentsRankingScreen`, comme `StatsRankingScreen`, n'utilisent que `RankingFrame`.
- **Routage** : `RootScreen.onStats` dispatche `PlayerStats`→`Statsfull/{userId}/{kind}` (`StatsFullScreen(showTabs = false)` centré sur le joueur cliqué, sélecteur Indiv/Équipe masqué), `OpponentStats`→`Opponent/{teamId}/{season}/{kind}`, `MapStats`→`Map/{trackIndex}/{season}/{kind}` ; sous-routes `…/{kind}/Tracks`, `…/{kind}/Pilots`, `…/{kind}/Baggers`, `…/{kind}/Opponents` (`season` **`StringType`**). **Propagation de la saison** : `StatsType.OpponentStats`/`MapStats` portent `seasonNumber: Int?` (défaut `null`), rempli par `StatsRankingScreen` avec `state.selectedSeasonNumber` ; `RootScreen` l'encode en segment de route (`seasonNumber ?: Routes.ALL_SEASONS`) et le redécode côté factory via le helper top-level `String?.toSeasonNumber()` (`"all"`/null → `null`, sinon le numéro). Les trois `StatsType` émis par `StatsRankingScreen` (seul émetteur d'`onStats`) sont tous routés vers des fiches dédiées ; le `when(type)` de `RootScreen.onStats` est donc **exhaustif sur les 3 membres**. La sealed class `StatsType` (`PlayerStats`/`OpponentStats`/`MapStats`) vit dans `screen/stats/StatsType.kt`.
- **Lien « Résultats → » de `StatsFullScreen`** : lien passé en `titleTrailing` de `BalanceCard` dès qu'`onResults` est non nul (onglet Individuelles) → **toujours visible** (pôle Stats `showTabs=true` ET fiche `statsfull` `showTabs=false`). Son `onResults` ouvre l'**historique filtré par joueur** via la route **du graphe racine** `Home/WarList/{userId}/{kind}` (`Home/WarList` n'existe que dans le NavHost interne de `HomeScreen`, introuvable depuis le graphe racine où vit `Statsfull`). Câblage : la route `Statsfull/{userId}/{kind}` passe `Home/WarList/$userId/{kind}` (ce joueur) ; le pôle Stats (`Home/Stats`) remonte au graphe racine via un callback `HomeScreen.onResults` → `Home/WarList/me/{kind}` (joueur courant). Filtrage côté `WarListViewModel` (`@AssistedInject`, `@Assisted userId: String?`) : `userId` `null`/`me` = pas de filtre participation (ou joueur courant selon le contexte), sinon `WarEntity.hasPlayer(userId)`. **War en cours & historique** : la war en cours **n'apparaît jamais** dans `WarListScreen` — non par un filtre, mais parce qu'elle **n'est écrite dans Room qu'à la VALIDATION** (`CurrentWarViewModel.onValidateWar` → `databaseRepository.writeWar(WarEntity(war))`) ; tant qu'elle est « en cours » elle vit seulement dans `currentWars/{rosterId}` (Firebase) + DataStore, donc hors de `getWars()`. La reprise d'une war en cours se fait uniquement depuis l'Accueil (bannière `CurrentWarBanner` de `WelcomeScreen`). `WarListViewModel` conserve `state.currentWar` (issu de `listenToCurrentWar(rosterId)`, combiné à `getWars()` via `flatMapLatest { combine(...) }`) **uniquement pour le gating** du bouton « Créer une war » (masqué si `currentWar != null`) — pas pour filtrer la liste.  Back = `popBackStack` → retour à `StatsFullScreen` (`ui-bottom-nav.md`). Le lien « Résultats → » est aussi présent sur l'onglet Individuelles du pôle Stats ; le pôle Wars n'a pas de bannière « Reprendre » (décisions produit).

---

## 10. Persistance

### Room — `MKDatabase` (nom `mk_db`, version 11)

Instance et DAO fournis par `DatabaseModule` (§4).

```kotlin
@TypeConverters([WarTrackConverter, WarPenaltyConverter, StringConverter, WarScoreConverter, RosterInfoConverter])
@Database(entities = [WarEntity, PlayerEntity, TeamEntity, SeasonEntity, TournamentEntity], version = 11,
    autoMigrations = [AutoMigration(from = 10, to = 11, spec = MKDatabase.DeleteWarCreatedDate::class)])
```

- **`fallbackToDestructiveMigration()`** — l'AutoMigration 10→11 (`DeleteWarCreatedDate` : suppression d'une colonne de `WarEntity`) conserve la base ; une montée de version sans migration déclarée, dont toute version antérieure à 10, efface les données locales (ré-hydratées depuis Firebase/MKCentral au prochain fetch). Schémas exportés dans `app/schemas/` (règles : `data-room.md`).

**Entités** :

| Entité | Colonnes (PK = `id`) |
|---|---|
| `PlayerEntity` | id, name, country, **role** (Int — valeur `Role.firebaseValue` : 2 = leader/manager, 1 = admin, 0 = membre), currentWar, **rosterId** (`ALLY_ROSTER_ID` = `"-1"` = allié, `PlayerEntity.isAlly`), discordId, avatar? (chemin relatif MKCentral) |
| `TeamEntity` | id (= **teamId**), name, tag, color?, logo?, **rosters** (`List<RosterInfo>` = `{id, nom, tag}` des rosters mkworld — résolution `rosterId → équipe/roster`) |
| `WarEntity` | id, teamHost?, teamOpponent (List<String>), warTracks?, penalties?, scores?, tournamentId? (null = amical) |
| `SeasonEntity` | PK composite (teamId, number), start, end? (null = saison en cours) |
| `TournamentEntity` | id (= `Tournament.name`, pas l'id MKCentral qui change à chaque saison), mkcTournamentId, seasonName, description, ruleset (Markdown), dateStart?/dateEnd? (epoch s), organizer?, mode?, descriptionTranslated?, rulesetTranslated?, translationLanguage? (code ML Kit) |

`PlayerEntity` est une **`data class`** (`equals`/`hashCode` par valeur, comparaison par contenu des listes et `State` qui la portent). Elle a deux constructeurs (`MKCPlayer` avec flag `isAlly`, et `MKCTeamPlayer` où `leader || manager → Role.LEADER.firebaseValue`). Le rôle est l'enum `Role` (`model/firebase/Role.kt` : `MEMBER`/`ADMIN`/`LEADER`, `firebaseValue` 0/1/2 persisté, `labelRes`, `fromFirebase(Int)` repli `MEMBER`) ; l'allié est défini une seule fois dans `extension/PlayerEntityExtension.kt` (`ALLY_ROSTER_ID`, `PlayerEntity.isAlly`).

**DAO** (requêtes verbatim notables) :

```sql
-- PlayerDao
SELECT * FROM PlayerEntity
SELECT * FROM PlayerEntity WHERE id=(:id) LIMIT 1
UPDATE PlayerEntity SET currentWar=(:currentWar) WHERE id=(:id)
UPDATE PlayerEntity SET currentWar='' WHERE currentWar=(:warId)  -- releaseCurrentWar
UPDATE PlayerEntity SET role=(:role)         WHERE id=(:id)
UPDATE PlayerEntity SET rosterId=(:rosterId) WHERE id=(:id)
DELETE FROM PlayerEntity
-- + @Upsert ; suppression unitaire : DELETE FROM PlayerEntity WHERE id=(:id)
```

`TeamDao` : `getAll()` (Flow) + `bulkInsert` + `clear()`. `WarDao` : `getAll()` (Flow, trié `CAST(id AS INTEGER) ASC`) + `bulkInsert`/`insert` + `delete(ids)` (purge ciblée de la synchro) + `clear()`. Les requêtes `SELECT` renvoient des `Flow` (réactives) ; les mutations sont `suspend`. Seul `PlayerDao` expose `getById` (lu par `getPlayer`). `SeasonDao` : `getAll()` (Flow, trié par numéro) + `bulkInsert` + `clear()`. `TournamentDao` : `getTournaments()` / `getTournament(id)` (Flow) + `upsert`.

**TypeConverters** (Moshi) : chacun étend `MoshiListConverter<T>` (`database/converters/MoshiListConverter.kt`), qui construit un `adapter<List<T>>` avec `KotlinJsonAdapterFactory` ; les sous-classes ne déclarent que les `@TypeConverter` (types concrets exigés par Room) qui délèguent à `encode` / `decode` (try/catch → log Crashlytics + `emptyList()` en cas d'échec). `WarTrackConverter` ajoute un **`NumberToIntAdapterFactory`** custom (force tous les nombres JSON en `Int`, **tolère les tokens `STRING` numériques** et **ignore les tokens inconnus** via `skipValue()`, robustesse vis-à-vis des types Firebase).

### Proto DataStore (war en cours + profil/équipe)

Trois fichiers `.pb`, sérialiseurs dans `serializers/` (`ProtoSerializer<T : MessageLite>(defaultValue, parse)` générique, instancié par proto ; `CorruptionException` sur corruption) :

| Délégué Context | Fichier | Proto (schéma `proto/`) | Modèle exposé |
|---|---|---|---|
| `mkcPlayerDataStore` | `mkc_player.pb` | `MKCPlayerProto` | `MKCPlayer` |
| `mkcTeamDataStore` | `mkc_team.pb` | `MKCTeamProto` | `MKCTeam` |
| `warDataStore` | `war.pb` | `WarProto` | `War?` (filtré `id != 0L`) |

Schémas `.proto` en `proto3`, option lite, classes générées dans le package `fr.harmoniamk.statsmkworld.proto` ; les identifiants MKCentral sont des `int64` ; les numéros des champs non mappés sont `reserved` (jamais réattribués) ; `mkc_team.proto` importe `mkc_player.proto` et les joueurs d'équipe réutilisent `MKCDiscordInfoProto` / `MKCFriendCodeProto`. Chaque `dataStore` déclare un `ReplaceFileCorruptionHandler` qui retombe sur la valeur par défaut du sérialiseur si le fichier est corrompu (le DataStore de préférences retombe de même sur des préférences vides). `WarProto` (dont `tournament_id = 7`) → `WarTrackProto`(index `repeated int32`) → `WarPositionProto` / `WarPenaltyProto` / `WarScoreProto` / `ShockProto`. Les champs optionnels absents relus des protos MKCentral valent `null`, pas `""` (`MKCTeam.logo`, `MKCUserSettings.aboutMe`, `MKCFriendCode.description`, `MKCPlayer.discord`, `MKCPlayer.userSettings`). Le flux `mkcPlayer` émet `null` tant qu'aucun joueur n'est enregistré (`id == 0L`).

### Preferences DataStore (`name = "datastore"`)

| Clé | Type | Accès | Défaut |
|---|---|---|---|
| `access_token` | String | `accessToken` / `setAccessToken` | — |
| `oauth_state` | String | `setOAuthState` / `consumeOAuthState` (compare et efface) | — |
| `oauth_verifier` | String (`code_verifier` PKCE de la dernière demande d'autorisation) | `oauthVerifier` / `setOAuthState` | vide |
| `lastUpdate` | Long | `lastUpdate` / `setLastUpdate` | 0 (`1` = `NEVER_FULLY_SYNCED` : session ouverte sans synchro complète, date non affichée) |
| `matrixMode` | Boolean | `matrixMode` / `setMatrixMode` | false |
| `notificationsEnabled` | Boolean | `notifEnabled` / `setNotificationsEnabled` | **true** |
| `multiRosterEnabled` | Boolean | `multiRosterEnabled` / `setMultiRosterEnabled` | **true** |
| `firstTimeAskingNotifications` | Boolean | `notifAlreadyRequested` / `setNotifAlreadyRequested` | — |
| `is24PEnabled` | Boolean | `is24PEnabled` | false |
| `clearTeamOnWarStart` | Boolean | `setClearTeamOnWarStart` / `consumeClearTeamOnWarStart` | false |
| `pendingWars` | Set<String> (ids de wars validées à envoyer : RTDB n'en a pas confirmé la réception) | `pendingWars` / `addPendingWar` / `markWarsSent` / `removePendingWars` | vide |
| `pendingWarEnds` | Set<String> (ids de wars validées dont la fin reste à confirmer) | `pendingWarEnds` / `addPendingWar` / `removePendingWars` (retire les deux marques) | vide |
| `unsentCurrentWar` | Int (empreinte de la war locale dont RTDB n'a pas confirmé la réception) | `hasUnsentCurrentWar` / `setCurrentWar` / `confirmCurrentWar` / `deleteCurrentWar` | absente |

`is24PEnabled` n'a plus de setter : il reste `false`, donc les classements (`StatsRankingViewModel`) restent en 12p.

---

## 11. Repositories

### DataStoreRepository
Façade des préférences et des trois DataStore proto (cf. §10). Les clés de préférences sont centralisées dans l'objet privé `PrefKeys` (`DataStoreRepository.kt`). Setters `suspend`, getters `Flow`. `consumeOAuthState(state)` compare et efface le `state` OAuth dans une seule édition (`false` s'il est vide ou différent). `mkcPlayer` et `mkcTeam` émettent `null` sans joueur ou équipe enregistrés (id 0) ; `clearPlayer()` / `clearTeam()` effacent le seul proto concerné ; `hostTeamId(hostRosterId)` donne l'id de l'équipe qui porte ce roster : l'équipe en cache, à défaut une équipe de Room (le repository dépend de `DatabaseRepository`), à défaut le roster mkworld correspondant du compte (`null` sinon). Méthodes notables : `setCurrentWar(War)` (écrit `WarProtoMapper.toProto(war)`), `deleteCurrentWar()`, `clearAll()` (déconnexion : vide toutes les préférences — token Discord, notifications, multi-roster, matrix, dernière synchro, 24p — puis réinitialise les protos joueur et équipe et supprime la war en cours ; `PlayerProfileViewModel.onLogout` l'appelle après le vidage de Room, dans `FetchUseCase.closeSession`, et avant la révocation du token).

### FirebaseRepository
Accès RTDB **+ authentification anonyme**. `suspend fun signInAnonymously(): Boolean` (opération one-shot, `Task<T>.awaitResult()` de `extension/TaskExtension.kt`, pont `Task` → coroutine partagé avec les écritures, Remote Config et la traduction — cohérent avec `awaitSnapshot()`, borné à 10 s par `withTimeoutOrNull` ; `true` sur succès, `false` sur échec ou délai dépassé, jamais d'exception propagée) déclenche, sous un `Mutex` (une connexion à la fois, `true` immédiat si un utilisateur existe ; l'attente du verrou compte dans le délai), `Firebase.auth.signInAnonymously()` pour obtenir un **UID Firebase** persistant sur l'appareil, référençable dans la variable `auth` des règles de sécurité RTDB. `isUserConnected(): Boolean` = `Firebase.auth.currentUser != null`. L'auth anonyme **ne remplace pas** Discord OAuth (identité métier MKCentral) ; elle ne sert qu'à autoriser l'accès RTDB. Appelée à chaque login (`LoginUseCase`), au démarrage si `!isUserConnected()` (`MainViewModel`), avant chaque lecture `.get()` (helper `DatabaseReference.read()`) avant la pose de l'écouteur `listenToCurrentWar` et avant chaque écriture — l'UID est perdu après une réinstallation, on ne le suppose donc jamais stable. Un échec (réseau) n'est logué dans Crashlytics que par `LoginUseCase` (`MainViewModel` ignore le résultat) et **ne bloque pas** la navigation.

**Toutes les autres méthodes sont `suspend` sauf `listenToCurrentWar`** (seul flux réactif, en `Flow`). Les lectures `.get()` sont attendues via un helper `Task<DataSnapshot>.awaitSnapshot()` (`Task.awaitResult()` sous `withTimeoutOrNull(10 s)` ; `null` si échec **ou dépassement du délai** hors ligne → pas de crash) ; les écritures `writeUser`, `deleteUser`, `writeWar(teamId, war)`, `deleteWar`, `writeAlly`, `deleteAlly`, `writeSeasons`, `updateUserRole`, `updateUserIdentity`, `updatePlayerCurrentWar`, `upsertUser`, `replaceWarTeamIds` et `writeWarTournament` renvoient un `Boolean` via `Task<Void>.awaitWrite()` (`true` au succès, `false` à l'échec ou au dépassement de **10 s** : hors ligne, l'écriture reste en file RTDB et sera rejouée, d'où les lectures préalables qui conditionnent les écritures) ; l'appelant ne touche Room qu'après `true`. `writeTags` renvoie `null` sans réponse en 10 s, `false` sur refus. Les autres écritures (`writeWar(war)`, `writeCurrentWar`, `releaseCurrentWar`, `deleteCurrentWar`) restent fire-and-forget (elles n'attendent que l'auth). `currentUid()` donne l'UID anonyme (vide sans session). `upsertUser` et `updatePlayerCurrentWar` n'écrivent rien si la lecture préalable échoue (hors ligne). Les getters de liste `getWars` et `getAllies` renvoient `null` si la lecture échoue (liste vide si le nœud est absent) : un appelant ne purge jamais le cache sur `null`. `getMembers` (nœud `users/`) distingue de même l'échec (`null`) du nœud absent (liste vide). Chemins exacts :

| Méthode | Chemin RTDB | Accès |
|---|---|---|
| `getMembers(teamId)` | `users/{teamId}` | `.get()` (suspend) ; `null` si la lecture échoue |
| `getRole(teamId, id)` | `users/{teamId}/{id}` | `.get()` ; `null` si la lecture échoue, Membre si le nœud est absent (utilisé par `CurrentRoleUseCase` et `PlayerProfileViewModel`, qui retombe sur le rôle Room en cas d'échec) |
| `upsertUser` / `deleteUser` | `users/{teamId}/{id}` | `upsert` (lecture + `setValue` si absent, `updateChildren` sinon : `name`, `discordId`, `role=2` si leader ou manager MKCentral ; nœud sans `id` complété avec `id` et `role`), écriture attendue, `false` si lecture ou écriture en échec / `removeValue` |
| `writeUser(teamId, user)` | `users/{teamId}/{id}` | `setValue` (écrase le rôle) : transferts seulement |
| `updateUserRole(teamId, id, role, absent)` | `users/{teamId}/{id}` | lecture préalable, puis `updateChildren({role})` si le nœud est lisible ; nœud absent ou illisible : `updateChildren({id, name, role, discordId})` d'après `absent`, `discordId` écrit seulement s'il est non vide (`currentWar` préservé). `false` si lecture ou écriture en échec, ou nœud illisible sans `absent` |
| `updateUserIdentity(teamId, id, name, discordId)` | `users/{teamId}/{id}` | `updateChildren({name, discordId})`, rôle et `currentWar` préservés |
| `updatePlayerCurrentWar(teamId, player, currentWar)` | `newAllies` (si `player.isAlly`) sinon `users` `/{teamId}/{id}` | `updateChildren({currentWar})` si le nœud est lisible ; absent : `setValue(User)` construit depuis la `PlayerEntity` ; illisible (sans `id`) : `updateChildren({id, name, role, currentWar, discordId})`, `discordId` seulement s'il est non vide ; aucune écriture si la lecture échoue ; renvoie `false` si la lecture ou l'écriture échoue ; engagement (`currentWar` non vide) émis mais non confirmé → `releaseCurrentWar` à sa suite |
| `releaseCurrentWar(teamId, playerId, isAlly)` | `users` ou `newAllies/{teamId}/{id}` | `updateChildren({currentWar: ""})` **sans lecture** (`suspend` pour l'auth seule, écriture non attendue, mise en file par le SDK hors ligne ; un joueur absent de RTDB reçoit un nœud `{currentWar:""}`) |
| `getWars(teamId)` | `wars/{teamId}` | `.get()` ; `null` si la lecture échoue — lecture typée, nœud enfant rejeté si `toWar()` renvoie `null` (`mapNotNull`) |
| `writeWar(war)` | `wars/{war.teamHost}/{war.id}` | `setValue` sous le roster hôte de la war (le roster du compte peut avoir changé), sans attente ; au succès, retire la war de `pendingWars` et `pendingWarEnds` |
| `writeWar(teamId, war)` | `wars/{teamId}/{war.id}` | `setValue` (nœud hôte **explicite** — rejeu d'une fin de war restée à envoyer, § 13, sans retrait des marques `pendingWars`) |
| `replaceWarTeamIds(teamId, warId, replacements)` | `wars/{teamId}/{warId}` | lecture préalable, puis `updateChildren` des seuls `teamOpponent/{i}`, `penalties/{i}/teamId`, `scores/{i}/teamId` à remplacer (Debug) |
| `writeWarTournament(teamId, warId, tournamentId)` | `wars/{teamId}/{warId}/tournamentId` | `setValue` du seul champ (Debug) |
| `getCurrentWar(teamId)` | `currentWars/{teamId}` | `.get()` ponctuel ; `null` si absente ou lecture en échec (`DataSnapshot.toWar()` nullable) |
| `hasCurrentWar(teamId)` | `currentWars/{teamId}` | `.get()` ; `snapshot.exists()`, `null` si la lecture échoue, `false` si aucune war |
| `listenToCurrentWar(teamId)` | `currentWars/{teamId}` | **`ValueEventListener` (temps réel)** posé sur le nœud ciblé ; émet **`null`** quand le nœud est absent/supprimé (war terminée ou annulée) ; nœud présent mais malformé (`toWar()` nul) → lecture typée, erreur loguée dans **Crashlytics**, **sans émission** ; `onCancelled` (lecture refusée par les règles RTDB) : `recordException` puis **flux fermé en erreur**, à intercepter par le collecteur (`CurrentWarViewModel` : `State.readError`, message `addwar_error_read` si rien n'est affiché ; `AddWarViewModel.createWar` : toast `addwar_error_read` sur `DatabaseException`, war non créée ; `WelcomeViewModel`, `WarListViewModel` et `WarPlayersUseCase.activeWarIds` : `.catch`, dernière valeur conservée ; quand une war est déjà affichée, `CurrentWarScreen` montre `addwar_error_read` au-dessus de la carte score ; `WarListViewModel` n'a qu'un écouteur, partagé par `shareIn` entre la war en cours et la lecture du rôle). `CurrentWarViewModel` émet `backToHome` (retour à l'accueil, `Channel` conflaté) sur `null` |
| `writeCurrentWar(war)` | `currentWars/{war.teamHost}` | `setValue` (estampille `playerHostId = mkcPlayer.id` au premier écrit si `0L`, préservé ensuite ; seul le créateur écrit, cf. `War.isCreator`) ; à l'accusé, `confirmCurrentWar` |
| `deleteCurrentWar(teamId)` | `currentWars/{teamId}` | `removeValue` |
| `syncLocalWar(teamId, war)` | (DataStore war : `setCurrentWar(fromRemote = true)` / `deleteCurrentWar`) | Aligne la war locale sur `currentWars/{teamId}` (`null` = nœud absent), cf. § 9.2 « Alignement de la war locale ». Appelé par `WelcomeViewModel` / `CurrentWarViewModel` sur chaque émission de `listenToCurrentWar`. |
| `getAllies(teamId)` | `newAllies/{teamId}` | `.get()` ; `null` si la lecture échoue, `[]` si le nœud est absent |
| `writeAlly` / `deleteAlly` | `newAllies/{teamId}/{id}` | `setValue` / `removeValue` |
| `getSeasons(teamId, strict = false)` | `seasons/{teamId}` | `.get()` — **tableau indexé**, lecture typée (`mapNotNull` + `toSeason()` nullable) ; renvoie `null` si la lecture échoue (`awaitSnapshot` → `null`) ou, avec `strict`, si une saison est illisible ; `[]` si le nœud est absent |
| `writeSeasons(teamId, seasons: List<Season>)` | `seasons/{teamId}` | `setValue(List<Season>)` (réécrit **tout** l'index : clôture + nouvelle saison) |
| `writeTags(tags)` | `tags` | `setValue` (liste intégrale `[{tag, teamId}]`, une entrée par roster ; appelé uniquement par l'action manuelle Debug, cf. `fetchTags`), écriture attendue (`Boolean?`) ; réservée par les règles aux UID de `tagWriters/` (§ 19) |

Un **allié** est un joueur extérieur à l'équipe venu jouer en renfort, à la manière d'un invité : enregistré dans `newAllies`, `rosterId = "-1"` en Room, seule définition (Classement et contributeurs compris : `PlayerEntity.isAlly`). Il a toujours `role = 0` : ses écritures (`writeAlly` avec `User(player)`, `updatePlayerCurrentWar`) n'ont pas de rôle à préserver. Le rôle (Leader 2 / Admin 1 / Membre 0) n'existe que pour les **membres** (`users`), dont `updatePlayerCurrentWar` ne modifie que `currentWar`.

`updatePlayerCurrentWar` (point unique : aiguille allié / membre selon `PlayerEntity.isAlly`) sert à engager les joueurs d'une war (création, joueur entrant d'un remplacement) ; les libérations (validation, annulation, joueur sortant) passent par `releaseCurrentWar`. `updatePlayerCurrentWar` ne touche, sur un nœud lisible, **que** le champ `currentWar` via `updateChildren`, laissant `role` / `name` / `discordId` intacts. C'est volontaire — un `setValue(user)` complet réécrivait tout l'objet et écrasait le `role` d'un membre à `0` dès que la `PlayerEntity` locale était périmée. Si le nœud n'existe pas encore (membre jamais synchronisé), elle retombe sur un `setValue` complet pour ne pas créer de nœud partiel ; un nœud sans `id` (`{currentWar:""}` laissé par `releaseCurrentWar`) est complété.

Le login utilise `upsertUser` : lecture du nœud existant, puis `updateChildren` sur `name`, `discordId`, et `role = 2` seulement si leader ou manager MKCentral (un nœud existant sans `id` est complété, `role = 0` hors direction). Cela préserve le rôle Admin (1) et le `currentWar` à chaque reconnexion. `onSwitchRole` passe par `updateUserRole` (avec l'identité Room, à défaut celle de la fiche, en `absent`) : en échec, ou si le rôle courant est illisible, toast `team_role_error`, Room et écran inchangés. `manageTransferts` passe par `writeUser` pour les seuls joueurs absents du nœud `users/` visé : un membre existant n'y est jamais réécrit (cf. `data-firebase-users.md`).

Les lectures désérialisent chaque `DataSnapshot` via `getValue(Class)` (extensions `DataSnapshot.toUser()` / `toSeason()` / `toWar()` de `extension/DataSnapshotExtension.kt`, `runCatching` → `null`). Les modèles `model/firebase` (`User`, `Season`, `War`, `WarTrack`, `WarPosition`, `WarScore`, `WarPenalty`, `Shock`) sont des data classes en `var` avec valeurs par défaut (constructeur sans argument requis par le SDK) ; la règle R8 `model.firebase.**` les conserve. Un champ de type incompatible rejette le nœud. Un champ obligatoire absent garde son défaut et fait rejeter l'élément (`User.id` vide, `Season.number`/`start` nuls, `War.id` nul, `teamHost` ou `teamOpponent` vide) ; `toWar` filtre aussi les sous-éléments invalides (piste sans `id`, position/choc sans `playerId`, pénalité/score sans `teamId`). Écart connu : un champ numérique absent vaut 0 au lieu de rejeter l'élément (`WarPosition.position`, `WarScore.score`, `WarPenalty.amount`, `Shock.count`). Un enfant invalide est ignoré, jamais d'exception qui fait échouer toute la liste. `getWars` renvoie `[]` si le nœud est absent (cas normal) et `null` si la lecture échoue ; `getSeasons` renvoie `[]` si le nœud est absent et `null` si la lecture échoue.

### SeasonRepository
Repository **dédié** à la notion de **saison**. Agrège deux sources sans repository naturel unique — RTDB (`FirebaseRepository`, source de vérité `seasons/{teamId}`) et Room (`DatabaseRepository`, cache local `SeasonEntity`) — d'où un repository propre (interface + module `@Binds @Singleton`) plutôt qu'une extension d'un UseCase partagé (`architecture.md`). Il porte aussi la saison sélectionnée, globale à l'app (`seasonFilter` / `select`, § 9.11), et trois responsabilités :

- **`fetchSeasons(teamId)`** — synchro RTDB → Room, **deux appelants** : `FetchUseCase.fetchData` (après les wars ; connexion comprise, via `LoginUseCase`) et l'**hydratation eager** de `InitStatsWorker.task` (à chaque démarrage). Toujours rattachée à l'**équipe** (`team.id`, pas le roster, comme `newAllies`/`users`). Lecture en échec (`getSeasons` → `null`) : renvoie `false` sans toucher RTDB ni Room ; sinon (retour `true`) (y compris nœud absent, liste vide) le cache Room est rafraîchi depuis RTDB (`clearSeasons()` + `writeSeasons(List<SeasonEntity>)`, vide si le nœud est absent) ; jamais d'écriture RTDB (aucun seed). La purge + réécriture Room (`replaceCache`, partagée avec `startNewSeason`) s'exécute sous `NonCancellable`.
- **`startNewSeason(teamId)`** — action **leader strict** « Démarrer une nouvelle saison » : lit `getSeasons(strict = true)` (une saison illisible abandonne l'action : la réécriture du tableau l'effacerait), **clôt** toutes les saisons sans fin (`end == null`) et **ajoute** une nouvelle saison (`number` incrémenté, `end = null`) avec des **bornes « propres » autour de minuit** (règle des bornes) : à partir du **jour du clic** (`System.currentTimeMillis()` → `LocalDate`), `end = ce jour à 23:59` et `start = le lendemain à 00:01` (précision minute). Calcul via **`java.time`** (`Instant.ofEpochMilli(...).atZone(zone).toLocalDate()`, `.atTime(23,59)` / `.plusDays(1).atTime(0,1)` → `.atZone(zone).toInstant().toEpochMilli()`), **dans le fuseau horaire de l'appareil** (`ZoneId.systemDefault()`) — décision utilisateur : les bornes suivent l'heure locale du téléphone. Pas d'arithmétique brute de millisecondes. Puis écrit le tableau complet **en RTDB (`writeSeasons`) ET en Room** (`clearSeasons` + `writeSeasons`). Lecture en échec (`getSeasons` → `null`) : abandon, renvoie `false` sans rien écrire (toast `team_new_season_error` côté VM) ; nœud absent (`[]`) : crée la saison n° 1. Saison ouverte **pas encore commencée** (`end == null && start > now`) : `false` sans rien écrire (la clore donnerait une fin avant son début). Écriture RTDB en échec (`writeSeasons` → `false`) : `false`, Room intact. Sans saison, la saison n° 1 démarre à **minuit du jour du clic** (les wars du jour y sont comptées). Écriture commune `saveSeasons` (RTDB puis Room). Irréversible (d'où la confirmation `MKDialog` côté UI). Déclenchée depuis l'**onglet Équipe** du pôle Profil (`TeamProfileViewModel.onConfirmNewSeason`, ignoré si `!newSeasonVisible`) : dialogue fermé d'emblée, puis garde **war en cours** — `isWarInProgress(team)` = `firebaseRepository.hasCurrentWar` sur chaque roster mkworld ; une war (`true`) ou une lecture en échec (`null`) → toast `team_new_season_war_in_progress`, rien n'est écrit ; une saison du cache Room ouverte et pas encore commencée → toast `team_new_season_already_started` ; sinon `startNewSeason` puis `seasonRepository.select(SeasonFilter.Default)`.
- **`startFirstSeasonIfNone(teamId, warStart)`** — appelée à la création d'une war : lit Room d'abord (saison présente → `true`, sans lecture RTDB), sinon `getSeasons(strict = true)` RTDB (`null` → `false`, saison illisible comprise ; non vide → `true`), sinon crée la saison n° 1 (`start = warStart`, `end = null`) via `saveSeasons` ; `false` si lecture ou écriture échoue.

### AllyRepository
Ajout d'un allié, partagé par `TeamProfileViewModel` et `PlayerProfileViewModel` (interface + module `@Binds @Singleton`). `addAlly(player: MKCPlayer): Boolean` écrit `newAllies/{teamId}/{id}` (`writeAlly(User(player))`), puis Room (`addAlly(PlayerEntity(isAlly = true))`) **seulement si l'écriture RTDB a réussi** (sinon la synchro des alliés effacerait l'allié local). Renvoie `false` si l'écriture échoue (Room inchangé) ; sans équipe courante (`mkcTeam` émet `null`), `addAlly` renvoie aussi `false` ; les VM affichent alors le toast `team_add_ally_error`.

### RemoteConfigRepository
`minimumVersion(): Int` et `debugPlayerId(): String` (clé `debug_player_id`, défaut vide = mode debug désactivé, id jamais versionné) — au 1ᵉʳ appel (`initialized`), pose les défauts (`res/xml/remote_config_defaults.xml`, `minimumVersion = 16`) et l'intervalle de fetch minimal (0 s en debug, 900 s (15 min) en release). Puis `activate()` des valeurs déjà fetchées au lancement précédent (utilisables hors-ligne), puis `fetchAndActivate()` **borné à 3 s** (`withTimeoutOrNull`) : en timeout ou échec, la valeur active (sinon le défaut) est conservée. Lit les clés string `minimumVersion` / `debug_player_id` (défaut vide pour cette dernière : debug désactivé). `minimumVersion` est utilisé au démarrage pour le gating de version : hors-ligne, le routage de `MainViewModel` l'attend ~3 s au plus, sans attendre l'auth anonyme Firebase.

### NotificationRepository
- `notificationsEnabled: Boolean` = `areNotificationsEnabled()` ET (SDK < 33 OU permission `POST_NOTIFICATIONS` accordée).
- `notifAlreadyRequested: Flow<Boolean>` (lecture du DataStore) et `setNotifAlreadyRequested()` : le repository est en lecture seule vis-à-vis de l'UI, sans dépendance à l'`Activity` ; la décision de demande est dans `MainActivity.requestNotificationPermission` (§ 16).

### WorkerRepository
- `launchBackgroundTask(workerClass, tag, data?)` : `OneTimeWorkRequest` ; `enqueueUniqueWork(tag, ExistingWorkPolicy.REPLACE, …)` (anti-doublon), avec contrainte `NetworkType.CONNECTED`.
- `enqueuePeriodicSync()` et `launchUpdateDataNow()` : cf. § 14.

### DatabaseRepository et autres repositories
`DatabaseRepository` est la façade des data sources Room (flux de lecture, mutations `suspend`, `opponentTeam`/`opponentTeams`, `unknownTeamName`, § 6 ; `observedTeams`, table des équipes en direct partagée entre les cellules de war (`shareIn`, abonnement maintenu 5 s, cache non rejoué ensuite) ; les cinq data sources sont injectées par leur interface). `TournamentRepository` et `TranslationRepository` : § 7 ; `DiagnosticRepository` : § 6 et § 13.

### PDFRepository, LorenziRepository, MKCentralRepository, DiscordRepository
PDF/Lorenzi détaillés en §15 (tab local et tab HLorenzi). `MKCentralRepository` / `DiscordRepository` (interface + module `@Binds @Singleton`) sont l'unique accès des VMs aux data sources MKCentral / Discord (délégation directe, hormis la pagination de `searchAllPlayers`, § 12, et `DiscordRepository.getToken` / `revokeToken`, qui attendent `FirebaseRepository.signInAnonymously()` avant l'appel : les Cloud Functions exigent une session Firebase). `MKCentralRepository.getAvatars(playerIds)` renvoie le chemin d'avatar par joueur, appels `getPlayer` **en séquence** (throttle MKCentral) : `TeamProfileViewModel` ne demande, pour mon équipe, que les avatars absents de Room.

---

## 12. Data sources & APIs

Les datasources réseau exposent des **`suspend fun … : NetworkResponse<T>`** et délèguent à des interfaces Retrofit `suspend`.

`RetrofitUtils.createRetrofit(apiClass, url, timeout)` :
- `baseClient` OkHttp, `MoshiConverterFactory` et `NetworkResponseCallAdapterFactory` sont **construits une seule fois** (`by lazy`) — pool de connexions/DNS/threads partagés.
- Le `timeout` (s, appliqué à call/connect/write/read) est dérivé via `baseClient.newBuilder()` (réutilise les ressources du client de base).
- Les `Retrofit` sont **mis en cache** par clé `url|timeout`.

**`NetworkResponseCallAdapter`** (`api/NetworkResponseCallAdapterFactory.kt`) : adaptateur Retrofit qui transforme un `Call<T>` en `Call<NetworkResponse<T>>`. Il centralise (un seul endroit pour tous les appels) :
- la conversion **succès → `Success(body)`** / **erreur HTTP → `Error(errorBody ?: message)`** / **exception → `Error(t.message)`** ;
- la **journalisation Crashlytics** : `log("HTTP <code> error: …")` sur erreur HTTP ; sur exception, `log("Network failure: …")` pour une `IOException` (appel annulé, réseau absent ou lent) et `recordException(t)` pour le reste, `JsonEncodingException` comprise.
- `enqueue` (utilisé par les `suspend`) et `execute` (synchrone) partagent la même logique.

### MKCentral — `MKCentralApi` (base `https://mkcentral.com/api/`)

| Fonction | Annotation | Query/Path |
|---|---|---|
| `findPlayer` | `@GET registry/players` | `discord_id` |
| `searchPlayers` | `@GET registry/players?detailed=true&is_banned=false&is_hidden=false&matching_fcs_only=true&is_shadow=false` | `page`, `name_or_fc` |
| `getPlayer` | `@GET registry/players/{playerId}` | path |
| `getTeam` | `@GET registry/teams/{teamId}` | path |
| `getTeams` | `@GET registry/teams?game=mkworld&mode=150cc&is_historical=false&is_active=true&min_player_count=6` (équipes actives 6+ joueurs — miroir du filtre par défaut du site MKCentral ; synchro registre + diagnostic) | `page` |
| `getTournaments` | `@GET tournaments/list?game=mkworld` (saisons d'un tournoi officiel, triées `date_start DESC`) | `series_id`, `name` (nullables, omis si `null`) |
| `getTournament` | `@GET tournaments/{tournamentId}` (détail : textes, logo, dates) | path |

`MKCentralDataSource` : chaque méthode est un `suspend fun … : NetworkResponse<T>` délégant à l'API Retrofit `suspend`. `MKCentralRepository` est le point d'accès des ViewModels et de la synchro (`FetchUseCase`), `getTeams(page)` compris. La pagination de la recherche de joueurs est dans `MKCentralRepository` : `searchAllPlayers(term): List<MKCPlayer>?` parcourt **en séquence** les pages de `searchPlayers` (pas de parallélisme vers MKCentral), **plafonnées à 2 pages** (littéral, la recherche « detailed » est lente), concatène les joueurs et les dédoublonne par `id` (clé de la grille de l'Annuaire) ; elle renvoie `null` si la **première page échoue** (erreur réseau), `[]` si aucun résultat. `RegistryViewModel` expose les termes saisis par `StateFlow` (`teamQuery`, `playerQuery`) que `RegistryScreen` lie directement aux champs (la saisie survit au retour d'un profil) ; le filtre des équipes compare `String.normalized()` (`extension/StringExtension.kt` : NFD sans diacritiques, minuscules) sur nom et tag. Il en déduit `State.playerStatus: SearchStatus` (`IDLE`/`LOADING`/`DONE`/`ERROR`, émis dans le `flatMapLatest`) rendu par `RegistryScreen` (loader, « Aucun résultat », message d'erreur) ; `TeamProfileViewModel` en déduit de même `State.searchStatus`. Elle est appelée par `RegistryViewModel` et `TeamProfileViewModel`, qui l'enveloppent d'un `debounce(300)` + `distinctUntilChanged` + annulation du terme précédent (`flatMapLatest` / `transformLatest`) ; moins de 3 caractères = liste vide ; `TeamProfileViewModel` écarte les alliés déjà présents sur toutes les pages. Timeouts : **5 s** pour `findPlayer`/`getPlayer`, **60 s** pour les équipes/recherches. Les appelants déballent via `.successResponse` (`null` ⇒ erreur ou aucun résultat) ; les erreurs sont journalisées en amont par le `NetworkResponseCallAdapter`.

DTO (`model/network/mkcentral/`, Moshi `@JsonClass(generateAdapter=true)`, mapping `@Json(name=…)` snake_case) :
- `MKCPlayer` : id, name, country_code, join_date, discord (`MKCDiscordInfo`), friend_codes, **rosters** (`MKCPlayerRoster` : roster_id, team_id, game, mode…), user_settings.
- `MKCTeam` : id, name, tag, description, creation_date, color (Long), logo?, **rosters** (`MKCTeamRoster` : id, team_id, game, mode, players → `MKCTeamPlayer` : player_id, name, country_code, is_manager, is_leader).
- `MKCTournament` : id, name, mode, organizer, date_start/date_end, description, ruleset, series_description, series_ruleset, use_series_description, use_series_ruleset (champs textuels nullables : absents de l'endpoint liste ; `logo` volontairement non mappé, logos embarqués).
- Réponses paginées : `MKCPlayerResponse(player_list, page_count)`, `MKCTeamResponse(teams, page_count)`, `MKCTournamentList(tournaments, page_count)`.

### Discord — `DiscordApi` (base `https://discord.com/`)

| Fonction | Annotation | Détails |
|---|---|---|
| `getCurrentUser` | `@GET api/users/@me` | header `Authorization: Bearer …` |

`DiscordDataSource` : `getUser` passe par Retrofit (timeout 60 s, garde-fous Crashlytics de l'adapter). `getToken(code, codeVerifier)` (`codeVerifier` omis s'il est vide) et `revokeToken` appellent les Cloud Functions callable `exchangeDiscordCode` et `revokeDiscordToken` (`Firebase.functions("europe-west1")`, délai 60 s démarrage à froid compris) ; un échec ou un dépassement donne `NetworkResponse.Error` et une ligne Crashlytics (nom de la fonction et message). Retours : `getToken` → `TokenResponse` (`access_token` lu à la main dans la `Map`, sans Moshi), `getUser` → `DiscordUser`, `revokeToken` → `Unit`. `DiscordUser(id)` ignore au parsing les autres champs du profil Discord (`avatar` à `null` compris).

### Cloud Functions — `functions/index.js`

Node 22, `firebase-functions` 7, région `europe-west1` (identique à celle de `DiscordDataSource`), `maxInstances: 10`. Les deux fonctions sont callable et refusent un appel sans authentification Firebase (`unauthenticated`), l'authentification anonyme suffisant. Chaque paramètre doit être une chaîne non vide d'au plus 512 caractères (`invalid-argument`). Quota de 10 appels par `uid` sur 10 minutes (`resource-exhausted` au-delà), tenu en mémoire et donc propre à chaque fonction (services distincts) et à chaque instance ; il est décompté avant le contrôle des paramètres (un appel invalide le consomme) ; il ne borne pas un script qui recrée des comptes anonymes (App Check non activé).

| Fonction | Entrée | Appel Discord (header `Authorization` Basic) | Retour |
|---|---|---|---|
| `exchangeDiscordCode` | `code`, `redirectUri` (liste blanche : `https://statsmkworld.com`, identique à `DiscordApi.REDIRECT_URI`), `codeVerifier` facultatif (PKCE ; absent des versions de l'app sans `code_challenge`) | `POST api/oauth2/token`, `grant_type=authorization_code`, `code_verifier` s'il est fourni | `{access_token}` seul (pas de refresh token) |
| `revokeDiscordToken` | `token` | `POST api/oauth2/token/revoke`, `token_type_hint=access_token` | `{}` |

Appel Discord borné à 30 s ; Discord injoignable → `unavailable`, réponse en erreur 401 (secret du serveur refusé) → `internal`, 429 → `resource-exhausted`, 5xx → `unavailable`, autre statut → `failed-precondition`. Les journaux écrits par les fonctions ne portent ni code, ni token, ni corps de réponse : d'un refus Discord, ils gardent le statut HTTP, le chemin appelé et, du corps, le seul code d'erreur OAuth (`error`). Un corps illisible ou sans `access_token` donne `unavailable` ; seul le nom de l'erreur de lecture est journalisé.

- **Configuration** : `DISCORD_API_CLIENT` (paramètre `defineString`) et `DISCORD_API_SECRET` (secret `defineSecret`, dans Secret Manager). La valeur de `DISCORD_API_CLIENT` est lue dans `functions/.env.<projet>`, non versionné. Aucune valeur dans le dépôt.
- **Déploiement** (manuel, sans CI), sur le projet Firebase de chaque variante (test et production), plan Blaze requis : `npm ci` dans `functions/`, `firebase functions:secrets:set DISCORD_API_SECRET --project <id>`, puis `firebase deploy --only functions --project <id>` (la CLI demande `DISCORD_API_CLIENT` s'il n'est pas renseigné). Sans fonctions déployées, la connexion Discord échoue.

### HLorenzi — `LorenziApi` (base `https://gb2.hlorenzi.com/`, service tiers)

`LorenziDataSource` (`datasource/network/`, interface + module `@Binds @Singleton`) construit le client Retrofit (timeout 30 s) et expose `getTable(request)` ; `LorenziRepository` l'injecte et ne touche plus à Retrofit.

| Fonction | Annotation | Détails |
|---|---|---|
| `getTable` | `@POST table.png` | `@Body LorenziTableRequest(data, style, resolutionScale = 2)` → `NetworkResponse<ResponseBody>` (PNG) |

Pas d'authentification. Réponse binaire : `ResponseBody` passe par le `NetworkResponseCallAdapterFactory` existant (convertisseur intégré de Retrofit, aucun DTO de réponse). DTO de requête Moshi codegen dans `model/network/lorenzi/` (couverts par le `-keep … model.network.**`, vérifié dans le `mapping.txt` d'un `assembleRelease`). Détails en §15.

### `NetworkResponse<T>`
Sealed : `Success(response)` / `Error(message)`, avec l'accesseur `successResponse: T?`.

### Data sources locales
`PlayerLocalDataSource` / `TeamLocalDataSource` / `WarLocalDataSource` / `SeasonLocalDataSource` / `TournamentLocalDataSource` : wrappers fins des DAO. `getAll` (et `getById` pour `PlayerLocalDataSource` seul, consommé par `getPlayer`) délèguent le `Flow` du DAO ; les **mutations sont des `suspend fun`** déléguant directement aux DAO suspend.

---

## 13. Le UseCase de synchronisation

`FetchUseCase` orchestre la synchro complète (`fetchTags` et `manageTransferts`, actions Debug, vivent dans `DiagnosticRepository`). Ses `suspend fun` s'exécutent sur le dispatcher de l'appelant. `fetchSeasons()` (saisons seules, équipe en cache ; `null` sans équipe) et `closeSession(erase)` (déconnexion) s'exécutent sous le même verrou. `fetchData` et ses étapes (`fetchPlayer`, privé, qui écrit le joueur dans le DataStore ; `fetchTeam`, `fetchAllies`, `fetchTeams`, `fetchWars`) sont enchaînées **séquentiellement** ; `fetchData` renvoie l'**id d'équipe** synchronisée, ou `null` si joueur, roster mkworld ou équipe est introuvable, si le délai global est dépassé ou, sans `allowPartial`, si une lecture des alliés, équipes, wars ou saisons échoue (le callback reçoit alors `SyncProgressCallback.onError(step)` avec l'étape en cause, `SyncStep` ne porte plus de libellé : chaque VM mappe étape → texte). Un appelant n'enchaîne un effet dépendant de la synchro (ex. mode matrix de `DebugViewModel`) que sur retour non nul ; `DiagnosticRepository.manageTransferts()` (`suspend`) et `fetchTags` n'ont qu'un consommateur (`DebugViewModel`). La connexion (`LoginUseCase`), le rafraîchissement du profil et le mode matrice passent tous par `fetchData`. `allowPartial` (défaut `false`) est passé à `true` par la connexion et la sortie de matrice ; le rafraîchissement du profil et le worker restent stricts.

```kotlin
suspend fun fetchData(playerId, callback, allowPartial = false) {
    fetchPlayer(playerId)                                  // MKCentral getPlayer → setMKCPlayer
      ?.rosters?.firstOrNull { game == "mkworld" }
      ?.let {
          val team = fetchTeam(it.teamID)                  // setMKCTeam ; écrit chaque membre (fusion User Firebase), supprime les anciens ; alliés conservés
          fetchAllies(team.id)                             // newAllies → DB (alliés rosterId=-1) ; false : échec retenu
          fetchTeams()                                     // équipes mkworld (paginé) + "6v6 Squad" ; false : échec retenu
          fetchWars(team.rosters.filter { game == "mkworld" }.map { it.id })  // wars/{rosterId} de tous les rosters → purge ciblée + writeWars, renvoi des wars en attente ; false : échec retenu
          seasonRepository.fetchSeasons(team.id)           // seasons/{teamId} → Room ; false : échec retenu
          // + 6 bis : war en cours de chaque roster mkworld (getCurrentWar) → restoreCurrentWarPlayers
          // échec retenu et !allowPartial : onError(première étape en échec) ; return null
          // aucun échec retenu : setLastUpdate(now)
          return team.id
      }                                                    // sinon onError(étape) ; return null
}
```

Les étapes réseau lisent `mkCentralRepository.getX(...).successResponse` (`null` : joueur ou équipe illisible arrête la synchro, une liste illisible la met en échec).

**Une synchro à la fois** : `fetchData` s'exécute sous un `Mutex` (`syncMutex`) partagé par tous ses appelants (connexion, rafraîchissement, sortie de matrice, worker). L'étape `FETCH_PLAYER` est émise avant le verrou : le chargement s'affiche même si une autre synchro est en cours. Une fois le verrou obtenu, `fetchData` renvoie `null` sans rien lire ni appeler de callback si une déconnexion est passée depuis la demande (compteur `session`) ou si le DataStore n'a pas de joueur (tous les appelants l'écrivent avant). La déconnexion (`closeSession`) attend la synchro en cours, efface, puis fait abandonner celles en attente.

**Timeout global** : une fois le verrou obtenu, `fetchData` enveloppe la chaîne (`syncAll`) dans `withTimeout(25 s)`. Au dépassement (`TimeoutCancellationException`), il appelle `callback.onError(étape en cours)` et renvoie `null` : le dialogue de progression se ferme donc au plus 25 s après l'obtention du verrou, même hors ligne (l'attente d'une synchro en cours s'ajoute). Une `CancellationException` n'est jamais avalée (l'avatar membre en `runCatching` la relance). **Garantie sur le cache local** : chaque lecture réseau est terminée avant l'écriture Room (sauf les alliés, purgés puis écrits un par un pendant la lecture des fiches), et chaque purge + réécriture (suppression des anciens membres + `syncPlayers`, `clearTeams`+`writeTeams`, `deleteWars`+`writeWars`) s'exécute dans `withContext(NonCancellable)` : un timeout ne coupe pas une purge + réécriture. Les alliés sont gérés par `fetchAllies` seul : Room est lue avant `newAllies/` (un allié ajouté entre les deux lectures n'est pas purgé), seuls les non-alliés comptent comme membres, et un allié dont la fiche MKCentral échoue ou n'est pas lue garde sa ligne existante. Limite : un allié jamais mis en cache dont la fiche est en erreur reste absent jusqu'à une synchro suivante. Les saisons suivent la même règle (`SeasonRepository.replaceCache`).

**Version de line-up** : une lecture RTDB de `currentWar` antérieure à une action de ce téléphone n'est pas recopiée en Room. `DatabaseRepository.lineUpVersion` est relevé avant la lecture ; les actions (création, remplacement, annulation, validation, war de test, rejeu d'une fin de war) écrivent par `writeLineUp` / `releaseLineUp`, qui l'incrémentent ; les lectures écrivent par `syncLineUp` (ignoré si la version a changé) ou `syncPlayers` (fiches écrites, `currentWar` de Room gardé si la version a changé). Vérification et écriture sont sous un même `Mutex`, sans attente réseau. `refreshCurrentWars` et `restoreCurrentWarPlayers` relisent alors, 3 essais au plus. Limite : hors ligne, un joueur remplacé sur un autre appareil reste affiché tant que RTDB n'a pas été relu (et, en ligne, jusqu'à la réponse).

**Échecs partiels** : `fetchAllies`, `fetchTeams`, `fetchWars` et `fetchSeasons` renvoient `false` si une lecture échoue (pour les équipes : page 1 ou l'une des suivantes, en échec ou vide) ; le cache concerné n'est pas purgé. Les étapes suivantes s'exécutent, puis `fetchData` appelle `onError` avec la **première** étape en échec et renvoie `null`, sans date de synchro ni `SyncStep.DONE`. Avec `allowPartial`, il émet `SyncStep.DONE` et renvoie l'id d'équipe sans `onError`, date de synchro inchangée. Joueur, roster, équipe ou `users/` illisibles et délai global dépassé restent bloquants.

**Fiches des alliés** : les appels MKCentral séquentiels de `fetchAllies` sont bornés à **5 s** au total (`withTimeoutOrNull`), alliés absents de Room lus d'abord. Délai expiré avec un allié absent de Room non lu = échec ; une fiche isolée en erreur est tolérée.

Méthodes annexes :
- `restoreCurrentWarPlayers(war): Set<String>?` (renvoie les ids engagés, `null` si une lecture RTDB échoue ou reste périmée après 3 essais ; équipe donnée par `hostTeamId(war.teamHost)`) : rétablit en Room le `currentWar` des joueurs engagés d'après RTDB (`users` + `newAllies` dont `currentWar == war.id`) libère en Room, si les deux lectures réussissent, les sortants (engagés en Room, plus en RTDB), et ajoute comme alliés (`syncPlayers`, repli MKCentral `getPlayer`, erreur réseau ignorée) les joueurs référencés par les courses ou engagés mais absents de Room. L'allié ajouté est écrit avec son `currentWar` en une seule écriture. Appelée par `fetchData` (étape 6 bis) et par `CurrentWarViewModel` à chaque émission de la war.
- `fetchTeam` : une équipe MKCentral sans aucun joueur mkworld est tenue pour une lecture en échec (rien n'est écrit ni purgé, étape équipe). Sinon, il lit `users/{teamId}` **une seule fois** (`getMembers`, délai borné). Lecture en échec (`null`) : renvoie `null` (synchro en échec à l'étape équipe), joueurs Room intacts (rôles, `currentWar`, id Discord) ; l'équipe étant écrite dans le DataStore avant cette lecture, le DataStore porte alors la nouvelle équipe et Room l'ancienne. Les avatars sont lus un par un sur `registry/players/{id}`, les membres sans avatar en cache d'abord, sous un budget global de **8 s** (`withTimeoutOrNull`) ; appel en échec ou non tenté : l'avatar en cache est conservé. Ensuite il fusionne le `User` Firebase (role, currentWar, discordId) et écrit un `PlayerEntity`. **Le rôle RTDB prime sur MKCentral** sauf pour la direction : un joueur leader ou manager dans l'un de ses rosters mkworld a le rôle 2 (Leader) ; un RTDB Leader (2) qui n'est plus leader/manager retombe à 0 (Membre) ; sinon le rôle RTDB est conservé (Admin 1 non leader MKCentral). Si le rôle calculé diffère du rôle RTDB, `FirebaseRepository.updateUserRole(teamId, id, role)` le répercute (`updateChildren` sur `role` seul).
- `fetchAllies` : un allié devenu membre perd son nœud `newAllies` ; son `currentWar` est d'abord reporté sur `users/` et en Room quand le membre n'en a pas en Room ou y porte déjà cette war (`users/` peut alors ne pas l'avoir), et le nœud allié n'est supprimé qu'ensuite. Écriture en échec ou line-up modifiée depuis la lecture : nœud allié conservé, repris à la synchro suivante. Limite : si `users/` et `newAllies/` portent tous deux la war et qu'un remplacement ne libère que `users/` pendant la synchro, le sortant peut être réengagé (fenêtre étroite).
- `fetchTeams` : récupère la page 1 via `getTeams`, puis les pages 2..`page_count` **par lots parallèles de 3** (anti-throttle MKCentral ; chaque page sous `runCatching`, une page en échec est ignorée sans interrompre les autres, `CancellationException` relancée) (la liste renvoie `rosters[].players: []` et aucun compte de joueurs, même avec `detailed=true` : ce nombre n'existe que dans le détail `registry/teams/{id}`) — équipes `mkworld` **uniquement** (domaine exclusivement mkworld, `.claude/rules/data-mkworld-only.md`), filtrées **actives, non historiques et à effectif ≥ 6 joueurs** (`min_player_count=6`, miroir du filtre par défaut du site MKCentral) — plus l'équipe synthétique « 6v6 Squad ». Chaque `TeamEntity` porte ses `rosters` mkworld ; les équipes **sans** roster mkworld ne sont **pas persistées** (hors « 6v6 Squad »). ⚠️ **Conséquence assumée** du filtre ≥ 6 joueurs : une équipe dont **tous** les rosters mkworld ont < 6 joueurs (ex. quasi-doublon inactif « Rozando la Katastrofe » id 3182, 0 joueur) n'entre plus dans le cache — donc absente du registre, de la sélection d'adversaire et de la résolution `opponentTeams`. **Synchro = purge + réécriture** quand **toutes** les pages sont lues : la table est vidée (`clearTeams()`) puis réécrite, afin que le cache reflète **exactement** l'état MKCentral mkworld courant et ne garde aucune entrée keyée par un id périmé (sinon une équipe apparaîtrait en **doublon** dans le registre). **Garde-fou anti-wipe** : une page 2 à N en échec ou vide → pas de purge, les équipes lues sont seulement ajoutées ou mises à jour ; page 1 en échec → rien n'est écrit ; page 1 vide → pas de purge. Une liste vide vaut donc lecture incomplète (`false`). La « 6v6 Squad » est réinjectée à chaque écriture.
- `fetchWars(rosterIds)` : lit **tous** les rosters avant toute purge ; si une lecture renvoie `null`, `false` sans toucher au cache ; sinon `deleteWars` (par lots de 500) des seules wars Room absentes de RTDB **et** non marquées `pendingWars`, puis `writeWars` de l'ensemble, puis `markWarsSent` des wars marquées lues sur RTDB (plus jamais renvoyées). Room puis les marques sont lus **avant** RTDB : une war validée pendant la synchro n'est pas purgée. Liste de rosters vide : no-op. Aucune purge de wars/saisons en amont de `fetchData` : chaque étape ne purge qu'après lecture réussie.
  - **Fins à rejouer** (`replayWarEnd`, wars marquées `pendingWarEnds`) : une war aussi marquée `pendingWars` et absente de RTDB est d'abord renvoyée sous `wars/{war.teamHost}/{war.id}` (`writeWar(teamId, war)`), puis `markWarsSent` ; une war déjà reçue n'est jamais réécrite. Sa fin est ensuite rejouée : war en cours du DataStore effacée si c'est elle, joueurs (`users` + `newAllies`) dont `currentWar` est cette war libérés (RTDB et Room), `currentWars/{teamHost}` supprimée si elle porte son id (une war plus récente n'est pas touchée). Si des écritures ont été émises, une lecture serveur postérieure (`getMembers`, file ordonnée) confirme leur réception ; les marques ne sont retirées qu'ensuite (`removePendingWars`) et restent tant qu'une lecture ou le renvoi échoue. Un échec du rejeu ne met pas la synchro en échec.
  - Limites : la déconnexion (`clearAll`) efface les marques avec les données locales (avertissement préalable s'il reste une war à envoyer) ; une war reçue par RTDB dont l'accusé est perdu (app tuée), puis supprimée côté serveur avant toute synchro, est recréée, et dans ce même état sans suppression l'avertissement s'affiche à tort jusqu'à la synchro suivante ; une war purgée avant le rejeu réussi de sa fin n'a plus sa fin rejouée.
- `fetchSeasons` (délégué à `SeasonRepository`, § 11) : `seasons/{teamId}` → Room ; lecture en échec = rien ne change, nœud absent = cache Room vidé ; aucune écriture RTDB.
- `DiagnosticRepository.fetchTags` : réécrit le nœud RTDB `tags` (`setValue` intégral) à partir du cache `TeamEntity`, à la **granularité roster** : une entrée `{tag, teamId}` par `RosterInfo` (`tag` = tag du roster, `teamId` = **rosterId**, nom de champ conservé car lu par l'overlay OBS WarOverlay, seul lecteur de `tags`). Aucune entrée d'équipe : un `rosterId` de war (`War.teamHost`, `War.teamOpponent`, 12p comme 24p) se résout sans ambiguïté avec un `teamId`. Seule « 6v6 Squad » (sans roster) garde son id d'équipe `123456789`, celui porté par ses wars. Cache vide → aucune écriture. Mise à jour **manuelle uniquement** : seul le bouton Debug « Mettre à jour les tags » (`DebugViewModel.onUpdateTags`) l'appelle, jamais la synchro (`fetchData`, `fetchTeams`, workers).
- `DiagnosticRepository.manageTransferts(): Boolean` (`suspend`, action Debug) : réconcilie roster MKCentral ↔ DB locale. Est « membre » tout joueur d'un roster mkworld de l'équipe (`mkWorldRosters()`). Équipe MKCentral introuvable, aucun membre mkworld ou `users/{teamId}` illisible (`getMembers` → `null`) : aucune écriture, `false`.
  - **Partant** (en Room, hors des rosters, présent dans `users/`) : devient allié (`users` → `newAllies`, `rosterId = "-1"`, `role = 0` en RTDB comme en Room), jamais supprimé, ses wars en dépendant. S'il a rejoint une autre équipe, il est aussi écrit dans `users/{nouvelle équipe}` (`role = 0`), sauf s'il y figure déjà (nœud illisible = échec). Le nœud d'origine n'est supprimé qu'après confirmation de toutes les écritures.
  - **Membre** : absent de `users/`, il y est créé (`role = 0`, `currentWar` de Room repris) ; présent, il n'est jamais réécrit (rôle conservé, même pour un allié promu) et sa fiche MKCentral n'est pas chargée. Le nœud `newAllies` d'un allié promu ou d'un membre nouvellement créé est supprimé, puis son roster est posé en Room. Les écritures RTDB et Room s'exécutent sous `NonCancellable` : quitter l'écran ne les coupe pas.
  - Retourne `false` si une lecture ou une écriture échoue (les autres joueurs sont traités ; action à relancer).

---

## 14. Tâches de fond (WorkManager)

Base `worker/MKCoroutineWorker` (héritée par `UpdateDataWorker` et `InitStatsWorker`) : abstrait `task()`, `doWork()` appelle `task()` : `success` si OK, `CancellationException` relancée, autre exception : `Result.retry()` tant que `runAttemptCount < 3`, sinon abandon (`Result.failure()` ; exception enregistrée dans Crashlytics, sauf `NetworkReadException` — « Synchro en échec », « Lecture des saisons en échec », « Lecture des tournois en échec » —, seulement tracée par `log()`). `onRunEnd()` (vide par défaut) est appelé quand le passage est terminé (succès ou abandon), jamais avant une nouvelle tentative. L'enfilage passe par les extensions de `Context` (`extension/ContextExtension.kt`) `enqueueUniquePeriodicWork<W>(policy)` (planning périodique, renvoie l'`Operation`) et `enqueueOneTime<W>()` (exécution immédiate, tag `MKCoroutineWorker.ONE_TIME_TAG` : `enqueueUniqueWork("debug_<worker>", KEEP)`, les taps répétés n'enfilent pas de worker concurrent). `WorkerRepositoryInterface.launchUpdateDataNow()` lance ainsi `UpdateDataWorker` une fois, hors planning ; deux appelants : l'action Debug « Lancer la synchro (worker) » (`DebugViewModel.onRunUpdateWorker()`, toast de confirmation) et `LoginUseCase.restoreOnFailure` (après le rétablissement d'une identité Debug, § 5). Ce second usage n'est qu'un rattrapage : la requête n'a pas de contrainte réseau (hors ligne, elle ne garantit rien), `KEEP` ignore l'enfilement si un worker one-time est déjà actif, et la synchro échoue si l'identité rétablie n'a pas de roster mkworld (sans nouvelle tentative).

| Worker | Type | Rôle |
|---|---|---|
| **InitStatsWorker** | one-time (tag `InitStats`), enfilé par `MainViewModel` via `WorkerRepository` | Saisons et tournois officiels (détail ci-dessous) |
| **UpdateDataWorker** | périodique | `fetchUseCase.fetchData(playerId)`, `tournamentRepository.fetchTournaments()`, puis notification « Données mises à jour » si la synchro a réussi et `notifEnabled` |

**InitStatsWorker** (`task`) : enfilé à chaque démarrage (`MainViewModel.initStats()`), attend le réseau, idempotent. Il hydrate les **saisons** (`fetchUseCase.fetchSeasons()` : saisons de l'équipe en cache, sous `syncMutex`, donc ni synchro ni déconnexion en parallèle) sans attendre `UpdateDataWorker` (prochain passage de 4 h), ce qui garantit le `MKSeasonDropdown` dès le 1er lancement. Il lit aussi les **tournois officiels** (`fetchTournaments()`, indépendant du joueur) tant que `getTournaments()` compte moins d'entrées que `Tournament.entries`, sinon `translateTournaments()`. Si `fetchSeasons` ou `fetchTournaments` renvoie `false`, `task` lève une exception **après** les deux lectures : nouvelle tentative. Les classements ne sont pas mis en cache : les VM stats les recalculent à la demande.

**UpdateDataWorker** (`task`) : sans joueur connecté (id `null`), seuls les tournois sont lus. Si `fetchData` renvoie `null` (échec partiel compris) alors que le joueur en DataStore a un roster mkworld, une exception déclenche la reprise de la base ; sans roster mkworld, le passage se termine sans notification. Un tournoi non lu (`fetchTournaments()` → `false`) déclenche aussi la reprise, sans notification, quand la synchro a réussi ou sans joueur connecté.

**Planification périodique** : intervalle **24 h**, premier passage posé en heure absolue au prochain 4 h (`setNextScheduleTimeOverride`), contraintes `NetworkType.CONNECTED` + `requiresBatteryNotLow = true` (pas de charge requise), nom unique = `simpleName` du worker. Enregistrée par `MainViewModel` via `WorkerRepository.enqueuePeriodicSync()` (aucun appel WorkManager depuis l'UI) en politique `KEEP` : rouvrir l'app ne déplace pas un passage déjà planifié. `UpdateDataWorker.onRunEnd` recale le suivant sur le prochain 4 h (politique `UPDATE`), sauf pour l'exécution immédiate (`ONE_TIME_TAG`). Une planification existante à une autre heure fait donc un dernier passage à cette heure avant de revenir à 4 h.

---

## 15. Génération PDF

`PDFRepository` produit un récap visuel partageable d'une war (12p) ; `generatePdf` délègue à `repository/render/TabRenderer` (interface + module `@Binds @Singleton`, injecté avec `@ApplicationContext`), qui porte tout le rendu `View` ci-dessous (`setPdfData`, `setPlayerRow`, `setPenaltyRow`, `scale`), `PDFRepository` gardant `write` (`generatePdf` s'exécute sur `Dispatchers.Default` : la vue n'est attachée à aucune fenêtre) :

```kotlin
suspend fun generatePdf(details: WarDetails, teamWin: TeamEntity?, teamLose: TeamEntity?,
                hostScores: List<PlayerScoreForTab>, opponentScores: List<PlayerScoreForTab>): PdfDocument
suspend fun write(pdfDocument: PdfDocument, fileName: String): Uri?
```

`PlayerScoreForTab(player: String, score: Int, trackPlayed: Int, totalTracks: Int)`. Pipeline :
1. Fusionne et trie les scores des deux équipes (desc).
2. Mise à l'échelle DPI : `scale(v) = (v * densityDpi / 440f).roundToInt()` (référence 440 dpi). Largeur figée = `scale(1630)`.
3. Inflate `R.layout.tab_pdf` dans un contexte à `fontScale = 1` (`ContextThemeWrapper` + `applyOverrideConfiguration` : la taille de police du téléphone ne change pas l'image), `setPdfData` (tags, noms, scores avec/sans pénalités, badges de rang à égalité de score (rang = 1 + nombre de scores strictement supérieurs, donc deux ex æquo partagent le même rang) : 1 = couronne, 2 = argent, 3 = bronze sur les 3 premières lignes d'une équipe ; sinon texte ordinal, y compris pour un rang 1 à 3 à partir de la 4ᵉ ligne : `R.string.pdf_rank` est un motif ICU `selectordinal` formaté par `android.icu.text.MessageFormat` dans la langue de la ressource, `R.string.pdf_rank_locale`, soit « 4e » en français, « 1st / 2nd / 3rd / 4th » en anglais ; à égalité de score d'équipes, pénalités comprises, la couronne et la médaille d'argent d'en-tête (`tab_winner_team_asset` / `tab_loser_team_asset`) sont invisibles, les médailles par joueur restant). Les lignes joueur sont des inclusions du gabarit unique `R.layout.tab_player_row` (9 par équipe), peuplées via `setPlayerRows` / `setPlayerRow` (accès `getOrNull` : une ligne sans joueur est masquée) ; les lignes de pénalité par équipe via `setPenaltyRow`. Jusqu'à 9 marqueurs affichables par équipe (remplaçants inclus). **Joueur remplacé** : `PlayerScoreForTab.displayedName` suffixe le nom par « (N) » (N = courses jouées) quand `trackPlayed in 1 until totalTracks` — `trackPlayed` vient de `PlayerScore` (`WarPlayersUseCase.withPlayersList`, nb de `WarTrack` où le joueur a une `WarPosition`), `totalTracks = war.tracks.size` (dérivé de la war, jamais codé en dur). Un joueur ayant joué toutes les courses, ou un adversaire (saisie manuelle, sans données par course), s'affiche sans parenthèses.
4. **Hauteur dynamique** : la vue est mesurée en largeur `EXACTLY` et hauteur `UNSPECIFIED` **après** `setPdfData`, puis `measuredHeight` dimensionne la page. La hauteur suit donc réellement le contenu visible (remplaçants + pénalités, quelle que soit la répartition entre équipes), sans table de paliers codée en dur ni rognage. `measure`+`layout`+`draw` sur le canvas.
5. Conversion PDF→JPEG (`PdfRenderer`, qualité 100) puis écriture : **`MediaStore`** (Android 10+, `RELATIVE_PATH = DIRECTORY_PICTURES`, image visible en galerie) ou, avant Q, fichier dans `cacheDir/tabs/`, vidé avant chaque écriture (extension tirée du type MIME) exposé par `FileProvider` (`${applicationId}.provider`), sans permission ni entrée en galerie. `write(pdfDocument, fileName): Uri?` (`suspend`, `Dispatchers.IO`, `null` si l'écriture échoue ; l'entrée MediaStore insérée est alors supprimée, un échec de `Bitmap.compress` levant une `IOException`) renvoie l'`Uri` ; le `temp_doc.pdf` de conversion est supprimé même en cas d'échec (partage via `Intent.ACTION_SEND`). Cette écriture est mutualisée dans `saveForSharing(fileName, mimeType, writeContent)`, également utilisée par **`writeImage(bytes, fileName, mimeType): Uri?`** (`suspend`, `data-repositories.md`) qui écrit pour le partage une image déjà encodée (PNG HLorenzi). Types MIME partagés : `PDFRepositoryInterface.MIME_JPEG` / `MIME_PNG` (le partage reçoit le type de l'image produite).

Le fond (circuit de la course au meilleur score d'équipe, repli `rsl`) est porté par `WarDetails.tabBackground`, commun aux deux générations.

### Tab HLorenzi

`LorenziRepository.generateTab(details, hostTeam, opponentTeam, hostScores, opponentScores, preset): ByteArray?` (interface + module `@Binds @Singleton`, `architecture.md`) envoie la war au générateur « GameBoards v2 » de HLorenzi et renvoie le PNG, ou `null` (réseau, timeout, HTTP 4xx/5xx).

- **Texte `data`** : `#date yyyy-MM-dd HH:mm` (date de la war, `Locale.US`), puis par équipe une ligne `TAG - Nom (-pénalité)` (nom/tag du **roster**, `ui-roster-player.md` ; adversaire via `DatabaseRepository.opponentTeams(war)`, libellé d'équipe inconnue conservé) et une ligne `Pseudo total` par joueur. **Totaux seulement** : les adversaires (saisie manuelle) n'ont pas de score par course, des colonnes `|` côté hôte seulement rendraient un tableau incohérent. Le suffixe remplaçant « (N) » de `displayedName` reste dans le nom (suivi du total, il n'est pas lu comme bonus). Le générateur trie lui-même joueurs, équipes et classement individuel, et calcule l'écart.
- **Échappement** (`lorenziSafe`) : le parseur (`src/matchData.ts`) lit en fin de ligne `(n)` comme bonus/pénalité, `[xx]` comme drapeau, ` 12` comme score (une ligne d'équipe deviendrait un joueur), ` #RRGGBB` comme couleur, et ignore une ligne commençant par `#`. Un texte libre présentant l'un de ces motifs reçoit une espace sans chasse U+200B (invisible au rendu, non retirée par le `trim()` JS) ; les autres restent intacts, car la couleur automatique d'une équipe dépend du hash de son tag. Vérifié en live sur `Vava (3)`, `Bob [FR]`, `Toto 2`, `Harmonia 2`, `Rival (1)`, `#Kev`.
- **Fond** : jamais pour Atlas League (`LorenziStylePreset.circuitBackground = false` : ni décodage ni envoi, corps et latence réduits). Light et Dark : `bkgSrc` = data URI du `tabBackground` décodé sans mise à l'échelle (`inScaled = false`, 700×394) et recompressé en JPEG 80 (~130 Ko, ~170 Ko de corps). Mesures : PNG brut (500 Ko → 680 Ko de corps) accepté mais ~12 s contre ~6 s ; un corps de 2,1 Mo est refusé en **HTTP 413** (nginx, limite ≈ 1 Mo).
- **Styles** : `LorenziStylePreset` (Atlas League, Light, Dark — Dark (Thin) et MKU écartés à la demande de l'utilisateur) recopie l'objet `tableStyles` de `src/tableRenderer.ts` (source maps publiques du site, chunk `/.build/391.js.map`) ; Atlas League y dérive de « Dark (Thin) », dont les valeurs sont reportées en ligne. `LorenziTableStyle` est le miroir de `tableStyleSchema`, valeurs par défaut = Light. L'API n'applique le style qu'en POST JSON.
- **Couleur du texte** : dans `getTeamColors`, un style `invertColors` (Dark) colore noms, scores et tags avec la **couleur d'équipe** (hash du tag, ou `forcedColor1/2` si `useForcedColors`) ; sinon (Light) avec `baseTextColor` si la couleur d'équipe est claire (luminance ≥ 0,25), blanc sinon. `baseTextColor` colore aussi l'écart et les rangs. `LorenziTableStyle.withTextColor(hex)` impose donc `baseTextColor = hex` et une couleur d'équipe forcée (= `hex` en Dark, blanc en Light), sans dégradé. Vérifié en live : `baseTextColor` seul ne change que « ±10 » et les rangs. Avec un `bkgSrc`, le renderer ne peint pas le bloc d'équipe, la couleur forcée n'est donc pas visible. **Dark : texte toujours blanc** (`DARK = ….withTextColor("#ffffff")`).
- **Lisibilité selon le fond** (`LorenziRepository.readableStyle`, Light et Dark ; jamais Atlas League, sans fond) : sur `Dispatchers.Default`, la zone visible du circuit est reconstituée comme dans `tableRenderer.ts` (image en « cover » sur un canevas 818 × max(528, 32 + 38 × lignes + 40), en-tête noir de 40 px), échantillonnée en 64 px de large, puis mélangée en sRVB à `bkgColor` selon `bkgOpacity` (mélange du canvas), avec et sans bandeau joueur (`playerBkgColor`/`playerBkgOpacity`, pire cas retenu). Pour chaque couleur candidate (Light : noir et blanc ; Dark : blanc), on cherche la plus forte `bkgOpacity` (1 → 0,35 par pas de 0,05) dont le 10ᵉ centile du contraste WCAG est ≥ 4,5, avec un voile noir pour un texte clair et blanc pour un texte sombre. Le texte qui demande le voile le plus léger l'emporte. Pois (≤ 25 %) ignorés. Mesures sur les 31 fonds : Light → texte noir sur 23 fonds, blanc sur 8 ; opacité 0,55 à 1 ; Dark → opacité 0,45 à 1. Rendus live vérifiés : Dark + « rshs » (fond très clair, voile noir 0,45, 10ᵉ centile 5,03), Light + « ws » (texte noir, voile blanc 0,55, 4,92), Light + « rwsh » (fond sombre, texte blanc sans voile, 6,24).
- **Rendu** : PNG ~1636×1132 (`resolutionScale = 2`), ~4 Mo avec un fond photo ; filigrane `gb.hlorenzi.com` non retirable.
- **Tiers et confidentialité** : les pseudos des joueurs (hôtes et adverses saisis), les tags/noms des rosters et la date de la war sont envoyés à `gb2.hlorenzi.com` (service personnel, sans CGU, SLA ni API versionnée). À mentionner dans la politique de confidentialité ; accord de l'auteur à obtenir avant mise en production.

**Écran `EditTabScreen` (HLorenzi #105).** Les champs de score adverse ne gardent que les chiffres. Titre `Tab (PDF)`. `LazyColumn` : **chips compteur** (composant partagé `MKChip` : `− ligne` / `N lignes` active / `+ ligne`, chips `±` grisées en butée `MIN_TAB_ROWS` = 6 / `MAX_TAB_ROWS` = 9, bornes que `onManageRows` applique aussi) → lignes de saisie `Adversaire N` (large) + `Score` (étroit) en grille 2/1 (`MKTextField`, `key = index`, `ui-compose.md`) → **sélecteur de style** HLorenzi (`MKSegmentedSelector` partagé, ordre Dark / Light / Atlas League, Dark par défaut) → deux CTA de génération **empilés, au rendu identique** (`MKButton` pleine largeur, sans icône) : `Générer le tab (HLorenzi)` (désactivé et libellé `Génération…` pendant l'appel) puis `Générer le tab (classique)` (`R.string.tab_classic_cta`, génération locale + partage) — empilés plutôt que côte à côte car ces libellés ne tiennent pas en demi-largeur → **aperçu** `AsyncImage` du PNG (octets en mémoire) + `Partager le tab` (icône `ic_share`). L'état de saisie tient dans deux listes en `rememberSaveable` (`listSaver`, survit à la mort du process) de **`MAX_TAB_ROWS` emplacements** ; sont transmises les `rows` premières lignes, lignes entièrement vides retirées, réduire le compteur ne détruit pas la saisie.

`EditTabViewModel` remplace le nom vide d'un joueur hôte non résolu par `R.string.unknown_player`. Il expose un `State` (`rows`, `preset`, `isGenerating`, `lorenziTab: ByteArray?`), un flux `share` (`SharedTab(uri, mimeType)`) et un flux `toast` (`TabMessage(text: Int, count: Int?)` : id `R.plurals` si `count` est fourni, `R.string` sinon ; pas de libellé en dur, `viewmodel.md`). Une ligne avec un nom sans score (ou l'inverse) bloque les deux générations (toast `tab_row_incomplete`). Les deux générations partagent `opponentScores` (valide `Σ scores adverses == scoreOpponent`, score non convertible → toast `tab_score_too_big`, toast d'écart sinon), `hostScores` et `hostTeam` (`hostDisplayTeam` : nom/tag du roster de la war, id = rosterId ; « Équipe inconnue » si le roster n'est pas dans l'équipe en cache). `generateLorenziTab` : le PNG reste en mémoire pour l'aperçu et n'est écrit dans Pictures (`writeImage`, `image/png`) qu'au partage ; si le service échoue, toast `tab_lorenzi_error` puis **repli automatique** sur `generateClassicPdf` (partage du JPEG local). Changer de style, modifier un champ ou le nombre de lignes (`onRowsChanged`) annule la génération en cours (`Job`) et efface l'aperçu. Un appui sur la génération classique est ignoré tant que la précédente est en cours (`classicJob`). `generateClassicPdf` garde son rendu (gagnant/perdant via `scoreHostWithPenalties >= scoreOpponentWithPenalties`, adversaire résolu par `opponentTeams(war)`) .

---

## 16. Notifications

`POST_NOTIFICATIONS` (Android 13+) déclaré dans le manifeste, demandé à l'exécution par `SignupScreen` (onboarding) et `PlayerProfileScreen` (interrupteur Notifications) via `MainActivity.requestNotificationPermission(alreadyRequested, onRequested, onSettings)`, qui décide : permission non accordée, déjà demandée et sans rationale → `onSettings` (réglages), sinon `onRequested` (pose le flag) + `notificationPermissionLauncher`. Quand le système bloque les notifications, l'interrupteur enregistre d'abord la préférence à `true` (il s'allume au retour dès que le système autorise) ; sous Android 13, où aucune permission n'est à demander, il ouvre directement la popup vers les réglages. La popup se ferme à l'appui sur son bouton, qui ouvre les réglages par `startActivitySafely`. Le repository est en lecture seule (§ 11). Notifications émises par l'extension `Context.sendNotification(label)` : fin de `UpdateDataWorker` (« Données mises à jour », si `notifEnabled`) et bouton de test de l'écran Debug. La notification porte un `PendingIntent.getActivity` (`FLAG_IMMUTABLE or FLAG_UPDATE_CURRENT`) vers `MainActivity` (`FLAG_ACTIVITY_NEW_TASK or SINGLE_TOP`) et `setAutoCancel(true)` : un clic ouvre l'app ou la ramène au premier plan.

---

## 17. Écran Debug

Outils décrits ailleurs :

- diagnostics (adversaires inconnus, joueurs manquants), réparation des wars réattribuées et migration des wars officielles : [§ 6](#identité-mkcentral--équipe-roster-joueur) ;
- transferts et mise à jour des tags : [§ 13](#13-le-usecase-de-synchronisation) ;
- session Debug sans OAuth : [§ 5](#ouverture-de-session-loginusecase-et-session-debug).

### Autres outils de l'écran Debug

Accès depuis le Profil, affiché pour le joueur dont l'id vaut la clé Remote Config `debug_player_id` (vide = désactivé) ou en mode matrice. Outre les diagnostics, la réparation des wars réattribuées, la migration des wars officielles et les transferts (§ 6, § 13) : mise à jour du nœud `tags` (`onUpdateTags`), mode matrice (`onMatrix`/`onMatrixEnd` : synchro en se faisant passer pour un autre joueur), notification de test (`onNotif`), lancement immédiat d'`UpdateDataWorker` (`onRunUpdateWorker`, § 14), et « Mettre à jour les données LariisBot » (`onUpdateBotData` : un passage par appui, met à jour `name` et `discordId` de chaque `users/{teamId}/{id}` depuis MKCentral par `updateUserIdentity`, rôle préservé, pour le bot Discord externe LariisBot ; boucle portée par `DiagnosticRepository.updateBotData()`, écritures sous `NonCancellable`). « Mettre à jour les tags » demande que l'UID de l'installation figure sous `tagWriters/` (§ 19) : refusée, le toast `debug_toast_tags_failed` donne cet UID ; sans réponse ou cache d'équipes vide, `debug_toast_tags_error`.

Les actions qui lisent ou écrivent les données distantes (tags, données LariisBot, transferts, réattribution et suppression de war, ajout en allié) annoncent le succès ou l'échec (toast « Échec : une lecture ou une écriture n'a pas abouti »). La réparation des wars réattribuées (§ 6) annonce le nombre de wars réparées et à vérifier (`debug_toast_orphan_ids`) ; si une écriture échoue, `debug_toast_orphan_ids_failed` donne aussi le nombre de wars non réparées ; une lecture en échec donne le toast « Échec » ci-dessus. Les diagnostics (adversaires, joueurs manquants) et l'aperçu des wars officielles affichent ce même toast quand la lecture des wars échoue. En matrice, une synchro en échec (hors échec partiel, toléré) rétablit l'identité précédente (§ 5) : à l'entrée le mode n'est pas activé, à la sortie il le reste ; sans `debug_player_id`, la sortie affiche un toast d'impossibilité.

En build debug seulement : lancer la synchro (« Lancer la synchro (worker) »), vider l'équipe courante, armer ce vidage au prochain démarrage de war, supprimer un joueur de Room et invalider le token Discord.

**Création rapide d'une war de test** — l'entrée « Créer une war de test » ouvre un `MKBottomSheet` (`TestWarSheet`, `DebugScreen`) qui construit un `TestWarParams` (`finished`, `win`, `shocks`, `penaltyAmount` ∈ {0 = aucune, 10, 15, 20}, `penaltyOnHost`, `withSub`) et appelle `DebugViewModel.onCreateTestWar` (loader puis toast de résultat). `DiagnosticRepository.createTestWar(params, activeWarIds): Boolean` génère une war 12p du roster mkworld courant : 6 titulaires tirés au hasard parmi les joueurs non engagés (`releaseIfOrphan(activeWarIds).isEngaged` écarte les autres ; le VM relit les `currentWar` et les wars en cours par `WarPlayersUseCase`, et au-delà de 5 s passe `null` : le `currentWar` de Room fait foi), adversaire aléatoire parmi les rosters en cache, 3 à 9 courses (12 si `finished`), positions tirées au hasard par **tirage-rejet** (jusqu'à 1000 essais) jusqu'à ce que le score, pénalités comprises, donne la victoire/défaite demandée ; éclairs répartis au hasard, au plus `MAX_SHOCKS` par joueur et par course ; avec `withSub`, un titulaire est remplacé par le 7e joueur à une course aléatoire. Écrit comme une vraie war en cours, pour les seuls joueurs de la war : `currentWar` en RTDB (`updatePlayerCurrentWar`, chaque écriture attendue) puis en Room, `DataStoreRepository.setCurrentWar`, enfin `FirebaseRepository.writeCurrentWar` (non attendue), le tout sous `NonCancellable`. Si l'écriture d'un joueur échoue, les joueurs déjà écrits et l'échoué sont libérés (`releaseCurrentWar`) et rien d'autre n'est écrit. Retourne `false` si une war est en cours (DataStore local, ou `currentWars/{rosterId}` en RTDB) ou illisible, moins de 6 joueurs disponibles (7 avec remplacement), aucun adversaire, score inatteignable ou écriture d'un joueur échouée.

---

## 18. Build, signature & configuration

| Variante | minify (R8) | debuggable | suffixe appId | label |
|---|---|---|---|---|
| `release` | oui, avec `isShrinkResources` (`proguard-android-optimize` + `proguard-rules.pro` : règles Retrofit / Moshi / Protobuf / DataStore / `model.*` / enums / Parcelable) | non | — | Stats MKWorld |
| `debug` | non | oui | `.debug` | Stats MKWorld (Dev) |

- **`buildConfigField`** : `DISCORD_API_CLIENT` (depuis `local.properties`).
- **Signature release** : `signingConfigs.release` lit le chemin du keystore, ses mots de passe et l'alias dans `local.properties` (`KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, `KEY_PASSWORD`, `KEY_ALIAS`, alias par défaut si absent).
- **ProGuard** (`app/proguard-rules.pro`) : conserve `model.firebase.**` / `model.network.**` / `model.local.**`, signatures génériques Retrofit, adaptateurs Moshi, sous-classes `GeneratedMessageLite` (Protobuf), `-dontoptimize` conservé (l'optimisation R8 n'est pas validée sur appareil). Les règles keep et la réduction des ressources suivent les défauts d'AGP 9.
- **Manifest** : permission `POST_NOTIFICATIONS` (icône de notification : `ic_bell`) ; App Links `https://statsmkworld.com` (`autoVerify`, schéma https seul) ; `FileProvider` (`provider_paths.xml` : `cache-path` `tabs/` uniquement) ; WorkManager initialisé par Hilt (pas de `WorkManagerInitializer`). Les SDK ajoutent leurs permissions au manifeste fusionné, les permissions publicitaires d'Analytics (`com.google.android.gms.permission.AD_ID`, `ACCESS_ADSERVICES_AD_ID`, `ACCESS_ADSERVICES_ATTRIBUTION`) sont retirées (`tools:node="remove"`).
- **Langues** : `androidResources.localeFilters` = `en`, `fr` (les bibliothèques n'apportent pas de troisième langue).
- **Orientation** : `MainActivity` demande le portrait (`requestedOrientation`) ; avec `targetSdk` 37, la demande est sans effet à partir de 600 dp de large sous Android 16+. La rotation y est acceptée (tablettes, pliables ouverts), sans mise en page dédiée.
- **Protobuf** : `protoc` sélectionné selon l'OS (osx x86_64/aarch_64) dans `app/build.gradle.kts`.

### Prérequis de build
1. `local.properties` (racine) : `sdk.dir`, `DISCORD_API_CLIENT` (+ clés keystore pour la release) — lu dès la configuration Gradle ; fichier absent toléré (identifiant client Discord vide : le build passe mais la connexion Discord ne peut pas marcher). Dans ce fichier, seul `sdk.dir` est bloquant, s'il n'est pas fourni par `ANDROID_HOME`.
2. `app/google-services.json` (+ `app/src/debug/google-services.json`), ignoré par git et exigé par le plugin `google-services`.
3. Keystore au chemin indiqué par `KEYSTORE_PATH` pour `assembleRelease`.

### Commandes
```bash
./gradlew assembleDebug        # APK debug
./gradlew assembleRelease      # APK release signé/minifié
./gradlew installDebug         # installe sur device
./gradlew compileDebugKotlin   # compile sans packager
./gradlew test                 # tests JVM (squelettiques)
./gradlew clean
```

---

## 19. Sécurité & secrets

Emplacements de secrets — **ne jamais exposer**, idéalement externaliser :

- Client secret Discord (`DISCORD_API_SECRET`) ← Secret Manager du projet Firebase, lu par les seules Cloud Functions (§ 12) ; il n'est pas dans l'APK. Un secret embarqué dans un APK déjà publié reste compromis tant qu'il n'est pas régénéré (audit A4).
- `BuildConfig.DISCORD_API_CLIENT` (identifiant public) ← `local.properties`.
- Chemin, mots de passe et alias du keystore ← `local.properties`.
- Clés Firebase ← `app/google-services.json`.
- Règles RTDB versionnées dans `database.rules.json` (racine, référencé par `firebase.json`, déploiement `firebase deploy --only database --project <id>` : aucun `.firebaserc` suivi, base de test et production distinctes). `.read` = `auth != null` à la racine seule (les builds 4.1.0 / 4.1.1 posent leur écouteur sur la racine) ; aucun `.write` à la racine, mais un `.write` = `auth != null` par nœud : `users/{teamId}/{playerId}`, `newAllies/{teamId}/{playerId}`, `wars/{rosterId}/{warId}`, `currentWars/{rosterId}`, `seasons/{teamId}`, `tags`. Celui de `tags` exige en plus `tagWriters/{uid} = true` (nœud sans `.write` : rempli en console). Des `.validate` exigent `id` ou `currentWar` (`users`, `newAllies`), `id` + `teamHost` + `teamOpponent` (`wars`, `currentWars`), `number` + `start` (chaque saison) et `tag` + `teamId` (chaque tag). Une écriture hors de ces chemins est refusée, dont l'ancien nœud `debug` (l'app n'y écrit plus). La lecture exige une authentification : WarOverlay (`data-war-overlay.md`, site `stats-mkworld-overlay.web.app`) lit `tags` et `currentWars/{rosterId}` en écoute continue après une authentification anonyme ; l'ancien site `stats-mk-overlay.web.app`, sans authentification, est refusé par ces règles : les sources OBS doivent passer à la nouvelle adresse avant leur déploiement (aucune redirection). Tout accès RTDB exige l'auth anonyme (cf. § 11, `signInAnonymously()`), à activer dans la console Firebase ; l'auth anonyme n'étant liée à aucune équipe, les règles ne sont pas scopées par équipe (audit A2).
- Token d'accès Discord ← Preferences DataStore (sur l'appareil, exclu de la sauvegarde Android : `allowBackup="false"`, et du transfert d'appareil à appareil : `res/xml/data_extraction_rules.xml` exclut tout de `device-transfer`). La déconnexion est confirmée par un dialogue (`PlayerProfileViewModel`), qui avertit qu'une war reste à envoyer (`logout_pending_war` au lieu de `logout_confirm`) si `pendingWars` n'est pas vide ; l'utilisateur peut annuler ou continuer. `onLogout` (retour à la connexion par `backToLogin`, `Channel` conflaté) affiche un loader, lit le token, vide Room, appelle `DataStoreRepository.clearAll()` (préférences, protos et war en cours), remet la saison sélectionnée à `SeasonFilter.Default`, puis révoque le token (Cloud Function `revokeDiscordToken`) : une app tuée pendant l'attente réseau laisse une session déjà fermée.
- L'URL d'autorisation Discord est construite dans `api/DiscordApi.kt` (`client_id` issu de `BuildConfig`, `redirect_uri` et scope constants).

Le `.claude/settings.json` du dépôt verrouille en lecture `local.properties`, les `google-services.json`, les keystores et clés, les `.env`, `secrets.properties`, les comptes de service et `docs/recette/sessions/`.

### Configuration Claude Code

- `CLAUDE.md` (racine, ≤ 40 lignes) : projet, layout, build, règles transverses, résumé tickets / git.
- `.claude/project.json` : valeurs du projet lues par le pipeline (build, base `master`, secrets
  reliés dans les worktrees, étape doc, `knowledge.dir` = `docs/`).
- `.claude/rules/*.md` (à plat) : consignes de code, chacune avec `name` / `description` / `paths`
  (globs) ; chargées au `Read`/`Edit`/`Write` d'un fichier correspondant, et choisies pour la review
  par `pipeline.py rules`. Rédaction : `_rule-authoring.md`.
- `.claude/conventions/` (lues à la demande) : git, création et cycle d'un ticket, documentation,
  rangement du savoir (`knowledge.md` — aucune mémoire locale, `autoMemoryEnabled: false`).
- Pipeline d'un ticket : skill `/ticket` → agent `ticket-runner` → `dev` → `reviewer`
  (🔴/🟠/🔵) → `doc-updater` → commit unique + PR ready (`.claude/scripts/pipeline.py`).
  Issues : skill `/issue` (après confirmation).
- Analyse du projet entier : skill `/analyse` → agents `analyst` (inventaire de `docs/` et du cahier
  de tests, puis chaque zone de code confrontée aux deux) → rapport listant les écarts de
  documentation et de cahier → `doc-updater` (mode `analyse`) sur les éléments acceptés ; les
  propositions de rules sont soumises une à une. Aucun code modifié, aucun ticket créé.
- Modèle de chaque agent, fixé par l'alias `model:` du frontmatter (`.claude/agents/*.md`) :
  `sonnet` pour `dev`, `doc-updater`, `recette-runner` ; `opus` pour `ticket-runner`, `reviewer`,
  `analyst`.

---

## 20. Annexe : circuits (enum Maps)

`model/local/Maps.kt` — 48 entrées, **l'ordinal de l'enum = l'index stocké dans `WarTrack.index`** (ne jamais réordonner). Chaque entrée porte `label` (`@StringRes`), `picture` et `background` (`@DrawableRes`) ; aucun champ de coupe.

| # | Codes |
|---|---|
| 0–29 | MBC, CC, WS, DKS, rDH, rSGB, rWS, rAF, rDKP, SP, rSHS, rWSh, rKTB, FO, PS, rPB, SSS, rDDJ, GBR, CCF, DD, BCi, DBB, rMMM, rCM, rTF, BC, AH, rMC, RR |
| 30–39 | rCI1, rCI2, rGV1, rGV2, rGV3, rKP1, rMC1, rMC2, rMC3, rVL1 (fond = image du circuit) |
| 40–47 | MBC2, rSGB2, rWS2, rDH2, SSS2, rAF2, rDKP2, rKTB2 (variantes « 2 », fond du circuit d'origine) |

Le companion `Maps.intermissionsFrom(map)` donne les circuits pouvant suivre un circuit donné (segments « intermission » du monde ouvert, mode 24p) ; `intermissionsTo(map)` est l'inverse calculé. `RR` (Rainbow Road) n'a aucune intermission sortante.

---

*Documentation générée par analyse statique du code. Détails écran par écran : [FUNCTIONAL.md](FUNCTIONAL.md).*
