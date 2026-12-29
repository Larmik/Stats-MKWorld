# A04 — Création et suivi de war, édition de course, tab, Debug, barre des pôles

Dossiers : `screen/addWar/`, `screen/currentWar/`, `screen/debug/`, `screen/editTab/`, `screen/editTrack/`, `screen/home/`.
Chemins relatifs à `app/src/main/java/fr/harmoniamk/statsmkworld/`, sauf mention contraire.
Constats de la zone : [review-initiale.md](../review-initiale.md).

## Rôle

Parcours d'écriture d'une war : création (`addWar`), suivi, pénalités, remplacement, annulation, validation (`currentWar`), correction d'une course (`editTrack`).
Partage du résultat d'une war 12p (`editTab`).
Conteneur des cinq pôles (`home`) et outils d'administration / recette (`debug`).

## Fonctionnalités

- **Création de war** : assistant Adversaire → Joueurs → Récap ; recherche nom / tag / roster, sélecteur de roster, 6 joueurs exactement, joueur engagé grisé, tournoi optionnel. Refus avec message : sans équipe, sans roster, rôle insuffisant ou illisible, war existante, lecture refusée, hors ligne, saison en échec. Segmenté 12/24 masqué.
- **War en cours** : score, joueurs, courses jouées, « Course suivante », validation à 12 courses (12p directe, 24p après saisie des scores adverses), lecture seule pour un non-créateur, message et relance si la lecture est refusée.
- **Actions** : pénalités (saisie, liste, retrait unitaire), remplacement (avant 12 courses, en ligne), annulation.
- **Édition d'une course** : circuit, positions, éclairs ; « Confirmer » actif après une modification et si les positions sont distinctes ; intermission gardée si compatible.
- **Tab** : 6 à 9 lignes adverses, styles HLorenzi, aperçu, partage, repli classique local.
- **Pôles** : Accueil / Wars / Stats / Classements / Profil, retour vers l'Accueil, filtre Amicaux / Officiels commun.
- **Debug** : war de test, tags, LariisBot, transferts, diagnostics (adversaires, joueurs manquants), réparation des ids orphelins, migration des wars officielles, notification, matrice ; en build debug : synchro immédiate, équipe vidée, joueur Room supprimé, token invalidé, session sans OAuth.

## Éléments clés

- `AddWarViewModel` : état de l'assistant, `createWarInternal` (contrôles puis écritures sous `NonCancellable`), `releaseIfOrphan` sur les joueurs.
- `AddWarScreen` : `OpponentStep`, `RosterPicker`, `PlayersStep`, `RecapStep`.
- `CurrentWarViewModel` : écoute RTDB, `syncLocalWar`, affichage en deux temps, validation locale d'abord.
- `CurrentWarScreen` : carte score, joueurs, actions, saisie des scores 24p.
- `CurrentWarActionsViewModel` / `CurrentWarActionsScreen` : pénalités, remplacement, annulation ; verrous `penaltyInProgress` et `actionInProgress`.
- `EditTrackViewModel` / `EditTrackScreen` : correction d'une course, saisie figée au clic, `War.withTracks`.
- `EditTabViewModel` / `EditTabScreen` : validation des scores adverses, génération HLorenzi et classique, partage.
- `HomeScreen` : `NavHost` des pôles, `BottomNavItem`, `SharedKindFilter`.
- `DebugViewModel` / `DebugScreen` : actions Debug, `DebugMessage`, `OfficialWarsState`, `TestWarSheet`.
- `DebugSessionViewModel` / `DebugSessionScreen` : session sans OAuth.

## Dépendances et flux

- **Utilise** : `DataStoreRepository` (war, équipe, joueur, multi-roster), `DatabaseRepository` (joueurs, équipes, wars), `FirebaseRepository` (`currentWars`, `wars`, `users`, `newAllies`), `SeasonRepository`, `CurrentRoleUseCase`, `WarPlayersUseCase`, `FetchUseCase`, `LoginUseCase`, `PDFRepository`, `LorenziRepository`, `DiagnosticRepository`, `MKCentralRepository`, `RemoteConfigRepository`, `WorkerRepository`.
- **Utilisé par** : `RootScreen` (routes `Home`, `Home/AddWar/{is24p}`, `Home/CurrentWar`, `Home/CurrentWar/Actions`, `Home/EditTrack/{is24p}`, tab, Debug) ; `HomeScreen` héberge Welcome, WarList, StatsFull, StatsRanking, Profile.
- **Création** : contrôles → saison 1 si besoin → `currentWar` RTDB de chaque joueur (retour arrière au premier échec) → Room → DataStore → `currentWars/{roster}` → navigation.
- **Suivi** : `currentWars/{roster}` → `syncLocalWar` (DataStore) → état d'écran (Room seul, puis ids engagés RTDB).
- **Course ou pénalité** : DataStore puis RTDB.
- **Validation** : marque `pendingWars` → Room → DataStore vidé → joueurs libérés (RTDB puis Room) → `currentWars` supprimé → `wars/` écrit → retour.

## Données et intégrations

- RTDB : `currentWars/{rosterId}`, `wars/{rosterId}/{warId}`, `users/{teamId}`, `newAllies/{teamId}` ; `seasons` et `tags` par repositories.
- Room : wars, joueurs (`currentWar`), équipes. Proto DataStore : war, joueur, équipe. Préférences : multi-roster, matrice, notifications, vidage d'équipe armé.
- HLorenzi (`gb2.hlorenzi.com`) par `LorenziRepository` ; images par MediaStore ou `FileProvider`.
- MKCentral (matrice, session Debug, diagnostics) ; Remote Config `debug_player_id`.
- Aucun secret dans la zone ; outils destructifs sous `BuildConfig.DEBUG` (`screen/debug/DebugScreen.kt:246`).
