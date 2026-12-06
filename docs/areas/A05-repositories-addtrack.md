# A05 — Repositories + écran AddTrack

Synthèse descriptive issue de la revue initiale (2026-12) ; constats dans `docs/review-initiale.md`.

## Rôle

Couche données de l'app : chaque repository (interface + impl + module Hilt `@Binds @Singleton`)
encapsule une source (Firebase RTDB, Room, DataStore, MKCentral, HLorenzi, mkwrs.com, ML Kit,
WorkManager, Remote Config) ou orchestre plusieurs sources (saisons, tournois, diagnostic).
`screen/addTrack/` porte le wizard de saisie d'une course dans la war en cours.

## Fonctionnalités

- Saisie d'une course (AddTrack) : wizard Circuit → (Intermission, 24p) → Positions → Résumé
  (shocks par joueur), calcul du score de manche, écriture de la war live en RTDB + DataStore.
  Back système = annulation de la dernière position saisie.
- War en cours temps réel (`listenToCurrentWar`), restauration des droits d'édition du créateur
  (`restoreCurrentWarIfHost`), estampille `playerHostId`.
- Membres / alliés Firebase (`users/`, `newAllies/`), wars historiques (`wars/{rosterId}`), tags
  pour l'overlay OBS (`tags/`).
- Saisons : synchro RTDB → Room, seed de l'historique S1–S3, « Démarrer une nouvelle saison ».
- Tournois officiels (Atlas League, EuroLeague, Frontier, Low Div Cup) : synchro MKCentral → Room,
  traduction Markdown sur l'appareil (ML Kit).
- Outils debug : diagnostic adversaires inconnus / joueurs manquants, réattribution, suppression
  de war, migration rétroactive des wars officielles (calendrier en dur).
- Export du tab de war : rendu local (vue XML → PDF → JPEG) ou PNG HLorenzi, enregistrement dans
  Pictures (MediaStore / FileProvider).
- Records du monde (scraping mkwrs.com, debug).
- Gating de version (`minimumVersion` Remote Config), état/demande de permission notifications,
  préférences locales (token Discord, mode matrix, notifs, multi-roster, 24p, lastUpdate).

## Éléments clés

- `FirebaseRepository` : accès RTDB (lectures `get()` attendues via `awaitSnapshot`, écritures
  fire-and-forget), auth anonyme, parsing manuel `Map → War/User/Season`.
- `DatabaseRepository` : façade Room sur 5 data sources locales, `withContext(IO)` / `flowOn(IO)`,
  `getTeam(id)` résout teamId puis rosterId.
- `DataStoreRepository` : Preferences DataStore (`datastore`) + 3 DataStore Protobuf (joueur,
  équipe, war live).
- `SeasonRepository` : saisons RTDB `seasons/{teamId}` ↔ Room, seed codé en dur.
- `TournamentRepository` : liste blanche `Tournament` → MKCentral (séquentiel, `runCatching` par
  tournoi) → Room, conservation des traductions si texte inchangé.
- `TranslationRepository` : ML Kit Translate, préservation de la syntaxe Markdown/URL.
- `DiagnosticRepository` : outils debug multi-sources (overrides manuels d'adversaires, calendrier
  officiel, migration `tournamentId`).
- `LorenziRepository` : composition du texte HLorenzi, calcul de voile WCAG sur le fond, appel
  `LorenziApi`.
- `PDFRepository` : inflation de `R.layout.tab_pdf`, rendu PDF, conversion JPEG, MediaStore.
- `WorldRecordsRepository` : scraping Jsoup de mkwrs.com, détection heuristique des colonnes.
- `RemoteConfigRepository` : `minimumVersion` (fetch interval 0).
- `NotificationRepository` : état de la permission `POST_NOTIFICATIONS` ; sa demande via l'Activity est inopérante (audit B28).
- `WorkerRepository` : enfile un `OneTimeWorkRequest` unique par tag.
- `AddTrackViewModel` : état du wizard, Factory assistée `create(is24p)`, calcul score manche.
- `AddTrackScreen` : composables d'étapes (`CircuitStep`, `IntermissionStep`, `PositionsStep`,
  `SummaryStep`), `MKStepper`, `BackHandler` étape-conscient.

## Dépendances et flux

- Repositories → `datasource/local` (Room), `datasource/network/MKCentralDataSource`,
  `api/LorenziApi` + `RetrofitUtils` (appel direct depuis le repository), SDK Firebase, ML Kit,
  WorkManager, Jsoup, `serializers/*DataStore`, `model/{firebase,local,network}`,
  `extension/WarExtension.opponentTeams`.
- Dépendances internes : `Firebase → DataStore` ; `DataStore → Worker` ; `Season → Firebase +
  Database` ; `Tournament → MKCentral + Database + Translation` ; `Diagnostic → Firebase +
  MKCentral + Database + DataStore` ; `Notification → DataStore` (+ `MainApplication.currentActivity`).
- Consommateurs : ViewModels (34 fichiers hors `repository/`), `usecase/FetchUseCase`, workers
  (`InitStatsWorker`, `UpdateDataWorker`), `MainViewModel`.
- Flux AddTrack : route `Home/CurrentWar/AddTrack/{is24p}` (`RootScreen.kt:576`) → VM lit
  `DataStore.war` zippé avec `DataStore.mkcTeam`, joueurs Room filtrés sur `currentWar` →
  saisie → `onValidate` : `FirebaseRepository.writeCurrentWar` (`currentWars/{rosterId}`, lu par
  l'overlay OBS) puis `DataStoreRepository.setCurrentWar` → `backToWar` → `popBackStack`.

## Données et intégrations

- RTDB `stats-mkworld` : `users/{teamId}`, `newAllies/{teamId}`, `wars/{rosterId}/{warId}`,
  `currentWars/{rosterId}`, `seasons/{teamId}` (tableau indexé), `tags/` (contrat overlay),
  `debug/{date}/{type}` (méthode `log`, sans appelant).
- Room via `DatabaseRepository` : players, teams, wars, seasons, tournaments.
- DataStore : Preferences `datastore` (clés `access_token`, `lastUpdate`, `matrixMode`,
  `notificationsEnabled`, `multiRosterEnabled`, `firstTimeAskingNotifications`, `is24PEnabled`) ;
  Proto `mkcPlayerDataStore`, `mkcTeamDataStore`, `warDataStore` (schémas `app/src/main/proto/`).
- Réseau : MKCentral (registry, tournaments), HLorenzi `gb2.hlorenzi.com` (`table.png`, pseudos
  et tags envoyés au tiers, fond JPEG base64), mkwrs.com (URL et User-Agent en dur), Firebase
  Remote Config (`res/xml/remote_config_defaults.xml`), ML Kit (modèle ~30 Mo, Wi-Fi).
- Stockage fichiers : `cacheDir/temp_doc.pdf`, Pictures via MediaStore ou
  `${packageName}.provider`.
- Secrets : token Discord dans Preferences DataStore ; `allowBackup="true"` et
  `backup_rules.xml` d'exemple (audit A5, #128). Aucun secret en dur dans la zone.
