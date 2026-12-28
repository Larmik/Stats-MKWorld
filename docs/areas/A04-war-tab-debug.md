# A04 — Création de war, war en cours, édition, Tab, Debug, conteneur des pôles

Dossiers : `screen/{addWar,currentWar,debug,editTab,editTrack,home}/`.
Chemins relatifs à `app/src/main/java/fr/harmoniamk/statsmkworld/`, sauf mention contraire.
Constats de la zone : [review-initiale.md](../review-initiale.md).

## Rôle

Cycle de vie d'une war : création, suivi en direct, pénalités, remplacement, annulation, correction d'une course, validation, puis génération du Tab.
Porte aussi le conteneur des 5 pôles (`HomeScreen`) et les outils Debug / recette.
La saisie d'une course (AddTrack) et les écrans de pôle sont dans d'autres zones.

## Fonctionnalités

- **Création (AddWar)** : assistant Adversaire → Joueurs → Récap ; recherche équipe / tag / roster sans casse ni accents ; choix du roster adverse ; 6 joueurs exactement (passage automatique au Récap) ; joueur engagé grisé ; tournoi optionnel ; toast si moins de 6 joueurs disponibles ; refus si war existante, hors ligne, sans équipe, sans roster ou saison illisible.
- **War en cours** : score net, courses restantes, points et éclairs par joueur, grille des courses ; boutons réservés au créateur ; retour à l'Accueil quand la war disparaît de RTDB ; validation à 12 courses, possible hors ligne.
- **Actions** : pénalités −10 / −15 / −20 (retrait possible), remplacement (en ligne, avant 12 courses), annulation.
- **Édition d'une course** : circuit, positions, éclairs ; « Confirmer » actif après une modification et si les places sont distinctes.
- **Tab (PDF)** : 6 à 9 lignes adverses, 3 styles HLorenzi, aperçu et partage, tab classique local en alternative et en repli.
- **Navigation à 5 pôles** : état conservé, retour vers l'Accueil, filtre Amicaux / Officiels commun.
- **Debug** : war de test, tags, LariisBot, transferts, diagnostics adversaires / joueurs, migration des wars officielles, notification, matrice ; en build debug : worker immédiat, vidage d'équipe, suppression d'un joueur Room, token invalide, session sans OAuth.
- **24p** : code conservé (3 adversaires, scores adverses saisis), création masquée dans l'UI (`screen/addWar/AddWarScreen.kt:107`).

## Éléments clés

- `AddWarViewModel` — état de l'assistant (`State.step`), saisie conservée aux réémissions, `createWar` / `createWarInternal`.
- `AddWarScreen` — `OpponentStep`, `RosterPicker`, `PlayersStep`, `RecapStep`.
- `CurrentWarViewModel` — écoute RTDB, restauration des droits et des joueurs absents, validation.
- `CurrentWarScreen` — `PlayersCard`, `ActionsBlock`, `OpponentScoresBlock` (24p).
- `CurrentWarActionsViewModel` / `Screen` — trois onglets ; verrous `penaltyInProgress` et `actionInProgress`.
- `EditTrackViewModel` / `Screen` — correction d'une course, `War.withTracks` pour le score.
- `EditTabViewModel` / `Screen` — contrôle des scores adverses, génération HLorenzi ou classique, partage.
- `DebugViewModel` / `DebugScreen` (`TestWarSheet`) — outils manuels, messages `DebugMessage`.
- `DebugSessionViewModel` / `Screen` — connexion par id de joueur (route présente en build debug seul).
- `HomeScreen` — `BottomNavItem`, NavHost imbriqué, `SharedKindFilter`.

## Dépendances et flux

- **Utilise** : `DatabaseRepository`, `DataStoreRepository`, `FirebaseRepository`, `SeasonRepository`, `DiagnosticRepository`, `MKCentralRepository`, `LorenziRepository`, `PDFRepository`, `WorkerRepository`, `RemoteConfigRepository` ; `WarPlayersUseCase`, `CurrentRoleUseCase`, `FetchUseCase`, `LoginUseCase`.
- **Utilisée par** : `RootScreen` (routes `Home`, `Home/AddWar/{is24p}`, `Home/CurrentWar`, `Home/CurrentWar/Actions`, `Home/EditTrack/{is24p}`, `Home/WarDetails/Tab`, `Player/Profile/Debug`, `Signup/Debug`).
- **Création** : contrôles (équipe, rôle, roster, war locale, war RTDB 5 s, saison) → `currentWar` de chaque joueur en RTDB → Room → DataStore → `currentWars`.
- **Suivi** : `currentWars/{rosterId}` → `CurrentWarViewModel` → `WarDetails` ; `null` → retour à l'Accueil.
- **Validation** : Room → DataStore → `wars` → libération des joueurs → suppression de `currentWars`, sous `NonCancellable`.
- **Pénalité / édition** : lecture du DataStore → `currentWars` → DataStore → retour.

## Données et intégrations

- **RTDB** : `currentWars/{rosterId}`, `wars/{rosterId}`, `users` et `newAllies/{teamId}` (`currentWar`), `seasons/{teamId}`, `tags`.
- **Room** : joueurs, équipes, wars, saisons. **DataStore** : `war.pb`, `mkc_player.pb`, `mkc_team.pb`, préférences (matrice, multi-roster, notifications, vidage armé).
- **Réseau** : MKCentral (Debug), `gb2.hlorenzi.com` (Tab : pseudos, tags, scores, date).
- **Configuration** : Remote Config `debug_player_id` ; aucun secret lu dans la zone.
