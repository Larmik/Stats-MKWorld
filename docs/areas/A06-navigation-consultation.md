# A06 — Navigation racine, Accueil, Wars, détails, fiche équipe, tournoi, sérialiseurs

Dossiers : `screen/{teamProfile,tournament,trackDetails,warDetails,warList,welcome}/`, `screen/*.kt`, `serializers/`.
Chemins relatifs à `app/src/main/java/fr/harmoniamk/statsmkworld/`, sauf mention contraire.
Constats de la zone : [review-initiale.md](../review-initiale.md).

## Rôle

Porte le graphe de navigation racine (`RootScreen`) et les écrans de consultation : Accueil, historique des wars, « Voir par période », détail de war, détail de course, fiche tournoi, fiche équipe.
Porte aussi l'ajout d'un allié et le démarrage d'une saison, seules écritures métier de la zone.
`serializers/` fournit les trois Proto DataStore (joueur, équipe, war en cours) et la conversion `War` ↔ `WarProto`.

## Fonctionnalités

- **Accueil** : vues Moi / Équipe calculées d'emblée, bannière « En direct », Momentum 5/10, trois chiffres clés, série en cours, 3 derniers résultats ; 12p seulement.
- **Wars** : historique 12p et 24p groupé par mois, filtres résultat / saison / Amicaux-Officiels, compteur filtré, « + » si aucune war en cours et rôle ≥ Admin. Variante filtrée sur un joueur (wars jouées en entier).
- **Voir par période** : plage de jours locaux entiers, dernière saison commencée par défaut ; onglet Wars, onglet Joueurs (wars, participation, score moyen, éclairs) ; 12p seulement.
- **Détail de war** : score net, pénalités, éclairs, tournoi cliquable, classement des joueurs, Tab (12p), fiche adversaire, courses.
- **Détail de course** : circuit, score, positions, éclairs ; « Éditer » si une war locale est en cours et si l'on vient de la war en cours.
- **Fiche tournoi** : cache Room seul ; traduction automatique avec bascule vers l'original ; règlement masqué s'il est identique à la description.
- **Fiche équipe** : identité, membres par roster avec rôles, alliés. Pour mon équipe : ajout d'un allié (Admin+), nouvelle saison (Leader, refusée pendant une war).

## Éléments clés

- `RootScreen` : `NavHost` racine, transitions de 700 ms, câblage des factories assistées et des payloads.
- `StatsRouteArgs`, `statsComposable`, `opponentViewModel`, `mapViewModel` : routes communes `Opponent` / `Map`.
- `rememberStatsFullOwner`, `statsFullKey` : partage du `StatsFullViewModel` entre fiche et classements entiers.
- `Routes` : `HOME`, `SIGNUP`, `ME_ID` ; les autres routes sont des littéraux de `RootScreen`.
- `WelcomeScreen` / `WelcomeViewModel` : tableau de bord ; `restoreCurrentWarIfHost` à chaque émission de la war en direct.
- `WarListScreen` / `WarListViewModel` : historique, pôle ou variante joueur ; `WarFilter` (V/N/D) local à l'écran.
- `PeriodScreen` / `PeriodViewModel` : plage de dates et agrégats par joueur (`PlayerPeriodStats`).
- `WarDetailsScreen` / `WarDetailsViewModel` : war terminée, reçue par payload.
- `TrackDetailsScreen` / `TrackDetailsViewModel` : relecture d'une course.
- `TournamentScreen` / `TournamentViewModel` : fiche tournoi.
- `TeamProfileScreen`, `TeamProfileContent`, `TeamProfileViewModel` : fiche équipe, contenu partagé avec l'onglet Équipe du Profil.
- `ProtoSerializer<T>` : sérialiseur générique ; `MKCPlayerSerializer`, `MKCTeamSerializer`, `WarSerializer` : délégués DataStore avec `ReplaceFileCorruptionHandler`.
- `WarProtoMapper` : `War` ↔ `WarProto`, `playerHostId` exclu (relu `0L`).

## Dépendances et flux

- **Utilise** : `DatabaseRepository`, `DataStoreRepository`, `FirebaseRepository`, `MKCentralRepository`, `SeasonRepository`, `AllyRepository`, `TranslationRepository` ; `WarPlayersUseCase`, `CurrentRoleUseCase` ; `ListExtension` (`filterBySeason`, `filterByKind`, `forRoster`, `withFullStats`), `mergedStateIn` ; composants `ui/`, `ui/cells/`, `ui/stats/`.
- **Utilisé par** : `MainActivity` (`RootScreen`) ; `HomeScreen` (Accueil et Wars) ; `ProfileScreen` (`TeamProfileContent`) ; `DataStoreRepository` (sérialiseurs et mapper).
- **Accueil et Wars** : joueur DataStore → roster → `combine` (wars Room, saisons, filtre saison global, filtre genre, war en direct RTDB) → `mapLatest` avec calcul sur `Default` → état.
- **Détails** : `WarDetails` / `WarTrackDetails` déposés dans le `savedStateHandle` de l'écran d'origine, relus par l'écran suivant. Ces écrans n'observent pas Room.
- **Saison** : `onConfirmNewSeason` → rôle → `hasCurrentWar` par roster → refus si la saison ouverte n'a pas commencé → `startNewSeason` → sélection `Default`.

## Données et intégrations

- **Proto DataStore** : `mkc_player.pb`, `mkc_team.pb`, `war.pb`.
- **Room** (lecture) : wars, joueurs, équipes, saisons, tournois.
- **RTDB** : `currentWars/{rosterId}` (écoute), `users/{teamId}` (rôles) ; `newAllies` et `seasons` par les repositories.
- **MKCentral** : équipe publique, recherche de joueurs, avatar de chaque membre (un appel par joueur, en séquence) ; lien web de la fiche tournoi.
- Aucun secret ni clé de configuration dans la zone. `BuildConfig.DEBUG` conditionne la route `Signup/Debug`.
