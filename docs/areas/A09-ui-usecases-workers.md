# A09 — Composants UI transverses, use cases, workers, schémas Proto

Dossiers : `ui/` (fichiers directs), `usecase/`, `worker/`, `app/src/main/proto/`.
Chemins relatifs à `app/src/main/java/fr/harmoniamk/statsmkworld/`, sauf mention contraire.
Constats de la zone : [review-initiale.md](../review-initiale.md).

## Rôle

Socle partagé par tous les écrans : fond et appbar communs, composants `MK*`, couleurs, polices, formes, espacements.
Porte aussi la synchro complète (MKCentral et RTDB vers Room / DataStore), l'ouverture de session, le rôle courant et les joueurs d'une war.
Les deux workers et les trois schémas Proto DataStore complètent la zone.

## Fonctionnalités

- **Synchro** : joueur, équipe, alliés, équipes adverses, wars de tous les rosters, saisons, puis joueurs des wars en cours. Une seule à la fois, 25 s au plus ; en échec partiel, le cache concerné est conservé.
- **Wars validées hors ligne** : renvoi vers RTDB et rejeu de leur fin (joueurs libérés, `currentWars` supprimé) à la synchro suivante.
- **Connexion** : session ouverte même en échec partiel ou sans roster mkworld ; rétablissement de l'identité précédente en cas d'échec (Debug).
- **Rôle courant** : distingue « Membre » de « illisible ».
- **Joueurs d'une war** : points, courses jouées, éclairs, joueurs non résolus conservés ; engagement des joueurs rafraîchi depuis RTDB.
- **Tâches de fond** : saisons et tournois à chaque démarrage ; synchro quotidienne vers 4 h avec notification « Données mises à jour ».
- **UI commune** : bouton, segmenté, stepper, chips, cases, dialogues, bottom sheet, champ de saisie, menu de saison, filtre Amicaux / Officiels, états vide / erreur / recherche, images avec repli, texte Markdown des tournois.
- **Mode matrice** : dégradé de fond gris au lieu des couleurs (`ui/BaseViewModel.kt:20`).

## Éléments clés

- `FetchUseCase` — `fetchData` (verrou, délai global), étapes privées, `replayWarEnd`, `restoreCurrentWarPlayers`.
- `LoginUseCase` — `login`, `loginOrRestore`, `restoreOnFailure` ; `NEVER_FULLY_SYNCED`.
- `CurrentRoleUseCase` — `currentRole` (repli Membre), `currentRoleOrNull` (`null` = illisible).
- `WarPlayersUseCase` — `withPlayersList`, `refreshCurrentWars`, `activeWarIds`.
- `SyncProgressCallback` / `SyncStep` — étapes de synchro ; les libellés sont choisis par chaque VM.
- `MKCoroutineWorker` — `task()`, nouvelles tentatives tant que `runAttemptCount < 3`, `onRunEnd()` ; `NetworkReadException` tracée sans `recordException`.
- `InitStatsWorker` / `UpdateDataWorker` — hydratation au démarrage / synchro quotidienne.
- `BaseScreen` + `BaseViewModel` — dégradé, appbar, retour, action droite, insets.
- `MKButton`, `MKSegmentedSelector`, `MKStepper`, `MKChip`, `MKHeaderChip`, `MKCheckbox` — commandes, avec rôle et cible de 48 dp.
- `MKDialog` / `MKLoaderDialog` — conteneur commun `MKDialogContainer` (700 dp au plus).
- `MKAsyncImage`, `MKTeamLogo`, `MKTeamCrestPlaceholder`, `TournamentBadge` — images et replis.
- `MKText` — texte qui rétrécit au lieu d'être tronqué ; `MKMarkdownText` — rendu Markdown maison.
- `Resources.kt` — `Colors`, `Fonts`, `MKShapes`, `TextStyles`, `Spacing`, `BottomBarInset`.
- `mkc_player.proto`, `mkc_team.proto`, `war.proto` — joueur, équipe, war en cours.

## Dépendances et flux

- **Use cases utilisent** : `FirebaseRepository`, `MKCentralRepository`, `DataStoreRepository`, `DatabaseRepository`, `SeasonRepository`, `WorkerRepository`.
- **Utilisés par** : Signup, Profil, Debug et `UpdateDataWorker` (synchro, connexion) ; AddWar, CurrentWar, Actions, WarDetails, Période, EditTab (joueurs) ; WarList, AddWar, Profils (rôle).
- **Workers** : enfilés par `WorkerRepository` ; `UpdateDataWorker` recale lui-même son passage suivant par une extension de `Context`.
- **UI** : `ui/` est utilisé par tous les écrans ; `BaseViewModel` ne lit que `matrixMode`.
- **Flux de synchro** : joueur → DataStore ; équipe → DataStore, puis `users/` et avatars → Room ; alliés ; équipes paginées ; wars ; saisons ; war en cours de chaque roster → engagement en Room ; date de synchro si aucun échec.

## Données et intégrations

- **MKCentral** (par `MKCentralRepository`) : fiches joueur et équipe, liste d'équipes. Fiches en séquence, bornées à 8 s (avatars) et 5 s (alliés) ; pages d'équipes par lots de 3.
- **RTDB** : lit `users`, `newAllies`, `wars`, `seasons`, `currentWars` ; écrit le rôle, `currentWar`, les wars en attente ; supprime le nœud `newAllies` d'un allié devenu membre.
- **Room** : joueurs, équipes, wars, saisons, tournois. **DataStore** : joueur, équipe, war en cours, date de synchro, marques d'envoi.
- **SDK** : WorkManager, Hilt Work, Crashlytics, Coil 3, Lottie, Material3 (Material2 pour le bottom sheet).
- **Configuration** : `BuildConfig.DEBUG` (ordre du dégradé). Aucun secret dans la zone.
