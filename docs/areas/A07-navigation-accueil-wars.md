# A07 — Accueil, Wars, détails, graphe racine, serializers

Dossiers : `screen/trackDetails/`, `screen/warDetails/`, `screen/warList/`, `screen/welcome/`, `screen/` (fichiers directs), `serializers/`.
Chemins relatifs à `app/src/main/java/fr/harmoniamk/statsmkworld/`, sauf mention contraire.
Constats de la zone : [review-initiale.md](../review-initiale.md).

## Rôle

Porte le graphe de navigation racine (`RootScreen`, `Routes`), le pôle Accueil et le pôle Wars avec ses écrans de consultation (détail de war, détail de course, « Voir par période »).
Contient aussi la sérialisation Proto DataStore du joueur, de l'équipe et de la war en cours.
Zone de lecture : la seule écriture déclenchée est l'alignement de la war locale (`syncLocalWar`) depuis l'Accueil.

## Fonctionnalités

- **Accueil** (12p) : salutation, vue Moi / Équipe, bannière « En direct », Momentum 5 / 10 (pastilles, courbe, delta de winrate), chiffres clés, série en cours, 3 derniers résultats, « Voir tout » ; états vides distincts (équipe sans war, joueur sans roster, saison ou période vide, vue Moi vide).
- **Historique des wars** : groupé par mois, filtres V/N/D, Amicaux / Officiels et saison, compteur filtré ; variante filtrée sur un joueur (wars jouées en entier). « + » pour Admin / Leader, sans war en cours, état et rôle connus.
- **Voir par période** (12p) : plage en jours locaux entiers, semée sur la dernière saison commencée ; onglets Wars et Joueurs (wars entières, participation, score moyen, shocks).
- **Détail de war** : carte de score, classement des joueurs avec « (n) » et shocks, Tab (12p), fiche adversaire, courses, fiche tournoi.
- **Détail de course** : circuit, score et écart (12p), positions et shocks ; « Éditer la course » depuis la war en cours seulement.
- **Navigation** : toutes les routes du graphe racine, transitions, protection contre le double appui, déconnexion qui vide la pile.

## Éléments clés

- `screen/RootScreen.kt` — `NavHost` racine ; `statsComposable` / `statsRankingComposable`, `StatsRouteArgs`, `rememberStatsFullOwner`, `openWarDetails`.
- `screen/Routes.kt` — bases de routes, suffixes, `ME_ID`, `ALL_SEASONS`.
- `screen/welcome/WelcomeViewModel.kt` — sources combinées puis `mapLatest` + `Default` ; deux `Stats` (joueur, équipe) d'emblée ; war en cours ajoutée après le calcul.
- `screen/welcome/WelcomeScreen.kt` — `GreetingCard`, `MomentumCard`, `Sparkline`, `KeyFiguresCard`, `StreakBanner`.
- `screen/warList/WarListViewModel.kt` — historique Room amorcé sans réseau ; écouteur RTDB partagé (`sharedCurrentWar`) ; rôle relu et retenté toutes les 5 s.
- `screen/warList/WarListScreen.kt` — `WarFilter`, en-têtes de mois collants, `WarCell`.
- `screen/warList/period/PeriodViewModel.kt` — plage `_range`, agrégats `PlayerPeriodStats` par `withPlayersList`.
- `screen/warList/period/PeriodScreen.kt` — `DateRangeSelector` (DatePicker en minuit UTC, converti), onglets.
- `screen/warDetails/WarDetailsViewModel.kt` / `WarDetailsScreen.kt` — équipes et joueurs résolus une fois ; `WarPlayerRankingCard`.
- `screen/trackDetails/TrackDetailsViewModel.kt` / `TrackDetailsScreen.kt` — une tuile par position, joueur inconnu compris.
- `serializers/ProtoSerializer.kt` — serializer générique (`CorruptionException`) ; `MKCPlayerSerializer`, `MKCTeamSerializer`, `WarSerializer` = instances + délégués `Context`.
- `serializers/WarProtoMapper.kt` — `War` ↔ `WarProto`.

## Dépendances et flux

- **Utilise** : `DatabaseRepository` (wars, saisons, joueurs, équipes), `DataStoreRepository` (joueur, équipe, war locale, multi-roster), `FirebaseRepository` (`listenToCurrentWar`, `syncLocalWar`), `SeasonRepository`, `WarPlayersUseCase`, `CurrentRoleUseCase`, extensions de stats, composants `ui/`.
- **Utilisé par** : `MainActivity` → `RootScreen` ; `HomeScreen` → `WelcomeScreen`, `WarListScreen` ; `DataStoreRepository` → `serializers/`.
- **Accueil / Wars** : Room + saison globale + filtre → `mapLatest` → `withContext(Default)` → `State` ; la war en cours et le rôle sont combinés à part pour ne pas retarder l'affichage.
- **Détails** : objet `Parcelable` par `pushPayload` / `entryPayload` (`savedStateHandle`), mémorisé par entrée ; filtre `{kind}` et saison `{season}` en segments de route.
- Le filtre Amicaux / Officiels des pôles est tenu par `HomeScreen` (`SharedKindFilter`) ; Période garde le sien.

## Données et intégrations

- **Room** : lecture seule ici (`WarEntity`, `SeasonEntity`, `PlayerEntity`, `TeamEntity`).
- **Proto DataStore** : `mkc_player.pb`, `mkc_team.pb`, `war.pb`, chacun avec `ReplaceFileCorruptionHandler`. `playerHostId` volontairement absent du proto (relu à 0).
- **RTDB** : `currentWars/{rosterId}` (écoute) ; `users/` et `newAllies/` indirectement (rôle, joueurs d'une war de moins de 12 courses).
- **Crashlytics** : échec de `syncLocalWar` (`WelcomeViewModel.kt:180`).
- Aucun secret ni configuration dans la zone ; `BuildConfig.DEBUG` conditionne la route `Signup/Debug`.
