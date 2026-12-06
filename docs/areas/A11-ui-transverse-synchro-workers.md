# A11 — Composants UI transverses, FetchUseCase, workers, schémas proto, drawables vectoriels

Synthèse descriptive issue de la revue initiale (2026-12) ; constats dans `docs/review-initiale.md`.

## Rôle

Socle partagé de l'app : kit visuel `MK*` (bouton, texte, chips, dialogs, dropdown de saison, fond d'écran
`BaseScreen`), orchestration de la synchro complète MKCentral + Firebase → cache local (`FetchUseCase`),
tâches de fond WorkManager et schémas Protobuf des caches DataStore.

## Fonctionnalités

- Squelette d'écran : fond dégradé (variante « Matrix » grise et variante debug inversée), appbar avec
  retour, titre/sous-titre, action à droite (loupe → annuaire par défaut) et zone `headerTrailing`.
- Composants uniques : `MKButton` (seul bouton), `MKSegmentedSelector`, `MKStepper` (wizard AddWar),
  `MKChip` (filtres V/N/D, compteur Tab), `MKCheckbox` + `MKWarKindFilterRow` (Amicaux/Officiels),
  `MKHeaderChip` + `MKSeasonDropdown` (choix de saison ou tout l'historique), `MKTextField` (avec message
  d'erreur animé), `MKDialog` (1 ou 2 boutons), `MKLoaderDialog`, `MKBottomSheet` (Material2, gestion du back).
- Rendu Markdown minimal des textes officiels MKCentral (titres, listes, règles, images, gras/italique,
  liens et URL nues cliquables) pour la fiche tournoi.
- Badge de tournoi officiel (logo embarqué) ; animation Lottie du tutoriel ; observateur de cycle de vie.
- `WarScoreView` : en-tête de score 12p/24p (logos, score, écart, éclairs, pénalités) — 0 appelant, gardé pour le 24p.
- Synchro complète (`fetchData`) : joueur MKCentral → équipe + membres (rôle Firebase, avatar) → alliés →
  annuaire des équipes mkworld paginé (+ « 6v6 Squad ») → wars par roster → saisons → `lastUpdate`.
- Actions Debug portées par le UseCase : transferts membres ↔ alliés, migration `teamId → rosterId` des
  adversaires historiques, réécriture du nœud `tags/` lu par l'overlay OBS.
- Synchro nocturne (~4 h, réseau requis, batterie non faible) + rafraîchissement des tournois + notification
  « Données mises à jour » si activée ; hydratation des saisons et tournois (ou de leur traduction) à chaque
  démarrage (`InitStatsWorker`) ; délai initial et planification : TECHNICAL.md § 14.

## Éléments clés

- `ui/BaseScreen.kt` — `BaseScreen` (squelette d'écran) + `BaseViewModel` (couleurs du dégradé selon `matrixMode` / `BuildConfig.DEBUG`).
- `ui/Resources.kt` — `Colors` (palette unique), `Fonts` (Bungee, Nunito×5, Urbanist, MKPosition), `BottomBarInset = 90.dp`.
- `ui/MKText.kt` — texte maison : `Int` = id de ressource, réduction auto de 10 % tant que la dernière ligne est ellipsée.
- `ui/MKButton.kt` — bouton unique translucide, libellé majuscule Urbanist, icône optionnelle, `textColor`.
- `ui/MKSegmentedSelector.kt`, `ui/MKStepper.kt`, `ui/MKChip.kt`, `ui/MKCheckbox.kt`, `ui/MKHeaderChip.kt` — contrôles « pilule », stateless.
- `ui/MKSeasonDropdown.kt` — dropdown de saison (`null` = tout l'historique), seul l'état d'ouverture est local.
- `ui/MKWarKindFilterRow.kt` — deux `MKCheckbox` Amicaux/Officiels pilotant `WarKindFilter`.
- `ui/MKTextField.kt` — `BasicTextField` + `DecorationBox` M3, bordure rouge et message animé si erreur.
- `ui/MKDialog.kt`, `ui/MKLoaderDialog.kt`, `ui/MKBottomSheet.kt` — dialogues et bottom sheet.
- `ui/MKMarkdownText.kt` — parseur blocs + inline (regex de `model/local/MarkdownSyntax`), rendu `AnnotatedString` + `AsyncImage`.
- `ui/TournamentBadge.kt` — logo `Tournament.logo` embarqué, hauteur fixe.
- `ui/MKAnimation.kt`, `ui/LottieAnimComposable.kt`, `ui/OnLifecycleEvent.kt` — utilitaires d'animation et de cycle de vie.
- `ui/WarScoreView.kt` — en-tête de score 12p/24p, code 24p différé sans appelant.
- `usecase/FetchUseCase.kt` — interface + impl + module `@Binds @Singleton` ; synchro, transferts, migration, tags.
- `worker/MKCoroutineWorker.kt` — `MKWorkerBuilder.enqueueUniquePeriodicWork<W>()` (24 h, délai vers 4 h) + base `MKCoroutineWorker` (`task()` → `success`).
- `worker/UpdateDataWorker.kt` — périodique : `fetchData`, `fetchTournaments`, notification.
- `worker/InitStatsWorker.kt` — one-shot : `fetchSeasons`, puis `fetchTournaments` ou `translateTournaments`.
- `proto/mkc_player.proto`, `mkc_team.proto`, `war.proto` — `MKCPlayerProto`, `MKCTeamProto`, `WarProto` (war en cours).
- `res/drawable/ic_*.xml` — 16 icônes vectorielles (bottombar, appbar, actions), toutes référencées.

## Dépendances et flux

- `ui/*` → `Colors`/`Fonts`, `R.string`/`R.drawable`, Coil (`AsyncImage`), Lottie, Material3 (+ Material2
  pour `MKBottomSheet`), `model/local` (`WarKindFilter`, `Tournament`, `MarkdownSyntax`, `WarDetails`),
  `database/entities` (`SeasonEntity`, `TeamEntity`), `ui/cells/MKListRowCheck`. `BaseViewModel` →
  `DataStoreRepositoryInterface.matrixMode`.
- Consommateurs UI : `BaseScreen` ≈ 31 écrans ; `MKTextField` 10 ; `MKDialog` 5 (dont `MainActivity`) ;
  `TournamentBadge` 5 ; `MKBottomSheet` (Profil, fiche équipe) ; `MKLoaderDialog` (Debug, fiche joueur) ;
  `MKMarkdownText` (fiche tournoi) ; `LottieAnimComposable` (`TutorialPage`) ; `WarScoreView` : aucun.
- `FetchUseCase` → `FirebaseRepository`, `MKCentralDataSource`, `DataStoreRepository`, `DatabaseRepository`,
  `SeasonRepository`. Appelants : `UpdateDataWorker` (`fetchData`), `SignupViewModel`,
  `PlayerProfileViewModel` (étapes une à une), `DebugViewModel` (tout, seul appelant de `manageTransferts`,
  `migrateOpponentsToRoster`, `fetchTags`).
- Flux synchro : MKCentral `registry/players/{id}` → DataStore `mkc_player.pb` ; `registry/teams/{id}` →
  `mkc_team.pb` + `clearPlayers` + un `PlayerEntity` par membre (rôle/currentWar/discordId de
  `users/{teamId}`, avatar par appel séquentiel) ; `newAllies/{teamId}` → alliés Room ;
  `registry/teams?page=n` → purge + réécriture `TeamEntity` ; `wars/{rosterId}` → `clearWars` + `writeWars`
  (par roster, en boucle) ; `seasons/{teamId}` → Room ; `lastUpdate`.
- Workers : `UpdateDataWorker` enfilé par `RootScreen` (`LaunchedEffect`, `CANCEL_AND_REENQUEUE`) via
  `MKWorkerBuilder` ; `InitStatsWorker` enfilé par `MainViewModel` et `DataStoreRepository` via
  `WorkerRepository.launchBackgroundTask(…, "InitStats")`. Notification via `Context.sendDebugNotification`.
- Protos → classes générées `fr.harmoniamk.statsmkworld.debug.*` → miroirs `model/local/Datastore*` et
  `serializers/*Serializer` (zone A09).

## Données et intégrations

- Réseau : MKCentral (players, teams détail, teams liste paginée), Firebase RTDB (`users`, `newAllies`,
  `wars`, `seasons`, `tags` en écriture), logos `https://mkcentral.com{logo}` (dans `WarScoreView`), images
  et liens arbitraires des textes Markdown MKCentral.
- Stockage : Room (players, teams, wars, saisons, tournois), Proto DataStore (`MKCPlayerProto`,
  `MKCTeamProto`, `WarProto` ; `War.playerHostId` volontairement absent du proto), Preferences DataStore
  (`matrixMode`, `notificationsEnabled`, `lastUpdate`).
- WorkManager : noms uniques = nom de classe (`UpdateDataWorker`) et tag `InitStats` ; renommer
  `InitStatsWorker` casserait l'enfilement existant (commenté).
- Notifications : canal créé par `sendDebugNotification` (`extension/ContextExtension.kt`).
- Aucun secret ni configuration lus dans cette zone ; `BuildConfig.DEBUG` pour la couleur du fond.
