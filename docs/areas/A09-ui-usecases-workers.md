# A09 — Composants UI transverses, use cases, workers, schémas Protobuf

Dossiers : `ui/` (fichiers directs), `usecase/`, `worker/`, `app/src/main/proto/`.
Chemins relatifs à `app/src/main/java/fr/harmoniamk/statsmkworld/`, sauf mention contraire.
Constats de la zone : [review-initiale.md](../review-initiale.md).

## Rôle

Orchestration partagée de l'app : synchro complète, ouverture de session, rôle courant, joueurs d'une war, et les deux tâches de fond.
Porte aussi le design system (couleurs, polices, formes, espacements), les composants `MK*` communs et le squelette `BaseScreen`.
Définit enfin les trois schémas Protobuf du cache DataStore (joueur, équipe, war en cours).

## Fonctionnalités

- Synchro complète en 6 étapes avec progression : joueur, équipe, alliés, équipes adverses, wars de tous les rosters, saisons ; puis engagements des wars en cours.
- Échec partiel : cache concerné conservé, première étape en échec remontée, date de synchro inchangée ; toléré à la connexion et à la sortie de matrice.
- War validée hors ligne : renvoi et rejeu de sa fin à la synchro suivante.
- Connexion : auth anonyme, synchro, écriture du membre ; session ouverte sans roster mkworld. Debug : identité précédente rétablie si la synchro échoue.
- Déconnexion exclusive de toute synchro (`closeSession`).
- Rôle RTDB aligné sur MKCentral (leader ou manager = Leader, leader déchu = Membre).
- Classement des joueurs d'une war (points, courses, éclairs), entrants compris.
- Synchro quotidienne vers 4 h avec notification ; saisons et tournois rattrapés à chaque démarrage.
- UI commune : appbar, bouton, dialogues, feuille basse, champs, puces, segmenté, stepper, menu de saison, filtre Amicaux / Officiels, états vides et d'erreur, texte Markdown, images MKCentral avec repli.

## Éléments clés

- `FetchUseCase` : `fetchData` (Mutex, 25 s), `fetchSeasons`, `restoreCurrentWarPlayers`, `closeSession` ; privés `fetchTeam`, `fetchAllies`, `fetchTeams`, `fetchWars`, `replayWarEnd`.
- `SyncProgressCallback` / `SyncStep` : progression, sans libellé (chaque VM le mappe).
- `LoginUseCase` : `login`, `loginOrRestore`, `restoreOnFailure` ; `NEVER_FULLY_SYNCED`.
- `CurrentRoleUseCase` : `currentRole` (affichage), `currentRoleOrNull` (actions).
- `WarPlayersUseCase` : `withPlayersList`, `refreshCurrentWars`, `activeWarIds`.
- `MKCoroutineWorker` (reprise, Crashlytics, `onRunEnd`), `UpdateDataWorker`, `InitStatsWorker`.
- `BaseScreen` + `BaseViewModel` : dégradé (gris en mode matrice, inversé en debug), appbar, inset haut.
- `Resources.kt` : `Colors`, `Fonts`, `MKShapes`, `TextStyles`, `Spacing`, `BottomBarInset`.
- `MKText` : réduit la police tant que le texte est tronqué. `MKButton` : bouton unique. `MKDialogContainer` : socle des dialogues, défilant, 700 dp au plus.
- `MKSegmentedSelector`, `MKStepper`, `MKChip`, `MKCheckbox`, `MKHeaderChip`, `MKSeasonDropdown`, `MKWarKindFilterRow` : sélecteurs stateless.
- `MKAsyncImage`, `MKTeamLogo`, `MKTeamCrestPlaceholder`, `TournamentBadge` : images. `MKMarkdownText` : Markdown minimal maison.
- `MKEmptyState`, `MKLoadError`, `MKSearchStatus`, `MKLoaderDialog`, `MKBottomSheet` (Material2), `MKTextField`, `LottieAnimComposable`, `OnLifecycleEvent`.
- `mkc_player.proto`, `mkc_team.proto`, `war.proto` : champs retirés en `reserved`.

## Dépendances et flux

- Synchro : `PlayerProfileViewModel`, `DebugViewModel`, `LoginUseCase`, `UpdateDataWorker` → `FetchUseCase` → MKCentral + RTDB → Room + DataStore.
- Connexion : `SignupViewModel`, `DebugViewModel`, `DebugSessionViewModel` → `LoginUseCase` → `FetchUseCase`, `FirebaseRepository.upsertUser`, `WorkerRepository`.
- Rôle : profils, Wars, création de war → `CurrentRoleUseCase` → `users/`.
- Engagements : création de war, remplacements, Debug → `WarPlayersUseCase` ; `lineUpVersion` (`DatabaseRepository`) écarte une lecture RTDB périmée.
- Workers enfilés par `WorkerRepository` ; `UpdateDataWorker` replanifie lui-même le passage suivant (`onRunEnd`).
- `ui/` : utilisé par tous les écrans ; `BaseViewModel` lit `DataStoreRepository.matrixMode`.

## Données et intégrations

- Room : écrit joueurs, équipes, wars ; saisons par `SeasonRepository`. Purge + réécriture sous `NonCancellable`, après lecture complète.
- DataStore : protos joueur, équipe, war ; préférences `lastUpdate`, `pendingWars`, `pendingWarEnds`, `notifEnabled`.
- RTDB : `users`, `newAllies`, `wars`, `currentWars`, `seasons`. Auth anonyme avant accès.
- MKCentral : `registry/players`, `registry/teams` ; avatars sous 8 s, fiches d'alliés sous 5 s, pages d'équipes par lots de 3.
- Coil 3 (images), Lottie (inscription), WorkManager, Crashlytics. Aucun secret ni configuration dans la zone.
