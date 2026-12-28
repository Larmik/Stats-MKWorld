# A06 — Écrans Stats, fiche équipe et fiche tournoi

Dossiers : `screen/stats/`, `screen/teamProfile/`, `screen/tournament/`.
Chemins relatifs à `app/src/main/java/fr/harmoniamk/statsmkworld/`, sauf mention contraire.
Constats de la zone : [review-initiale.md](../review-initiale.md).

## Rôle

Affiche les statistiques 12p calculées à partir des wars locales : bilan d'un joueur ou de l'équipe, classements, fiches Adversaire et Circuit.
Porte aussi la fiche équipe (publique en lecture seule, ou onglet « Équipe » du Profil avec alliés et nouvelle saison).
Porte enfin la fiche d'un tournoi MKCentral, avec traduction sur l'appareil.

## Fonctionnalités

- **Stats** (accueil et fiche joueur) : onglets Individuelles / Équipe, période globale, bilan, indicateurs, contribution, séries, records, distribution des positions, meilleurs / pires circuits et adversaires, contributeurs, baggeurs, lien « Résultats → ».
- **Classements complets** des circuits et des adversaires d'un joueur ; fenêtre et tri initial repris de l'écran d'origine.
- **Pôle Classements** : Joueurs (Membres / Alliés), Adversaires, Circuits ; tri par nombre, winrate ou moyenne ; recherche sans accents ; minimum réglable.
- **Fiche Adversaire** : mode Joueur ou Équipe, bilan, 5 dernières wars, séries et scores, circuits, pilotes, baggeurs, historique.
- **Fiche Circuit** : score d'équipe et position du joueur ; pilotes, baggeurs et adversaires en mode Équipe seulement.
- **Fiche équipe** : identité MKCentral, membres par roster avec rôle, alliés. Ajout d'allié pour Admin et plus, nouvelle saison pour le Leader.
- **Fiche tournoi** : dates, description, règlement (masqué s'il est identique à la description), bascule original / traduction, lien MKCentral.

## Éléments clés

- `screen/stats/StatsType.kt` — porteur de route (`PlayerStats`, `OpponentStats`, `MapStats`), dispatché par `RootScreen.onStats`.
- `screen/stats/full/StatsFullViewModel` — état par fenêtre (tout / 5 / 10 dernières), contributeurs, classements d'adversaires.
- `screen/stats/full/StatsFullScreen` — écran Stats ; `PlayerMapsRankingScreen` et `PlayerOpponentsRankingScreen` partagent son VM via `rememberStatsFullOwner`.
- `screen/stats/ranking/StatsRankingViewModel` — instantané `Rankings` immuable, puis tri / recherche / minimum par `recompute()`.
- `screen/stats/ranking/StatsRankingScreen` — UI du pôle Classements.
- `screen/stats/opponent/OpponentDetailViewModel` et `OpponentDetailScreen` — fiche Adversaire ; tri des circuits séparé du calcul lourd.
- `screen/stats/opponent/Opponent{Tracks,Pilots,Baggers}RankingScreen` — listes complètes ; `Tracks` partage le VM de la fiche, les deux autres ont le leur.
- `screen/stats/map/MapDetailViewModel` et `MapDetailScreen` — fiche Circuit.
- `screen/stats/map/Map{Pilots,Baggers,Opponents}RankingScreen` — listes complètes, un VM chacune.
- `screen/teamProfile/TeamProfileViewModel` — chargement progressif, recherche d'allié (300 ms, 3 caractères), ajout, nouvelle saison.
- `screen/teamProfile/TeamProfileScreen` — fiche équipe et `AddAllySheet`.
- `screen/tournament/TournamentViewModel` et `TournamentScreen` — fiche tournoi, lecture Room seule.

## Dépendances et flux

- **Utilise** : `DatabaseRepository`, `DataStoreRepository`, `SeasonRepository`, `FirebaseRepository` (`getMembers`, `hasCurrentWar`), `MKCentralRepository` (`getTeam`, `getAvatars`, `searchAllPlayers`), `AllyRepository`, `TranslationRepository`, `CurrentRoleUseCase` ; calculs de `extension/` et `model/local/Stats.kt`.
- **Utilisé par** : `RootScreen`, `HomeScreen`, le pôle Profil ; la fiche tournoi s'ouvre depuis `WarDetailsScreen` et `CurrentWarScreen`.
- **Flux stats** : wars Room + saison globale + `WarKindFilter` (segment de route `{kind}`) → `mapLatest` hors thread principal → `State` → Compose. Aucun appel réseau.
- **Flux fiche équipe** : Room / DataStore d'abord, puis rôles RTDB, puis avatars manquants. Fiche publique : MKCentral, avec erreur et « Recommencer ».
- **Flux tournoi** : Room → traduction ML Kit ; le texte original reste affiché si elle échoue.

## Données et intégrations

- Room : wars, joueurs, équipes, tournois. DataStore : `mkcTeam`, `mkcPlayer`, `is24PEnabled`.
- Nœuds RTDB touchés via les repositories : `users`, `newAllies`, `seasons`, `currentWars`.
- MKCentral (équipe, avatars, recherche de joueurs) ; ML Kit Translation.
- Aucun secret ni configuration dans la zone.
