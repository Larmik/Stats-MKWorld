# A09 — Navigation racine, Accueil, historique des wars, fiches (équipe, tournoi, course, war), serializers DataStore

Synthèse descriptive issue de la revue initiale (2026-12) ; constats dans `docs/review-initiale.md`.

## Rôle

Porte le graphe de navigation racine (`RootScreen`) et plusieurs écrans de consultation : tableau de bord
Accueil, historique des wars et vue « par période », détail d'une war terminée et d'une course, fiche
équipe, fiche tournoi officiel. Fournit aussi les trois `Serializer` Proto DataStore (joueur, équipe, war en cours).

## Fonctionnalités

- **Navigation racine** : NavHost à ~30 routes (Signup, Home, fiches Opponent/Map + classements « voir en
  entier », Statsfull, WarList filtrée, Period, profils, AddWar, CurrentWar, AddTrack, Actions, WarDetails,
  Tab, TrackDetails, EditTrack, Tournament, Debug). Filtres saison (`{season}`, `all`) et Amicaux/Officiels
  (`{kind}`) propagés en segments de route ; objets (`WarDetails`, `WarTrackDetails`) via `savedStateHandle`.
  Transitions slide 700 ms. Enfile le worker périodique de mise à jour au premier affichage.
- **Accueil** (`WelcomeScreen`) : salutation + avatar, segmenté Moi/Équipe, bannière war en direct,
  Momentum 5/10 (pastilles V/N/D, sparkline, delta de forme), chiffres clés (winrate, score moyen,
  position moyenne ou maps gagnées), bandeau série, 3 derniers résultats + « Voir tout » ; filtre saison
  et Amicaux/Officiels ; **12p uniquement**. Réhydrate la war en cours du créateur (`restoreCurrentWarIfHost`).
- **Historique des wars** (`WarListScreen`) : groupé par mois (sticky headers), chips Tous/V/N/D, filtre
  saison + Amicaux/Officiels, filtrage optionnel par joueur (« wars de X »), bouton « Créer une war » masqué
  si une war est en cours, accès « Voir par période ». Tous modes (12p et 24p).
- **Voir par période** (`PeriodScreen`) : plage Du/Au (DatePicker, défaut = saison en cours bornée à
  aujourd'hui), onglets Wars / Joueurs (wars jouées, taux de participation, score moyen, shocks), 12p seul.
- **Détail de war** : carte score, classement joueurs, « Tab (PDF) » (12p), « Voir l'adversaire »
  (fiche adversaire, toutes saisons), courses jouées → détail course ; badge tournoi → fiche tournoi.
- **Détail de course** : en-tête circuit + score/diff (12p), grille positions & shocks, bouton « Éditer la
  course » si war en cours et ouvert depuis la war en cours.
- **Fiche équipe** (`me` ou id MKCentral) : identité, infos, membres par roster avec rôle (Firebase pour mon
  équipe, flags leader/manager MKCentral sinon) et avatar ; pour mon équipe : onglet Alliés, ajout d'allié
  (recherche MKCentral ≥ 3 caractères, rôle > 0), « Démarrer une nouvelle saison » (leader strict, dialog).
- **Fiche tournoi** : logo, saison, dates, organisateur/mode, lien MKCentral, description et règlement en
  Markdown, traduction lue en cache (bascule original/traduit), état « indisponible » hors synchro.

## Éléments clés

- `RootScreen` — NavHost racine, câblage des VM via `hiltViewModel(key, creationCallback)` ; `toSeasonNumber()` privé.
- `WelcomeViewModel` — `combine(mkcPlayer, saison, saisons, kind)` → `mapLatest` + `withContext(Default)` → stats équipe/joueur (`withFullStats`), récents ; listener war en cours en `init`.
- `WelcomeScreen` — dashboard + composables privés `GreetingCard`, `Crest`, `MomentumCard`, `Sparkline`, `KeyFiguresCard`, `StreakBanner`, `Eyebrow`, `DashboardCard`, `initialsOf`.
- `WarListViewModel` — `flatMapLatest(rosterId)` sur `combine(getWars, listenToCurrentWar, saison, saisons, kind)` → groupage par mois.
- `WarListScreen` — liste + filtre V/N/D local (`WarFilter`, extension privée `WarDetails.matches`), une `WarCellViewModel` par cellule.
- `PeriodViewModel` / `PeriodScreen` — filtre par plage `[dateA, dateB]` sur `war.id` (epoch ms), agrégats joueur via `withPlayersList`.
- `WarDetailsViewModel` / `WarDetailsScreen` — `zip(warDetails, mkcTeam)` → équipes adverses (`opponentTeams`), joueurs (`withPlayersList`), nom/tag du roster hôte.
- `TrackDetailsViewModel` / `TrackDetailsScreen` — positions résolues en `PlayerEntity` (Room), shocks par joueur, visibilité « Éditer ».
- `TeamProfileViewModel` — résolution équipe (DataStore ou MKCentral), membres + avatars en parallèle, recherche/ajout d'allié, nouvelle saison.
- `TeamProfileScreen` / `TeamProfileContent` — contenu mutualisé avec l'onglet Équipe du pôle Profil, sheet « Ajouter un ally ».
- `TournamentViewModel` / `TournamentScreen` — lecture Room `getTournament(id)`, traduction si langue cible = langue du cache.
- `MKCPlayerSerializer`, `MKCTeamSerializer`, `WarSerializer` — `Serializer<Proto>` + délégués `Context.*DataStore`.

## Dépendances et flux

- **Utilise** : `DataStoreRepository` (`mkcPlayer`, `mkcTeam`, `war`, `multiRosterEnabled`),
  `DatabaseRepository` (wars, saisons, joueurs, tournoi, alliés), `FirebaseRepository` (`listenToCurrentWar`,
  `getCurrentWar`, `restoreCurrentWarIfHost`, `getUser(s)`, `writeAlly`), `SeasonRepository.startNewSeason`,
  `TranslationRepository.targetLanguage`, `MKCentralDataSource` (`getTeam`, `getPlayer`, `searchPlayers`),
  extensions `WarExtension` (`withFullStats`, `withPlayersList`, `opponentTeams`, `filterBySeason`,
  `filterByKind`), `FlowExtension.mergeWith`, composants `ui/` (`BaseScreen`, `MK*`, `WarCell`, `StatCard`…),
  `MKWorkerBuilder` + `UpdateDataWorker`.
- **Utilisé par** : `MainActivity` (hôte de `RootScreen`, non lu) ; `HomeScreen` (A hors zone) embarque
  `WelcomeScreen`, `WarListScreen` et `TeamProfileContent` ; `DataStoreRepository` consomme les délégués
  `Context.*DataStore` des serializers.
- **Flux** : Room (wars synchronisées) → VM (`combine` + filtres saison/kind/roster/12p) → `withContext(Default)`
  → `State` → `collectAsStateWithLifecycle`. War en cours : Firebase RTDB `currentWars` (listener) → bannière /
  gating du bouton « Créer ». Navigation : objets passés par `savedStateHandle` de l'entrée précédente.

## Données et intégrations

- **Proto DataStore** : `mkc_player.pb`, `mkc_team.pb`, `war.pb` (`serializers/*.kt:30`), classes générées
  depuis `app/src/main/proto/` sous le package `fr.harmoniamk.statsmkworld.debug` ; défaut = instance vide
  (`war.id == 0` ⇒ pas de war en cours côté repository).
- **Room** : lecture seule ici, sauf `addAlly` (allié local `rosterId = "-1"`) et nouvelle saison (via repository).
- **Firebase RTDB** : `currentWars/{rosterId}` (listener + lecture), `users/{teamId}` (rôles), `newAllies/{teamId}` (écriture d'allié).
- **MKCentral** (sans auth) : `getTeam`, `getPlayer` (avatar membre, 1 appel par membre en parallèle), `searchPlayers` paginé ;
  images préfixées `https://mkcentral.com` ; lien tournoi via `String.mkcentralUrl`.
- **WorkManager** : `UpdateDataWorker` périodique enfilé depuis la composition de `RootScreen`.
- Aucun secret ni configuration lue dans cette zone.
