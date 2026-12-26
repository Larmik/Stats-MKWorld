# A06 — Écrans de la war (création, en cours, actions, édition course, tab), Debug, Home

Synthèse descriptive issue de la revue initiale (2026-12) ; constats dans `docs/review-initiale.md`.

## Rôle

Cycle de vie d'une war côté saisie : création (wizard), suivi live, pénalités / remplacement / annulation, édition d'une course, validation, puis génération du tab partageable.
Héberge aussi l'écran Debug (outils de maintenance des données) et le `HomeScreen`, coquille à bottombar des 5 pôles.
Toute écriture de war en cours passe par ces VM (Firebase `currentWars` + DataStore `war.pb` + Room `players.currentWar`).

## Fonctionnalités

- **Créer une war** (`AddWar`) : wizard Adversaire → Joueurs → Récap piloté par `State.step` ; recherche locale d'équipe (nom, tag, rosters) ; sélecteur de roster inline pour une équipe multi-rosters ; garde anti double ajout ; 6 joueurs exactement (bascule auto au Récap) ; choix d'un tournoi officiel (ou amical) ; photos MKCentral des joueurs ; segmenté 12/24 masqué (12p seul).
- **War en cours** (`CurrentWar`) : écoute temps réel de `currentWars/{rosterId}` (écouteur posé sur la racine RTDB, audit P9), carte score (hôte roster vs adversaire(s)), courses restantes, joueurs avec points / courses jouées / éclairs, grille des courses jouées → détail ; CTA « Course suivante », « Valider la war » (12p terminée), saisie des scores adverses avec contrôle du total (24p terminée) ; boutons réservés à l'appareil qui a la war en DataStore (créateur) ; réhydratation `restoreCurrentWarIfHost`.
- **Actions** (`CurrentWarActions`) : 3 onglets — pénalité −10/−15/−20 par équipe (sélection unique), remplacement sortant/entrant, annulation (suppression de la war en cours et libération des joueurs).
- **Éditer une course** (`EditTrack`) : onglet Circuit (recherche + grille) et onglet Positions & éclairs (± bornés, positions distinctes requises) ; recalcul du score hôte à la validation, pénalités conservées.
- **Tab** (`EditTab`) : saisie de 6 à 9 lignes adverses (nom + score), contrôle somme = score adverse ; PNG HLorenzi (presets de style, aperçu, partage) avec repli automatique sur le tab classique local (PDF rendu en JPEG) ; partage via `Intent.ACTION_SEND`.
- **Debug** : maj des tags (overlay), maj des données « LariisBot » (nom/discordId des `users`), inscription des saisons S1–S3, transferts, migration adversaires teamId → roster, diagnostic adversaires inconnus (réattribution / suppression de war avec confirmation), diagnostic joueurs manquants (ajout en allié), migration des wars officielles (aperçu dry-run groupé par date, cochage, confirmation), test MKWR, test notification, mode « matrice » (se faire passer pour un autre joueur, sortie = resynchro du joueur debug).
- **Home** : `NavHost` imbriqué des pôles Accueil / Wars / Stats / Classements / Profil ; ← ramène à l'Accueil, sortie seulement depuis l'Accueil ; câblage des VM de pôle (`hiltViewModel(key, creationCallback)`).

## Éléments clés

- `AddWarViewModel` — état du wizard, sélection adversaire/roster/joueurs/tournoi, `createWar()` (War + `currentWar` des joueurs).
- `AddWarScreen` — stepper `MKStepper`, 3 étapes, back étape-conscient partagé appbar/système.
- `CurrentWarViewModel` — écoute de la war en cours, `onValidateScore` (24p), `onValidateWar` (écriture `wars`, Room, nettoyage).
- `CurrentWarScreen` — tableau de bord live (`WarScoreCard`, `WarTracksSection`, `PlayersCard`, saisie scores 24p).
- `CurrentWarActionsViewModel` — pénalités, remplacement, annulation.
- `CurrentWarActionsScreen` — segmenté 3 onglets, tuiles de pénalité, listes joueurs `MKListRow`.
- `EditTrackViewModel` — préremplissage de la course, édition positions/éclairs/circuit, `updateWar` (recalcul score hôte).
- `EditTrackScreen` — onglets Circuit / Positions, `PlayerShockCell`, `MKTrackCell`.
- `EditTabViewModel` — contrôle des scores saisis, `LorenziRepository.generateTab`, `PDFRepository.generatePdf/write/writeImage`.
- `EditTabScreen` — formulaire des lignes adverses, presets, aperçu PNG, partage.
- `DebugViewModel` / `DebugScreen` — boîte à outils de maintenance (libellés en dur tolérés).
- `HomeScreen` + `BottomNavItem` — bottombar et graphe imbriqué des pôles.

## Dépendances et flux

- **Utilise** : `DatabaseRepository` (teams, players, wars, `updateUser`), `DataStoreRepository` (`mkcPlayer`, `mkcTeam`, `war`, `matrixMode`, `notifEnabled`, `lastUpdate`), `FirebaseRepository` (`listenToCurrentWar`, `writeCurrentWar`, `deleteCurrentWar`, `writeWar`, `updateUserCurrentWar`, `updateAllyCurrentWar`, `getUser(s)`, `writeUser`, `restoreCurrentWarIfHost`), `MKCentralDataSource` en direct (AddWar, Debug), `LorenziRepository`, `PDFRepository`, `DiagnosticRepository`, `SeasonRepository`, `WorldRecordsRepository`, `FetchUseCase` (Debug) ; extensions `War.opponentTeams`, `War.withPlayersList`, `positionToPoints`, `displayName` ; composants `MKButton`, `MKStepper`, `MKSegmentedSelector`, `MKListRow`, `MKTextField`, `MKChip`, `WarScoreCard`…
- **Utilisé par** : `RootScreen.kt` (routes `Home/AddWar/{is24p}`, `Home/CurrentWar`, actions, `Home/WarDetails/Tab`, `Home/EditTrack/{is24p}`, `Player/Profile/Debug`, `Home`) ; `HomeScreen` instancie `WelcomeScreen`, `WarListScreen`, `StatsFullScreen`, `StatsRankingScreen`, `ProfileScreen`.
- **Flux war** : AddWar → `War(id = now, scores à 0)` → `DataStore.setCurrentWar` + `currentWars/{rosterId}` + `currentWar` des joueurs (users/newAllies + Room) → CurrentWar écoute RTDB → AddTrack (hors zone) / EditTrack réécrivent DataStore + RTDB → Actions (pénalités dans `penalties` et `scores`) → validation : `wars/{rosterId}` + Room `WarEntity`, `currentWar` vidé, suppression `currentWars` + DataStore.
- **Flux tab** : `WarDetails` passé par `savedStateHandle` → VM assisté → HLorenzi (réseau) ou PDF local → URI partagée.
- **Événements one-shot** : `MutableSharedFlow` (`goToCurrent`, `backToHome`, `onBack`, `toast`, `share`) collectés en `LaunchedEffect`.

## Données et intégrations

- Firebase RTDB : `currentWars/{rosterId}` (lecture live + écriture), `wars/{rosterId}`, `users/{teamId}/{playerId}.currentWar`, `newAllies/{teamId}`, `tags` (via FetchUseCase), `seasons/{teamId}` (seed debug).
- Room : `players.currentWar`, `wars` (écriture à la validation ; `clearWars` en mode matrice), `teams` (résolution adversaires).
- Proto DataStore : `war.pb` (war en cours, marqueur « créateur »), `mkc_player.pb`, `mkc_team.pb` ; Preferences : `matrixMode`, `notificationsEnabled`, `lastUpdate`.
- Réseau : MKCentral (`getPlayer` pour avatars et LariisBot, `getTeam` pour rosters à la sélection d'adversaire), HLorenzi `gb2.hlorenzi.com` via `LorenziRepository`, `mkwrs.com` (Jsoup) via `WorldRecordsRepository`, images MKCentral via Coil (`AsyncImage`).
- Fichiers : images de tab écrites par `PDFRepository` (Pictures / URI partageable).
- Config/secrets : aucun dans la zone ; id joueur debug via Remote Config `debug_player_id`.
