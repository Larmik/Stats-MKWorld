# A04 — War en cours, Tab, coquille Accueil, Profil, Debug

Dossiers : `screen/{currentWar,debug,editTab,editTrack,home,playerProfile,profile}/`.
Chemins relatifs à `app/src/main/java/fr/harmoniamk/statsmkworld/`, sauf mention contraire.
Constats de la zone : [review-initiale.md](../review-initiale.md).

## Rôle

Suivi et gestion de la war en cours (score, courses, pénalités, remplacement, annulation, validation), correction d'une course et génération du Tab.
Coquille de navigation à cinq pôles (`HomeScreen`) et pôle Profil (joueur, équipe, réglages, déconnexion).
Outillage Debug : mode matrice, diagnostics, migrations, outils de recette, session sans OAuth.

## Fonctionnalités

- **War en cours** : score net en direct, courses restantes, points et éclairs par joueur, grille des courses ; boutons d'écriture pour le seul créateur ; validation à 12 courses, utilisable hors ligne ; retour Accueil quand la war disparaît de la RTDB.
- **Actions** : pénalité −10 / −15 / −20 par équipe (sélection unique), remplacement (bloqué à 12 courses), annulation de la war.
- **Édition d'une course** : circuit avec recherche, positions et éclairs par boutons ± ; « Confirmer » actif après une modification et si les places sont distinctes.
- **Tab** : 6 à 9 lignes adverses, trois styles HLorenzi, repli automatique sur le tab classique, aperçu et partage.
- **Accueil (coquille)** : cinq pôles, état conservé par pôle, retour système vers l'Accueil puis sortie.
- **Profil** : identité, informations, rafraîchissement avec progression, notifications, multi-roster, déconnexion ; sur la fiche d'un autre joueur, ajout en allié (Admin+) et bascule Membre / Admin (Leader).
- **Debug** : matrice, tags, données LariisBot, transferts, adversaires inconnus, joueurs manquants, wars officielles, war de test ; en build debug seulement : worker immédiat, vidage de l'équipe, suppression d'un joueur de Room, invalidation du token, session par id joueur.

## Éléments clés

- `CurrentWarScreen` / `CurrentWarViewModel` : écoute `currentWars/{rosterId}`, restaure les droits du créateur et les joueurs manquants, valide la war (local d'abord).
- `CurrentWarActionsScreen` / `CurrentWarActionsViewModel` : trois onglets Pénalités / Remplacement / Annuler ; garde `isCreator` dans chaque écriture.
- `EditTrackScreen` / `EditTrackViewModel` : édition depuis `track.positions` (joueur sorti conservé), réécriture par `War.withTracks`.
- `EditTabScreen` / `EditTabViewModel` : saisie des adversaires, contrôle de la somme, HLorenzi puis repli classique.
- `HomeScreen` / `BottomNavItem` : `NavHost` imbriqué des cinq pôles ; possède les VM Stats et Classements.
- `ProfileScreen` : onglets Joueur / Équipe et sheet « Ajouter un ally ».
- `PlayerProfileScreen`, `PlayerProfileContent` / `PlayerProfileViewModel` : fiche joueur partagée entre le pôle (`Routes.ME_ID`) et la route `Player/Profile/{id}`.
- `DebugScreen` / `DebugViewModel` : outils et diagnostics ; `DebugMessage` porte id de ressource et arguments.
- `DebugSessionScreen` / `DebugSessionViewModel` : connexion par id joueur, via `LoginUseCase` (identité précédente rétablie si la synchro échoue).

## Dépendances et flux

- **Entrées** : routes de `RootScreen.kt` (`Home`, `Home/CurrentWar`, `Home/CurrentWar/Actions`, `Home/EditTrack/{is24p}`, `Player/Profile/{id}`, `Player/Profile/Debug`, `Signup/Debug`) ; objets `WarDetails` / `WarTrackDetails` par `NavPayload`.
- **Utilise** : `FirebaseRepository`, `DataStoreRepository`, `DatabaseRepository`, `DiagnosticRepository`, `LorenziRepository`, `PDFRepository`, `AllyRepository`, `MKCentralRepository`, `NotificationRepository`, `RemoteConfigRepository`, `WorkerRepository` ; `FetchUseCase`, `LoginUseCase`, `CurrentRoleUseCase`, `WarPlayersUseCase`.
- **War en cours** : RTDB `currentWars` → `listenToCurrentWar` → `WarDetails` → écran. Écritures : RTDB puis DataStore (pénalité, course) ; Room et DataStore puis RTDB (validation).
- **Tab** : saisie → contrôle contre `WarDetails.scoreOpponent` (brut) → PNG HLorenzi ou JPEG local → `Intent.ACTION_SEND`.
- **Profil** : DataStore `mkcPlayer` (moi) ou MKCentral `getPlayer` (autre) → rôle RTDB → `State` ; `fetchData` pour la synchro.
- **Utilisé par** : `RootScreen` ; `PlayerProfileContent` est partagé par deux écrans.

## Données et intégrations

- **RTDB** : `currentWars`, `wars`, `users`, `newAllies`, `tags`. **Room** : wars, joueurs, équipes, saisons. **DataStore** : `mkc_player.pb`, `mkc_team.pb`, `war.pb`, préférences.
- **Réseau** : MKCentral (joueur), Discord (révocation du token), HLorenzi (image du Tab).
- **Remote Config** : `debug_player_id` (accès au menu Debug).
- **Système** : dossier Pictures (cache avant Android 10) et partage Android, permission de notification, WorkManager via `WorkerRepository`.
- Aucun secret dans la zone ; le token Discord est lu depuis les préférences DataStore.
