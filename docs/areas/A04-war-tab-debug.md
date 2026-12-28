# A04 — Création de war, war en cours, édition, Tab, Debug, conteneur des pôles

Dossiers : `screen/addWar/`, `screen/currentWar/`, `screen/debug/`, `screen/editTab/`, `screen/editTrack/`, `screen/home/`.
Chemins relatifs à `app/src/main/java/fr/harmoniamk/statsmkworld/`, sauf mention contraire.
Constats de la zone : [review-initiale.md](../review-initiale.md).

## Rôle

Cycle de vie d'une war côté écran : la créer, la suivre en direct, la corriger, la pénaliser, la valider ou l'annuler, puis en tirer un tab à partager.
Porte aussi le menu Debug (diagnostics, réparations, matrice, outils de recette) et la session Debug sans OAuth.
`HomeScreen` est le conteneur des 5 pôles et de leur filtre Amicaux / Officiels commun.

## Fonctionnalités

- **Création** (`addWar`) : assistant Adversaire → Joueurs → Récap ; recherche sans casse ni accents, sélecteur de roster, 6 joueurs exactement, joueurs engagés grisés, tournoi optionnel, refus motivés par toast, saison 1 à la première war. 24p masqué.
- **War en cours** (`currentWar`) : score, joueurs, courses restantes et jouées en temps réel ; lecture seule pour un non-créateur ; validation à 12 courses, possible hors ligne ; en 24p, saisie des scores adverses.
- **Plus d'actions** : pénalités −10 / −15 / −20 avec liste et retrait unitaire, remplacement, annulation.
- **Édition d'une course** (`editTrack`) : circuit, positions, éclairs ; « Confirmer » exige une modification et des places distinctes.
- **Tab** (`editTab`) : 6 à 9 lignes adverses, 3 styles HLorenzi, aperçu, partage, repli sur le tab classique local.
- **Debug** : war de test, tags, données LariisBot, transferts, diagnostics adversaires / joueurs, réparation des ids orphelins, migration des wars officielles, notification de test, matrice ; en build debug : worker, vidage d'équipe, suppression d'un joueur de Room, token invalide, session par id joueur.
- **Pôles** (`home`) : barre du bas, retour vers l'Accueil, état conservé par pôle.

## Éléments clés

- `AddWarViewModel` — état du wizard, filtrage équipes / joueurs, `createWar` (contrôles, puis écritures sous `NonCancellable`).
- `AddWarScreen` — `OpponentStep`, `RosterPicker`, `PlayersStep`, `RecapStep` ; retour ignoré pendant la création.
- `CurrentWarViewModel` — écoute `currentWars/{rosterId}`, aligne la war du DataStore (`syncLocalWar`), restaure les joueurs, valide la war en local d'abord.
- `CurrentWarScreen` — carte de score, joueurs, actions, scores adverses 24p, courses.
- `CurrentWarActionsViewModel` / `CurrentWarActionsScreen` — pénalités, remplacement, annulation ; verrous `penaltyInProgress` et `actionInProgress`.
- `EditTrackViewModel` / `EditTrackScreen` — édition d'une course à partir de la war du DataStore.
- `EditTabViewModel` / `EditTabScreen` — contrôle des lignes, génération HLorenzi ou classique, partage.
- `DebugViewModel` / `DebugScreen` — façade de `DiagnosticRepository`, matrice, `TestWarSheet`.
- `DebugSessionViewModel` / `DebugSessionScreen` — session sans OAuth (build debug).
- `HomeScreen` — `NavHost` des pôles, `BottomNavItem`, `SharedKindFilter`.

## Dépendances et flux

- **Utilise** : `DatabaseRepository`, `DataStoreRepository`, `FirebaseRepository`, `SeasonRepository`, `DiagnosticRepository`, `MKCentralRepository`, `LorenziRepository`, `PDFRepository`, `WorkerRepository`, `RemoteConfigRepository` ; `WarPlayersUseCase`, `CurrentRoleUseCase`, `FetchUseCase`, `LoginUseCase` ; composants `ui/`.
- **Utilisé par** : `RootScreen` (routes `Home`, `Home/AddWar/{is24p}`, `Home/CurrentWar`, `…/Actions`, `Home/EditTrack/{is24p}`, Tab, Debug, `Signup/Debug`).
- **Création** : contrôles (équipe, rôle, roster, war locale, war RTDB, saison) → `currentWar` des 6 joueurs en RTDB → Room → DataStore → `currentWars` → navigation.
- **Suivi** : l'affichage vient de RTDB ; saisie, édition et actions partent de la copie DataStore, puis écrivent DataStore et RTDB.
- **Validation** : marque `pendingWars` → Room → joueurs libérés → DataStore vidé → RTDB (libérations, `currentWars`, `wars`) → Accueil.

## Données et intégrations

- **DataStore** : war en cours (`war.pb`), joueur, équipe, option multi-roster, mode matrice, drapeau de vidage d'équipe, marques d'envoi.
- **Room** : équipes, joueurs (`currentWar`), wars validées.
- **RTDB** : `currentWars/{rosterId}`, `users` et `newAllies/{teamId}`, `wars/{rosterId}`, `tags` (Debug).
- **Services** : HLorenzi (pseudos, tags, scores, date), MKCentral (Debug), partage Android.
- **Configuration** : `debug_player_id` (Remote Config), `BuildConfig.DEBUG`. Aucun secret dans la zone.
