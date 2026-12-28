# A07 — Accueil, Wars, détails, graphe racine, serializers

Dossiers : `screen/trackDetails/`, `screen/warDetails/`, `screen/warList/`, `screen/welcome/`, `screen/` (fichiers directs), `serializers/`.
Chemins relatifs à `app/src/main/java/fr/harmoniamk/statsmkworld/`, sauf mention contraire.
Constats de la zone : [review-initiale.md](../review-initiale.md).

## Rôle

Consultation des wars : tableau de bord (Accueil), historique, « Voir par période », détail d'une war et d'une course.
Porte le graphe de navigation racine (`RootScreen`, `Routes`), qui relie tous les écrans hors barre du bas.
Porte aussi les DataStore protobuf (joueur, équipe, war en cours) et la conversion `War` ↔ `WarProto`.

## Fonctionnalités

- Accueil : salutation, bascule Moi / Équipe, bannière « En direct », Momentum 5 / 10 (pastilles, courbe, écart de winrate), chiffres clés, série en cours, 3 dernières wars, « Voir tout ». 12p uniquement.
- Accueil sans données : message de bienvenue (équipe sans war), message « sans roster », état vide de saison / filtre, message « aucune war » propre à la vue Moi.
- Wars : historique par mois (12p et 24p), filtres Tous / V / N / D, saison, Amicaux / Officiels, compteur en sous-titre, « + » réservé Admin / Leader sans war en cours.
- Historique d'un joueur (« Résultats → », « Voir tout » en vue Moi) : wars jouées en entier, sous-titre « Wars de … ».
- Voir par période : plage en jours locaux, onglets Wars et Joueurs (wars, participation, score moyen, éclairs), 12p uniquement.
- Détail de war : carte de score, classement des joueurs avec « (n) » pour un remplacé, Tab (12p), « Voir l'adversaire », courses.
- Détail de course : circuit, score, positions et éclairs ; « Éditer la course » depuis la war en cours seulement.

## Éléments clés

- `screen/RootScreen.kt` : `NavHost` racine, factories des VM ; `statsComposable` / `StatsRouteArgs` pour les fiches, `rememberStatsFullOwner` pour le VM Stats partagé, `openWarDetails`.
- `screen/Routes.kt` : bases et suffixes de routes, `ME_ID`, `ALL_SEASONS`.
- `welcome/WelcomeViewModel` : stats Moi et Équipe calculées ensemble, war live combinée après le calcul, alignement de la war locale sur RTDB (`syncLocalWar`).
- `welcome/WelcomeScreen` : `GreetingCard`, `MomentumCard`, `Sparkline`, `KeyFiguresCard`, `StreakBanner`.
- `warList/WarListViewModel` : historique Room amorcé sans attendre la RTDB ; écouteur de war partagé ; rôle lu à part et retenté toutes les 5 s.
- `warList/WarListScreen` : pôle Wars et historique d'un joueur (même écran) ; `WarFilter` = état d'UI.
- `warList/period/PeriodViewModel`, `PeriodScreen` : plage semée une fois sur la dernière saison commencée, `PlayerPeriodStats`, conversions du `DatePicker` (UTC ↔ local).
- `warDetails/WarDetailsViewModel`, `WarDetailsScreen` : war reçue par la navigation, `WarPlayerRankingCard`.
- `trackDetails/TrackDetailsViewModel`, `TrackDetailsScreen` : une tuile par position, joueur inconnu compris.
- `serializers/ProtoSerializer` : serializer générique ; `MKCPlayerSerializer`, `MKCTeamSerializer`, `WarSerializer` : un DataStore chacun, avec repli sur fichier corrompu.
- `serializers/WarProtoMapper` : `War` ↔ `WarProto` ; `playerHostId` non transporté (0).

## Dépendances et flux

- Utilise : `DatabaseRepository`, `DataStoreRepository`, `FirebaseRepository` (war live), `SeasonRepository`, `WarPlayersUseCase`, `CurrentRoleUseCase`, `extension/` (filtres, `withFullStats`, `NavPayload`), `ui/`, `ui/cells/`, `ui/stats/`.
- Utilisé par : `MainActivity` (`RootScreen`), `HomeScreen` (Accueil et Wars en pôles), `DataStoreRepository` (serializers, `WarProtoMapper`).
- Historique : Room `getWars()` → saison → Amicaux / Officiels → roster → `WarDetails` → groupes par mois → écran.
- Accueil : Room + saison + filtre + équipe → calcul hors thread UI → `State` ; la war live s'ajoute après, sans relancer le calcul.
- Navigation : objets (`WarDetails`, `WarTrackDetails`, n° de course) par `savedStateHandle` ; filtre `{kind}` et saison `{season}` en segments de route.
- Appuis : `ifCurrent` à l'aller et `popBackStackFrom` au retour ignorent un second appui.

## Données et intégrations

- Room : wars, joueurs, équipes, saisons (lecture seule dans la zone).
- RTDB : `currentWars/{rosterId}` (écoute) ; rôle du joueur via `CurrentRoleUseCase`.
- Proto DataStore : `mkc_player.pb`, `mkc_team.pb`, `war.pb` ; schémas dans `app/src/main/proto/`.
- Crashlytics : échec d'alignement de la war locale (`WelcomeViewModel.kt:176`).
- Aucun secret ni valeur de configuration dans la zone.
