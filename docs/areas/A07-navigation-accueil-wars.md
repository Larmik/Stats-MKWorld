# A07 — Graphe racine, Accueil, Wars, détails, fiche tournoi, serializers

Dossiers : `screen/{tournament,trackDetails,warDetails,warList,welcome}/`, `screen/RootScreen.kt`, `screen/Routes.kt`, `serializers/`.
Chemins relatifs à `app/src/main/java/fr/harmoniamk/statsmkworld/`, sauf mention contraire.
Constats de la zone : [review-initiale.md](../review-initiale.md).

## Rôle

Porte le graphe de navigation racine (`RootScreen`) et les écrans de consultation des wars : Accueil, historique, « Voir par période », détail de war, détail de course, fiche tournoi.
Tous ces écrans lisent Room et DataStore ; seuls l'Accueil et le pôle Wars écoutent aussi la war en cours (RTDB).
`serializers/` fait la persistance Protobuf du joueur, de l'équipe et de la war en cours.

## Fonctionnalités

- Accueil (12p) : salutation, bascule Moi / Équipe, bannière « En direct », Momentum 5 / 10 (pastilles, courbe, écart de winrate), chiffres clés, série en cours et record, 3 dernières wars, « Voir tout ».
- États vides de l'Accueil : bienvenue (équipe sans war), saison ou filtre sans war, vue Moi sans participation.
- Pôle Wars : historique 12p et 24p par mois, filtres Tous / Victoires / Nuls / Défaites, compteur, « + » (Admin / Leader, war en cours connue et absente), « Voir par période ».
- Même écran filtré sur un joueur (« Résultats → », « Voir tout » en vue Moi) : wars jouées en entier, avec flèche de retour.
- Période : deux dates en jours locaux entiers, 12p, dernière saison commencée par défaut ; onglets Wars et Joueurs (wars entières, participation, score moyen, éclairs).
- Détail de war : carte de score nette, classement des joueurs, « Générer le Tab » (12p), « Voir l'adversaire », grille des courses.
- Détail de course : circuit, score, tuiles position et éclairs, « Éditer la course » si la war en cours est sur ce téléphone et que l'écran vient de la war en cours.
- Fiche tournoi : badge, saison, dates, organisateur, lien MKCentral, description et règlement, bascule traduction / original.
- Filtres saison (globale) et Amicaux / Officiels sur l'Accueil et Wars ; Amicaux / Officiels seul sur Période.

## Éléments clés

- `screen/RootScreen.kt` : `NavHost` racine, toutes les routes hors pôles, câblage des VM à Factory ; `statsComposable` / `StatsRouteArgs` pour Opponent et Map ; `rememberStatsFullOwner` partage le VM Stats.
- `screen/Routes.kt` : `HOME`, `SIGNUP`, `ME_ID`.
- `welcome/WelcomeViewModel` : `combine` de 7 sources, puis stats équipe et joueur dans `withContext(Default)` ; `restoreCurrentWar` hors de la chaîne `state`.
- `welcome/WelcomeScreen` : `GreetingCard`, `MomentumCard`, `Sparkline`, `KeyFiguresCard`, `StreakBanner` (privés).
- `warList/WarListViewModel` : historique et droit de création calculés à part (`history`, `isAdmin`), rôle retenté toutes les 5 s.
- `warList/WarListScreen` : `WarFilter` V/N/D local, en-têtes de mois collants ; pôle ou écran racine selon `onBack`.
- `warList/period/PeriodViewModel` : `_range` semé une fois dans `init`, agrégats `PlayerPeriodStats`.
- `warList/period/PeriodScreen` : `DateRangeSelector` (minuit UTC ↔ jour local), `PodiumRow` par 3.
- `warDetails/`, `trackDetails/`, `tournament/` : écran et VM de lecture, une seule émission utile (tournoi : Flow Room).
- `serializers/ProtoSerializer` : serializer générique, `CorruptionException` ; `MKCPlayerSerializer`, `MKCTeamSerializer`, `WarSerializer` : délégués DataStore avec `ReplaceFileCorruptionHandler`.
- `serializers/WarProtoMapper` : `War` ↔ `WarProto`, sans `playerHostId`.

## Dépendances et flux

- Utilise : `DatabaseRepository`, `DataStoreRepository`, `FirebaseRepository` (`listenToCurrentWar`, `restoreCurrentWarIfHost`), `SeasonRepository`, `TranslationRepository` (langue seulement), `WarPlayersUseCase`, `CurrentRoleUseCase`.
- Utilise `ui/` (`BaseScreen`, `WarCell`, `WarSummaryCells`, `PodiumRow`, `MKSeasonDropdown`, `MKWarKindFilterRow`) et les calculs de `extension/` et `model/local`.
- Utilisé par : `MainActivity` (`RootScreen`), `HomeScreen` (Accueil et Wars), `DataStoreRepository` (serializers).
- Flux type : Room / DataStore / RTDB → `combine` → `mapLatest` + `withContext(Default)` → `State` → écran.
- Navigation : `WarDetails` et `WarTrackDetails` par `savedStateHandle` (`pushPayload` / `entryPayload`), filtres par segments `{kind}` et `{season}`, retour par `popBackStackFrom`.

## Données et intégrations

- Room (lecture) : wars, saisons, joueurs, équipes, tournois.
- Proto DataStore : `mkc_player.pb`, `mkc_team.pb`, `war.pb`. Préférence lue : multi-roster.
- RTDB : `currentWars/{rosterId}` écouté par l'Accueil (1 écouteur) et Wars (2 écouteurs) ; rôle lu dans `users`.
- Lien externe : page MKCentral du tournoi, ouverte dans le navigateur. Crashlytics : échec de restauration de la war en cours.
- Aucun secret ni clé dans la zone.
