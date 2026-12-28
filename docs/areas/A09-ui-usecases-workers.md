# A09 — Composants transverses, use cases, workers, schémas proto

Dossiers : `ui/` (racine), `usecase/`, `worker/`, `app/src/main/proto/`.
Chemins relatifs à `app/src/main/java/fr/harmoniamk/statsmkworld/`, sauf mention contraire.
Constats de la zone : [review-initiale.md](../review-initiale.md).

## Rôle

- `usecase/` : synchro complète MKCentral + RTDB → Room / DataStore, ouverture de session, joueurs d'une war, rôle courant.
- `worker/` : synchro quotidienne vers 4 h et rattrapage des saisons / tournois à chaque démarrage.
- `ui/` : composants transverses `MK*`, fond et appbar (`BaseScreen`), jetons de design ; `proto/` : schémas du joueur, de l'équipe et de la war en cours.

## Fonctionnalités

- Synchro en une passe : joueur, équipe et membres (rôles, avatars), alliés, équipes adverses, wars de tous les rosters mkworld, saisons, engagements des wars en cours. Progression par étape, une seule à la fois, 25 s au plus une fois démarrée.
- Échec partiel : ce qui est lu est mis à jour, le reste est conservé. Il est toléré à la connexion et en matrice, signalé au rafraîchissement et par le worker.
- Connexion : session ouverte même sans roster mkworld ; en Debug, l'identité précédente est rétablie si la synchro échoue.
- Notification « Données mises à jour » après une synchro de fond réussie, si l'option est active.
- Classement des joueurs d'une war (points, courses, éclairs), joueurs non résolus compris ; engagement des joueurs et wars actives pour la création et le remplacement.
- Interface commune : appbar (retour, loupe ou action, menu de saison), filtre Amicaux / Officiels, dialogues, chargements, états vides, images avec repli, Markdown des tournois.

## Éléments clés

| Élément | Rôle |
|---|---|
| `FetchUseCase` | `fetchData` sous `Mutex` + `withTimeout(25 s)` ; `restoreCurrentWarPlayers` |
| `LoginUseCase` | `login`, `loginOrRestore`, `restoreOnFailure` ; `NEVER_FULLY_SYNCED` = session sans synchro complète |
| `WarPlayersUseCase` | `withPlayersList`, `refreshCurrentWars`, `activeWarIds` |
| `CurrentRoleUseCase` | Rôle RTDB ; `currentRoleOrNull` distingue la lecture en échec |
| `SyncProgressCallback` / `SyncStep` | Étapes de synchro, sans libellé |
| `MKCoroutineWorker` | Base : 3 nouvelles tentatives, puis Crashlytics ; `onRunEnd` en fin de passage |
| `UpdateDataWorker` | Synchro, tournois, notification, recalage à 4 h |
| `InitStatsWorker` | Saisons, puis tournois ou traduction |
| `BaseScreen` + `BaseViewModel` | Dégradé (gris en matrice, inversé en debug), appbar, inset haut |
| `ui/Resources.kt` | `Colors`, `Fonts`, `MKShapes`, `TextStyles`, `Spacing`, `BottomBarInset` |
| `MKButton`, `MKSegmentedSelector`, `MKStepper`, `MKChip`, `MKHeaderChip`, `MKCheckbox` | Commandes maison sans état |
| `MKText`, `MKTextField` | Texte qui rétrécit au lieu de tronquer ; champ de saisie |
| `MKDialog`, `MKLoaderDialog`, `MKBottomSheet` | Superpositions ; `MKDialogContainer` commun |
| `MKAsyncImage`, `MKTeamLogo`, `MKTeamCrestPlaceholder`, `TournamentBadge` | Images MKCentral avec repli ; logo de tournoi embarqué |
| `MKMarkdownText` | Rendu Markdown minimal |
| `MKEmptyState`, `MKLoadError`, `MKSearchStatus`, `MKSeasonDropdown`, `MKWarKindFilterRow` | États et filtres partagés |
| `OnLifecycleEvent`, `LottieAnimComposable` | Un consommateur chacun : `PlayerProfileScreen`, `TutorialPage` |
| `app/src/main/proto/mkc_player.proto`, `app/src/main/proto/mkc_team.proto`, `app/src/main/proto/war.proto` | Schémas proto3 du DataStore |

## Dépendances et flux

- **Entrées** : `LoginUseCase` ← Signup, Debug, DebugSession. `fetchData` ← `LoginUseCase`, `PlayerProfileViewModel`, `DebugViewModel`, `UpdateDataWorker`. `restoreCurrentWarPlayers` ← synchro et `CurrentWarViewModel`.
- `WarPlayersUseCase` ← WarDetails, CurrentWar, CurrentWarActions, EditTab, AddWar, Period. `CurrentRoleUseCase` ← TeamProfile, PlayerProfile, AddWar, WarList.
- **Sorties** : `MKCentralRepository`, `FirebaseRepository`, `DataStoreRepository`, `DatabaseRepository`, `SeasonRepository`, `TournamentRepository`, `WorkerRepository`.
- **Ordre de synchro** : joueur → équipe → `users` → avatars (8 s au total) → alliés (fiches : 5 s au total) → équipes (page 1, puis lots de 3) → wars → saisons → wars en cours → date de synchro.
- **Workers** : enfilés par `WorkerRepository` ; `enqueueUniquePeriodicWork` et `enqueueOneTime` sont dans `extension/ContextExtension.kt`.
- `ui/` est utilisé par tous les écrans, `ui/cells/` et `ui/stats/`. En retour, `MKCheckbox` dépend de `MKListRowCheck` (`ui/cells/`).

## Données et intégrations

- **RTDB** : lit `users`, `newAllies`, `wars`, `currentWars`, `seasons` ; écrit le rôle (`updateUserRole`), l'utilisateur connecté (`upsertUser`) et retire le nœud d'un allié devenu membre (`deleteAlly`).
- **Room** : purge et réécriture des équipes, wars, saisons ; membres remplacés, alliés mis à jour un par un. Purges sous `NonCancellable`.
- **Proto DataStore** : joueur et équipe écrits par la synchro. **Preferences** : `lastUpdate`, `notifEnabled`, `matrixMode`.
- **MKCentral** : `getPlayer`, `getTeam`, `getTeams(page)`. **Firebase** : Auth anonyme, Crashlytics. **WorkManager**, **Lottie**, **Coil 3**.
- Aucun secret ni emplacement de configuration dans cette zone.
