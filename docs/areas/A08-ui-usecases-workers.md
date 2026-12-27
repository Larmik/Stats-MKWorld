# A08 — Composants transverses, use cases, workers, schémas proto

Dossiers : `ui/*.kt`, `usecase/`, `worker/`, `app/src/main/proto/`.
Chemins relatifs à `app/src/main/java/fr/harmoniamk/statsmkworld/`, sauf mention contraire.
Constats de la zone : [review-initiale.md](../review-initiale.md).

## Rôle

`ui/` : design-system (couleurs, polices, formes, espacements) et composants Compose partagés par tous les écrans.
`usecase/` : orchestration partagée ; synchro complète, ouverture de session, rôle courant, joueurs d'une war.
`worker/` : synchro quotidienne et hydratation au démarrage. `proto/` : schémas des trois fichiers DataStore.

## Fonctionnalités

- Synchro en 6 étapes affichables (joueur, équipe, alliés, adversaires, wars, saisons), une à la fois, plafonnée à 25 s (`usecase/FetchUseCase.kt:74-148`).
- Ouverture de session commune au login Discord, au mode matrice et à la session Debug (`usecase/LoginUseCase.kt`) ; en Debug, une synchro en échec rétablit l'identité précédente.
- Rôles : leader ou manager MKCentral = Leader ; leader déchu = Membre ; sinon rôle RTDB (`FetchUseCase.kt:179-184`).
- Reconnexion en pleine war : engagement des joueurs rétabli, joueurs absents ajoutés comme alliés (`FetchUseCase.kt:200-218`).
- Équipe synthétique « 6v6 Squad » réinjectée à chaque synchro (`FetchUseCase.kt:259-268`).
- Classement des joueurs d'une war : points, courses jouées, éclairs (`usecase/WarPlayersUseCase.kt:39-83`).
- Synchro automatique toutes les 24 h, vers 4 h, reprise en cas d'échec, notification si elle réussit (`worker/UpdateDataWorker.kt:29-49`).
- Saisons, tournois et traductions rattrapés à chaque démarrage (`worker/InitStatsWorker.kt:42-53`).
- Fond dégradé : normal, inversé en build debug, gris en mode matrice (`ui/BaseViewModel.kt:15-56`).
- Rendu Markdown des textes de tournois, liens cliquables (`ui/MKMarkdownText.kt`).
- Images MKCentral avec repli : tag sur la couleur d'équipe, ou logo par défaut (`ui/MKAsyncImage.kt`).

## Éléments clés

- `FetchUseCase` : point d'entrée unique de la synchro ; sérialisée par un `Mutex` ; purge puis réécriture de Room sous `NonCancellable`, alliés gérés à part.
- `LoginUseCase` : auth anonyme, joueur en DataStore, synchro, nœud `users/` ; `loginOrRestore` / `restoreOnFailure` pour Debug (`WorkerRepository`).
- `CurrentRoleUseCase` : lecture unique du rôle RTDB ; Membre par défaut.
- `WarPlayersUseCase` : `PlayerScore` par joueur ; un joueur non résolu garde sa propre ligne (`player` null).
- `SyncProgressCallback`, `SyncStep` : progression et étape en échec, sans libellé.
- `MKCoroutineWorker` : base des deux workers (3 reprises au plus) ; `MKWorkerBuilder` : enfilage périodique ou immédiat.
- `UpdateDataWorker` (24 h), `InitStatsWorker` (chaque démarrage).
- `BaseScreen`, `BaseViewModel` : fond, appbar, retour, action droite, emplacement du sélecteur de saison.
- `Resources.kt` : `Colors`, `Fonts`, `MKShapes`, `TextStyles`, `Spacing`, `BottomBarInset`.
- `MKText` : réduit la police jusqu'à tenir dans `maxLines` (`resizable`).
- `MKButton`, `MKSegmentedSelector`, `MKStepper`, `MKTextField` : exemplaires uniques.
- `MKChip`, `MKHeaderChip`, `MKCheckbox`, `MKWarKindFilterRow`, `MKSeasonDropdown` : pastilles et filtres.
- `MKDialog`, `MKLoaderDialog`, `MKBottomSheet` (Material2), `MKEmptyState`.
- `MKAsyncImage`, `MKTeamLogo`, `MKTeamCrestPlaceholder`, `TournamentBadge`.
- `MKMarkdownText` : analyse par blocs ; regex partagées avec la traduction (`model/local/MarkdownSyntax`).
- `WarScoreView` : sans appelant, gardé pour le 24p (D34).
- `mkc_player.proto`, `mkc_team.proto`, `war.proto`.

## Dépendances et flux

- `FetchUseCase` → `MKCentralDataSource`, `FirebaseRepository`, `DataStoreRepository`, `DatabaseRepository`, `SeasonRepository`.
- `fetchData` est appelé par `PlayerProfileViewModel` (rafraîchir), `DebugViewModel` (sortie de matrice), `LoginUseCase`, `UpdateDataWorker`.
- `restoreCurrentWarPlayers` : par la synchro et par `CurrentWarViewModel`.
- `LoginUseCase` : `SignupViewModel`, `DebugViewModel`, `DebugSessionViewModel`.
- `CurrentRoleUseCase` : `TeamProfileViewModel`, `PlayerProfileViewModel`, `AddWarViewModel`, `WarListViewModel`.
- `WarPlayersUseCase` : détail de war, war en cours, Tab, période.
- Workers enfilés par `MainViewModel` via `WorkerRepository`.
- Synchro : MKCentral joueur → équipe → `users/` → Room joueurs → `newAllies/` → équipes par lots de 3 → `wars/` → `seasons/` → `currentWars/`.
- `ui/` dépend de `model/local` (`WarDetails`, `WarKindFilter`), `database/entities` et `extension/`.

## Données et intégrations

- RTDB lue : `users`, `newAllies`, `wars`, `seasons`, `currentWars`. Écrite : `users` (rôle, connexion), `newAllies` (suppression d'un allié devenu membre).
- Room réécrit : joueurs, équipes, wars, saisons ; tournois par le worker.
- DataStore : `mkc_player.pb`, `mkc_team.pb`, `war.pb`, date de dernière synchro.
- MKCentral : un appel par membre pour l'avatar, en séquence (5 s au plus chacun, 8 s au total).
- Firebase Auth anonyme et Crashlytics (`LoginUseCase`) ; WorkManager 2.11.2 ; Coil 3 ; Lottie.
- Aucun secret dans la zone.
