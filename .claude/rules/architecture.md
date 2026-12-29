---
name: architecture
description: Architecture MVVM en couches câblée par Hilt — sens des dépendances, interface + impl + module @Binds, données sans UI, UseCase seulement à ≥ 2 appelants, modèles en trois couches.
paths:
  - "app/src/main/java/**/*.kt"
---

# Architecture

## Couches

| Couche | Contient | Dépend de | Jamais |
|---|---|---|---|
| UI (`screen/<feature>/*Screen.kt`, `ui/`) | rendu Compose, événements | ViewModel | repository, data source |
| ViewModel (`screen/<feature>/*ViewModel.kt`) | état d'écran (`StateFlow`), actions | UseCase, repository | `Activity`, `Context` statique |
| UseCase (`usecase/`) | orchestration partagée | repository | UI |
| Repository (`repository/`) | logique métier, orchestration des sources | data source, DAO, Firebase | UI, `Activity` |
| Data source (`datasource/local`, `datasource/network`) | wrap DAO Room / Retrofit | — | logique métier |

- Un VM n'injecte jamais `MKCentralDataSource` / `DiscordDataSource` : il passe par
  `MKCentralRepository` / `DiscordRepository` (un UseCase aussi ;
  un repository peut injecter la data source).
- `RetrofitUtils.createRetrofit` seulement dans `datasource/network/`.
- Le rendu View/Bitmap du tab vit dans `repository/render/TabRenderer` ; `PDFRepository` écrit
  le fichier.
- Enfiler un worker (périodique ou one-shot) passe par `WorkerRepository`, jamais depuis un
  composable (cf. `worker.md`).

Exception : le VM d'un composant partagé (`BaseViewModel` pour `BaseScreen`, `WarCellViewModel`
pour la cellule war) vit dans `ui/` ou `ui/cells/`, dans son propre fichier `<Nom>ViewModel.kt`
à côté du composable, jamais déclaré dans le fichier du composable.

Exception : les extensions d'UI de `extension/` (`mkCard`, `toPodiumEntry`) peuvent dépendre de `ui/`.
Un écran = `screen/<feature>/` avec `<Feature>Screen.kt` + `<Feature>ViewModel.kt` ;
`RootScreen.kt` porte le graphe de navigation.

## Injection (Hilt)

- Chaque repository / data source / UseCase = une **interface** + une impl `@Inject constructor` +
  un `@Module @InstallIn(SingletonComponent::class)` qui `@Binds` l'impl en `@Singleton`. Suivre
  ce patron pour toute nouvelle dépendance (cf. `FirebaseRepository`).
- VM paramétré : Factory assistée (`viewmodel.md`) ; worker : `@HiltWorker` + `@AssistedInject`.

## Couche données sans UI

- Pas d'`Activity`, de launcher de permission ni de `currentActivity` dans un repository :
  l'interaction système se fait dans l'UI (launcher dans `MainActivity`, l'écran collecte son
  résultat), le repository n'expose que l'état.

## UseCase ou repository

- `usecase/` = orchestration consommée par ≥ 2 appelants distincts. Une logique à un seul
  consommateur va dans le repository mono-source adapté, ou dans un repository dédié si elle agrège
  plusieurs sources.
- Pas de nouveau repository ni usecase si un existant couvre le même domaine : étendre l'existant
  avant de créer ; toute création est justifiée dans la PR.
- Exemple : outils debug (`diagnoseUnknownOpponents`, `reattributeOpponent`, `deleteWar`,
  `diagnoseMissingPlayers`, `addMissingPlayerAsAlly`, `findOfficialWarCandidates`,
  `migrateOfficialWars`) dans `repository/DiagnosticRepository.kt`, pas dans `FetchUseCase`.

## Modèles : trois couches, jamais confondues

- `model/firebase/*` : source de vérité réseau / RTDB (`War`, `WarTrack`, `WarPosition`…).
- Protobuf (schémas `app/src/main/proto/`) : `serializers/WarProtoMapper` pour la war,
  `constructor(proto)` + `val proto` des `MKC*` (`model/network/mkcentral/`) pour joueur et équipe.
- `model/local/WarDetails`, `Stats`…, `model/selectors/` : présentation, calcul, sélection.
- Conversion par constructeurs dédiés ; stats calculées à la demande en mémoire, sans cache.
- Modèle lu par `getValue` : `var` avec défaut sur chaque champ (sauf modèle seulement écrit, `Tag`).
- Enum persisté : par `name` ou valeur explicite, relu avec repli (ni `valueOf` ni index direct) ; `Maps` (ordinal) ne s'étend qu'en fin.

## Async, configuration, secrets

- Coroutines, aucun appel bloquant : `suspend` (one-shot), `Flow` (cf. `data-repositories.md`).
- Configuration et secrets via `BuildConfig` / `local.properties` / Remote Config, jamais en dur
  (cf. `build-release-securite.md`).

## Les écarts structurels sont 🟠, pas 🔵

Une violation de couche, une logique au mauvais endroit ou une dépendance dans le mauvais sens est
un constat structurel (🟠) en review.
